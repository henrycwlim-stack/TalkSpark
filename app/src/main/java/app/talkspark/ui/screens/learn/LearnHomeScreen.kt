package app.talkspark.ui.screens.learn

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.learn.Course
import app.talkspark.learn.Depth
import app.talkspark.learn.Gamification
import app.talkspark.ui.DuelMode
import app.talkspark.ui.LearnScreen
import app.talkspark.ui.LearnViewModel
import app.talkspark.ui.ScreenHeader

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearnHomeScreen(vm: LearnViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val courses by vm.courses.collectAsStateWithLifecycle()
    var topic by rememberSaveable { mutableStateOf("") }

    val library = courses.filter { !it.isReview }
    val inProgress = library.filter { !it.isComplete }
    val done = library.filter { it.isComplete }
    val rank = Gamification.leaderboard(state).indexOfFirst { it.isMe } + 1

    LazyColumn(Modifier.fillMaxSize().imePadding()) {
        item {
            ScreenHeader("Learn", "5-minute courses so you always have something to talk about")
        }
        // ---------------- stats strip
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("🔥", "${Gamification.displayStreak(state)}", "day streak", Modifier.weight(1f))
                StatTile("⭐", "Lv ${state.level}", "${state.xp} XP", Modifier.weight(1f))
                StatTile(state.tier.emoji, "#$rank", "${state.tier.label} league", Modifier.weight(1f)) { vm.go(LearnScreen.League) }
            }
            val nextLevelXp = Gamification.xpForLevel(state.level + 1)
            val thisLevelXp = Gamification.xpForLevel(state.level)
            val frac = ((state.xp - thisLevelXp).toFloat() / (nextLevelXp - thisLevelXp).coerceAtLeast(1)).coerceIn(0f, 1f)
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                Text(
                    "${nextLevelXp - state.xp} XP to level ${state.level + 1}" +
                        (if (state.boosterActive) " · ⚡ Double XP active" else "") +
                        " · 🧊 ${state.streakFreezes} streak freeze${if (state.streakFreezes == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // ---------------- type any topic
        item {
            Card(Modifier.fillMaxWidth().padding(16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("What do you want to learn?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = topic, onValueChange = { topic = it },
                        placeholder = { Text("e.g. How F1 tyre strategy works, the history of kopi, Basel III") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { vm.generateCourse(topic); topic = "" }),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Depth", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Depth.entries.forEach { d ->
                            FilterChip(selected = state.preferredDepth == d, onClick = { vm.setDepth(d) }, label = { Text("${d.emoji} ${d.label}") })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (ui.generating) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(ui.progress, style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        Button(onClick = { vm.generateCourse(topic); topic = "" }, enabled = topic.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Build my 5-minute course")
                        }
                    }
                    Text(
                        if (vm.aiAvailable) "AI researches the topic live and writes lessons + mini-games (~1 min)"
                        else "No AI key: courses are built from Wikipedia. Add a Claude or Gemini key in Settings for researched courses.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
        // ---------------- action tiles
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionTile("🃏", "Discover", "Swipe topics", Modifier.weight(1f)) { vm.go(LearnScreen.Discover); vm.loadDeck() }
                ActionTile("🔁", "Review", "Refresh old topics", Modifier.weight(1f)) { vm.startReview() }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionTile("⚔️", "Duel a rival", "5 quick questions", Modifier.weight(1f)) { vm.startDuel(DuelMode.BOT) }
                ActionTile("🤝", "Duel a friend", "Pass & play", Modifier.weight(1f)) { vm.startDuel(DuelMode.PASS_AND_PLAY) }
            }
        }
        // ---------------- liked topics queue
        if (state.liked.isNotEmpty()) item {
            Text("Your picks — tap to learn", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 6.dp))
            FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.liked.take(12).forEach { card ->
                    InputChip(
                        selected = false,
                        onClick = { vm.learnLiked(card) },
                        label = { Text("${card.emoji} ${card.topic}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        trailingIcon = {
                            Icon(Icons.Filled.Delete, "Remove", Modifier.size(16.dp).clickable { vm.unlike(card) })
                        }
                    )
                }
            }
        }
        if (inProgress.isNotEmpty()) {
            item { SectionTitle("Continue") }
            items(inProgress, key = { it.id }) { c -> CourseRow(c, onOpen = { vm.go(LearnScreen.Player(c.id)) }, onDelete = { vm.deleteCourse(c.id) }) }
        }
        if (done.isNotEmpty()) {
            item { SectionTitle("Completed (${done.size})") }
            items(done, key = { it.id }) { c -> CourseRow(c, onOpen = { vm.go(LearnScreen.Summary(c.id)) }, onDelete = { vm.deleteCourse(c.id) }) }
        }
        if (library.isEmpty()) item {
            Text(
                "Tip: in a small-talk result, tap “Learn this” on any hot topic to get a 5-minute briefing before you walk in.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SectionTitle(t: String) {
    Text(t, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 6.dp))
}

@Composable
private fun StatTile(emoji: String, value: String, label: String, modifier: Modifier, onClick: (() -> Unit)? = null) {
    Card(
        modifier = modifier.then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$emoji $value", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ActionTile(emoji: String, title: String, sub: String, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier = modifier.clickable { onClick() }) {
        Column(Modifier.padding(14.dp)) {
            Text(emoji, style = MaterialTheme.typography.headlineSmall)
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CourseRow(c: Course, onOpen: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable { onOpen() }) {
        Row(Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(c.emoji, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                Text(c.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${c.depth.emoji} ${c.depth.label} · ${c.minutes} min · " +
                        if (c.isComplete) "✓ done (${c.correctFirstTry}/${c.lessons.size} first try)" else "${c.progress}/${c.lessons.size} lessons",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!c.isComplete && c.lessons.isNotEmpty()) {
                    LinearProgressIndicator(progress = { c.progress.toFloat() / c.lessons.size }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp, end = 8.dp))
                }
            }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Delete") }
        }
    }
}
