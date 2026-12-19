package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ManageSearch
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Citation
import com.example.data.EngineMode
import com.example.data.ForensicQueryResponse
import com.example.data.QueryHistoryEntry
import com.example.data.QueryStatus
import com.example.data.SampleQuery
import com.example.ui.ForensicUiState
import com.example.ui.QueryUiState
import com.example.ui.components.CaseHeroCard
import com.example.ui.components.CitationCard
import com.example.ui.components.EngineModeToggle
import com.example.ui.components.SectionHeader
import com.example.ui.components.SourceViewerPane
import com.example.ui.components.VerdictBadge
import com.example.ui.theme.ForensicTheme
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

@Composable
fun WorkbenchScreen(
    state: ForensicUiState,
    onSelectCase: (String) -> Unit,
    onSelectMode: (EngineMode) -> Unit,
    onQueryTextChange: (String) -> Unit,
    onRunQuery: () -> Unit,
    onRunSampleQuery: (String) -> Unit,
    onRetryOffline: () -> Unit,
    onToggleRawJson: () -> Unit,
    onInspectCitation: (Citation, Boolean) -> Unit,
    onSelectDoc: (String) -> Unit,
    onClearHighlight: () -> Unit,
    onRestoreHistory: (QueryHistoryEntry) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        val isSplitScreen = maxWidth >= 840.dp

        if (isSplitScreen) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.02f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    QueryPaneContent(
                        state = state,
                        onSelectCase = onSelectCase,
                        onSelectMode = onSelectMode,
                        onQueryTextChange = onQueryTextChange,
                        onRunQuery = onRunQuery,
                        onRunSampleQuery = onRunSampleQuery,
                        onRetryOffline = onRetryOffline,
                        onToggleRawJson = onToggleRawJson,
                        onRestoreHistory = onRestoreHistory
                    )
                    Spacer(Modifier.height(12.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(1.18f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    EvidenceAndViewerPaneContent(
                        state = state,
                        navigateOnInspect = false,
                        onInspectCitation = onInspectCitation,
                        onSelectDoc = onSelectDoc,
                        onClearHighlight = onClearHighlight
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                QueryPaneContent(
                    state = state,
                    onSelectCase = onSelectCase,
                    onSelectMode = onSelectMode,
                    onQueryTextChange = onQueryTextChange,
                    onRunQuery = onRunQuery,
                    onRunSampleQuery = onRunSampleQuery,
                    onRetryOffline = onRetryOffline,
                    onToggleRawJson = onToggleRawJson,
                    onRestoreHistory = onRestoreHistory
                )

                val hasResult = state.queryState is QueryUiState.Success
                if (hasResult) {
                    HorizontalDivider(color = ForensicTheme.colors.borderSubtle)
                    CitationsSection(
                        state = state,
                        navigateOnInspect = true,
                        onInspectCitation = onInspectCitation
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun QueryPaneContent(
    state: ForensicUiState,
    onSelectCase: (String) -> Unit,
    onSelectMode: (EngineMode) -> Unit,
    onQueryTextChange: (String) -> Unit,
    onRunQuery: () -> Unit,
    onRunSampleQuery: (String) -> Unit,
    onRetryOffline: () -> Unit,
    onToggleRawJson: () -> Unit,
    onRestoreHistory: (QueryHistoryEntry) -> Unit
) {
    val fc = ForensicTheme.colors
    val selectedCase = state.selectedCase ?: return

    CaseHeroCard(
        cases = state.cases,
        selectedCase = selectedCase,
        onSelectCase = onSelectCase
    )

    EngineModeToggle(
        selectedMode = state.engineMode,
        onSelectMode = onSelectMode
    )

    SectionHeader(
        stepNumber = "01",
        title = "Investigative Query",
        subtitle = "Test an answerable fact or a contradiction / missing-fact trap."
    )

    // Quick test prompt chips grouped cleanly
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "QUICK TEST PROMPTS",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val rows = selectedCase.sampleQueries.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEachIndexed { idx, sq ->
                    SamplePromptChip(
                        sample = sq,
                        onClick = { onRunSampleQuery(sq.query) },
                        modifier = Modifier.weight(1f),
                        testTag = "sample_${sq.category}_${selectedCase.sampleQueries.indexOf(sq)}"
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    // Natural-language query input
    OutlinedTextField(
        value = state.queryText,
        onValueChange = onQueryTextChange,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 104.dp)
            .testTag("query_input"),
        label = { Text("Natural-language forensic question") },
        placeholder = {
            Text(
                "Ask across emails, logs, witness notes, and badge records…",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = fc.border,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        maxLines = 5
    )

    Button(
        onClick = onRunQuery,
        enabled = state.queryState !is QueryUiState.Loading,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("run_query_button"),
        shape = RoundedCornerShape(12.dp)
    ) {
        if (state.queryState is QueryUiState.Loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(Modifier.width(10.dp))
            Text("Retrieving & verifying citations…")
        } else {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Run Forensic Query (${state.engineMode.shortLabel})",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }

    // Query History strip
    if (state.history.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "RECENT QUERIES",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.history.forEach { entry ->
                    val statusColor = when {
                        entry.response.status == QueryStatus.INSUFFICIENT_EVIDENCE -> fc.abstainedBorder
                        entry.response.isPartial -> fc.partialBorder
                        else -> fc.groundedBorder
                    }
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onRestoreHistory(entry) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .width(170.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${entry.caseId} • ${entry.timestampLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                maxLines = 1
                            )
                            Text(
                                text = entry.query,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    HorizontalDivider(color = fc.borderSubtle)

    SectionHeader(
        stepNumber = "02",
        title = "Verdict & Grounded Answer",
        subtitle = "Every claim must pass verbatim substring verification or abstain."
    )

    when (val qState = state.queryState) {
        is QueryUiState.Idle -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, fc.borderSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.ManageSearch,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Ready to interrogate evidence",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap any Quick Test Prompt above or enter your own question to verify grounded citations and abstention behavior.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        is QueryUiState.Loading -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = if (state.engineMode == EngineMode.GEMINI_LIVE) {
                                "Streaming structured JSON & running verbatim verifier…"
                            } else {
                                "Running hybrid retrieval & extractive verifier…"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (qState.partialJson.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = fc.viewerBg
                        ) {
                            Text(
                                text = qState.partialJson.takeLast(280),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = fc.viewerText,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                maxLines = 5
                            )
                        }
                    }
                }
            }
        }

        is QueryUiState.Error -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("query_error_card"),
                shape = RoundedCornerShape(14.dp),
                color = fc.abstainedBg,
                border = BorderStroke(1.dp, fc.abstainedBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Query error",
                            tint = fc.abstainedText,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = qState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = fc.abstainedText
                        )
                    }
                    if (qState.canRetryOffline && state.engineMode == EngineMode.GEMINI_LIVE) {
                        OutlinedButton(
                            onClick = onRetryOffline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("retry_offline_button"),
                            border = BorderStroke(1.dp, fc.abstainedBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Run with Offline Extractive Verifier",
                                color = fc.abstainedText
                            )
                        }
                    }
                }
            }
        }

        is QueryUiState.Success -> {
            VerdictResultCard(
                response = qState.response,
                showRawJson = state.showRawJson,
                onToggleRawJson = onToggleRawJson
            )
        }
    }
}

@Composable
private fun VerdictResultCard(
    response: ForensicQueryResponse,
    showRawJson: Boolean,
    onToggleRawJson: () -> Unit
) {
    val fc = ForensicTheme.colors
    val confidenceNote = when {
        response.status == QueryStatus.INSUFFICIENT_EVIDENCE ->
            "Abstention triggered: supporting evidence is missing, unattributed, or contradictory."
        response.isPartial -> {
            val avg = response.citations.map { it.relevance }.average()
            String.format(Locale.US, "Partial grounding (avg rel %.2f) — review caveats below.", avg)
        }
        else -> {
            val avg = response.citations.map { it.relevance }.average()
            String.format(
                Locale.US,
                "%d verbatim citation(s) verified (avg rel %.2f).",
                response.citations.size,
                avg
            )
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verdict_result_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, fc.border),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VerdictBadge(response = response)

            Text(
                text = confidenceNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = response.answer,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Telemetry row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniMetaTag(label = response.engineLabel.ifBlank { "Verifier" })
                MiniMetaTag(label = "${response.retrievedCount} chunks")
                MiniMetaTag(label = "${response.latencyMs} ms")
            }

            if (response.missingInfo.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = fc.partialBg,
                    border = BorderStroke(1.dp, fc.partialBorder.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = fc.partialText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Missing / Conflicting Evidence Identified",
                                style = MaterialTheme.typography.titleSmall,
                                color = fc.partialText
                            )
                        }
                        response.missingInfo.forEach { note ->
                            Text(
                                text = "• $note",
                                style = MaterialTheme.typography.bodySmall,
                                color = fc.partialText.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }

            // Expandable strict JSON schema output
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, fc.borderSubtle)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onToggleRawJson() }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("toggle_raw_json_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Code,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Raw Strict JSON Schema Output",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = if (showRawJson) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (showRawJson) "Collapse JSON" else "Expand JSON",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = showRawJson) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = fc.viewerBg
                        ) {
                            Text(
                                text = response.toPrettyJson(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight
                                ),
                                color = fc.viewerText,
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMetaTag(label: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SamplePromptChip(
    sample: SampleQuery,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val fc = ForensicTheme.colors
    val isAnswerable = sample.category == "answerable"
    val accent = if (isAnswerable) fc.answerableAccent else fc.trapAccent
    val icon = if (isAnswerable) Icons.Filled.CheckCircle else Icons.Filled.Warning

    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = if (isAnswerable) "Answerable prompt" else "Trap prompt",
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = if (isAnswerable) "ANSWERABLE" else "TRAP",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1
                )
                Text(
                    text = sample.label,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CitationsSection(
    state: ForensicUiState,
    navigateOnInspect: Boolean,
    onInspectCitation: (Citation, Boolean) -> Unit
) {
    val citations = (state.queryState as? QueryUiState.Success)?.response?.citations.orEmpty()
    val docMap = state.documents.associateBy { it.docId }
    val chunkMap = state.chunkLookup

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            stepNumber = "03",
            title = "Cited Evidence (${citations.size})",
            subtitle = if (citations.isEmpty()) {
                "No verified citations attached to the current verdict."
            } else {
                "Tap any card to jump directly to the highlighted verbatim line."
            }
        )

        if (citations.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, ForensicTheme.colors.borderSubtle)
            ) {
                Box(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "No verified citations are attached to this verdict. Inspect raw case documents in the Evidence tab.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            citations.forEachIndexed { idx, cit ->
                val isActive = state.selectedDocId == cit.docId && state.highlightQuote == cit.quote
                CitationCard(
                    index = idx + 1,
                    citation = cit,
                    document = docMap[cit.docId],
                    chunk = chunkMap[cit.chunkId],
                    isActiveHighlight = isActive,
                    onInspectAndHighlight = { onInspectCitation(cit, navigateOnInspect) }
                )
            }
        }
    }
}

@Composable
private fun EvidenceAndViewerPaneContent(
    state: ForensicUiState,
    navigateOnInspect: Boolean,
    onInspectCitation: (Citation, Boolean) -> Unit,
    onSelectDoc: (String) -> Unit,
    onClearHighlight: () -> Unit
) {
    CitationsSection(
        state = state,
        navigateOnInspect = navigateOnInspect,
        onInspectCitation = onInspectCitation
    )

    HorizontalDivider(color = ForensicTheme.colors.borderSubtle)

    SectionHeader(
        stepNumber = "04",
        title = "Click-to-Highlight Source Viewer",
        subtitle = "Exact line-numbered case evidence with SHA-256 chain of custody."
    )

    SourceViewerPane(
        documents = state.documents,
        selectedDoc = state.selectedDocument,
        highlightQuote = state.highlightQuote,
        highlightLines = state.highlightLines,
        onSelectDoc = onSelectDoc,
        onClearHighlight = onClearHighlight,
        viewerMaxHeight = 460.dp,
        showChunkExplorer = true
    )
}
