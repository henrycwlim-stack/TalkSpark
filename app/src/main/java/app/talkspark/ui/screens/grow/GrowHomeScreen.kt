package app.talkspark.ui.screens.grow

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.learn.Gamification
import app.talkspark.social.Languages
import app.talkspark.social.PracticeChallenge
import app.talkspark.social.SocialEngine
import app.talkspark.social.Track
import app.talkspark.ui.GrowScreen
import app.talkspark.ui.ScreenHeader
import app.talkspark.ui.SocialViewModel

val MEDALS = listOf("🥇", "🥈", "🥉")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrowHomeScreen(vm: SocialViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val ls by vm.learnState.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val plan = SocialEngine.todaysPlan(state)
    var checkingIn by remember { mutableStateOf<PracticeChallenge?>(null) }
    val board = Gamification.leaderboard(ls)

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader("Grow", "Social skills, one short story a day") {
                IconButton(onClick = { vm.go(GrowScreen.Goals) }) { Icon(Icons.Filled.Flag, "Goals") }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("🔥", "${Gamification.displayStreak(ls)}", "day streak", Modifier.weight(1f))
                Stat("⭐", "Lv ${ls.level}", "${ls.xp} XP", Modifier.weight(1f))
                Stat("🧊", "${ls.streakFreezes}", "freezes", Modifier.weight(1f))
            }
            if (!Languages.isEnglish(settings.contentLanguage) && !vm.aiAvailable) {
                Text("Lessons are shown in English — add an AI key in Settings to translate them into ${Languages.byName(settings.contentLanguage).label}.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
            }
        }

        // ---------------- personalised coach plan
        item {
            Card(
                Modifier.fillMaxWidth().padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Today's plan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(plan.reason, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    plan.lesson?.let { l ->
                        PlanRow("📖", l.title, "${l.track.emoji} ${l.track.label} · 2-min story") { vm.openLesson(l.id) }
                    }
                    plan.scenario?.let { sc ->
                        PlanRow("🎭", sc.title, "Guided scenario · best ${state.scenarioBest[sc.id] ?: 0}/${sc.maxScore}") { vm.startScenario(sc.id) }
                    }
                    plan.drill?.let { d ->
                        PlanRow("🎙️", d.title, "Speaking drill · ${d.track.label}") { vm.go(GrowScreen.Drill(d.id)) }
                    }
                }
            }
        }

        // ---------------- real-world practice challenges
        if (state.activeChallenges.isNotEmpty()) {
            item { Title("Practice today") }
            items(state.activeChallenges.take(5), key = { it.id }) { c ->
                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("${c.track.emoji} ${c.text}", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                            FilledTonalButton(onClick = { checkingIn = c }) { Text("I did it (+25 XP)") }
                            TextButton(onClick = { vm.dropChallenge(c.id) }) { Text("Drop") }
                        }
                    }
                }
            }
        }

        // ---------------- executive presence
        item {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clickable { vm.go(GrowScreen.Exec) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🎩", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Executive Presence", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("BLUF · PREP · trade-offs · pivots · gravitas wording · AI Script Studio", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("›", style = MaterialTheme.typography.titleLarge)
                }
            }
        }

        // ---------------- tracks
        item { Title("Courses") }
        items(Track.entries.toList()) { t ->
            val (done, total) = SocialEngine.trackProgress(state, t)
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable { vm.go(GrowScreen.TrackList(t)) }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t.emoji, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.label + if (t in state.goals) "  🎯" else "", fontWeight = FontWeight.SemiBold)
                        Text(t.blurb, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LinearProgressIndicator(progress = { done.toFloat() / total }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("$done/$total", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // ---------------- practice tools
        item {
            Title("Practice")
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tool("🎭", "Scenarios", Modifier.weight(1f)) { vm.go(GrowScreen.Scenarios) }
                Tool("🎙️", "Speaking", Modifier.weight(1f)) { vm.go(GrowScreen.Drills) }
                Tool("💡", "Ask Coach", Modifier.weight(1f)) { vm.go(GrowScreen.Coach) }
            }
        }

        // ---------------- leaderboard with medals
        item {
            Title("${ls.tier.emoji} ${ls.tier.label} league · this week")
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(Modifier.padding(12.dp)) {
                    board.take(5).forEachIndexed { i, row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(MEDALS.getOrElse(i) { "#${i + 1}" }, modifier = Modifier.width(36.dp))
                            Text(row.name, fontWeight = if (row.isMe) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f),
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${row.xp} XP")
                        }
                    }
                    val myRank = board.indexOfFirst { it.isMe }
                    if (myRank >= 5) Text("… you're #${myRank + 1} with ${ls.weeklyXp} XP", style = MaterialTheme.typography.bodySmall)
                    Text("Shared with the Learn tab · rivals are simulated on-device", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    checkingIn?.let { c -> CheckInDialog(c, onDismiss = { checkingIn = null }) { mood, note -> vm.checkIn(c.id, mood, note); checkingIn = null } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckInDialog(c: PracticeChallenge, onDismiss: () -> Unit, onSave: (Int, String) -> Unit) {
    var mood by remember { mutableIntStateOf(1) }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("How did it go?") },
        text = {
            Column {
                Text(c.text, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("😬 Awkward", "🙂 Okay", "🤩 Great").forEachIndexed { i, label ->
                        FilterChip(selected = mood == i, onClick = { mood = i }, label = { Text(label) })
                    }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("What happened? (optional)") },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                Text("Awkward still counts — you did the hard part.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
        },
        confirmButton = { TextButton(onClick = { onSave(mood, note) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun Title(t: String) {
    Text(t, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp))
}

@Composable
private fun Stat(emoji: String, value: String, label: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$emoji $value", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun PlanRow(emoji: String, title: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, style = MaterialTheme.typography.bodySmall)
        }
        Text("›", style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun Tool(emoji: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier.clickable { onClick() }) {
        Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}
