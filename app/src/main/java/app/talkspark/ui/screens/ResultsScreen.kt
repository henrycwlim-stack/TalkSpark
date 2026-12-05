package app.talkspark.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.data.HotTopic
import app.talkspark.data.Safety
import app.talkspark.data.SessionInput
import app.talkspark.data.Suggestion
import app.talkspark.data.SuggestionResult
import app.talkspark.ui.MainViewModel
import app.talkspark.ui.SectionCard
import app.talkspark.ui.theme.Caution
import app.talkspark.ui.theme.Safe

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultsScreen(vm: MainViewModel, result: SuggestionResult, input: SessionInput?, onLearn: (String) -> Unit = {}) {
    BackHandler { vm.closeResult() }
    val favourites by vm.favourites.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var logOpen by remember { mutableStateOf(false) }

    val copy: (String) -> Unit = { text ->
        clipboard.setText(AnnotatedString(text))
        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.closeResult() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Column(Modifier.weight(1f)) {
                    Text("${result.situation.emoji} ${result.situation.label}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(result.engine, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { vm.shuffle() }) { Icon(Icons.Filled.Shuffle, "Shuffle lines") }
                IconButton(onClick = { vm.generate() }) { Icon(Icons.Filled.Refresh, "Refresh research") }
                IconButton(onClick = { logOpen = true }) { Icon(Icons.Filled.EditNote, "Log what you talked about") }
            }
        }
        item {
            FlowRow(
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                result.contextChips.forEach { chip ->
                    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(chip, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                }
            }
        }
        result.notice?.let { notice ->
            item {
                Card(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(notice, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (result.openers.isNotEmpty()) item {
            SectionCard("Openers", Icons.Filled.Forum) {
                LineList(result.openers, favourites, copy) { vm.toggleFavourite(it) }
            }
        }
        if (result.hotTopics.isNotEmpty()) item {
            SectionCard("Hot topics right now", Icons.Filled.Whatshot) {
                result.hotTopics.forEachIndexed { i, t ->
                    if (i > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    TopicRow(t, t.hook in favourites, copy, onLearn = { onLearn(t.title) }) { vm.toggleFavourite(t.hook) }
                }
            }
        }
        if (result.fromLearning.isNotEmpty()) item {
            SectionCard("From your learning", Icons.Filled.School) {
                LineList(result.fromLearning, favourites, copy) { vm.toggleFavourite(it) }
            }
        }
        if (result.followUps.isNotEmpty()) item {
            SectionCard("Keep it going", Icons.Filled.QuestionAnswer) {
                Text(
                    "Use these once they've answered — follow-ups are where rapport is built.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                LineList(result.followUps, favourites, copy) { vm.toggleFavourite(it) }
            }
        }
        if (result.exits.isNotEmpty()) item {
            SectionCard("Graceful exits", Icons.AutoMirrored.Filled.ExitToApp) {
                LineList(result.exits, favourites, copy) { vm.toggleFavourite(it) }
            }
        }
        if (result.avoid.isNotEmpty()) item {
            SectionCard("Steer clear of", Icons.Filled.Block) { Bullets(result.avoid) }
        }
        if (result.tips.isNotEmpty()) item {
            SectionCard("Delivery tips", Icons.Filled.Lightbulb) { Bullets(result.tips) }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (logOpen) {
        LogDialog(
            input = input,
            onDismiss = { logOpen = false },
            onSave = { ids, topics -> vm.logConversation(ids, topics); logOpen = false }
        )
    }
}

@Composable
private fun LineList(
    lines: List<Suggestion>,
    favourites: List<String>,
    copy: (String) -> Unit,
    onFav: (String) -> Unit
) {
    lines.forEachIndexed { i, s ->
        if (i > 0) HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                Text(s.text, style = MaterialTheme.typography.bodyLarge)
                s.why?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = { copy(s.text) }) { Icon(Icons.Filled.ContentCopy, "Copy", Modifier.size(20.dp)) }
            IconButton(onClick = { onFav(s.text) }) {
                val fav = s.text in favourites
                Icon(if (fav) Icons.Filled.Star else Icons.Filled.StarBorder, "Save line", tint = if (fav) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TopicRow(t: HotTopic, fav: Boolean, copy: (String) -> Unit, onLearn: () -> Unit, onFav: () -> Unit) {
    val uri = LocalUriHandler.current
    Column {
        Row(verticalAlignment = Alignment.Top) {
            Text(t.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (t.safety == Safety.CAUTION) {
                Surface(shape = MaterialTheme.shapes.extraSmall, color = Caution.copy(alpha = 0.18f), modifier = Modifier.padding(start = 6.dp)) {
                    Text("Only if they raise it", color = Caution, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
            } else {
                Surface(shape = MaterialTheme.shapes.extraSmall, color = Safe.copy(alpha = 0.15f), modifier = Modifier.padding(start = 6.dp)) {
                    Text("Safe", color = Safe, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
            }
        }
        if (t.summary.isNotBlank()) {
            Text(t.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        }
        if (t.hook.isNotBlank()) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            ) {
                Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("“${t.hook}”", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
                    IconButton(onClick = { copy(t.hook) }) { Icon(Icons.Filled.ContentCopy, "Copy", Modifier.size(18.dp)) }
                    IconButton(onClick = onFav) {
                        Icon(if (fav) Icons.Filled.Star else Icons.Filled.StarBorder, "Save line", Modifier.size(20.dp),
                            tint = if (fav) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t.source, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                if (t.category != "WEATHER") {
                    TextButton(onClick = onLearn) {
                        Icon(Icons.Filled.School, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Learn this")
                    }
                }
                if (t.url.startsWith("http")) {
                    TextButton(onClick = { runCatching { uri.openUri(t.url) } }) {
                        Text("Read")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(16.dp))
                    }
                }
        }
    }
}

@Composable
private fun Bullets(items: List<String>) {
    items.forEach {
        Row(Modifier.padding(vertical = 3.dp)) {
            Text("•  ", style = MaterialTheme.typography.bodyMedium)
            Text(it, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun LogDialog(input: SessionInput?, onDismiss: () -> Unit, onSave: (Set<String>, List<String>) -> Unit) {
    val people = input?.recipients.orEmpty()
    var topics by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(people.map { it.id }.toSet()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("What did you talk about?") },
        text = {
            Column {
                if (people.isEmpty()) {
                    Text("Add the person under \"Who you're talking to\" first, so TalkSpark can remember this for them.")
                } else {
                    OutlinedTextField(
                        value = topics, onValueChange = { topics = it },
                        label = { Text("Topics (comma separated)") },
                        placeholder = { Text("e.g. trip to Hokkaido, new puppy") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    people.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = p.id in selected,
                                onCheckedChange = { on -> selected = if (on) selected + p.id else selected - p.id }
                            )
                            Text(p.displayName)
                        }
                    }
                    Text(
                        "Next time, you'll get a callback opener like “How did … go?”. People are saved to the People tab.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = people.isNotEmpty() && topics.isNotBlank() && selected.isNotEmpty(),
                onClick = { onSave(selected, topics.split(',', ';')) }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
