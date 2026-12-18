package app.moodlog.ui.log

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.moodlog.data.MoodEntry
import app.moodlog.ui.MoodViewModel
import app.moodlog.ui.theme.DEFAULT_TAGS
import app.moodlog.ui.theme.moodColor
import app.moodlog.ui.theme.moodEmoji
import app.moodlog.ui.theme.moodLabel
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogScreen(vm: MoodViewModel, entryId: String?, onDone: (() -> Unit)?) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val allEntries by vm.entries.collectAsState()

    var existing by remember { mutableStateOf<MoodEntry?>(null) }
    var rating by rememberSaveable { mutableIntStateOf(6) }
    var note by rememberSaveable { mutableStateOf("") }
    var tags by rememberSaveable { mutableStateOf(listOf<String>()) }
    var timestamp by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var customTime by rememberSaveable { mutableStateOf(false) }
    var newTag by rememberSaveable { mutableStateOf("") }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }

    LaunchedEffect(entryId) {
        if (entryId != null) {
            vm.get(entryId)?.let { e ->
                existing = e
                rating = e.rating; note = e.note; tags = e.tagList; timestamp = e.timestamp; customTime = true
            }
        }
    }

    val knownTags = remember(allEntries, tags) {
        (DEFAULT_TAGS + (allEntries ?: emptyList()).flatMap { it.tagList } + tags).distinct()
    }
    val color by animateColorAsState(moodColor(rating), label = "moodColor")
    val dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), zone)

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            if (existing != null) "Edit entry" else when (java.time.LocalTime.now().hour) {
                in 5..11 -> "Good morning! How are you feeling?"
                in 12..16 -> "Good afternoon! How are you feeling?"
                in 17..21 -> "Good evening! How are you feeling?"
                else -> "Up late? How are you feeling?"
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(20.dp))
        Box(
            Modifier
                .size(140.dp)
                .background(color.copy(alpha = 0.18f), CircleShape)
                .border(3.dp, color, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(moodEmoji(rating), fontSize = 48.sp)
                Text("$rating / 10", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = color)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(moodLabel(rating), style = MaterialTheme.typography.titleMedium, color = color)
        Spacer(Modifier.height(12.dp))

        Slider(
            value = rating.toFloat(),
            onValueChange = { rating = it.toInt().coerceIn(1, 10) },
            valueRange = 1f..10f,
            steps = 8,
            colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            (1..10).forEach { n ->
                val selected = n == rating
                Box(
                    Modifier
                        .size(30.dp)
                        .background(if (selected) moodColor(n) else Color.Transparent, CircleShape)
                        .border(1.dp, moodColor(n), CircleShape)
                        .clickable { rating = n },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "$n",
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Notes (optional)") },
            placeholder = { Text("What's on your mind?") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 8,
        )

        Spacer(Modifier.height(16.dp))
        Text("What's going on?", style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            knownTags.forEach { tag ->
                FilterChip(
                    selected = tag in tags,
                    onClick = { tags = if (tag in tags) tags - tag else tags + tag },
                    label = { Text(tag) },
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newTag,
                onValueChange = { newTag = it.replace(",", "") },
                label = { Text("Add a tag") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    val t = newTag.trim()
                    if (t.isNotEmpty() && t !in tags) tags = tags + t
                    newTag = ""
                }),
            )
            IconButton(onClick = {
                val t = newTag.trim()
                if (t.isNotEmpty() && t !in tags) tags = tags + t
                newTag = ""
            }) { Icon(Icons.Filled.Add, contentDescription = "Add tag") }
        }

        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(
                onClick = { showDate = true },
                label = { Text(if (customTime) dateTime.format(DateTimeFormatter.ofPattern("EEE d MMM yyyy")) else "Today") },
                leadingIcon = { Icon(Icons.Filled.CalendarMonth, null) },
            )
            AssistChip(
                onClick = { showTime = true },
                label = { Text(if (customTime) dateTime.format(DateTimeFormatter.ofPattern("HH:mm")) else "Now") },
                leadingIcon = { Icon(Icons.Filled.Schedule, null) },
            )
        }

        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (onDone != null) {
                OutlinedButton(onClick = onDone, modifier = Modifier.weight(1f)) { Text("Cancel") }
            }
            Button(
                onClick = {
                    val ts = if (customTime) timestamp else System.currentTimeMillis()
                    val entry = existing?.copy(rating = rating, note = note.trim(), tags = MoodEntry.joinTags(tags), timestamp = ts)
                        ?: MoodEntry(rating = rating, note = note.trim(), tags = MoodEntry.joinTags(tags), timestamp = ts)
                    vm.save(entry)
                    Toast.makeText(context, if (existing != null) "Entry updated" else "Mood saved", Toast.LENGTH_SHORT).show()
                    if (onDone != null) onDone() else {
                        note = ""; tags = emptyList(); customTime = false; timestamp = System.currentTimeMillis()
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text(if (existing != null) "Save changes" else "Save mood") }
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
                }) { Text("OK") }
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
