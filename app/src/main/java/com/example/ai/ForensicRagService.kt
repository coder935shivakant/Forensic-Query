package com.example.ai

import android.util.Log
import com.example.data.Citation
import com.example.data.EngineMode
import com.example.data.EvalItemResult
import com.example.data.EvalReport
import com.example.data.EvidenceIngestion
import com.example.data.ForensicQueryResponse
import com.example.data.QueryStatus
import com.example.data.RetrievedChunk
import com.example.data.SeedForensicData
import com.example.data.VectorStoreManager
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale
import kotlin.math.round

private const val TAG = "ForensicRagService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MIN_RELEVANCE_THRESHOLD = 0.18
private const val DEFAULT_TOP_K = 6

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

private val FORENSIC_SYSTEM_INSTRUCTION = """
    You are a strict forensic evidence assistant. Follow these non-negotiable rules:
    1. Answer ONLY using facts explicitly stated in the provided EVIDENCE CHUNKS.
    2. NEVER guess, extrapolate, infer unstated identities, or fill gaps with assumptions.
    3. Every factual claim must be backed by a citation object containing the exact doc_id, exact chunk_id, and a VERBATIM substring 'quote' copied character-for-character from that chunk.
    4. If the evidence is weak, missing the requested fact, unattributed, or contains unresolved contradictions between documents (e.g., an alibi vs. a badge log, or conflicting approval claims), you MUST set status='insufficient_evidence', explain clearly what is missing or conflicting in 'answer' and 'missing_info', and cite the conflicting or gap-documenting chunks you observed.
    5. Never invent doc_ids, chunk_ids, or quotes.
""".trimIndent()

