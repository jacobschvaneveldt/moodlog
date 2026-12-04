package app.moodlog.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import app.moodlog.data.BackupCodec
import app.moodlog.ui.MoodViewModel
import app.moodlog.update.UpdateState
import app.moodlog.update.Updater
import androidx.compose.material.icons.filled.SystemUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun SettingsScreen(vm: MoodViewModel, updater: Updater) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = vm.repository

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val text = BackupCodec.toJson(repo.allForExport())
                    context.contentResolver.openOutputStream(uri)!!.use { it.write(text.toByteArray()) }
                }
            }.onSuccess { toast("Backup saved") }.onFailure { toast("Export failed: ${it.message}") }
        }
    }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val text = BackupCodec.toCsv(repo.allForExport())
                    context.contentResolver.openOutputStream(uri)!!.use { it.write(text.toByteArray()) }
                }
            }.onSuccess { toast("CSV saved") }.onFailure { toast("Export failed: ${it.message}") }
        }
    }
    val importJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val text = context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
                    repo.import(BackupCodec.fromJson(text))
                }
            }.onSuccess { toast("Imported $it entries") }.onFailure { toast("Import failed: ${it.message}") }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)

        Group("App updates") {
            SettingRow(
                Icons.Filled.SystemUpdate,
                "Check for updates",
                "You have version ${updater.currentVersionName}. MoodLog also checks each time it opens.",
            ) {
                scope.launch {
                    toast("Checking for updates…")
                    updater.dismissed.value = false
                    when (val r = updater.check()) {
                        is UpdateState.UpToDate -> toast("You're on the latest version")
                        is UpdateState.Error -> toast(r.message)
                        else -> Unit
                    }
                }
            }
        }

        Group("Cloud sync") {
            SettingRow(
                Icons.Filled.CloudOff,
                "On-device only",
                "Your entries are stored privately on this phone. Cloud sync isn't set up yet. " +
                    "Meanwhile, export a backup and save it to Google Drive from the save dialog.",
            ) {}
        }

        Group("Backup and export") {
            SettingRow(Icons.Filled.Download, "Export backup (JSON)", "Full backup you can import again on any phone") {
                exportJson.launch("moodlog-backup-${LocalDate.now()}.json")
            }
            SettingRow(Icons.Filled.TableChart, "Export spreadsheet (CSV)", "Open in Excel or Google Sheets") {
                exportCsv.launch("moodlog-${LocalDate.now()}.csv")
            }
            SettingRow(Icons.Filled.Upload, "Import backup", "Merge entries from a JSON backup") {
                importJson.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
            }
        }

        Group("Try it out") {
            SettingRow(Icons.Filled.Science, "Add sample data", "Fill in 2 months of demo entries to preview the charts") {
                scope.launch { repo.addSampleData(); toast("Sample data added") }
            }
            SettingRow(Icons.Filled.Science, "Remove sample data", "Deletes only the demo entries") {
                scope.launch { repo.deleteSampleData(); toast("Sample data removed") }
            }
        }
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
        Card(Modifier.fillMaxWidth()) { Column { content() } }
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        leadingContent = { Icon(icon, null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}
