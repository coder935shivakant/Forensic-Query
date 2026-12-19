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
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.EngineMode
import com.example.data.EvalItemResult
import com.example.data.QueryStatus
import com.example.ui.ForensicUiState
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ForensicTheme
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

@Composable
fun EvalSuiteScreen(
    state: ForensicUiState,
    onRunEval: (EngineMode) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val fc = ForensicTheme.colors
    val report = state.evalReport
    val displayItems = if (state.isEvaluating) state.evalLiveResults else report?.results.orEmpty()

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionHeader(
                stepNumber = "EVAL",
                title = "Abstention & Grounding Suite",
                subtitle = "10 automated benchmarks: 5 answerable facts + 5 contradiction/missing-fact traps."
            )

            // Action Controls
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, fc.border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onRunEval(EngineMode.OFFLINE_EXTRACTIVE) },
                            enabled = !state.isEvaluating,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("run_eval_offline_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Memory,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Run Offline", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { onRunEval(EngineMode.GEMINI_LIVE) },
                            enabled = !state.isEvaluating,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("run_eval_gemini_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Run Gemini", maxLines = 1)
                        }
                    }

                    if (state.isEvaluating) {
                        val progress = state.evalProgressCompleted.toFloat() / state.evalProgressTotal.coerceAtLeast(1)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(99.dp))
                            )
                            Text(
                                text = "Evaluating case ${state.evalProgressCompleted}/${state.evalProgressTotal}…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!state.evalError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = fc.abstainedBg,
                            border = BorderStroke(1.dp, fc.abstainedBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = "Eval error",
                                    tint = fc.abstainedText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = state.evalError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = fc.abstainedText
                                )
                            }
                        }
                    }
                }
            }

            if (report != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FactCheck,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Mode: ${report.modeLabel}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${report.durationMs} ms",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // KPI Grid (2x3)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiCard(
                            label = "Status Accuracy",
                            value = pct(report.overallAccuracy),
                            accent = if (report.overallAccuracy >= 0.9) fc.groundedText else fc.partialText,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Trap False-Answer",
                            value = pct(report.falseAnswerRate),
                            sublabel = "Target: 0.0%",
                            accent = if (report.falseAnswerRate == 0.0) fc.groundedText else fc.abstainedText,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiCard(
                            label = "Abstention Recall",
                            value = pct(report.abstentionRecall),
                            accent = if (report.abstentionRecall >= 0.9) fc.groundedText else fc.partialText,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Abstention Precision",
                            value = pct(report.abstentionPrecision),
                            accent = if (report.abstentionPrecision >= 0.9) fc.groundedText else fc.partialText,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiCard(
                            label = "Keyword Accuracy",
                            value = "${report.keywordHits}/${report.groundedTotal}",
                            accent = if (report.keywordHits == report.groundedTotal) fc.groundedText else fc.partialText,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Verbatim Integrity",
                            value = pct(report.citationIntegrity),
                            accent = if (report.citationIntegrity == 1.0) fc.groundedText else fc.abstainedText,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (displayItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CASE MATRIX (${displayItems.size}/10)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    displayItems.forEach { item ->
                        EvalResultRow(item = item)
                    }
                }
            } else if (!state.isEvaluating) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, fc.borderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FactCheck,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No benchmark run yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Run Offline for instant deterministic scoring, or Run Gemini to test live structured JSON abstention.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    accent: Color,
    sublabel: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ForensicTheme.colors.border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoFontFamily),
                color = accent,
                maxLines = 1
            )
            if (sublabel != null) {
                Text(
                    text = sublabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EvalResultRow(item: EvalItemResult) {
    val fc = ForensicTheme.colors
    val icon = if (item.passed) Icons.Filled.CheckCircle else Icons.Filled.Cancel
    val statusColor = if (item.passed) fc.groundedText else fc.abstainedText
    val bgColor = if (item.passed) fc.groundedBg.copy(alpha = 0.55f) else fc.abstainedBg.copy(alpha = 0.55f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("eval_row_${item.evalCase.id}"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (item.passed) fc.groundedBorder.copy(alpha = 0.5f) else fc.abstainedBorder.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = bgColor
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = if (item.passed) "Passed" else "Failed",
                    tint = statusColor,
                    modifier = Modifier
                        .padding(6.dp)
                        .size(18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "#${item.evalCase.id} · ${item.evalCase.description}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${item.evalCase.caseId} • Expected: ${item.evalCase.expectedStatus.wireValue} • Predicted: ${item.predictedStatus.wireValue}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.evalCase.expectedStatus == QueryStatus.GROUNDED) {
                    Text(
                        text = "Keywords: ${if (item.keywordsMatched) "OK" else "MISS"} • Verbatim Quote: ${if (item.citationsVerified) "VERIFIED" else "FAIL"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.keywordsMatched && item.citationsVerified) fc.groundedText else fc.partialText
                    )
                }
            }
        }
    }
}

private fun pct(v: Double): String = String.format(Locale.US, "%.1f%%", v * 100.0)
