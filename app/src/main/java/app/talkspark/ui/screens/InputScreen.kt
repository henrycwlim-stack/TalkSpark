package app.talkspark.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.data.Formality
import app.talkspark.data.Goal
import app.talkspark.data.Noise
import app.talkspark.data.Personality
import app.talkspark.data.Recipient
import app.talkspark.data.Setting
import app.talkspark.data.Situation
import app.talkspark.data.TimeAvailable
import app.talkspark.net.ContextBuilder
import app.talkspark.ui.ChoiceChips
import app.talkspark.ui.FieldLabel
import app.talkspark.ui.MainViewModel
import app.talkspark.ui.ScreenHeader
import app.talkspark.ui.SectionCard
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun InputScreen(vm: MainViewModel, onOpenSettings: () -> Unit, onOpenHistory: () -> Unit = {}) {
    val input by vm.input.collectAsStateWithLifecycle()
    val people by vm.people.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()

    var editing by remember { mutableStateOf<Recipient?>(null) }
    var pickerOpen by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted -> if (granted.values.any { it }) vm.useDeviceLocation() }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
    ) {
        ScreenHeader("TalkSpark", "Small talk that fits the moment") {
            IconButton(onClick = onOpenHistory) { Icon(Icons.Filled.History, "History & saved lines") }
            IconButton(onClick = { vm.resetInput() }) { Icon(Icons.Filled.RestartAlt, "Start over") }
        }

        // ---------------- Quick describe
        SectionCard("Describe the moment", Icons.Filled.AutoAwesome) {
            OutlinedTextField(
                value = input.description,
                onValueChange = { v -> vm.updateInput { it.copy(description = v) } },
                placeholder = { Text("e.g. In the lift with my new VP right after the town hall") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "Optional. Fill in as much or as little below as you like.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        // ---------------- Situation
        SectionCard("Situation", Icons.Filled.Flag) {
            ChoiceChips(Situation.entries, input.situation, { "${it.emoji} ${it.label}" }) { s ->
                vm.updateInput { it.copy(situation = s) }
            }
        }

        // ---------------- Environment
        SectionCard("Environment", Icons.Filled.Park) {
            OutlinedTextField(
                value = input.venue,
                onValueChange = { v -> vm.updateInput { it.copy(venue = v) } },
                label = { Text("Venue / place (optional)") },
                placeholder = { Text("e.g. Marina Bay Sands, office pantry, Starbucks") },
                leadingIcon = { Icon(Icons.Filled.Place, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = input.city,
                onValueChange = { v -> vm.updateInput { it.copy(city = v, geo = null) } },
                label = { Text("City") },
                placeholder = { Text(settings.defaultCity.ifBlank { "e.g. Singapore" }) },
                singleLine = true,
                trailingIcon = {
                    if (ui.locating) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        IconButton(onClick = {
                            if (vm.hasLocationPermission()) vm.useDeviceLocation()
                            else permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION))
                        }) { Icon(Icons.Filled.MyLocation, "Use my location") }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            FieldLabel("Setting")
            ChoiceChips(Setting.entries, input.setting, { it.label }) { v -> vm.updateInput { it.copy(setting = v) } }
            FieldLabel("Formality")
            ChoiceChips(Formality.entries, input.formality, { it.label }) { v -> vm.updateInput { it.copy(formality = v) } }
            FieldLabel("Noise level")
            ChoiceChips(Noise.entries, input.noise, { it.label }) { v -> vm.updateInput { it.copy(noise = v) } }
        }

        // ---------------- Timing
        SectionCard("Timing", Icons.Filled.Schedule) {
            val now = remember { ZonedDateTime.now() }
            Text(
                "Now: ${now.format(DateTimeFormatter.ofPattern("EEEE d MMM, h:mm a", Locale.ENGLISH))} · " +
                    ContextBuilder.dayPart(now.hour).label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                "Weather, upcoming holidays and today's headlines are pulled automatically when you tap Spark.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FieldLabel("Time you have to talk")
            ChoiceChips(TimeAvailable.entries, input.timeAvailable, { it.label }) { v ->
                vm.updateInput { it.copy(timeAvailable = v) }
            }
        }

        // ---------------- Recipients
        SectionCard("Who you're talking to", Icons.Filled.Groups) {
            if (input.recipients.isEmpty()) {
                Text(
                    "No one added — suggestions will suit a friendly stranger. Add details for sharper, personal openers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            input.recipients.forEach { r ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                            Text(r.displayName, fontWeight = FontWeight.SemiBold)
                            val details = listOfNotNull(
                                r.relationship.label.takeIf { r.name.isNotBlank() },
                                r.role.ifBlank { null },
                                r.interests.takeIf { it.isNotEmpty() }?.joinToString(),
                                r.personality.takeIf { it != Personality.UNKNOWN }?.label
                            ).joinToString(" · ")
                            if (details.isNotBlank()) {
                                Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { editing = r }) { Icon(Icons.Filled.Edit, "Edit") }
                        IconButton(onClick = { vm.removeRecipient(r.id) }) { Icon(Icons.Filled.Close, "Remove") }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                OutlinedButton(onClick = { editing = Recipient() }) {
                    Icon(Icons.Filled.PersonAdd, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add person")
                }
                if (people.isNotEmpty()) {
                    Column {
                        OutlinedButton(onClick = { pickerOpen = true }) {
                            Icon(Icons.Filled.Bookmarks, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("From saved")
                        }
                        DropdownMenu(expanded = pickerOpen, onDismissRequest = { pickerOpen = false }) {
                            people.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("${p.displayName} · ${p.relationship.label}") },
                                    onClick = { vm.upsertRecipient(p); pickerOpen = false }
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---------------- Goal
        SectionCard("Your goal", Icons.Filled.Flag) {
            ChoiceChips(Goal.entries, input.goal, { it.label }) { v -> vm.updateInput { it.copy(goal = v) } }
        }

        // ---------------- Go
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Button(
                onClick = { vm.generate() },
                enabled = !ui.loading,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Icon(Icons.Filled.AutoAwesome, null)
                Spacer(Modifier.width(8.dp))
                Text("Spark conversation", style = MaterialTheme.typography.titleMedium)
            }
            val aiOrder = settings.aiOrder()
            val aiReady = aiOrder.isNotEmpty()
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                Text(
                    if (aiReady) "Using ${aiOrder.first().label} + live web search for hot topics" +
                        (if (aiOrder.size > 1) " (${aiOrder[1].label} as backup)" else "")
                    else "Using the offline engine + live headlines",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (!aiReady) TextButton(onClick = onOpenSettings) { Text("Add AI") }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    editing?.let { r ->
        RecipientEditor(
            initial = r,
            onDismiss = { editing = null },
            onSave = { updated, save ->
                vm.upsertRecipient(updated)
                if (save) vm.savePerson(updated)
                editing = null
            }
        )
    }
}
