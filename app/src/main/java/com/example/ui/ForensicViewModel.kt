package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ForensicRagService
import com.example.data.CaseSummary
import com.example.data.Citation
import com.example.data.DocumentRecord
import com.example.data.EngineMode
import com.example.data.EvalItemResult
import com.example.data.EvalReport
import com.example.data.EvidenceChunk
import com.example.data.EvidenceIngestion
import com.example.data.ForensicQueryResponse
import com.example.data.QueryHistoryEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "ForensicViewModel"

sealed interface QueryUiState {
    data object Idle : QueryUiState
    data class Loading(val partialJson: String = "") : QueryUiState
    data class Success(val response: ForensicQueryResponse) : QueryUiState
    data class Error(val message: String, val canRetryOffline: Boolean = true) : QueryUiState
}

enum class AppDestination(val label: String) {
    WORKBENCH("Workbench"),
    EVIDENCE("Evidence"),
    EVAL("Eval Suite")
}

data class ForensicUiState(
    val cases: List<CaseSummary> = emptyList(),
    val selectedCaseId: String = "CASE-2026-041",
    val documents: List<DocumentRecord> = emptyList(),
    val selectedDocId: String? = null,
    val highlightQuote: String? = null,
    val highlightLines: Pair<Int, Int>? = null,
    val queryText: String = "",
    val engineMode: EngineMode = EngineMode.GEMINI_LIVE,
    val queryState: QueryUiState = QueryUiState.Idle,
    val history: List<QueryHistoryEntry> = emptyList(),
    val activeDestination: AppDestination = AppDestination.WORKBENCH,
    val darkTheme: Boolean = true,
    val isEvaluating: Boolean = false,
    val evalProgressCompleted: Int = 0,
    val evalProgressTotal: Int = 10,
    val evalLiveResults: List<EvalItemResult> = emptyList(),
    val evalReport: EvalReport? = null,
    val evalError: String? = null,
    val backendName: String = "on-device-tfidf+hybrid",
    val showRawJson: Boolean = false,
    val statusBannerMessage: String? = null
) {
    val selectedCase: CaseSummary?
        get() = cases.firstOrNull { it.caseId == selectedCaseId }

    val selectedDocument: DocumentRecord?
        get() = documents.firstOrNull { it.docId == selectedDocId } ?: documents.firstOrNull()

    val chunkLookup: Map<String, EvidenceChunk>
        get() = documents.flatMap { it.chunks }.associateBy { it.chunkId }
}

