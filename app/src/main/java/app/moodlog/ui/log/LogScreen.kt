package app.moodlog.ui.log

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.moodlog.data.Emotion
import app.moodlog.data.Emotions
import app.moodlog.data.MoodEntry
import app.moodlog.ui.MoodViewModel
import app.moodlog.ui.theme.Palette
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val PillShape = RoundedCornerShape(50)

@Composable
private fun PrimaryButton(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = PillShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Palette.Text,
            contentColor = Palette.Background,
            disabledContainerColor = Palette.SurfaceHigh,
            disabledContentColor = Palette.TextMuted,
        ),
        modifier = modifier.fillMaxWidth().height(52.dp),
    ) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(vm: MoodViewModel, entryId: String?, onDone: (() -> Unit)?) {
    val context = LocalContext.current
    var existing by remember { mutableStateOf<MoodEntry?>(null) }
    var emotionId by rememberSaveable { mutableStateOf<String?>(null) }
    var showSheet by rememberSaveable { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(entryId == null) }

    LaunchedEffect(entryId) {
        if (entryId != null) {
            vm.get(entryId)?.let { e ->
                existing = e
                emotionId = e.emotion.ifEmpty { null }
                showSheet = true
            }
            loaded = true
        }
    }
    if (!loaded) return

    val selected = emotionId?.let(Emotions::find)

    var hasScrolled by rememberSaveable { mutableStateOf(entryId != null) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            EmotionDescription(
                emotion = selected,
                showHint = !hasScrolled,
                modifier = Modifier.fillMaxWidth().height(132.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            )
            EmotionWheel(
                selectedId = emotionId,
                onSelect = { emotionId = it.id; hasScrolled = true },
                onScrollStart = { hasScrolled = true },
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        }
        AnimatedVisibility(
            visible = selected != null,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            PrimaryButton("Confirm") { showSheet = true }
        }
    }

    if (showSheet && selected != null) {
        EntrySheet(
            vm = vm,
            emotion = selected,
            existing = existing,
            onDismiss = { showSheet = false },
            onSaved = {
                Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                showSheet = false
                emotionId = null
                onDone?.invoke()
            },
        )
    }
}

@Composable
private fun EmotionDescription(emotion: Emotion?, showHint: Boolean, modifier: Modifier) {
    AnimatedContent(
        targetState = emotion,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "description",
        modifier = modifier,
    ) { e ->
        if (e == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                if (showHint) Text("Pick emotion", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 8.dp))
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(Palette.SurfaceHigh, RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(e.name, style = MaterialTheme.typography.titleLarge)
                    if (e.parent != null) {
                        Text(
                            "  " + e.path.dropLast(1).joinToString(" · ") { it.name },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(e.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EntrySheet(
    vm: MoodViewModel,
    emotion: Emotion,
    existing: MoodEntry?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val scope = rememberCoroutineScope()
    val savedTags by vm.repository.tags.collectAsState(initial = emptyList())

    var rating by rememberSaveable { mutableStateOf(existing?.rating) }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var tags by rememberSaveable { mutableStateOf(existing?.tagList ?: emptyList()) }
    var timestamp by rememberSaveable { mutableLongStateOf(existing?.timestamp ?: System.currentTimeMillis()) }
    var customTime by rememberSaveable { mutableStateOf(existing != null) }
    var editingTags by rememberSaveable { mutableStateOf(false) }
    var newTag by rememberSaveable { mutableStateOf("") }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    val dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), zone)

    fun addTag() {
        val t = newTag.replace(",", " ").trim()
        if (t.isNotEmpty()) {
            scope.launch { vm.repository.addTag(t) }
            if (t !in tags) tags = tags + t
        }
        newTag = ""
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        unfocusedBorderColor = Palette.Line,
        focusedBorderColor = Palette.Text,
        cursorColor = Palette.Text,
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Palette.Surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(emotion.name, style = MaterialTheme.typography.headlineSmall)
            val whenLabel = if (!customTime) "Now" else {
                val d = dateTime.toLocalDate()
                val day = when (d) {
                    LocalDate.now() -> "Today"
                    LocalDate.now().minusDays(1) -> "Yesterday"
                    else -> d.format(DateTimeFormatter.ofPattern("EEE d MMM"))
                }
                "$day, ${dateTime.format(DateTimeFormatter.ofPattern("h:mm a"))}"
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(whenLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { showDate = true }) { Text("Change", color = Palette.Text) }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("Notes") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 8,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tags", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { editingTags = !editingTags }) {
                    Text(if (editingTags) "Done" else "Edit", color = Palette.Text)
                }
            }
            val shown = (savedTags.map { it.name } + tags).distinct()
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                shown.forEach { tag ->
                    if (editingTags) {
                        InputChip(
                            selected = false,
                            onClick = {
                                scope.launch { vm.repository.deleteTag(tag) }
                                tags = tags - tag
                            },
                            label = { Text(tag) },
                            trailingIcon = { Icon(Icons.Filled.Close, contentDescription = "Delete $tag", Modifier.size(16.dp)) },
                            shape = PillShape,
                        )
                    } else {
                        FilterChip(
                            selected = tag in tags,
                            onClick = { tags = if (tag in tags) tags - tag else tags + tag },
                            label = { Text(tag) },
                            shape = PillShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Palette.Text,
                                selectedLabelColor = Palette.Background,
                            ),
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newTag,
                    onValueChange = { newTag = it.replace(",", "") },
                    placeholder = { Text("New tag") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = PillShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.Words),
                    keyboardActions = KeyboardActions(onDone = { addTag() }),
                )
                IconButton(onClick = { addTag() }) { Icon(Icons.Filled.Add, contentDescription = "Add tag") }
            }

            Spacer(Modifier.height(24.dp))
            Text("Rating", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            RatingRow(selected = rating, onSelect = { rating = it })

            Spacer(Modifier.height(24.dp))
            PrimaryButton("Save", enabled = rating != null) {
                val r = rating ?: return@PrimaryButton
                val ts = if (customTime) timestamp else System.currentTimeMillis()
                val base = existing ?: MoodEntry(rating = r)
                vm.save(
                    base.copy(
                        rating = r,
                        emotion = emotion.id,
                        note = note.trim(),
                        tags = MoodEntry.joinTags(tags),
                        timestamp = ts,
                    )
                )
                onSaved()
            }
        }
    }

    if (showDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = dateTime.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        val d = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        timestamp = d.atTime(dateTime.toLocalTime()).atZone(zone).toInstant().toEpochMilli()
                        customTime = true
                    }
                    showDate = false
                    showTime = true
                }) { Text("Next") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }

    if (showTime) {
        val state = rememberTimePickerState(dateTime.hour, dateTime.minute)
        AlertDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(onClick = {
                    timestamp = dateTime.toLocalDate().atTime(state.hour, state.minute)
                        .atZone(zone).toInstant().toEpochMilli()
                    customTime = true
                    showTime = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("Cancel") } },
            text = { TimePicker(state) },
        )
    }
}
