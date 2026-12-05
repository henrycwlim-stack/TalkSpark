package app.talkspark.ui.screens.learn

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.learn.Course
import app.talkspark.learn.InfographicRenderer
import app.talkspark.ui.LearnScreen
import app.talkspark.ui.LearnViewModel
import app.talkspark.ui.SectionCard
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.Link

@Composable
fun CourseSummaryScreen(vm: LearnViewModel, course: Course) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val uri = LocalUriHandler.current
    val bitmap = remember(course.id, course.summary) { InfographicRenderer.render(course) }

    fun copy(s: String) {
        clipboard.setText(AnnotatedString(s))
        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.go(LearnScreen.Home) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Column(Modifier.weight(1f)) {
                Text("${course.emoji} ${course.title}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(if (course.isComplete) "✓ Completed · ${course.correctFirstTry}/${course.lessons.size} right first time" else "Summary",
                    style = MaterialTheme.typography.bodySmall)
            }
        }

        // ---------------- infographic
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Summary infographic",
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(16.dp))
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { vm.saveInfographic(course.id) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Save")
            }
            OutlinedButton(
                onClick = {
                    val saved = ui.savedImage
                    if (saved == null) vm.saveInfographic(course.id)
                    else context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, saved)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }, "Share summary"))
                },
                modifier = Modifier.weight(1f)
            ) { Icon(Icons.Filled.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(if (ui.savedImage == null) "Save to share" else "Share") }
        }

        // ---------------- actions
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { vm.openPodcast(course.id) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Headphones, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Podcast")
            }
            FilledTonalButton(onClick = { vm.go(LearnScreen.Ask(course.id)) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.QuestionAnswer, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Ask")
            }
            FilledTonalButton(onClick = { vm.go(LearnScreen.Player(course.id)) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Replay, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Replay")
            }
        }

        // ---------------- small-talk payoff
        if (course.summary.talkingPoints.isNotEmpty()) {
            SectionCard("Bring it up in conversation", Icons.Filled.Forum) {
                course.summary.talkingPoints.forEach { tp -> CopyLine(tp) { copy(tp) } }
            }
        }
        if (course.summary.questionsToAsk.isNotEmpty()) {
            SectionCard("Questions to ask someone", Icons.AutoMirrored.Filled.Help) {
                course.summary.questionsToAsk.forEach { q -> CopyLine(q) { copy(q) } }
            }
        }
        if (course.sources.isNotEmpty()) {
            SectionCard("Sources", Icons.Filled.Link) {
                course.sources.take(8).forEach { s ->
                    TextButton(onClick = { runCatching { uri.openUri(s.url) } }) {
                        Text(s.title.ifBlank { s.url }, maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun CopyLine(text: String, onCopy: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(vertical = 4.dp))
        IconButton(onClick = onCopy) { Icon(Icons.Filled.ContentCopy, "Copy", Modifier.size(18.dp)) }
    }
}
