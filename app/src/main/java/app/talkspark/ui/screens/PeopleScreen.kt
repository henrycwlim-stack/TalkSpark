package app.talkspark.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.data.Gender
import app.talkspark.data.Recipient
import app.talkspark.data.Religion
import app.talkspark.ui.MainViewModel
import app.talkspark.ui.ScreenHeader

@Composable
fun PeopleScreen(vm: MainViewModel, onTalkTo: () -> Unit) {
    val people by vm.people.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Recipient?>(null) }
    var confirmDelete by remember { mutableStateOf<Recipient?>(null) }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader("People", "Remember who's who — and what you talked about") {
                IconButton(onClick = { editing = Recipient(saved = true) }) { Icon(Icons.Filled.PersonAdd, "Add person") }
            }
        }
        if (people.isEmpty()) item {
            Text(
                "No saved people yet. Add colleagues, clients, in-laws or neighbours with their interests and notes, " +
                    "and TalkSpark will tailor openers — and remind you to follow up on what you discussed last time.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
        }
        items(people, key = { it.id }) { p ->
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                listOfNotNull(p.relationship.label, p.role.ifBlank { null }).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editing = p }) { Icon(Icons.Filled.Edit, "Edit") }
                        IconButton(onClick = { confirmDelete = p }) { Icon(Icons.Filled.Delete, "Delete") }
                    }
                    val background = listOfNotNull(
                        p.gender.takeIf { it != Gender.UNKNOWN }?.label,
                        p.ethnicity.ifBlank { null },
                        p.religion.takeIf { it != Religion.UNKNOWN }?.label
                    ).joinToString(" · ")
                    if (background.isNotBlank()) Text(background, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (p.interests.isNotEmpty()) Text("Into: ${p.interests.joinToString()}", style = MaterialTheme.typography.bodyMedium)
                    if (p.lastTopics.isNotEmpty()) Text("Last talked about: ${p.lastTopics.joinToString()}", style = MaterialTheme.typography.bodyMedium)
                    if (p.notes.isNotBlank()) Text(p.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(onClick = { vm.upsertRecipient(p); onTalkTo() }) {
                            Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Talk to ${p.name.ifBlank { "them" }.substringBefore(' ')}")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    editing?.let { r ->
        RecipientEditor(
            initial = r,
            showSaveOption = false,
            onDismiss = { editing = null },
            onSave = { updated, _ -> vm.savePerson(updated); editing = null }
        )
    }

    confirmDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete ${p.displayName}?") },
            text = { Text("Their notes and conversation history will be removed from this device.") },
            confirmButton = { TextButton(onClick = { vm.deletePerson(p.id); confirmDelete = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } }
        )
    }
}
