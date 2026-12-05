package app.talkspark.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import app.talkspark.social.Languages
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.data.AiProvider
import app.talkspark.ui.ChoiceChips
import app.talkspark.ui.FieldLabel
import app.talkspark.ui.MainViewModel
import app.talkspark.ui.ScreenHeader
import app.talkspark.ui.SectionCard
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: MainViewModel) {
    val saved by vm.settings.collectAsStateWithLifecycle()
    var s by remember(saved) { mutableStateOf(saved) }
    var showKey by remember { mutableStateOf(false) }
    var showGeminiKey by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        ScreenHeader("Settings")

        SectionCard("AI research (optional)", Icons.Filled.Psychology) {
            Text(
                "Add a Claude or Gemini API key and TalkSpark asks the AI to search the web for what's genuinely topical " +
                    "right now for your place, date, situation and the person — then writes tailored lines. With both keys, " +
                    "the other provider is a backup. Without any, the offline engine + live headlines still work.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FieldLabel("Preferred AI")
            ChoiceChips(AiProvider.entries, s.provider, { it.label }) { s = s.copy(provider = it) }
            FieldLabel("Claude (Anthropic)")
            OutlinedTextField(
                value = s.apiKey,
                onValueChange = { s = s.copy(apiKey = it.trim()) },
                label = { Text("Claude API key") },
                placeholder = { Text("sk-ant-…") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Show key")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = s.model,
                onValueChange = { s = s.copy(model = it.trim()) },
                label = { Text("Claude model") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            FieldLabel("Gemini (Google)")
            OutlinedTextField(
                value = s.geminiApiKey,
                onValueChange = { s = s.copy(geminiApiKey = it.trim()) },
                label = { Text("Gemini API key") },
                placeholder = { Text("From Google AI Studio") },
                singleLine = true,
                visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                        Icon(if (showGeminiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Show key")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = s.geminiModel,
                onValueChange = { s = s.copy(geminiModel = it.trim()) },
                label = { Text("Gemini model") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            ToggleRow("Use AI when a key is set", s.useAi) { s = s.copy(useAi = it) }
            Text("Claude web searches per spark: ${s.maxWebSearches}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
            Slider(
                value = s.maxWebSearches.toFloat(),
                onValueChange = { s = s.copy(maxWebSearches = it.roundToInt()) },
                valueRange = 1f..8f,
                steps = 6
            )
            Text(
                "More searches = fresher, more specific topics, but slower and higher API cost. Gemini decides its own Google searches.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SectionCard("Language", Icons.Filled.Translate) {
            Text(
                "Lessons, coaching, courses, suggestions and narration use this language (AI key needed for non-English). " +
                    "Menus stay in English.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                Languages.all.forEach { l ->
                    FilterChip(selected = s.contentLanguage == l.name, onClick = { s = s.copy(contentLanguage = l.name) }, label = { Text(l.label) })
                }
            }
        }

        SectionCard("Live context", Icons.Filled.Public) {
            ToggleRow("Pull live headlines (Google News RSS)", s.liveNews) { s = s.copy(liveNews = it) }
            ToggleRow("Show 'only if they raise it' topics", s.showCaution) { s = s.copy(showCaution = it) }
            OutlinedTextField(
                value = s.defaultCity,
                onValueChange = { s = s.copy(defaultCity = it) },
                label = { Text("Default city") },
                placeholder = { Text("e.g. Singapore") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = s.countryCode,
                onValueChange = { s = s.copy(countryCode = it.take(2).uppercase()) },
                label = { Text("Country code (for holidays & news)") },
                placeholder = { Text("Auto — e.g. SG, US, GB, JP") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(Modifier.padding(16.dp)) {
            Button(onClick = { vm.saveSettings(s) }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Save settings") }
        }

        SectionCard("Privacy & sources", Icons.Filled.Info) {
            Text(
                "• People, history and your API key are stored only in this app's private storage.\n" +
                    "• Gender, ethnicity and religion are optional and used only for pronouns, festival greetings and etiquette.\n" +
                    "• Learn: courses, progress and XP stay on this device; topics you study are sent to your AI provider (or Wikipedia without a key).\n" +
                    "• Grow: lesson progress, challenges, drills and coach chats stay on this device; drill text and coach questions go to your AI provider.\n" +
                    "• Weather: Open-Meteo. Holidays: Nager.Date. Headlines: Google News RSS. None need an account.\n" +
                    "• With AI on, your situation and recipient details are sent to the AI provider you chose (Anthropic or Google).\n" +
                    "• Headlines are auto-screened: tragedy, crime and hard politics are never suggested as openers.",
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
