package com.example.data

import java.security.MessageDigest
import java.util.Locale

/**
 * Deterministic document loader and line-aware chunking pipeline.
 * Matches backend/ingestion.py line-indexed chunk IDs and SHA-256 prefixes.
 */
object EvidenceIngestion {

    private fun deriveDocId(filename: String): String {
        val stem = filename.substringBeforeLast('.')
        if ('_' in stem) {
            val prefix = stem.substringBefore('_')
            if (prefix.uppercase(Locale.US).startsWith("DOC-")) {
                return prefix.uppercase(Locale.US)
            }
        }
        return stem.uppercase(Locale.US)
    }

    private fun sha256Prefix(input: String, length: Int = 16): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        val hex = StringBuilder(digest.size * 2)
        for (b in digest) {
            hex.append(String.format(Locale.US, "%02x", b))
        }
        return hex.substring(0, length.coerceAtMost(hex.length))
    }

    fun chunkDocumentLines(
        caseId: String,
        docId: String,
        filename: String,
        content: String,
        maxLines: Int = 8,
        overlapLines: Int = 2,
        maxChars: Int = 650
    ): List<EvidenceChunk> {
        val lines = content.lines()
        if (lines.isEmpty()) return emptyList()

        val chunks = mutableListOf<EvidenceChunk>()
        var idx = 0
        var chunkSeq = 0
        val total = lines.size

        while (idx < total) {
            var end = idx
            var charCount = 0
            while (end < total && (end - idx) < maxLines) {
                val nextLen = lines[end].length + 1
                if (end > idx && (charCount + nextLen) > maxChars) {
                    break
                }
                charCount += nextLen
                end++
            }

            val text = lines.subList(idx, end).joinToString("\n").trim()
            if (text.isNotEmpty()) {
                val lineStart = idx + 1
                val lineEnd = end
                val chunkId = String.format(
                    Locale.US,
                    "%s::L%03d-L%03d::c%03d",
                    docId,
                    lineStart,
                    lineEnd,
                    chunkSeq
                )
                val digest = sha256Prefix("$caseId|$chunkId|$text")
                chunks.add(
                    EvidenceChunk(
                        caseId = caseId,
                        docId = docId,
                        filename = filename,
                        chunkId = chunkId,
                        lineStart = lineStart,
                        lineEnd = lineEnd,
                        sha256 = digest,
                        text = text
                    )
                )
                chunkSeq++
            }

            if (end >= total) break
            val step = maxOf(1, (end - idx) - overlapLines)
            idx += step
        }

        return chunks
    }

    fun loadCaseDocuments(caseId: String): List<DocumentRecord> {
        val meta = SeedForensicData.cases[caseId]
            ?: throw IllegalArgumentException("Case '$caseId' not found.")

        return meta.files.entries
            .sortedBy { it.key }
            .map { (filename, content) ->
                val docId = deriveDocId(filename)
                val docHash = sha256Prefix(content)
                val chunks = chunkDocumentLines(caseId, docId, filename, content)
                DocumentRecord(
                    caseId = caseId,
                    docId = docId,
                    filename = filename,
                    lineCount = content.lines().size,
                    sha256 = docHash,
                    content = content,
                    chunks = chunks
                )
            }
    }

    fun listAllCases(): List<CaseSummary> {
        return SeedForensicData.cases.entries.map { (caseId, meta) ->
            val docs = loadCaseDocuments(caseId)
            CaseSummary(
                caseId = caseId,
                title = meta.title,
                shortTitle = meta.shortTitle,
                description = meta.description,
                documentCount = docs.size,
                chunkCount = docs.sumOf { it.chunks.size },
                sampleQueries = meta.sampleQueries
            )
        }
    }
}
