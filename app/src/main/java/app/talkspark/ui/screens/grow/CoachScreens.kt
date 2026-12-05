package app.talkspark.ui.screens.grow

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.ai.Turn
import app.talkspark.ui.GrowScreen
import app.talkspark.ui.SocialViewModel
import java.text.DateFormat
import java.util.Date

@Composable
fun CoachListScreen(vm: SocialViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    LazyColumn(Modifier.fillMaxSize()) {
        item { BackHeader("💡 Ask Coach", "Advice for your real social situations — with history") { vm.go(GrowScreen.Home) } }
        item {
            Button(onClick = { vm.newChat() }, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Icon(Icons.Filled.Add, null); Text("  New conversation")
            }
            if (!vm.aiAvailable) Text("Needs a Claude or Gemini key in Settings.", style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 20.dp))
        }
        items(state.chats, key = { it.id }) { c ->
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable { vm.go(GrowScreen.CoachThread(c.id)) }) {
                Row(Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                        Text(c.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${fmt.format(Date(c.updatedAt))} · ${c.messages.size} messages",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        c.messages.lastOrNull()?.let { Text(it.text, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    IconButton(onClick = { vm.deleteChat(c.id) }) { Icon(Icons.Filled.Delete, "Delete") }
                }
            }
        }
        item {
            Text("Coaching, not therapy. If you're struggling with anxiety or low mood, consider talking to a professional or someone you trust.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(20.dp))
        }
    }
}

@Composable
fun CoachChatScreen(vm: SocialViewModel, chatId: String) {
    val state by vm.state.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val chat = state.chats.firstOrNull { it.id == chatId }
    var q by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    val count = chat?.messages?.size ?: 0
    LaunchedEffect(count, ui.coachSending) {
        val n = count + if (ui.coachSending) 1 else 0
        if (n > 0) list.animateScrollToItem(n - 1)
    }
    val starters = listOf(
        "How do I start talking to a coworker I don't know?",
        "How do I leave a conversation without being rude?",
        "I get nervous at networking events — what should I do?",
        "Help me reply to a text that just says “k”",
        "How do I turn a work friend into a real friend?"
    )
    fun send(text: String) { vm.sendCoach(chatId, text); q = "" }

    Column(Modifier.fillMaxSize().imePadding()) {
        BackHeader("💡 ${chat?.title ?: "Coach"}", "Ask anything about a social situation") { vm.go(GrowScreen.Coach) }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp), state = list) {
            if (count == 0) item {
                Text("Describe the situation — who, where, what you want to happen. The more specific, the better the advice.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
            }
            items(chat?.messages.orEmpty()) { m ->
                val mine = m.role == Turn.USER
                Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.padding(vertical = 4.dp).widthIn(max = 320.dp)
                    ) { Text(m.text, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium) }
                }
            }
            if (ui.coachSending) item {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Text("  Thinking…")
                }
            }
        }
        if (count == 0) {
            LazyRow(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(starters) { s -> AssistChip(onClick = { send(s) }, label = { Text(s) }) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = q, onValueChange = { q = it }, placeholder = { Text("Ask the coach…") }, modifier = Modifier.weight(1f), maxLines = 4)
            IconButton(onClick = { send(q) }, enabled = q.isNotBlank() && !ui.coachSending) { Icon(Icons.AutoMirrored.Filled.Send, "Send") }
        }
        Spacer(Modifier.height(4.dp))
    }
}
