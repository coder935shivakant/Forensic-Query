package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.ManageSearch
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.ManageSearch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppDestination
import com.example.ui.ForensicViewModel
import com.example.ui.theme.AppTheme
import com.example.ui.theme.ForensicTheme
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForensicApp(
    viewModel: ForensicViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AppTheme(darkTheme = state.darkTheme) {
        val fc = ForensicTheme.colors

        // Handle back press on secondary tabs by returning to Workbench
        BackHandler(enabled = state.activeDestination != AppDestination.WORKBENCH) {
            viewModel.selectDestination(AppDestination.WORKBENCH)
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 840.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "FOR06",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = "Forensic Query",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.toggleTheme() },
                                modifier = Modifier.testTag("theme_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (state.darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = if (state.darkTheme) "Switch to light theme" else "Switch to dark theme",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = state.activeDestination == dest
                                val icon = destinationIcon(dest, selected)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectDestination(dest) },
                                    icon = {
                                        Icon(imageVector = icon, contentDescription = dest.label)
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Spacer(Modifier.padding(top = 8.dp))
                            AppDestination.entries.forEach { dest ->
                                val selected = state.activeDestination == dest
                                val icon = destinationIcon(dest, selected)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectDestination(dest) },
                                    icon = {
                                        Icon(imageVector = icon, contentDescription = dest.label)
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("rail_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (state.activeDestination) {
                            AppDestination.WORKBENCH -> WorkbenchScreen(
                                state = state,
                                onSelectCase = viewModel::selectCase,
                                onSelectMode = viewModel::setEngineMode,
                                onQueryTextChange = viewModel::updateQueryText,
                                onRunQuery = { viewModel.runQuery() },
                                onRunSampleQuery = viewModel::runSampleQuery,
                                onRetryOffline = viewModel::retryQueryOffline,
                                onToggleRawJson = viewModel::toggleRawJson,
                                onInspectCitation = viewModel::inspectCitation,
                                onSelectDoc = { viewModel.selectDocument(it) },
                                onClearHighlight = viewModel::clearHighlight,
                                onRestoreHistory = viewModel::restoreHistoryEntry,
                                contentPadding = PaddingValues(0.dp)
                            )

                            AppDestination.EVIDENCE -> EvidenceViewerScreen(
                                state = state,
                                onSelectDoc = { viewModel.selectDocument(it) },
                                onClearHighlight = viewModel::clearHighlight,
                                onReindexCase = viewModel::reindexCurrentCase,
                                contentPadding = PaddingValues(0.dp)
                            )

                            AppDestination.EVAL -> EvalSuiteScreen(
                                state = state,
                                onRunEval = viewModel::runEvaluationSuite,
                                contentPadding = PaddingValues(0.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun destinationIcon(dest: AppDestination, selected: Boolean) = when (dest) {
    AppDestination.WORKBENCH -> if (selected) Icons.Filled.ManageSearch else Icons.Outlined.ManageSearch
    AppDestination.EVIDENCE -> if (selected) Icons.Filled.Description else Icons.Outlined.Description
    AppDestination.EVAL -> if (selected) Icons.Filled.FactCheck else Icons.Outlined.FactCheck
}
