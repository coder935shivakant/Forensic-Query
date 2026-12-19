package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.ForensicUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.SourceViewerPane
import com.example.ui.theme.ForensicTheme
import com.example.ui.theme.MonoFontFamily

@Composable
fun EvidenceViewerScreen(
    state: ForensicUiState,
    onSelectDoc: (String) -> Unit,
    onClearHighlight: () -> Unit,
    onReindexCase: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val fc = ForensicTheme.colors
    val selectedCase = state.selectedCase

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 960.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionHeader(
                stepNumber = "EVIDENCE",
                title = selectedCase?.shortTitle ?: state.selectedCaseId,
                subtitle = "${state.selectedCaseId} • ${state.documents.size} verified synthetic documents • ${state.backendName}"
            )

            // Chain-of-custody header strip
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, fc.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Line-Indexed Integrity",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "DOC-XX::L001-L008::c000 • SHA-256",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onReindexCase,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reindex_case_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, fc.border)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Reindex")
                    }
                }
            }

            if (!state.statusBannerMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = fc.groundedBg,
                    border = BorderStroke(1.dp, fc.groundedBorder)
                ) {
                    Text(
                        text = state.statusBannerMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = fc.groundedText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }

            SourceViewerPane(
                documents = state.documents,
                selectedDoc = state.selectedDocument,
                highlightQuote = state.highlightQuote,
                highlightLines = state.highlightLines,
                onSelectDoc = onSelectDoc,
                onClearHighlight = onClearHighlight,
                viewerMaxHeight = 560.dp,
                showChunkExplorer = true
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}
