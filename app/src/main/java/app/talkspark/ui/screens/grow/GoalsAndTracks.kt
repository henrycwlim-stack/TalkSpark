package app.talkspark.ui.screens.grow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.social.Curriculum
import app.talkspark.social.Track
import app.talkspark.ui.GrowScreen
import app.talkspark.ui.SocialViewModel
import app.talkspark.ui.theme.Safe

@Composable
fun GoalsScreen(vm: SocialViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    var picked by remember(state.goals) { mutableStateOf(state.goals.toSet()) }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(16.dp))
            Text("What do you want to get better at?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Pick one or more. Your coach builds a daily plan around them — you can change this any time.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
        }
        items(Track.entries.toList()) { t ->
            val on = t in picked
            Card(
                border = BorderStroke(if (on) 2.dp else 0.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { picked = if (on) picked - t else picked + t }
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t.emoji, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.goal, fontWeight = FontWeight.SemiBold)
                        Text(t.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (on) Text("✓", color = Safe, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        item {
            Button(
                onClick = { vm.setGoals(Track.entries.filter { it in picked }) },
                enabled = picked.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp).height(52.dp)
            ) { Text("Build my plan") }
        }
    }
}

@Composable
fun TrackScreen(vm: SocialViewModel, track: Track) {
    val state by vm.state.collectAsStateWithLifecycle()
    val lessons = Curriculum.byTrack(track)
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.go(GrowScreen.Home) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Column {
                    Text("${track.emoji} ${track.label}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(track.blurb, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        items(lessons, key = { it.id }) { l ->
            val done = l.id in state.completed
            val shown = vm.lesson(l.id) ?: l
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable { vm.openLesson(l.id) }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (done) "✅" else "📖", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(shown.title, fontWeight = FontWeight.SemiBold)
                        Text(l.study, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                }
            }
        }
        item {
            Text("Each lesson is a 2-minute illustrated story built on one published study, ending with something to try in real life.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(20.dp))
        }
    }
}
