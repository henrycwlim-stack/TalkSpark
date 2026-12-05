package app.talkspark.ui.screens.learn

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.learn.Rarity
import app.talkspark.ui.LearnScreen
import app.talkspark.ui.LearnViewModel
import app.talkspark.ui.Reward

@Composable
fun LearnRoot(vm: LearnViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val courses by vm.courses.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(ui.message) {
        ui.message?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show(); vm.consumeMessage() }
    }
    if (ui.screen != LearnScreen.Home) BackHandler { vm.back() }

    when (val s = ui.screen) {
        LearnScreen.Home -> LearnHomeScreen(vm)
        LearnScreen.Discover -> DiscoverScreen(vm)
        LearnScreen.Duel -> DuelScreen(vm)
        LearnScreen.League -> LeagueScreen(vm)
        is LearnScreen.Player -> courses.firstOrNull { it.id == s.courseId }?.let { CoursePlayerScreen(vm, it) } ?: LearnHomeScreen(vm)
        is LearnScreen.Summary -> courses.firstOrNull { it.id == s.courseId }?.let { CourseSummaryScreen(vm, it) } ?: LearnHomeScreen(vm)
        is LearnScreen.Podcast -> courses.firstOrNull { it.id == s.courseId }?.let { PodcastScreen(vm, it) } ?: LearnHomeScreen(vm)
        is LearnScreen.Ask -> courses.firstOrNull { it.id == s.courseId }?.let { AskScreen(vm, it) } ?: LearnHomeScreen(vm)
    }

    ui.reward?.let { RewardDialog(it) { vm.dismissReward() } }
}

@Composable
private fun RewardDialog(r: Reward, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🎉 Nice work!", fontWeight = FontWeight.Bold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("+${r.xp} XP", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                Text("for “${r.title}”", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text("🔥 ${r.streak}-day streak", style = MaterialTheme.typography.titleMedium)
                r.levelUp?.let { Text("⬆️ Level up! You're now level $it", style = MaterialTheme.typography.titleMedium) }
                r.loot?.let { loot ->
                    Spacer(Modifier.height(12.dp))
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = when (loot.rarity) {
                                Rarity.COMMON -> MaterialTheme.colorScheme.surfaceVariant
                                Rarity.RARE -> MaterialTheme.colorScheme.primaryContainer
                                Rarity.EPIC -> MaterialTheme.colorScheme.secondaryContainer
                                Rarity.LEGENDARY -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🎁 Loot drop · ${loot.rarity.label}", style = MaterialTheme.typography.labelLarge)
                            Text(loot.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(loot.description, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Continue") } }
    )
}
