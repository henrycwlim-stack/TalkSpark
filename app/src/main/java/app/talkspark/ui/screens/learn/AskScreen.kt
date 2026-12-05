package app.talkspark.ui.screens.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.ai.Turn
import app.talkspark.learn.Course
import app.talkspark.ui.LearnScreen
import app.talkspark.ui.LearnViewModel

@Composable
fun AskScreen(vm: LearnViewModel, course: Course) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var q by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    LaunchedEffect(course.chat.size, ui.asking) {
        val n = course.chat.size + (if (ui.asking) 1 else 0)
        if (n > 0) list.animateScrollToItem(n - 1)
    }
    val starters = listOf(
        "Explain it like I'm 12",
        "What's the latest on this?",
        "What's a common misconception?",
        "Give me a great question to ask an expert",
        "How would I bring this up naturally?"
    )
    fun send(text: String) { vm.ask(course.id, text); q = "" }

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.go(LearnScreen.Summary(course.id)) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Column {
                Text("Ask Spark", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Follow-up questions about ${course.title}", style = MaterialTheme.typography.bodySmall)
            }
        }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp), state = list) {
            if (course.chat.isEmpty()) item {
                Text("Ask anything — Spark knows this course and can search for what's new.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
            }
            items(course.chat) { m ->
                val mine = m.role == Turn.USER
                Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.padding(vertical = 4.dp).widthIn(max = 320.dp)
                    ) { Text(m.text, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium) }
                }
            }
            if (ui.asking) item {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("  Thinking…")
                }
            }
        }
        LazyRow(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(starters) { s -> AssistChip(onClick = { send(s) }, label = { Text(s) }) }
        }
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = q, onValueChange = { q = it },
                placeholder = { Text("Ask a follow-up…") },
                modifier = Modifier.weight(1f), maxLines = 4
            )
            IconButton(onClick = { send(q) }, enabled = q.isNotBlank() && !ui.asking) {
                Icon(Icons.AutoMirrored.Filled.Send, "Send")
            }
        }
    }
}
