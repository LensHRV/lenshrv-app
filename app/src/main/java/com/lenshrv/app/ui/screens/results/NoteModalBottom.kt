package com.lenshrv.app.ui.screens.results

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenshrv.app.domain.model.MAX_MEASUREMENT_TAG_LENGTH
import com.lenshrv.app.local.entities.TagEntity
import kotlinx.coroutines.launch

private sealed interface SaveState {
    data object Idle : SaveState
    data object Saving : SaveState
    data object Saved : SaveState
    data object Failed : SaveState
}

@Composable
fun NoteModalBottom(
    value: String,
    availableTags: List<TagEntity>?,
    sessionTags: List<TagEntity>?,
    onToggleTag: (Long) -> Unit,
    onCreateTag: suspend (String) -> Boolean,
    onManageTags: () -> Unit,
    onSave: suspend (String) -> Boolean,
) {
    val focusManager = LocalFocusManager.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var saveState by remember { mutableStateOf<SaveState>(SaveState.Idle) }

    val canEdit = saveState !is SaveState.Saving && saveState !is SaveState.Saved
    var selectedTagIds by remember(sessionTags) {
        mutableStateOf(sessionTags.orEmpty().map { it.id }.toSet())
    }
    var showAddTagInput by rememberSaveable { mutableStateOf(false) }
    var newTagName by rememberSaveable { mutableStateOf("") }
    var createTagError by rememberSaveable { mutableStateOf(false) }
    val tagFocusRequester = remember { FocusRequester() }
    var showNoteInput by rememberSaveable { mutableStateOf(false) }
    var noteText by remember(value) {
        mutableStateOf(
            TextFieldValue(
                text = value,
                selection = TextRange(value.length),
            )
        )
    }
    val noteFocusRequester = remember { FocusRequester() }
    val noteChanged = noteText.text.trim() != value.trim()

    val submitNote = {
        if (canEdit && noteChanged) {
            focusManager.clearFocus()
            scope.launch {
                saveState = SaveState.Saving
                val saved = onSave(noteText.text)
                if (saved) {
                    saveState = SaveState.Idle
                    showNoteInput = false
                } else {
                    saveState = SaveState.Failed
                }
            }
        }
    }

    val cancelNote = {
        noteText = TextFieldValue(
            text = value,
            selection = TextRange(value.length),
        )
        saveState = SaveState.Idle
        showNoteInput = false
        focusManager.clearFocus()
    }

    LaunchedEffect(showNoteInput) {
        if (showNoteInput) noteFocusRequester.requestFocus()
    }

    val submitNewTag = {
        val trimmed = newTagName.trim()
        if (trimmed.isNotEmpty()) {
            scope.launch {
                val created = onCreateTag(trimmed)
                if (created) {
                    newTagName = ""
                    createTagError = false
                    showAddTagInput = false
                    focusManager.clearFocus()
                } else if (showAddTagInput) {
                    createTagError = true
                }
            }
        }
    }

    val cancelNewTag = {
        newTagName = ""
        createTagError = false
        showAddTagInput = false
        focusManager.clearFocus()
    }

    LaunchedEffect(showAddTagInput) {
        if (showAddTagInput) {
            createTagError = false
            tagFocusRequester.requestFocus()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Context",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Manage tags",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onManageTags() }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }

        if (availableTags != null && sessionTags != null) {
            if (showAddTagInput) {
                OutlinedTextField(
                    value = newTagName,
                    onValueChange = {
                        newTagName = it.take(32)
                        createTagError = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(tagFocusRequester),
                    enabled = canEdit,
                    singleLine = true,
                    isError = createTagError,
                    shape = RoundedCornerShape(50),
                    placeholder = { Text("New tag name") },
                    supportingText = if (createTagError) {
                        { Text("A tag with that name already exists.") }
                    } else {
                        null
                    },
                    trailingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 4.dp),
                        ) {
                            if (newTagName.isNotBlank()) {
                                IconButton(
                                    onClick = submitNewTag,
                                    enabled = canEdit,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Save tag",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            IconButton(
                                onClick = cancelNewTag,
                                enabled = canEdit,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cancel",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submitNewTag() }),
                )
            }

            if (availableTags.isEmpty()) {
                if (!showAddTagInput) {
                    AssistChip(
                        onClick = { showAddTagInput = true },
                        enabled = canEdit,
                        label = { Text("Add tag") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        shape = RoundedCornerShape(50),
                    )
                }
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    availableTags.forEach { tag ->
                        val isSelected = tag.id in selectedTagIds
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedTagIds = if (isSelected) {
                                    selectedTagIds - tag.id
                                } else {
                                    selectedTagIds + tag.id
                                }
                                onToggleTag(tag.id)
                            },
                            enabled = canEdit,
                            label = { Text(tag.name) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        )
                    }
                    if (!showAddTagInput) {
                        AssistChip(
                            onClick = { showAddTagInput = true },
                            enabled = canEdit,
                            label = { Text("New") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add tag",
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            shape = RoundedCornerShape(50),
                        )
                    }
                }
            }
        }

        if (!showNoteInput) {
            AssistChip(
                onClick = { showNoteInput = true },
                enabled = canEdit,
                label = { Text(if (value.isBlank()) "Add note" else "Edit note") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit note",
                        modifier = Modifier.size(16.dp),
                    )
                },
                shape = RoundedCornerShape(50),
            )
        } else {
            OutlinedTextField(
                value = noteText,
                onValueChange = {
                    noteText = it.copy(text = it.text.take(MAX_MEASUREMENT_TAG_LENGTH))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(noteFocusRequester),
                enabled = canEdit,
                shape = RoundedCornerShape(14.dp),
                placeholder = { Text("Write a note...") },
                supportingText = {
                    Text(
                        text = if (saveState is SaveState.Failed) {
                            "Could not save. Try again."
                        } else {
                            "${noteText.text.length}/$MAX_MEASUREMENT_TAG_LENGTH"
                        },
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                        color = if (saveState is SaveState.Failed) {
                            MaterialTheme.colorScheme.error
                        } else if (noteText.text.length >= MAX_MEASUREMENT_TAG_LENGTH) {
                            val transition = rememberInfiniteTransition(label = "noteLimit")
                            val limitColor by transition.animateColor(
                                initialValue = MaterialTheme.colorScheme.onSurfaceVariant,
                                targetValue = MaterialTheme.colorScheme.primary,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1500),
                                    repeatMode = RepeatMode.Reverse,
                                ),
                                label = "noteLimitColor",
                            )
                            limitColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                },
                trailingIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 4.dp),
                    ) {
                        if (noteChanged) {
                            IconButton(
                                onClick = submitNote,
                                enabled = canEdit,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Save note",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        IconButton(
                            onClick = cancelNote,
                            enabled = canEdit,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancel",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                minLines = 2,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { submitNote() },
                ),
            )
        }

        Text(
            text = buildAnnotatedString {
                append("Export your .zip in Settings to use tags with tools and guides:\n")
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)) {
                    append("lenshrv.com/lab\u00A0↗")
                }
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable {
                    runCatching { uriHandler.openUri("https://lenshrv.com/lab") }
                }
                .padding(vertical = 8.dp),
        )
    }

}