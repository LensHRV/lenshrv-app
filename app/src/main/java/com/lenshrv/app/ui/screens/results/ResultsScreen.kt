package com.lenshrv.app.ui.screens.results

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lenshrv.app.local.entities.TagEntity

@Composable
fun ResultsScreen(
    onNavigateBack: () -> Unit,
    viewModel: ResultsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val availableTags by viewModel.availableTags.collectAsStateWithLifecycle()
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()
    val sessionTags by viewModel.sessionTags.collectAsStateWithLifecycle()

    LaunchedEffect(uiState) {
        if (uiState is ResultsUiState.Deleted) {
            onNavigateBack()
        }
    }
    when (val state = uiState) {
        is ResultsUiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        is ResultsUiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = onNavigateBack,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        Text("BACK", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        is ResultsUiState.Success -> {
            SuccessContent(
                state = state,
                availableTags = availableTags,
                allTags = allTags,
                sessionTags = sessionTags,
                onDeleteResult = { viewModel.deleteResult() },
                onToggleTag = viewModel::toggleTag,
                onCreateTag = viewModel::createTag,
                onRenameTag = viewModel::renameTag,
                onMoveTagToTop = viewModel::moveTagToTop,
                onHideTag = viewModel::hideTag,
                onShowTag = viewModel::showTag,
                onDeleteTag = viewModel::deleteTag,
                onSaveNote = viewModel::saveNote,
                onNavigateBack = onNavigateBack,
            )
        }

        is ResultsUiState.Deleted -> {
            Box(Modifier.fillMaxSize())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuccessContent(
    state: ResultsUiState.Success,
    availableTags: List<TagEntity>?,
    allTags: List<TagEntity>?,
    sessionTags: List<TagEntity>?,
    onNavigateBack: () -> Unit,
    onDeleteResult: () -> Unit,
    onToggleTag: (Long) -> Unit,
    onCreateTag: suspend (String) -> Boolean,
    onRenameTag: suspend (Long, String) -> Boolean,
    onMoveTagToTop: (Long) -> Unit,
    onHideTag: (Long) -> Unit,
    onShowTag: (Long) -> Unit,
    onDeleteTag: (Long) -> Unit,
    onSaveNote: suspend (String) -> Boolean,
) {
    var showCoherenceInfo by remember { mutableStateOf(false) }
    var showFrequencyInfo by remember { mutableStateOf(false) }
    var showQualityInfo by remember { mutableStateOf(false) }
    var showTimeDomainInfo by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showTagSheet by remember { mutableStateOf(false) }
    var showManageTags by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(70.dp)
                    .padding(top = 24.dp, bottom = 24.dp, start = 16.dp, end = 16.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(26.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            onNavigateBack()
                        },
                )
                Text(
                    text = "RESULTS",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.align(Alignment.Center),
                    letterSpacing = 2.sp,
                )
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Note",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(26.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            showTagSheet = true
                        },
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(40.dp),
            ) {
                if (state.metrics.artifactPercent >= 15.0) {
                    ArtifactWarningCard(state.metrics.artifactPercent)
                } else if (state.hero.isNotEmpty()) {
                    ResultsHeroSection(state.hero)
                }
                ResultsMetricsList(
                    metrics = state.metrics,
                    onCoherenceInfoClick = { showCoherenceInfo = true },
                    onFrequencyInfoClick = { showFrequencyInfo = true },
                    onSignalInfoClick = { showQualityInfo = true },
                    onTimeDomainInfoClick = { showTimeDomainInfo = true },
                )
                val hasTags = !sessionTags.isNullOrEmpty()
                val hasNote = state.metrics.note.isNotBlank()

                if (hasTags || hasNote) {
                    ContextCard(
                        tags = sessionTags.orEmpty(),
                        note = state.metrics.note,
                        onClick = { showTagSheet = true },
                    )
                }
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(26.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            showDeleteConfirm = true
                        },
                )
            }
        }
    }

    if (showCoherenceInfo) {
        CoherenceInfoSheet(onDismiss = { showCoherenceInfo = false })
    }
    if (showFrequencyInfo) {
        FrequencyInfoSheet(onDismiss = { showFrequencyInfo = false })
    }
    if (showQualityInfo) {
        QualityInfoSheet(onDismiss = { showQualityInfo = false })
    }
    if (showTimeDomainInfo) {
        TimeDomainInfoSheet(onDismiss = { showTimeDomainInfo = false })
    }
    if (showTagSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showTagSheet = false
                showManageTags = false
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            var sheetHeightPx by remember { mutableIntStateOf(0) }
            val density = LocalDensity.current

            Box(
                modifier = Modifier
                    .then(
                        if (showManageTags && sheetHeightPx > 0) {
                            Modifier.heightIn(min = with(density) { sheetHeightPx.toDp() })
                        } else {
                            Modifier
                        },
                    )
                    .onSizeChanged {
                        if (!showManageTags && sheetHeightPx == 0) {
                            sheetHeightPx = it.height
                        }
                    },
            ) {
                if (showManageTags) {
                    ManageTags(
                        onRenameTag = onRenameTag,
                        onMoveTagToTop = onMoveTagToTop,
                        onHideTag = onHideTag,
                        onDeleteTag = onDeleteTag,
                        onBack = { showManageTags = false },
                        allTags = allTags,
                        onShowTag = onShowTag,
                    )
                } else {
                    NoteModalBottom(
                        value = state.metrics.note,
                        availableTags = availableTags,
                        sessionTags = sessionTags,
                        onToggleTag = onToggleTag,
                        onCreateTag = onCreateTag,
                        onManageTags = { showManageTags = true },
                        onSave = onSaveNote,
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = "Delete this session?",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = "This permanently removes the measurement and its data from this device. This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 20.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteResult()
                    },
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(
                        text = "Cancel",
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            },
        )
    }
}
@Composable
private fun ContextCard(
    tags: List<TagEntity>,
    note: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "CONTEXT",
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
            )
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit context",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }

        if (tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tags.forEach { tag ->
                    Text(
                        text = tag.name,
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
        }

        if (note.isNotBlank()) {
            Text(
                text = note,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 22.sp,
            )
        }
    }
}