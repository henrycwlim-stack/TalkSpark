package app.talkspark.ui.screens.grow

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.learn.Narrator
import app.talkspark.social.Expr
import app.talkspark.social.SceneKind
import app.talkspark.social.StoryLesson
import app.talkspark.ui.SocialViewModel
import app.talkspark.ui.screens.learn.ChallengeView

/**
 * Pages: story scenes → the study → quick check → "something to practice today".
 * Narration (text-to-speech) reads the story and the study; pages follow the narrator while it plays.
 */
@Composable
fun StoryPlayerScreen(vm: SocialViewModel, lesson: StoryLesson) {
    val n = lesson.scenes.size
    val studyPage = n
    val checkPage = n + 1
    val practicePage = n + 2
    val total = n + 3
    var page by rememberSaveable(lesson.id) { mutableIntStateOf(0) }
    var checkOk by rememberSaveable(lesson.id) { mutableStateOf(false) }
    var checkDone by rememberSaveable(lesson.id) { mutableStateOf(lesson.check == null) }
    val narr by vm.narrator.state.collectAsStateWithLifecycle()
    val seed = lesson.id.hashCode()

    LaunchedEffect(lesson.id) {
        val segs = lesson.scenes.mapIndexed { i, s -> Narrator.Segment("Scene ${i + 1}", s.text) } +
            Narrator.Segment("The research", "The research. ${lesson.study}. ${lesson.finding} ${lesson.takeaway}")
        vm.narrator.loadSegments(segs, 1.0f, vm.locale)
    }
    DisposableEffect(lesson.id) { onDispose { vm.narrator.pause() } }
    // Pages follow the narration while it plays.
    LaunchedEffect(narr.index, narr.playing) { if (narr.playing && narr.index <= studyPage) page = narr.index }

    fun goTo(p: Int) {
        page = p.coerceIn(0, total - 1)
        if (narr.playing) { if (page <= studyPage) vm.narrator.seek(page) else vm.narrator.pause() }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.back() }) { Icon(Icons.Filled.Close, "Close") }
            LinearProgressIndicator(progress = { (page + 1f) / total }, modifier = Modifier.weight(1f).padding(end = 8.dp))
            FilledTonalIconButton(
                onClick = { if (narr.playing) vm.narrator.pause() else { if (page <= studyPage) vm.narrator.seek(page); vm.narrator.play() } },
                enabled = narr.ready && page <= studyPage
            ) { Icon(if (narr.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Narrate") }
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
            Text("${lesson.track.emoji} ${lesson.track.label}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(lesson.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))

            when {
                page < n -> {
                    val sc = lesson.scenes[page]
                    SceneIllustration(sc.scene, sc.left, sc.right, sc.bubble, seed)
                    Spacer(Modifier.height(14.dp))
                    Text(sc.text, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.15f))
                }
                page == studyPage -> {
                    SceneIllustration(SceneKind.OFFICE, Expr.THINKING, Expr.HAPPY, "What the research found", seed)
                    Spacer(Modifier.height(14.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(16.dp)) {
                            Text("🔬 The study", fontWeight = FontWeight.Bold)
                            Text(lesson.study, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic)
                            Spacer(Modifier.height(8.dp))
                            Text(lesson.finding, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Card {
                        Column(Modifier.padding(16.dp)) {
                            Text("💡 Why it works", fontWeight = FontWeight.Bold)
                            Text(lesson.takeaway, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                page == checkPage -> {
                    val ch = lesson.check
                    if (ch != null) {
                        ChallengeView(
                            challenge = ch,
                            onResolved = { correct, first -> checkOk = correct && first; checkDone = true },
                            onContinue = { goTo(practicePage) }
                        )
                    }
                }
                else -> {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Column(Modifier.padding(18.dp)) {
                            Text("🎯 Something to practice today", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(lesson.practice, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    Text("Accepting adds it to your Practice list. Check in after you've tried it for +25 XP — even if it felt awkward.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp))
                }
            }
            Spacer(Modifier.height(20.dp))
        }

        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (page > 0) OutlinedButton(onClick = { goTo(page - 1) }) { Text("Back") }
            when (page) {
                practicePage -> {
                    Button(onClick = { vm.completeLesson(lesson.id, checkOk, acceptChallenge = true) }, modifier = Modifier.weight(1f)) {
                        Text("Accept challenge")
                    }
                    TextButton(onClick = { vm.completeLesson(lesson.id, checkOk, acceptChallenge = false) }) { Text("Finish") }
                }
                checkPage -> if (!checkDone) Text("Answer to continue", modifier = Modifier.weight(1f).padding(top = 12.dp),
                    style = MaterialTheme.typography.bodySmall) else Button(onClick = { goTo(practicePage) }, modifier = Modifier.weight(1f)) { Text("Next") }
                else -> Button(onClick = { goTo(if (page == studyPage && lesson.check == null) practicePage else page + 1) }, modifier = Modifier.weight(1f)) {
                    Text(if (page == studyPage) "Quick check" else "Next")
                }
            }
        }
        Spacer(Modifier.size(0.dp))
    }
}
