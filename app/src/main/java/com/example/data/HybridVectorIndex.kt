package com.example.data

import java.util.Locale
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Per-case hybrid retriever combining sublinear TF-IDF cosine similarity (1-2 ngrams),
 * exact lexical token overlap, and forensic identifier boosting (IPs, paths, badge/unit IDs).
 */
class CaseVectorIndex(
    val caseId: String,
    val chunks: List<EvidenceChunk>
) {
    private val idf: Map<String, Double>
    private val chunkVectors: List<Map<String, Double>>
    private val chunkTokenSets: List<Set<String>>

    init {
        val docFreq = mutableMapOf<String, Int>()
        val rawNgrams = chunks.map { chunk ->
            val grams = extractNgrams("${chunk.docId} ${chunk.filename} ${chunk.text}")
            grams.toSet().forEach { term ->
                docFreq[term] = (docFreq[term] ?: 0) + 1
            }
            grams
        }

        val n = chunks.size.toDouble()
        idf = docFreq.mapValues { (_, df) ->
            ln((1.0 + n) / (1.0 + df)) + 1.0
        }

        chunkVectors = rawNgrams.map { grams ->
            toNormalizedTfIdf(grams)
        }

        chunkTokenSets = chunks.map { chunk ->
            tokenize("${chunk.docId} ${chunk.filename} ${chunk.text}")
        }
    }

    private fun extractNgrams(text: String): List<String> {
        val words = TOKEN_REGEX.findAll(text.lowercase(Locale.US))
            .map { it.value }
            .filter { it.length > 1 }
            .toList()
        if (words.isEmpty()) return emptyList()
        val result = ArrayList<String>(words.size * 2)
        result.addAll(words)
        for (i in 0 until words.size - 1) {
            result.add("${words[i]} ${words[i + 1]}")
        }
        return result
    }

    private fun toNormalizedTfIdf(terms: List<String>): Map<String, Double> {
        if (terms.isEmpty()) return emptyMap()
        val counts = mutableMapOf<String, Int>()
        for (t in terms) {
            counts[t] = (counts[t] ?: 0) + 1
        }
        val weighted = mutableMapOf<String, Double>()
        var sumSq = 0.0
        for ((term, count) in counts) {
            val weightIdf = idf[term] ?: continue
            val tf = 1.0 + ln(count.toDouble())
            val w = tf * weightIdf
            weighted[term] = w
            sumSq += w * w
        }
        if (sumSq == 0.0) return emptyMap()
        val norm = sqrt(sumSq)
        return weighted.mapValues { (_, v) -> v / norm }
    }

    private fun cosine(a: Map<String, Double>, b: Map<String, Double>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val (small, large) = if (a.size <= b.size) a to b else b to a
        var dot = 0.0
        for ((k, v) in small) {
            val other = large[k]
            if (other != null) dot += v * other
        }
        return dot.coerceIn(0.0, 1.0)
    }

    fun search(query: String, topK: Int = 6): List<RetrievedChunk> {
        if (chunks.isEmpty()) return emptyList()
        val qVec = toNormalizedTfIdf(extractNgrams(query))
        val qTokens = tokenize(query)

        val scored = chunks.mapIndexed { idx, chunk ->
            val denseScore = cosine(chunkVectors[idx], qVec)
            val cTokens = chunkTokenSets[idx]
            val overlap = if (qTokens.isNotEmpty()) {
                qTokens.intersect(cTokens).size.toDouble() / qTokens.size.toDouble()
            } else {
                0.0
            }

            val lowerText = chunk.text.lowercase(Locale.US)
            var idBonus = 0.0
            for (qt in qTokens) {
                if (qt.any { it.isDigit() || it == '-' || it == '_' || it == '.' } && lowerText.contains(qt)) {
                    idBonus += 0.12
                }
            }
            idBonus = idBonus.coerceAtMost(0.30)

            val combined = ((0.60 * denseScore) + (0.28 * overlap) + idBonus).coerceIn(0.0, 1.0)
            RetrievedChunk(
                chunk = chunk,
                score = round4(combined),
                denseScore = round4(denseScore),
                lexicalScore = round4(overlap)
            )
        }

        return scored.sortedByDescending { it.score }.take(topK)
    }

    companion object {
        private val TOKEN_REGEX = Regex("[a-z0-9_./:-]+")
        private val STOPWORDS = setOf(
            "the", "and", "for", "with", "was", "were", "are", "this", "that", "from",
            "into", "what", "who", "when", "where", "which", "did", "does", "have", "has",
            "all", "his", "her", "they", "their", "about", "between", "during", "any"
        )

        fun tokenize(text: String): Set<String> {
            return TOKEN_REGEX.findAll(text.lowercase(Locale.US))
                .map { it.value }
                .filter { it.length > 1 && it !in STOPWORDS }
                .toSet()
        }

        private fun round4(v: Double): Double = kotlin.math.round(v * 10000.0) / 10000.0
    }
}

class VectorStoreManager {
    private val indices = mutableMapOf<String, CaseVectorIndex>()

    fun ensureIndexed(caseId: String, force: Boolean = false): CaseVectorIndex {
        if (!force) {
            indices[caseId]?.let { return it }
        }
        val docs = EvidenceIngestion.loadCaseDocuments(caseId)
        val chunks = docs.flatMap { it.chunks }
        return CaseVectorIndex(caseId, chunks).also { indices[caseId] = it }
    }

    fun backendName(): String = "on-device-tfidf+hybrid"
}
