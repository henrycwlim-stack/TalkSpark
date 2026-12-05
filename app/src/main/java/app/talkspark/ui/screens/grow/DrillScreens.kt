package app.talkspark.ui.screens.grow

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.social.Curriculum
import app.talkspark.social.DrillResult
import app.talkspark.social.SpeakingDrill
import app.talkspark.social.Track
import app.talkspark.ui.GrowScreen
import app.talkspark.ui.SocialViewModel
import app.talkspark.ui.theme.Safe
import app.talkspark.ui.theme.Spark

@Composable
fun DrillListScreen(vm: SocialViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize()) {
        item { BackHeader("🎙️ Speaking practice", "Say it out loud — get instant feedback") { vm.go(GrowScreen.Home) } }
        Track.entries.forEach { t ->
            item {
                Text("${t.emoji} ${t.label}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp))
            }
            items(Curriculum.drills.filter { it.track == t }, key = { it.id }) { d ->
                val best = state.drills.filter { it.drillId == d.id }.maxOfOrNull { it.feedback.score }
                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp).clickable { vm.go(GrowScreen.Drill(d.id)) }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(d.title, fontWeight = FontWeight.SemiBold)
                            Text(d.prompt, style = MaterialTheme.typography.bodySmall, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        best?.let { Text("best $it", style = MaterialTheme.typography.labelMedium) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
fun DrillScreen(vm: SocialViewModel, drill: SpeakingDrill) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var transcript by rememberSaveable(drill.id) { mutableStateOf("") }
    var showExample by rememberSaveable(drill.id) { mutableStateOf(false) }

    val record = rememberSpeechInput(vm.locale, drill.title) { text ->
        transcript = text
        vm.submitDrill(drill, text)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        BackHeader("🎙️ ${drill.title}", "${drill.track.emoji} ${drill.track.label} · aim for ${drill.targetWords.first}–${drill.targetWords.last} words") { vm.go(GrowScreen.Drills) }
        Column(Modifier.padding(horizontal = 16.dp)) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(drill.prompt, style = MaterialTheme.typography.titleMedium)
                    Text("Checks: " + drill.checks.joinToString { it.label }, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                }
            }
            TextButton(onClick = { showExample = !showExample }) { Text(if (showExample) "Hide example" else "Show an example") }
            if (showExample) Text("“${drill.example}”", fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodyMedium)

            Spacer(Modifier.height(12.dp))
            Button(onClick = { record() }, modifier = Modifier.fillMaxWidth().height(60.dp)) {
                Icon(Icons.Filled.Mic, null, Modifier.size(24.dp)); Spacer(Modifier.width(8.dp)); Text("Tap and speak")
            }
            OutlinedTextField(
                value = transcript, onValueChange = { transcript = it },
                label = { Text("…or type what you'd say") },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp), minLines = 2
            )
            FilledTonalButton(onClick = { vm.submitDrill(drill, transcript) }, enabled = transcript.isNotBlank(), modifier = Modifier.padding(top = 6.dp)) {
                Text("Get feedback")
            }

            ui.lastDrill?.takeIf { it.drillId == drill.id }?.let { r -> DrillFeedbackCard(r, ui.drillAiLoading) }
            Text("Speech is turned into text by your phone's speech recognition. Only the text is analysed.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
        }
    }
}


/** Launches Android's speech-to-text and returns the transcript (falls back to a toast if unavailable). */
@Composable
fun rememberSpeechInput(locale: java.util.Locale, prompt: String, onText: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val text = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (res.resultCode == Activity.RESULT_OK && !text.isNullOrBlank()) onText(text)
    }
    return {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
        }
        try { launcher.launch(intent) } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "Speech recognition isn't available — type your answer instead", Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
fun DrillFeedbackCard(r: DrillResult, aiLoading: Boolean) {
    val fb = r.feedback
    Card(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${fb.score}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold,
                    color = if (fb.score >= 75) Safe else Spark)
                Text(" / 100 · ${fb.words} words · ${fb.fillers} filler${if (fb.fillers == 1) "" else "s"}", style = MaterialTheme.typography.bodyMedium)
            }
            fb.passed.forEach { Text("✅ ${it.label}", style = MaterialTheme.typography.bodyMedium) }
            fb.missed.forEach { Text("➕ ${it.label}: ${it.tip}", style = MaterialTheme.typography.bodyMedium) }
            if (aiLoading) {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp); Text("Coach is listening…")
                }
            }
            if (fb.aiNotes.isNotBlank()) {
                Text("💡 Coach", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                Text(fb.aiNotes, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
