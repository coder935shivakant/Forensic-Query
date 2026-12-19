package com.example.data

import org.json.JSONArray
import org.json.JSONObject

enum class QueryStatus(val wireValue: String) {
    GROUNDED("grounded"),
    INSUFFICIENT_EVIDENCE("insufficient_evidence");

    companion object {
        fun fromWire(value: String?): QueryStatus {
            return if (value.equals("grounded", ignoreCase = true)) {
                GROUNDED
            } else {
                INSUFFICIENT_EVIDENCE
            }
        }
    }
}

enum class EngineMode(val label: String, val shortLabel: String) {
    GEMINI_LIVE("Gemini Structured JSON", "Gemini Live"),
    OFFLINE_EXTRACTIVE("Offline Extractive Verifier", "Offline Verifier")
}

data class Citation(
    val docId: String,
    val chunkId: String,
    val quote: String,
    val relevance: Double
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("doc_id", docId)
        put("chunk_id", chunkId)
        put("quote", quote)
        put("relevance", relevance)
    }
}

data class ForensicQueryResponse(
    val status: QueryStatus,
    val answer: String,
    val citations: List<Citation> = emptyList(),
    val missingInfo: List<String> = emptyList(),
    val engineLabel: String = "",
    val latencyMs: Long = 0L,
    val retrievedCount: Int = 0
) {
    val isPartial: Boolean
        get() = status == QueryStatus.GROUNDED && missingInfo.isNotEmpty()

    fun toPrettyJson(): String {
        val root = JSONObject().apply {
            put("status", status.wireValue)
            put("answer", answer)
            put("citations", JSONArray().apply {
                citations.forEach { put(it.toJson()) }
            })
            put("missing_info", JSONArray().apply {
                missingInfo.forEach { put(it) }
            })
        }
        return root.toString(2)
    }
}

data class EvidenceChunk(
    val caseId: String,
    val docId: String,
    val filename: String,
    val chunkId: String,
    val lineStart: Int,
    val lineEnd: Int,
    val sha256: String,
    val text: String
)

data class DocumentRecord(
    val caseId: String,
    val docId: String,
    val filename: String,
    val lineCount: Int,
    val sha256: String,
    val content: String,
    val chunks: List<EvidenceChunk>
)

data class SampleQuery(
    val label: String,
    val query: String,
    val category: String // "answerable" or "trap"
)

data class CaseSummary(
    val caseId: String,
    val title: String,
    val shortTitle: String,
    val description: String,
    val documentCount: Int,
    val chunkCount: Int,
    val sampleQueries: List<SampleQuery>
)

data class RetrievedChunk(
    val chunk: EvidenceChunk,
    val score: Double,
    val denseScore: Double,
    val lexicalScore: Double
)

data class QueryHistoryEntry(
    val id: String,
    val caseId: String,
    val query: String,
    val response: ForensicQueryResponse,
    val timestampLabel: String
)

data class EvalCase(
    val id: Int,
    val caseId: String,
    val query: String,
    val expectedStatus: QueryStatus,
    val expectedKeywords: List<String>,
    val description: String
)

data class EvalItemResult(
    val evalCase: EvalCase,
    val predictedStatus: QueryStatus,
    val keywordsMatched: Boolean,
    val citationsVerified: Boolean,
    val passed: Boolean,
    val response: ForensicQueryResponse
)

data class EvalReport(
    val modeLabel: String,
    val results: List<EvalItemResult>,
    val overallAccuracy: Double,
    val abstentionPrecision: Double,
    val abstentionRecall: Double,
    val falseAnswerRate: Double,
    val keywordHits: Int,
    val groundedTotal: Int,
    val citationIntegrity: Double,
    val durationMs: Long
)
