package app.talkspark.ui.screens.learn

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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.talkspark.learn.Course
import app.talkspark.ui.LearnScreen
import app.talkspark.ui.LearnViewModel

@Composable
fun CoursePlayerScreen(vm: LearnViewModel, course: Course) {
    val total = course.lessons.size
    var index by rememberSaveable(course.id) {
        mutableIntStateOf(if (course.isComplete) 0 else course.progress.coerceIn(0, (total - 1).coerceAtLeast(0)))
    }
    var testing by rememberSaveable(course.id, index) { mutableStateOf(false) }
    val scroll = rememberScrollState()
    LaunchedEffect(index, testing) { scroll.scrollTo(0) }

    val lesson = course.lessons.getOrNull(index) ?: return
    val last = index == total - 1

    fun advance() {
        if (last) vm.completeCourse(course.id) else { index += 1; testing = false }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.go(LearnScreen.Home) }) { Icon(Icons.Filled.Close, "Close") }
            LinearProgressIndicator(
                progress = { (index + if (testing) 0.5f else 0f) / total.coerceAtLeast(1) },
                modifier = Modifier.weight(1f).padding(end = 12.dp)
            )
            Text("${index + 1}/$total", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 8.dp))
        }
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(horizontal = 20.dp)) {
            if (index == 0 && !testing) {
                Text("${course.emoji} ${course.title}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (course.tagline.isNotBlank()) Text(course.tagline, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${course.depth.emoji} ${course.depth.label} · ~${course.minutes} min · ${course.engine}",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 8.dp))
            }
            Text("Lesson ${index + 1} · ~1 min", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 8.dp))
            Text(lesson.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            if (!testing) {
                Text(lesson.body, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.15f))
                Spacer(Modifier.height(20.dp))
            } else {
                val ch = lesson.challenge
                if (ch != null) {
                    ChallengeView(
                        challenge = ch,
                        onResolved = { correct, first -> vm.challengeAnswered(course.id, index, correct || !first, first && correct) },
                        onContinue = { advance() }
                    )
                }
                TextButton(onClick = { testing = false }) { Text("Re-read the lesson") }
            }
            Spacer(Modifier.height(24.dp))
        }
        if (!testing) {
            Column(Modifier.padding(16.dp)) {
                Button(
                    onClick = {
                        vm.lessonRead(course.id, index)
                        if (lesson.challenge != null) testing = true
                        else { vm.lessonDoneWithoutChallenge(course.id, index); advance() }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text(if (lesson.challenge != null) "Test yourself" else if (last) "Finish course" else "Next lesson") }
            }
        }
    }
}