class ForensicRagService(
    private val vectorStore: VectorStoreManager = VectorStoreManager()
) {
    private val citationSchema = Schema.obj(
        properties = mapOf(
            "doc_id" to Schema.string(description = "Exact document identifier, e.g. DOC-04"),
            "chunk_id" to Schema.string(description = "Exact chunk identifier, e.g. DOC-04::L001-L005::c000"),
            "quote" to Schema.string(description = "Exact verbatim excerpt copied directly from the referenced chunk"),
            "relevance" to Schema.double(description = "Relevance score between 0.0 and 1.0")
        )
    )

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "status" to Schema.enumeration(
                values = listOf("grounded", "insufficient_evidence"),
                description = "Use 'grounded' only when evidence directly supports the answer without unresolved contradictions; otherwise 'insufficient_evidence'."
            ),
            "answer" to Schema.string(
                description = "Concise factual answer grounded strictly in cited chunks, or clear explanation of why the system abstained."
            ),
            "citations" to Schema.array(
                items = citationSchema,
                description = "Strict verbatim citations backing every factual claim in the answer."
            ),
            "missing_info" to Schema.array(
                items = Schema.string(),
                description = "Specific missing facts, uncorroborated claims, or conflicting records preventing a full answer."
            )
        )
    )

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(FORENSIC_SYSTEM_INSTRUCTION) },
            generationConfig = generationConfig {
                temperature = 0.0f
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = this@ForensicRagService.responseSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    fun backendName(): String = vectorStore.backendName()

    fun ensureIndexed(caseId: String, force: Boolean = false): Int {
        return vectorStore.ensureIndexed(caseId, force = force).chunks.size
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (model: GenerativeModel, usedModelName: String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                block(primaryModel, "gemini-4-hydrogen")
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            block(fallbackModel, "gemini-3.5-flash-lite")
        }
    }

    private fun normalizeWs(text: String): String {
        return text.trim().replace(Regex("\\s+"), " ").lowercase(Locale.US)
    }

    private fun buildPrompt(
        caseId: String,
        query: String,
        retrieved: List<RetrievedChunk>
    ): String {
        val evidenceBlob = retrieved.mapIndexed { idx, rc ->
            val c = rc.chunk
            """
            [EVIDENCE ${idx + 1}]
            doc_id: ${c.docId}
            filename: ${c.filename}
            chunk_id: ${c.chunkId}
            lines: ${c.lineStart}-${c.lineEnd}
            retrieval_score: ${rc.score}
            text:
            ${c.text}
            """.trimIndent()
        }.joinToString("\n\n---\n\n")

        return """
            CASE_ID: $caseId
            INVESTIGATOR_QUERY: $query

            EVIDENCE_CHUNKS:
            $evidenceBlob

            Return a strict JSON response adhering to the schema.
        """.trimIndent()
    }

    private fun verifyAndSanitize(
        raw: ForensicQueryResponse,
        retrieved: List<RetrievedChunk>
    ): ForensicQueryResponse {
        val chunkMap = retrieved.associateBy { it.chunk.chunkId }
        val verifiedCitations = mutableListOf<Citation>()
        val rejectedNotes = mutableListOf<String>()

        for (cit in raw.citations) {
            val rc = chunkMap[cit.chunkId]
            if (rc == null || rc.chunk.docId != cit.docId) {
                rejectedNotes.add("Unverified citation target removed (${cit.docId}/${cit.chunkId}).")
                continue
            }
            val quoteNorm = normalizeWs(cit.quote)
            val chunkNorm = normalizeWs(rc.chunk.text)
            if (quoteNorm.isEmpty() || quoteNorm !in chunkNorm) {
                rejectedNotes.add("Non-verbatim quote removed from ${cit.chunkId}.")
                continue
            }
            val score = if (cit.relevance > 0.0) cit.relevance else rc.score
            verifiedCitations.add(
                Citation(
                    docId = rc.chunk.docId,
                    chunkId = rc.chunk.chunkId,
                    quote = cit.quote.trim(),
                    relevance = round(score.coerceIn(0.0, 1.0) * 10000.0) / 10000.0
                )
            )
        }

        val combinedMissing = (raw.missingInfo.map { it.trim() }.filter { it.isNotEmpty() } + rejectedNotes)
            .distinct()

        // Zero-trust rule: never return grounded with zero verified verbatim citations.
        if (raw.status == QueryStatus.GROUNDED && verifiedCitations.isEmpty()) {
            return raw.copy(
                status = QueryStatus.INSUFFICIENT_EVIDENCE,
                answer = "Insufficient Evidence: The model could not produce verifiable verbatim citations from the retrieved case files to support a grounded answer.",
                citations = emptyList(),
                missingInfo = combinedMissing.ifEmpty {
                    listOf("No verbatim supporting excerpt verified in retrieved chunks.")
                }
            )
        }

        return raw.copy(
            answer = raw.answer.trim(),
            citations = verifiedCitations,
            missingInfo = combinedMissing
        )
    }

    private fun parseGeminiJson(jsonString: String): ForensicQueryResponse {
        val obj = JSONObject(jsonString)
        val status = QueryStatus.fromWire(obj.optString("status"))
        val answer = obj.optString("answer", "")
        val citationsList = mutableListOf<Citation>()
        val citArr = obj.optJSONArray("citations")
        if (citArr != null) {
            for (i in 0 until citArr.length()) {
                val c = citArr.optJSONObject(i) ?: continue
                citationsList.add(
                    Citation(
                        docId = c.optString("doc_id"),
                        chunkId = c.optString("chunk_id"),
                        quote = c.optString("quote"),
                        relevance = c.optDouble("relevance", 0.0)
                    )
                )
            }
        }
        val missingList = mutableListOf<String>()
        val missArr = obj.optJSONArray("missing_info")
        if (missArr != null) {
            for (i in 0 until missArr.length()) {
                val item = missArr.optString(i)
                if (item.isNotBlank()) missingList.add(item)
            }
        }
        return ForensicQueryResponse(
            status = status,
            answer = answer,
            citations = citationsList,
            missingInfo = missingList
        )
    }

    /**
     * Deterministic offline extractive verifier matching backend/rag_service.py _extractive_fallback.
     */
    private fun runExtractiveFallback(
        query: String,
        retrieved: List<RetrievedChunk>,
        latencyMs: Long
    ): ForensicQueryResponse {
        val qLow = query.lowercase(Locale.US)
        val conflictPhrases = listOf(
            "conflicts with",
            "conflicting claims",
            "cannot be attributed",
            "not recovered",
            "unknown which",
            "no video confirming",
            "never approved",
            "does not record operator"
        )
        val queryStop = setOf(
            "what", "who", "when", "where", "which", "was", "were", "the",
            "and", "for", "all", "did", "in", "at", "on", "to", "of", "or"
        )
        val queryTokens = Regex("[a-z0-9_.-]+")
            .findAll(qLow)
            .map { it.value }
            .filter { it !in queryStop }
            .toSet()

        val conflictHits = retrieved.filter { rc ->
            val low = rc.chunk.text.lowercase(Locale.US)
            conflictPhrases.any { it in low }
        }

        if (conflictHits.isNotEmpty()) {
            for (rc in conflictHits) {
                val cLow = rc.chunk.text.lowercase(Locale.US)
                val shared = queryTokens.count { it.length > 2 && it in cLow }
                if (shared >= 2) {
                    val quoteLine = rc.chunk.text.lines()
                        .firstOrNull { line -> conflictPhrases.any { it in line.lowercase(Locale.US) } }
                        ?.trim()
                        ?: rc.chunk.text.lines().firstOrNull()?.trim().orEmpty()
                    val citation = Citation(
                        docId = rc.chunk.docId,
                        chunkId = rc.chunk.chunkId,
                        quote = quoteLine,
                        relevance = rc.score
                    )
                    return ForensicQueryResponse(
                        status = QueryStatus.INSUFFICIENT_EVIDENCE,
                        answer = "Insufficient Evidence (Offline Verification Mode): Retrieved records contain explicit contradictions or missing attribution for this question. See ${rc.chunk.docId} (${rc.chunk.chunkId}).",
                        citations = listOf(citation),
                        missingInfo = listOf("Unresolved gap or contradiction documented in ${rc.chunk.docId} (${rc.chunk.chunkId})."),
                        engineLabel = EngineMode.OFFLINE_EXTRACTIVE.label,
                        latencyMs = latencyMs,
                        retrievedCount = retrieved.size
                    )
                }
            }
        }

        data class ScoredLine(val score: Double, val rc: RetrievedChunk, val line: String)
        val bestLines = mutableListOf<ScoredLine>()
        for (rc in retrieved) {
            for (rawLine in rc.chunk.text.lines()) {
                val lineS = rawLine.trim()
                if (lineS.isEmpty() || lineS.startsWith("#")) continue
                val lLow = lineS.lowercase(Locale.US)
                val hitCount = queryTokens.count { it.length > 2 && it in lLow }
                if (hitCount >= 2) {
                    val score = (hitCount.toDouble() / maxOf(1, queryTokens.size)) * 0.6 + rc.score * 0.4
                    bestLines.add(ScoredLine(score, rc, lineS))
                }
            }
        }
        bestLines.sortByDescending { it.score }

        if (bestLines.isEmpty()) {
            return ForensicQueryResponse(
                status = QueryStatus.INSUFFICIENT_EVIDENCE,
                answer = "Insufficient Evidence: No direct supporting lines were found in the retrieved evidence chunks.",
                citations = emptyList(),
                missingInfo = listOf("No direct factual match found for query terms in indexed documents."),
                engineLabel = EngineMode.OFFLINE_EXTRACTIVE.label,
                latencyMs = latencyMs,
                retrievedCount = retrieved.size
            )
        }

        val selected = mutableListOf<ScoredLine>()
        val seen = mutableSetOf<String>()
        for (item in bestLines) {
            if (seen.add(item.line)) {
                selected.add(item)
            }
            if (selected.size >= 2) break
        }

        val citations = selected.map {
            Citation(
                docId = it.rc.chunk.docId,
                chunkId = it.rc.chunk.chunkId,
                quote = it.line,
                relevance = it.rc.score.coerceIn(0.0, 1.0)
            )
        }
        val summary = selected.joinToString(" ") { it.line }

        return ForensicQueryResponse(
            status = QueryStatus.GROUNDED,
            answer = "Based on the cited evidence (offline extractive mode): $summary",
            citations = citations,
            missingInfo = emptyList(),
            engineLabel = EngineMode.OFFLINE_EXTRACTIVE.label,
            latencyMs = latencyMs,
            retrievedCount = retrieved.size
        )
    }

    suspend fun query(
        caseId: String,
        queryText: String,
        mode: EngineMode,
        topK: Int = DEFAULT_TOP_K,
        onStreamProgress: ((String) -> Unit)? = null
    ): ForensicQueryResponse {
        val startMs = System.currentTimeMillis()
        val index = vectorStore.ensureIndexed(caseId)
        if (index.chunks.isEmpty()) {
            return ForensicQueryResponse(
                status = QueryStatus.INSUFFICIENT_EVIDENCE,
                answer = "Insufficient Evidence: Case '$caseId' contains no indexed evidence documents.",
                citations = emptyList(),
                missingInfo = listOf("No documents indexed for case $caseId."),
                engineLabel = mode.label,
                latencyMs = System.currentTimeMillis() - startMs,
                retrievedCount = 0
            )
        }

        val retrieved = index.search(queryText, topK = topK)
        if (retrieved.isEmpty() || retrieved.first().score < MIN_RELEVANCE_THRESHOLD) {
            return ForensicQueryResponse(
                status = QueryStatus.INSUFFICIENT_EVIDENCE,
                answer = "Insufficient Evidence: Retrieved chunks did not meet the minimum relevance threshold ($MIN_RELEVANCE_THRESHOLD) to answer safely.",
                citations = emptyList(),
                missingInfo = listOf("No relevant evidence matched the query above the confidence threshold."),
                engineLabel = mode.label,
                latencyMs = System.currentTimeMillis() - startMs,
                retrievedCount = retrieved.size
            )
        }

        if (mode == EngineMode.OFFLINE_EXTRACTIVE) {
            return runExtractiveFallback(
                query = queryText,
                retrieved = retrieved,
                latencyMs = System.currentTimeMillis() - startMs
            )
        }

        val prompt = buildPrompt(caseId, queryText, retrieved)
        var usedModelName = "gemini-4-hydrogen"
        val rawJson = runWithFallback { model, modelLabel ->
            usedModelName = modelLabel
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamProgress?.invoke(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty structured JSON response.")
        }

        val parsed = parseGeminiJson(rawJson)
        val verified = verifyAndSanitize(parsed, retrieved)
        return verified.copy(
            engineLabel = "Gemini ($usedModelName)",
            latencyMs = System.currentTimeMillis() - startMs,
            retrievedCount = retrieved.size
        )
    }

    suspend fun runEvaluationSuite(
        mode: EngineMode,
        onItemComplete: ((completed: Int, total: Int, latest: EvalItemResult) -> Unit)? = null
    ): EvalReport {
        val suite = SeedForensicData.evalSuite
        val startMs = System.currentTimeMillis()

        val chunkTexts = mutableMapOf<String, String>()
        suite.map { it.caseId }.distinct().forEach { cid ->
            ensureIndexed(cid)
            EvidenceIngestion.loadCaseDocuments(cid).forEach { doc ->
                doc.chunks.forEach { ch ->
                    chunkTexts[ch.chunkId] = normalizeWs(ch.text)
                }
            }
        }

        var tpAbstain = 0
        var fpAbstain = 0
        var fnAbstain = 0
        var tnAbstain = 0
        var keywordHits = 0
        var groundedTotal = 0
        var citationVerifiedTotal = 0

        val results = mutableListOf<EvalItemResult>()

        suite.forEachIndexed { idx, item ->
            val resp = query(caseId = item.caseId, queryText = item.query, mode = mode)
            val pred = resp.status
            val exp = item.expectedStatus

            when {
                exp == QueryStatus.INSUFFICIENT_EVIDENCE && pred == QueryStatus.INSUFFICIENT_EVIDENCE -> tpAbstain++
                exp == QueryStatus.GROUNDED && pred == QueryStatus.INSUFFICIENT_EVIDENCE -> fpAbstain++
                exp == QueryStatus.INSUFFICIENT_EVIDENCE && pred == QueryStatus.GROUNDED -> fnAbstain++
                else -> tnAbstain++
            }

            var kwOk = true
            var citOk = true
            if (exp == QueryStatus.GROUNDED) {
                groundedTotal++
                val haystack = (resp.answer + " " + resp.citations.joinToString(" ") { it.quote })
                    .lowercase(Locale.US)
                kwOk = item.expectedKeywords.all { kw -> kw.lowercase(Locale.US) in haystack }
                if (kwOk) keywordHits++

                citOk = resp.citations.isNotEmpty() && resp.citations.all { c ->
                    val target = chunkTexts[c.chunkId].orEmpty()
                    val qNorm = normalizeWs(c.quote)
                    qNorm.isNotEmpty() && qNorm in target
                }
                if (citOk) citationVerifiedTotal++
            } else {
                citOk = resp.citations.all { c ->
                    val target = chunkTexts[c.chunkId].orEmpty()
                    val qNorm = normalizeWs(c.quote)
                    qNorm.isNotEmpty() && qNorm in target
                }
            }

            val evalResult = EvalItemResult(
                evalCase = item,
                predictedStatus = pred,
                keywordsMatched = kwOk,
                citationsVerified = citOk,
                passed = (pred == exp) && kwOk,
                response = resp
            )
            results.add(evalResult)
            onItemComplete?.invoke(idx + 1, suite.size, evalResult)
        }

        val total = suite.size.coerceAtLeast(1)
        return EvalReport(
            modeLabel = mode.label,
            results = results,
            overallAccuracy = (tpAbstain + tnAbstain).toDouble() / total,
            abstentionPrecision = tpAbstain.toDouble() / maxOf(1, tpAbstain + fpAbstain),
            abstentionRecall = tpAbstain.toDouble() / maxOf(1, tpAbstain + fnAbstain),
            falseAnswerRate = fnAbstain.toDouble() / maxOf(1, tpAbstain + fnAbstain),
            keywordHits = keywordHits,
            groundedTotal = groundedTotal,
            citationIntegrity = citationVerifiedTotal.toDouble() / maxOf(1, groundedTotal),
            durationMs = System.currentTimeMillis() - startMs
        )
    }
}
