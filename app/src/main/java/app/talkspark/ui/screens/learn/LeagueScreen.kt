package app.talkspark.ui.screens.learn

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.learn.Gamification
import app.talkspark.ui.LearnScreen
import app.talkspark.ui.LearnViewModel
import app.talkspark.ui.theme.Safe
import app.talkspark.ui.theme.Spark

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LeagueScreen(vm: LearnViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val board = Gamification.leaderboard(state)

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.go(LearnScreen.Home) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Column {
                    Text("${state.tier.emoji} ${state.tier.label} League", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("This week · top 3 move up, bottom 3 move down", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (state.lastWeekResult.isNotBlank()) {
                Text("Last week: ${state.lastWeekResult}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 20.dp))
            }
        }
        itemsIndexed(board) { i, row ->
            val zone = when {
                i < 3 -> Safe
                i >= board.size - 3 -> Spark
                else -> null
            }
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (row.isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(listOf("🥇", "🥈", "🥉").getOrElse(i) { "#${i + 1}" }, fontWeight = FontWeight.Bold,
                        color = zone ?: MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(40.dp))
                    Column(Modifier.weight(1f)) {
                        Text(row.name, fontWeight = if (row.isMe) FontWeight.Bold else FontWeight.Normal)
                        if (row.isMe && row.title.isNotBlank()) Text("“${row.title}”", style = MaterialTheme.typography.labelSmall)
                    }
                    Text("${row.xp} XP", fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item {
            Text("Rivals are simulated on this device so the league works offline. A shared online league would need a server.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp))
        }
        // ---------------- inventory
        item {
            Card(Modifier.fillMaxWidth().padding(16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("🎒 Inventory", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text("🧊 Streak freezes: ${state.streakFreezes}   ·   ⚡ Double XP boosters: ${state.xpBoosters}")
                    Text("🔥 Best streak: ${state.bestStreak} days   ·   ⭐ Total XP: ${state.xp}")
                    if (state.xpBoosters > 0 && !state.boosterActive) {
                        FilledTonalButton(onClick = { vm.activateBooster() }, modifier = Modifier.padding(top = 8.dp)) { Text("Activate Double XP") }
                    } else if (state.boosterActive) {
                        Text("⚡ Double XP is active for your next course", color = MaterialTheme.colorScheme.primary)
                    }
                    if (state.titles.isNotEmpty()) {
                        Text("Titles", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.titles.forEach { t -> FilterChip(selected = state.activeTitle == t, onClick = { vm.setTitle(t) }, label = { Text(t) }) }
                        }
                    }
                    if (state.loot.isNotEmpty()) {
                        Text("Recent loot", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                        state.loot.take(6).forEach { Text("🎁 ${it.rarity.label}: ${it.name}", style = MaterialTheme.typography.bodySmall) }
                    }
                    if (state.duels.isNotEmpty()) {
                        val wins = state.duels.count { it.myScore > it.theirScore }
                        Text("⚔️ Duels: $wins won of ${state.duels.size}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 10.dp))
                    }
                }
            }
        }
    }
}
