package app.talkspark.ui.screens.learn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.learn.Gamification
import app.talkspark.ui.DuelMode
import app.talkspark.ui.DuelPhase
import app.talkspark.ui.LearnViewModel
import app.talkspark.ui.theme.Safe
import app.talkspark.ui.theme.Spark
import kotlinx.coroutines.delay

@Composable
fun DuelScreen(vm: LearnViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val d = ui.duel ?: return

    LaunchedEffect(d.reveal, d.index, d.phase) {
        if (d.reveal != null) { delay(1100); vm.duelAdvance() }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("⚔️ Duel", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = { vm.endDuel() }) { Icon(Icons.Filled.Close, "Quit") }
        }
        Text(
            if (d.mode == DuelMode.BOT) "You vs ${d.opponent} · 5 questions from topics you've learned"
            else "Pass & play · both players answer the same 5 questions",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))

        when (d.phase) {
            DuelPhase.PLAYER1, DuelPhase.PLAYER2 -> {
                val q = d.questions[d.index]
                val who = if (d.phase == DuelPhase.PLAYER1) "You" else d.opponent
                Text("$who · Question ${d.index + 1} of ${d.questions.size}", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
                LinearProgressIndicator(progress = { (d.index + 1f) / d.questions.size }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
                Text("From: ${q.topic}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Text(q.prompt, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                q.options.forEachIndexed { i, opt ->
                    val revealed = d.reveal != null
                    val color = when {
                        revealed && i == q.answerIndex -> Safe
                        revealed && i == d.reveal -> Spark
                        else -> MaterialTheme.colorScheme.outline
                    }
                    OutlinedButton(
                        onClick = { vm.duelAnswer(i) },
                        enabled = !revealed,
                        border = BorderStroke(if (revealed && (i == q.answerIndex || i == d.reveal)) 2.dp else 1.dp, color),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) { Text(opt, textAlign = TextAlign.Center) }
                }
                Text("Faster correct answers score more (up to +50 each)", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }
            DuelPhase.HANDOFF -> {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📱➡️🙋", fontSize = 48.sp)
                        Text("You scored ${d.score(d.p1)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Hand the phone to your friend — no peeking!", textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { vm.duelStartPlayer2() }) { Text("I'm the friend — start") }
                    }
                }
            }
            DuelPhase.RESULT -> {
                val mine = d.score(d.p1)
                val theirs = d.score(d.p2)
                val verdict = when {
                    mine > theirs -> "🏆 You win!"
                    mine < theirs -> "${d.opponent} wins this one"
                    else -> "🤝 It's a draw"
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(verdict, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            ScoreBox("You", mine, d.p1.count { it.correct })
                            ScoreBox(d.opponent, theirs, d.p2.count { it.correct })
                        }
                        Text(
                            "+${if (mine > theirs) Gamification.XP_DUEL_WIN else Gamification.XP_DUEL_PLAYED} XP",
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Answers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                d.questions.forEachIndexed { i, q ->
                    val a = d.p1.getOrNull(i)
                    Text(
                        "${if (a?.correct == true) "✅" else "❌"} ${q.prompt.take(90)}\n   → ${q.options[q.answerIndex]}",
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.startDuel(d.mode) }) { Text("Rematch") }
                    OutlinedButton(onClick = { vm.endDuel() }) { Text("Done") }
                }
                if (d.mode == DuelMode.BOT) {
                    Text("Rivals are simulated on-device. Online duels with friends need a TalkSpark server (not included).",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun ScoreBox(name: String, score: Int, correct: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(name, style = MaterialTheme.typography.labelLarge)
        Text("$score", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = Color.Unspecified)
        Text("$correct/5 correct", style = MaterialTheme.typography.bodySmall)
    }
}