class ForensicViewModel(
    private val ragService: ForensicRagService = ForensicRagService()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForensicUiState())
    val uiState: StateFlow<ForensicUiState> = _uiState.asStateFlow()

    private var activeQueryJob: Job? = null
    private var activeEvalJob: Job? = null

    init {
        val allCases = EvidenceIngestion.listAllCases()
        val initialCaseId = allCases.firstOrNull()?.caseId ?: "CASE-2026-041"
        val initialDocs = EvidenceIngestion.loadCaseDocuments(initialCaseId)
        allCases.forEach { ragService.ensureIndexed(it.caseId) }

        _uiState.value = ForensicUiState(
            cases = allCases,
            selectedCaseId = initialCaseId,
            documents = initialDocs,
            selectedDocId = initialDocs.firstOrNull()?.docId,
            backendName = ragService.backendName()
        )
    }

    fun selectDestination(dest: AppDestination) {
        _uiState.update { it.copy(activeDestination = dest) }
    }

    fun toggleTheme() {
        _uiState.update { it.copy(darkTheme = !it.darkTheme) }
    }

    fun setEngineMode(mode: EngineMode) {
        _uiState.update { it.copy(engineMode = mode, statusBannerMessage = null) }
    }

    fun toggleRawJson() {
        _uiState.update { it.copy(showRawJson = !it.showRawJson) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun selectCase(caseId: String) {
        if (caseId == _uiState.value.selectedCaseId) return
        activeQueryJob?.cancel()
        val docs = EvidenceIngestion.loadCaseDocuments(caseId)
        ragService.ensureIndexed(caseId)
        _uiState.update {
            it.copy(
                selectedCaseId = caseId,
                documents = docs,
                selectedDocId = docs.firstOrNull()?.docId,
                highlightQuote = null,
                highlightLines = null,
                queryText = "",
                queryState = QueryUiState.Idle,
                showRawJson = false
            )
        }
    }

    fun updateQueryText(text: String) {
        _uiState.update { it.copy(queryText = text) }
    }

    fun clearHighlight() {
        _uiState.update { it.copy(highlightQuote = null, highlightLines = null) }
    }

    fun selectDocument(docId: String, clearExistingHighlight: Boolean = true) {
        _uiState.update {
            it.copy(
                selectedDocId = docId,
                highlightQuote = if (clearExistingHighlight) null else it.highlightQuote,
                highlightLines = if (clearExistingHighlight) null else it.highlightLines
            )
        }
    }

    fun inspectCitation(citation: Citation, navigateToEvidence: Boolean = false) {
        val state = _uiState.value
        val chunk = state.chunkLookup[citation.chunkId]
        _uiState.update {
            it.copy(
                selectedDocId = citation.docId,
                highlightQuote = citation.quote,
                highlightLines = chunk?.let { c -> c.lineStart to c.lineEnd },
                activeDestination = if (navigateToEvidence) AppDestination.EVIDENCE else it.activeDestination
            )
        }
    }

    fun reindexCurrentCase() {
        val caseId = _uiState.value.selectedCaseId
        val count = ragService.ensureIndexed(caseId, force = true)
        _uiState.update {
            it.copy(statusBannerMessage = "Reindexed $count chunks for $caseId (${ragService.backendName()}).")
        }
    }

    fun runSampleQuery(query: String) {
        _uiState.update { it.copy(queryText = query) }
        runQuery(query)
    }

    fun retryQueryOffline() {
        val query = _uiState.value.queryText.trim()
        if (query.length < 3) return
        _uiState.update { it.copy(engineMode = EngineMode.OFFLINE_EXTRACTIVE) }
        runQuery(query, forcedMode = EngineMode.OFFLINE_EXTRACTIVE)
    }

    fun runQuery(overrideText: String? = null, forcedMode: EngineMode? = null) {
        val state = _uiState.value
        val trimmed = (overrideText ?: state.queryText).trim()
        if (trimmed.length < 3) {
            _uiState.update {
                it.copy(queryState = QueryUiState.Error("Please enter at least 3 characters for your forensic query.", canRetryOffline = false))
            }
            return
        }

        val mode = forcedMode ?: state.engineMode
        val caseId = state.selectedCaseId

        activeQueryJob?.cancel()
        activeQueryJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    queryText = trimmed,
                    queryState = QueryUiState.Loading(""),
                    highlightQuote = null,
                    highlightLines = null,
                    statusBannerMessage = null
                )
            }
            try {
                val result = withContext(Dispatchers.Default) {
                    ragService.query(
                        caseId = caseId,
                        queryText = trimmed,
                        mode = mode,
                        onStreamProgress = { partial ->
                            _uiState.update { current ->
                                if (current.queryState is QueryUiState.Loading) {
                                    current.copy(queryState = QueryUiState.Loading(partial))
                                } else {
                                    current
                                }
                            }
                        }
                    )
                }

                val firstCitation = result.citations.firstOrNull()
                val chunkMap = _uiState.value.chunkLookup
                val firstChunk = firstCitation?.let { chunkMap[it.chunkId] }
                val timeStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

                _uiState.update { current ->
                    current.copy(
                        queryState = QueryUiState.Success(result),
                        selectedDocId = firstCitation?.docId ?: current.selectedDocId,
                        highlightQuote = firstCitation?.quote,
                        highlightLines = firstChunk?.let { it.lineStart to it.lineEnd },
                        history = (listOf(
                            QueryHistoryEntry(
                                id = UUID.randomUUID().toString(),
                                caseId = caseId,
                                query = trimmed,
                                response = result,
                                timestampLabel = timeStr
                            )
                        ) + current.history).take(12)
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Forensic query timed out after fallback attempt", e)
                _uiState.update {
                    it.copy(
                        queryState = QueryUiState.Error(
                            "Gemini analysis timed out. You can retry or switch to Offline Verifier mode."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Forensic query failed", e)
                _uiState.update {
                    it.copy(
                        queryState = QueryUiState.Error(
                            e.localizedMessage ?: "Failed to complete forensic query."
                        )
                    )
                }
            }
        }
    }

    fun restoreHistoryEntry(entry: QueryHistoryEntry) {
        val docs = EvidenceIngestion.loadCaseDocuments(entry.caseId)
        val firstCit = entry.response.citations.firstOrNull()
        val chunkMap = docs.flatMap { it.chunks }.associateBy { it.chunkId }
        val firstChunk = firstCit?.let { chunkMap[it.chunkId] }

        _uiState.update {
            it.copy(
                selectedCaseId = entry.caseId,
                documents = docs,
                queryText = entry.query,
                queryState = QueryUiState.Success(entry.response),
                selectedDocId = firstCit?.docId ?: docs.firstOrNull()?.docId,
                highlightQuote = firstCit?.quote,
                highlightLines = firstChunk?.let { c -> c.lineStart to c.lineEnd },
                activeDestination = AppDestination.WORKBENCH
            )
        }
    }

    fun runEvaluationSuite(forcedMode: EngineMode? = null) {
        val mode = forcedMode ?: _uiState.value.engineMode
        activeEvalJob?.cancel()
        activeEvalJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isEvaluating = true,
                    evalProgressCompleted = 0,
                    evalProgressTotal = 10,
                    evalLiveResults = emptyList(),
                    evalReport = null,
                    evalError = null
                )
            }
            try {
                val report = withContext(Dispatchers.Default) {
                    ragService.runEvaluationSuite(mode = mode) { completed, total, latest ->
                        _uiState.update { current ->
                            current.copy(
                                evalProgressCompleted = completed,
                                evalProgressTotal = total,
                                evalLiveResults = current.evalLiveResults + latest
                            )
                        }
                    }
                }
                _uiState.update {
                    it.copy(
                        isEvaluating = false,
                        evalReport = report
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Eval suite timed out", e)
                _uiState.update {
                    it.copy(
                        isEvaluating = false,
                        evalError = "Evaluation timed out on Gemini Live. Run Offline Verifier for instant deterministic scoring."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Eval suite failed", e)
                _uiState.update {
                    it.copy(
                        isEvaluating = false,
                        evalError = e.localizedMessage ?: "Evaluation suite failed."
                    )
                }
            }
        }
    }
}
