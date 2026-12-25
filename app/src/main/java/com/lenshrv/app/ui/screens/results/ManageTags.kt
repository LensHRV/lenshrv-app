package com.lenshrv.app.ui.screens.results

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.lenshrv.app.local.entities.TagEntity
import kotlinx.coroutines.launch

@Composable
fun ManageTags(
    onRenameTag: suspend (tagId: Long, newName: String) -> Boolean,
    onMoveTagToTop: (Long) -> Unit,
    onHideTag: (Long) -> Unit,
    onDeleteTag: (Long) -> Unit,
    onBack: () -> Unit,
    allTags: List<TagEntity>?,
    onShowTag: (Long) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var expandedTagId by remember { mutableStateOf<Long?>(null) }
    var tagToRename by remember { mutableStateOf<TagEntity?>(null) }
    var renameText by remember(tagToRename) {
        mutableStateOf(
            TextFieldValue(
                text = tagToRename?.name.orEmpty(),
                selection = TextRange(tagToRename?.name?.length ?: 0),
            )
        )
    }
    var renameError by remember(tagToRename) { mutableStateOf(false) }
    var tagToDelete by remember { mutableStateOf<TagEntity?>(null) }
    val renameFocusRequester = remember { FocusRequester() }

    val submitRename = {
        val currentTag = tagToRename
        val trimmed = renameText.text.trim()
        if (currentTag != null && trimmed.isNotEmpty() && trimmed != currentTag.name) {
            renameError = false
            scope.launch {
                if (onRenameTag(currentTag.id, trimmed)) {
                    tagToRename = null
                    focusManager.clearFocus()
                } else {
                    renameError = true
                }
            }
        }
    }

    val cancelRename = {
        tagToRename = null
        focusManager.clearFocus()
    }

    LaunchedEffect(tagToRename) {
        if (tagToRename != null) renameFocusRequester.requestFocus()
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
                text = "Manage tags",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Back to Context",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onBack() }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }

        if (tagToRename != null) {
            OutlinedTextField(
                value = renameText,
                onValueChange = {
                    renameText = it.copy(text = it.text.take(32))
                    renameError = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(renameFocusRequester),
                singleLine = true,
                isError = renameError,
                shape = RoundedCornerShape(50),
                placeholder = { Text("Tag name") },
                supportingText = {
                    Text(
                        if (renameError) "A tag with that name already exists."
                        else "Renames this tag across all measurements."
                    )
                },
                trailingIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 4.dp),
                    ) {
                        val canSave = renameText.text.isNotBlank() && renameText.text.trim() != tagToRename?.name
                        if (canSave) {
                            IconButton(onClick = submitRename) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Save name",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        IconButton(onClick = cancelRename) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancel",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { submitRename() }),
            )
        }

        val tags = allTags.orEmpty()
        val visibleTags = tags.filter { it.isVisible }
        val hiddenTags = tags.filter { !it.isVisible }

        if (tags.isEmpty()) {
            Text(
                text = "No tags to manage yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            if (visibleTags.isNotEmpty()) {
                Text(
                    text = "Quick access",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ManageTagFlow(
                    tags = visibleTags,
                    visibilityActionLabel = "Hide from quick list",
                    muted = false,
                    expandedTagId = expandedTagId,
                    onExpandedChange = { expandedTagId = it },
                    onRename = { tagToRename = it },
                    onToggleVisibility = onHideTag,
                    onMoveToTop = onMoveTagToTop,
                    onDelete = { tagToDelete = it },
                )
            }

            if (hiddenTags.isNotEmpty()) {
                Text(
                    text = "Hidden",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = if (visibleTags.isNotEmpty()) 8.dp else 0.dp),
                )
                ManageTagFlow(
                    tags = hiddenTags,
                    visibilityActionLabel = "Show in quick list",
                    muted = true,
                    expandedTagId = expandedTagId,
                    onExpandedChange = { expandedTagId = it },
                    onRename = { tagToRename = it },
                    onToggleVisibility = onShowTag,
                    onMoveToTop = null,
                    onDelete = { tagToDelete = it },
                )
            }
        }
    }

    tagToDelete?.let { tag ->
        AlertDialog(
            onDismissRequest = { tagToDelete = null },
            title = { Text("Delete \"${tag.name}\"?") },
            text = { Text("This will permanently remove this tag from all measurements. Are you sure?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTag(tag.id)
                        tagToDelete = null
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { tagToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun ManageTagFlow(
    tags: List<TagEntity>,
    visibilityActionLabel: String,
    muted: Boolean,
    expandedTagId: Long?,
    onExpandedChange: (Long?) -> Unit,
    onRename: (TagEntity) -> Unit,
    onToggleVisibility: (Long) -> Unit,
    onMoveToTop: ((Long) -> Unit)?,
    onDelete: (TagEntity) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        tags.forEach { tag ->
            Box {
                AssistChip(
                    onClick = { onExpandedChange(tag.id) },
                    label = { Text(tag.name) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    colors = if (muted) {
                        AssistChipDefaults.assistChipColors(
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            trailingIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        AssistChipDefaults.assistChipColors()
                    },
                    shape = RoundedCornerShape(50),
                )
                DropdownMenu(
                    expanded = expandedTagId == tag.id,
                    onDismissRequest = { onExpandedChange(null) },
                ) {
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        onClick = {
                            onExpandedChange(null)
                            onRename(tag)
                        },
                    )
                    if (onMoveToTop != null) {
                        DropdownMenuItem(
                            text = { Text("Move to top") },
                            onClick = {
                                onExpandedChange(null)
                                onMoveToTop(tag.id)
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(visibilityActionLabel) },
                        onClick = {
                            onExpandedChange(null)
                            onToggleVisibility(tag.id)
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Delete everywhere",
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            onExpandedChange(null)
                            onDelete(tag)
                        },
                    )
                }
            }
        }
    }
}