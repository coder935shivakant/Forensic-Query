package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DocumentRecord
import com.example.ui.theme.ForensicTheme
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

private fun normalizeForMatch(text: String): String {
    return text.trim().replace(Regex("\\s+"), " ").lowercase(Locale.US)
}

@Composable
fun SourceViewerPane(
    documents: List<DocumentRecord>,
    selectedDoc: DocumentRecord?,
    highlightQuote: String?,
    highlightLines: Pair<Int, Int>?,
    onSelectDoc: (String) -> Unit,
    onClearHighlight: () -> Unit,
    modifier: Modifier = Modifier,
    viewerMaxHeight: Dp = 440.dp,
    showChunkExplorer: Boolean = true
) {
    val fc = ForensicTheme.colors
    var chunksExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Document switcher chips (48dp min touch targets)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            documents.forEach { doc ->
                val isSelected = selectedDoc?.docId == doc.docId
                val isTrapDoc = doc.filename.contains("TRAP", ignoreCase = true)
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectDoc(doc.docId) }
                        .testTag("doc_chip_${doc.docId}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isTrapDoc -> fc.trapAccent.copy(alpha = 0.6f)
                            else -> fc.borderSubtle
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = doc.docId,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        if (isTrapDoc) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = fc.partialBg
                            ) {
                                Text(
                                    text = "TRAP",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = fc.partialText,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selectedDoc != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("source_viewer_card"),
                shape = RoundedCornerShape(14.dp),
                color = fc.viewerBg,
                border = BorderStroke(1.dp, fc.border)
            ) {
                Column {
                    // Dark terminal header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(fc.viewerHeaderBg)
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Terminal,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${selectedDoc.docId} — ${selectedDoc.filename}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFE2E8F0),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.size(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Fingerprint,
                                    contentDescription = null,
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "SHA-256: ${selectedDoc.sha256} • ${selectedDoc.lineCount} lines • ${selectedDoc.chunks.size} chunks",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (!highlightQuote.isNullOrBlank() || highlightLines != null) {
                            IconButton(
                                onClick = onClearHighlight,
                                modifier = Modifier.testTag("clear_highlight_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = "Clear highlight",
                                    tint = fc.viewerHighlightBg,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Active highlight legend strip
                    if (!highlightQuote.isNullOrBlank() || highlightLines != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF17253B))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(fc.viewerHighlightBg)
                            )
                            Text(
                                text = if (highlightLines != null) {
                                    "Verbatim excerpt highlighted (Lines ${highlightLines.first}-${highlightLines.second})"
                                } else {
                                    "Verbatim excerpt highlighted"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFDE68A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Line-numbered monospace viewer
                    val lines = remember(selectedDoc.content) { selectedDoc.content.lines() }
                    val quoteNorm = remember(highlightQuote) { normalizeForMatch(highlightQuote.orEmpty()) }
                    val scrollState = rememberScrollState()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = viewerMaxHeight)
                            .verticalScroll(scrollState)
                            .padding(vertical = 8.dp)
                    ) {
                        lines.forEachIndexed { idx, line ->
                            val lineNum = idx + 1
                            val inChunk = highlightLines != null && lineNum in highlightLines.first..highlightLines.second
                            val lineNorm = normalizeForMatch(line)
                            val quoteHit = quoteNorm.isNotEmpty() && lineNorm.isNotEmpty() &&
                                (lineNorm in quoteNorm || quoteNorm in lineNorm)
                            val isHighlighted = quoteHit || (inChunk && quoteNorm.isEmpty())

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        when {
                                            isHighlighted -> fc.viewerHighlightBg
                                            inChunk -> fc.viewerChunkBand
                                            else -> Color.Transparent
                                        }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%03d", lineNum),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontSize = 11.sp
                                    ),
                                    color = if (isHighlighted) {
                                        fc.viewerHighlightText.copy(alpha = 0.7f)
                                    } else {
                                        fc.viewerLineNum
                                    },
                                    modifier = Modifier.width(30.dp)
                                )
                                Text(
                                    text = line.ifEmpty { " " },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.5.sp,
                                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isHighlighted) fc.viewerHighlightText else fc.viewerText,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            if (showChunkExplorer) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, fc.borderSubtle)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { chunksExpanded = !chunksExpanded }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Layers,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Indexed Chunks (${selectedDoc.chunks.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = if (chunksExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (chunksExpanded) "Collapse chunks" else "Expand chunks",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AnimatedVisibility(visible = chunksExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                selectedDoc.chunks.forEach { chunk ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        border = BorderStroke(1.dp, fc.borderSubtle)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = chunk.chunkId,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Lines ${chunk.lineStart}-${chunk.lineEnd} • SHA-256: ${chunk.sha256}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
