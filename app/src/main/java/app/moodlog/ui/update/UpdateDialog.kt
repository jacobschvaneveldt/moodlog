package app.moodlog.ui.update

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.moodlog.update.UpdateState
import app.moodlog.update.Updater
import kotlinx.coroutines.launch

/** Checks for an update when the app opens, and shows the update flow whenever one is found. */
@Composable
fun UpdateDialog(updater: Updater) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by updater.state.collectAsState()
    val dismissed by updater.dismissed.collectAsState()

    LaunchedEffect(Unit) { updater.check() }

    fun install(s: UpdateState.ReadyToInstall) {
        runCatching { context.startActivity(updater.installIntent(s.file)) }
            .onFailure { Toast.makeText(context, "Couldn't open the installer: ${it.message}", Toast.LENGTH_LONG).show() }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val s = updater.state.value
        if (s is UpdateState.ReadyToInstall && updater.canInstall()) install(s)
    }

    if (dismissed) return
    val dismiss = { updater.dismissed.value = true }

    when (val s = state) {
        is UpdateState.Available -> AlertDialog(
            onDismissRequest = dismiss,
            title = { Text("Update available") },
            text = {
                Column {
                    Text("Build ${s.info.versionCode} is ready (you have build ${updater.currentVersion}).")
                    if (s.info.notes.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(s.info.notes)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { scope.launch { updater.download(s.info) } }) { Text("Update") } },
            dismissButton = { TextButton(onClick = dismiss) { Text("Later") } },
        )
        is UpdateState.Downloading -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Downloading update") },
            text = { LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {},
        )
        is UpdateState.ReadyToInstall -> AlertDialog(
            onDismissRequest = dismiss,
            title = { Text("Ready to install") },
            text = {
                Text(
                    if (updater.canInstall()) "Tap Install, then confirm in the Android installer."
                    else "Android will ask you to allow MoodLog to install updates. Turn it on, then come back."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (updater.canInstall()) install(s) else permissionLauncher.launch(updater.installPermissionIntent())
                }) { Text("Install") }
            },
            dismissButton = { TextButton(onClick = dismiss) { Text("Later") } },
        )
        else -> Unit
    }
}
