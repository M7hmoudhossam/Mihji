package com.videomimic.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.videomimic.app.data.GenState
import com.videomimic.app.domain.Camera
import com.videomimic.app.domain.Platform

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GenerateScreen(vm: MainViewModel, onSettings: () -> Unit) {
    val f by vm.form.collectAsStateWithLifecycle()
    val g by vm.gen.collectAsStateWithLifecycle()
    val busy = g is GenState.Running

    Scaffold(topBar = {
        TopAppBar(title = { Text("VideoMimic") }, actions = {
            IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Settings") }
        })
    }) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(f.reference, { v -> vm.update { it.copy(reference = v) } },
                label = { Text("Reference video (link or description)") },
                modifier = Modifier.fillMaxWidth(), minLines = 2)
            OutlinedTextField(f.subject, { v -> vm.update { it.copy(subject = v) } },
                label = { Text("New subject") }, modifier = Modifier.fillMaxWidth())

            Text("Platform style", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Platform.entries.forEach { p ->
                    FilterChip(f.platform == p, { vm.update { it.copy(platform = p) } }, { Text(p.label) })
                }
            }
            Text("Camera", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Camera.entries.forEach { c ->
                    FilterChip(f.camera == c, { vm.update { it.copy(camera = c) } }, { Text(c.label) })
                }
            }
            Text("Duration: ${f.seconds}s", style = MaterialTheme.typography.labelLarge)
            Slider(f.seconds.toFloat(), { v -> vm.update { it.copy(seconds = v.toInt()) } },
                valueRange = 4f..12f, steps = 1)

            OutlinedButton(onClick = vm::buildPrompt, modifier = Modifier.fillMaxWidth()) { Text("Build mimic prompt") }
            OutlinedTextField(f.prompt, { v -> vm.update { it.copy(prompt = v) } },
                label = { Text("Prompt (editable)") }, modifier = Modifier.fillMaxWidth(), minLines = 5)

            Button(onClick = if (busy) vm::cancel else vm::generate, modifier = Modifier.fillMaxWidth()) {
                Text(if (busy) "Cancel" else "Generate video")
            }

            when (val s = g) {
                is GenState.Running -> {
                    Text("Status: ${s.status}${s.progress?.let { " ($it%)" } ?: ""}")
                    if (s.progress != null) LinearProgressIndicator({ s.progress / 100f }, Modifier.fillMaxWidth())
                    else LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                is GenState.Failed -> Text(s.message, color = MaterialTheme.colorScheme.error)
                is GenState.Done -> {
                    Text(if (s.galleryUri != null) "Saved to Movies/VideoMimic" else "Generated (gallery save failed)")
                    VideoPlayer(s.file, Modifier.fillMaxWidth().aspectRatio(9f / 16f))
                }
                GenState.Idle -> {}
            }
        }
    }
}
