package com.lenshrv.app.ui.screens.results

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lenshrv.app.domain.model.MAX_MEASUREMENT_TAG_LENGTH
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface SaveState {
    data object Idle : SaveState
    data object Saving : SaveState
    data object Saved : SaveState
    data object Failed : SaveState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteSheet(
    value: String,
    onSave: suspend (String) -> Boolean,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        NoteEditor(
            value = value,
            onSave = onSave,
            onDismiss = onDismiss,
        )
    }
}

@Composable
fun NoteEditor(
    value: String,
    onSave: suspend (String) -> Boolean,
    onDismiss: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var draft by rememberSaveable(value) { mutableStateOf(value) }
    var saveState by remember { mutableStateOf<SaveState>(SaveState.Idle) }

    val canEdit = saveState !is SaveState.Saving && saveState !is SaveState.Saved

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Note",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it.take(MAX_MEASUREMENT_TAG_LENGTH) },
            modifier = Modifier.fillMaxWidth(),
            enabled = canEdit,
            placeholder = { Text("Write a note, add @tags, or both.") },
            supportingText = {
                Text(
                    text = when (saveState) {
                        SaveState.Failed -> "Could not save. Try again."
                        else -> "${draft.length}/$MAX_MEASUREMENT_TAG_LENGTH"
                    },
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End,
                    color = if (saveState is SaveState.Failed) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            },
            minLines = 3,
            maxLines = 6,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus() },
            ),
        )
        Text(
            text = "More about tags at lenshrv.com/lab ↗",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable {
                    runCatching { uriHandler.openUri("https://lenshrv.com/lab") }
                }
                .padding(vertical = 2.dp),
        )
        Button(
            onClick = {
                if (!canEdit) return@Button
                focusManager.clearFocus()
                scope.launch {
                    saveState = SaveState.Saving
                    saveState = if (onSave(draft)) SaveState.Saved else SaveState.Failed
                }
            },
            enabled = canEdit,
            modifier = Modifier.fillMaxWidth(),
        ) {
            when (saveState) {
                SaveState.Saving -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                SaveState.Saved -> {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
                else -> Text("Save", fontWeight = FontWeight.Bold)
            }
        }
    }

    LaunchedEffect(saveState) {
        if (saveState is SaveState.Saved) {
            delay(500)
            onDismiss()
        }
    }
}
