package app.talkspark.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.talkspark.data.AgeGroup
import app.talkspark.data.Gender
import app.talkspark.data.Religion
import app.talkspark.data.Personality
import app.talkspark.data.Recipient
import app.talkspark.data.Relationship
import app.talkspark.ui.ChoiceChips
import app.talkspark.ui.FieldLabel

@Composable
fun RecipientEditor(
    initial: Recipient,
    showSaveOption: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (Recipient, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var relationship by remember { mutableStateOf(initial.relationship) }
    var age by remember { mutableStateOf(initial.ageGroup) }
    var gender by remember { mutableStateOf(initial.gender) }
    var ethnicity by remember { mutableStateOf(initial.ethnicity) }
    var religion by remember { mutableStateOf(initial.religion) }
    var role by remember { mutableStateOf(initial.role) }
    var interests by remember { mutableStateOf(initial.interests.joinToString(", ")) }
    var culture by remember { mutableStateOf(initial.culture) }
    var personality by remember { mutableStateOf(initial.personality) }
    var notes by remember { mutableStateOf(initial.notes) }
    var lastTopics by remember { mutableStateOf(initial.lastTopics.joinToString(", ")) }
    var saveToPeople by remember { mutableStateOf(initial.saved) }

    fun split(s: String) = s.split(',', ';', '\n').map { it.trim() }.filter { it.isNotBlank() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.name.isBlank()) "Who are you talking to?" else "Edit ${initial.displayName}") },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Name — as you'd address them (optional)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )
                FieldLabel("Relationship")
                ChoiceChips(Relationship.entries, relationship, { it.label }) { relationship = it }
                FieldLabel("Age group")
                ChoiceChips(AgeGroup.entries, age, { it.label }) { age = it }
                FieldLabel("Gender")
                ChoiceChips(Gender.entries, gender, { it.label }) { gender = it }
                OutlinedTextField(
                    value = ethnicity, onValueChange = { ethnicity = it },
                    label = { Text("Race / ethnicity") },
                    placeholder = { Text("e.g. Chinese, Malay, Indian, Eurasian") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )
                FieldLabel("Religion")
                ChoiceChips(Religion.entries, religion, { it.label }) { religion = it }
                Text(
                    "Optional. Used only for pronouns, festival greetings and etiquette (fasting, food, alcohol) — never to guess interests.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = role, onValueChange = { role = it },
                    label = { Text("Role / industry") },
                    placeholder = { Text("e.g. Risk manager in banking") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = interests, onValueChange = { interests = it },
                    label = { Text("Interests (comma separated)") },
                    placeholder = { Text("e.g. F1, hiking, K-dramas, coffee") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = culture, onValueChange = { culture = it },
                    label = { Text("Cultural background / language") },
                    placeholder = { Text("Optional — helps with tone & what to avoid") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                FieldLabel("Personality")
                ChoiceChips(Personality.entries, personality, { it.label }) { personality = it }
                OutlinedTextField(
                    value = notes, onValueChange = { notes = it },
                    label = { Text("Notes") },
                    placeholder = { Text("e.g. Just back from Japan, new to the team") },
                    minLines = 2, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lastTopics, onValueChange = { lastTopics = it },
                    label = { Text("Talked about last time") },
                    placeholder = { Text("e.g. marathon training, kitchen renovation") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (showSaveOption) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = saveToPeople, onCheckedChange = { saveToPeople = it })
                        Text("Save to People for next time")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    initial.copy(
                        name = name.trim(),
                        relationship = relationship,
                        ageGroup = age,
                        gender = gender,
                        ethnicity = ethnicity.trim(),
                        religion = religion,
                        role = role.trim(),
                        interests = split(interests),
                        culture = culture.trim(),
                        personality = personality,
                        notes = notes.trim(),
                        lastTopics = split(lastTopics),
                        saved = initial.saved || saveToPeople
                    ),
                    saveToPeople
                )
            }) { Text("Done") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
