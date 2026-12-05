package app.talkspark.ui.screens.grow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.social.Expr
import app.talkspark.social.GuidedScenario
import app.talkspark.social.Track
import app.talkspark.ui.GrowScreen
import app.talkspark.ui.SocialViewModel
import app.talkspark.ui.theme.Caution
import app.talkspark.ui.theme.Safe
import app.talkspark.ui.theme.Spark

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScenarioListScreen(vm: SocialViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    var situation by rememberSaveable { mutableStateOf("") }
    var track by rememberSaveable { mutableStateOf(state.goals.firstOrNull() ?: Track.CONVERSATION) }

    LazyColumn(Modifier.fillMaxSize()) {
        item { BackHeader("🎭 Guided scenarios", "Pick the best response — get feedback on every choice") { vm.go(GrowScreen.Home) } }
        item {
            Card(Modifier.fillMaxWidth().padding(16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Practise your own situation", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = situation, onValueChange = { situation = it },
                        placeholder = { Text("e.g. Asking my manager for a day off during a busy week") },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), minLines = 2
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Track.entries.forEach { t -> FilterChip(selected = track == t, onClick = { track = t }, label = { Text("${t.emoji} ${t.label}") }) }
                    }
                    Button(onClick = { vm.generateScenario(situation, track) }, enabled = situation.isNotBlank(), modifier = Modifier.padding(top = 8.dp)) {
                        Text("Create scenario")
                    }
                    if (!vm.aiAvailable) Text("Needs a Claude or Gemini key (Settings).", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        items(vm.allScenarios(), key = { it.id }) { sc ->
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable { vm.startScenario(sc.id) }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${sc.track.emoji} ${sc.title}${if (sc.generated) "  ✨" else ""}", fontWeight = FontWeight.SemiBold)
                        Text(sc.setup, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                    state.scenarioBest[sc.id]?.let { Text("$it/${sc.maxScore}", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
fun ScenarioPlayScreen(vm: SocialViewModel, sc: GuidedScenario) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val run = ui.run?.takeIf { it.scenarioId == sc.id } ?: return

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BackHeader("${sc.track.emoji} ${sc.title}", if (run.finished) "Results" else "Step ${run.node + 1} of ${sc.nodes.size}") { vm.go(GrowScreen.Scenarios) }
        Column(Modifier.padding(horizontal = 16.dp)) {
            if (run.finished) {
                val score = run.picks.mapIndexed { i, p -> sc.nodes[i].choices.getOrNull(p)?.quality ?: 0 }.sum()
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(when { score == sc.maxScore -> "🌟 Flawless"; score >= sc.maxScore * 0.6 -> "👏 Nicely handled"; else -> "💪 Good practice" },
                            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("$score / ${sc.maxScore}", style = MaterialTheme.typography.titleLarge)
                    }
                }
                sc.nodes.forEachIndexed { i, node ->
                    val pick = node.choices.getOrNull(run.picks.getOrElse(i) { -1 })
                    val best = node.choices.maxByOrNull { it.quality }
                    Text("${i + 1}. ${node.line}", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
                    Text("You: ${pick?.text ?: "—"}", style = MaterialTheme.typography.bodySmall)
                    if (pick != best && best != null) Text("Best: ${best.text}", style = MaterialTheme.typography.bodySmall, color = Safe)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 16.dp)) {
                    Button(onClick = { vm.startScenario(sc.id) }) { Text("Try again") }
                    OutlinedButton(onClick = { vm.go(GrowScreen.Scenarios) }) { Text("Done") }
                }
            } else {

            val node = sc.nodes[run.node]
            if (run.node == 0) Text(sc.setup, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp))
            val revealedChoice = run.revealed?.let { node.choices.getOrNull(it) }
            SceneIllustration(
                node.scene,
                left = when (revealedChoice?.quality) { 2 -> Expr.HAPPY; 0 -> Expr.NERVOUS; else -> Expr.THINKING },
                right = when (revealedChoice?.quality) { 2 -> Expr.HAPPY; 0 -> Expr.SURPRISED; null -> Expr.NEUTRAL; else -> Expr.NEUTRAL },
                bubble = node.line,
                seed = sc.id.hashCode()
            )
            Text(node.context, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 10.dp))
            Text("What do you do?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            node.choices.forEachIndexed { i, ch ->
                val color = when {
                    run.revealed == null -> MaterialTheme.colorScheme.outline
                    i == run.revealed -> qualityColor(ch.quality)
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                }
                OutlinedButton(
                    onClick = { vm.choose(i) },
                    enabled = run.revealed == null,
                    border = BorderStroke(if (i == run.revealed) 2.dp else 1.dp, color),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                ) { Text(ch.text) }
            }
            revealedChoice?.let { ch ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = qualityColor(ch.quality).copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(when (ch.quality) { 2 -> "✅ Great choice"; 1 -> "🙂 Okay"; else -> "⚠️ Risky" }, fontWeight = FontWeight.Bold)
                        Text(ch.feedback, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Button(onClick = { vm.nextNode() }, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                    Text(if (run.node == sc.nodes.lastIndex) "See results" else "Continue")
                }
            }
            Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private fun qualityColor(q: Int): Color = when (q) { 2 -> Safe; 1 -> Caution; else -> Spark }

@Composable
fun BackHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        Column {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}
