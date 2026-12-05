package app.talkspark.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.ai.ProviderTestResult
import app.talkspark.data.AiProvider
import app.talkspark.data.ApiKind
import app.talkspark.data.AppSettings
import app.talkspark.social.Languages
import app.talkspark.ui.MainViewModel
import app.talkspark.ui.ScreenHeader
import app.talkspark.ui.SectionCard
import app.talkspark.ui.theme.Safe
import app.talkspark.ui.theme.Spark
import kotlin.math.roundToInt

/** Profile tab: who you are, your AI provider keys, language and app settings. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: MainViewModel) {
    val saved by vm.settings.collectAsStateWithLifecycle()
    val tests by vm.providerTests.collectAsStateWithLifecycle()
    var s by remember(saved) { mutableStateOf(saved) }
    val dirty = s != saved

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        ScreenHeader("Profile", if (s.displayName.isNotBlank()) "Hi, ${s.displayName}" else "You, your AI keys and preferences")

        // ---------------- you
        SectionCard("About you", Icons.Filled.AccountCircle) {
            OutlinedTextField(
                value = s.displayName, onValueChange = { s = s.copy(displayName = it) },
                label = { Text("Your name") }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = s.aboutMe, onValueChange = { s = s.copy(aboutMe = it) },
                label = { Text("About me (optional)") },
                placeholder = { Text("e.g. Internal auditor at a bank, into F1 and Chinese metaphysics, a bit introverted") },
                minLines = 2, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
            Text("Shared with your AI provider so suggestions and coaching fit you. Leave blank to keep it private.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp))
        }

        // ---------------- AI providers
        SectionCard("AI providers", Icons.Filled.Key) {
            val ready = AiProvider.entries.filter { s.isReady(it) }
            Text(
                "Add a key for any provider. Your preferred one is used first; others with keys are automatic backups. " +
                    "Claude and Gemini can search the web live; the others use the app's live headlines.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ToggleRow("Use AI when a key is set", s.useAi) { s = s.copy(useAi = it) }
            ToggleRow("Fall back to my other providers", s.fallbackToOthers) { s = s.copy(fallbackToOthers = it) }
            Text("Preferred", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AiProvider.entries.forEach { p ->
                    FilterChip(
                        selected = s.provider == p,
                        onClick = { s = s.copy(provider = p) },
                        label = { Text("${p.emoji} ${p.label.substringBefore(" (")}${if (p in ready) " ✓" else ""}") }
                    )
                }
            }
            if (s.useAi && !s.isReady(s.provider)) {
                Text(
                    if (ready.isEmpty()) "No provider is set up yet — add a key below."
                    else "${s.provider.label} has no key yet — ${ready.first().label} will be used.",
                    color = Spark, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            AiProvider.entries.forEach { p ->
                ProviderRow(
                    p = p, s = s,
                    preferred = s.provider == p,
                    test = tests[p], testing = tests.containsKey(p) && tests[p] == null,
                    onChange = { s = it },
                    onTest = { vm.testProvider(p, s) }
                )
            }
            Text("Claude web searches per spark: ${s.maxWebSearches}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
            Slider(
                value = s.maxWebSearches.toFloat(),
                onValueChange = { s = s.copy(maxWebSearches = it.roundToInt()) },
                valueRange = 1f..8f, steps = 6
            )
        }

        // ---------------- language
        SectionCard("Language", Icons.Filled.Translate) {
            Text(
                "Lessons, coaching, courses, suggestions and narration use this language (AI key needed for non-English). Menus stay in English.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                Languages.all.forEach { l ->
                    FilterChip(selected = s.contentLanguage == l.name, onClick = { s = s.copy(contentLanguage = l.name) }, label = { Text(l.label) })
                }
            }
        }

        // ---------------- live context
        SectionCard("Live context", Icons.Filled.Public) {
            ToggleRow("Pull live headlines (Google News RSS)", s.liveNews) { s = s.copy(liveNews = it) }
            ToggleRow("Show 'only if they raise it' topics", s.showCaution) { s = s.copy(showCaution = it) }
            OutlinedTextField(
                value = s.defaultCity, onValueChange = { s = s.copy(defaultCity = it) },
                label = { Text("Default city") }, placeholder = { Text("e.g. Singapore") }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = s.countryCode, onValueChange = { s = s.copy(countryCode = it.take(2).uppercase()) },
                label = { Text("Country code (for holidays & news)") }, placeholder = { Text("Auto — e.g. SG, US, GB, JP") },
                singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(Modifier.padding(16.dp)) {
            Button(onClick = { vm.saveSettings(s) }, enabled = dirty, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(if (dirty) "Save profile" else "All changes saved")
            }
        }

        SectionCard("Privacy & sources", Icons.Filled.Info) {
            Text(
                "• Your profile, people, history and API keys are stored only in this app's private storage on this phone.\n" +
                    "• With AI on, what you type for a feature (situation, people, topics, scripts, questions) is sent to the provider that answers it.\n" +
                    "• Gender, ethnicity and religion are optional and used only for pronouns, festival greetings and etiquette.\n" +
                    "• Learn and Grow progress, challenges, drills and chats stay on this device.\n" +
                    "• Weather: Open-Meteo. Holidays: Nager.Date. Headlines: Google News RSS. None need an account.\n" +
                    "• Headlines are auto-screened: tragedy, crime and hard politics are never suggested as openers.",
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ProviderRow(
    p: AiProvider,
    s: AppSettings,
    preferred: Boolean,
    test: ProviderTestResult?,
    testing: Boolean,
    onChange: (AppSettings) -> Unit,
    onTest: () -> Unit
) {
    val cfg = s.config(p)
    val ready = s.isReady(p)
    var open by rememberSaveable(p.name) { mutableStateOf(preferred && !ready) }
    var showKey by rememberSaveable(p.name + "-show") { mutableStateOf(false) }
    val uri = LocalUriHandler.current

    Card(
        border = if (preferred) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth().clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
                Text(p.emoji, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.label + if (preferred) "  · preferred" else "", fontWeight = FontWeight.SemiBold)
                    Text(
                        when {
                            ready -> "✓ Key saved · ${cfg.model}" + if (p.liveSearch) " · 🔎 live web search" else ""
                            cfg.apiKey.isNotBlank() -> "Key set — add a model/base URL"
                            else -> "Not set up"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ready) Safe else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(if (open) "▲" else "▼", style = MaterialTheme.typography.labelLarge)
            }
            if (open) {
                OutlinedTextField(
                    value = cfg.apiKey,
                    onValueChange = { onChange(s.withConfig(cfg.copy(apiKey = it.trim()))) },
                    label = { Text("${p.label} API key") }, placeholder = { Text(p.keyHint) }, singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Show key")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                OutlinedTextField(
                    value = cfg.model,
                    onValueChange = { onChange(s.withConfig(cfg.copy(model = it.trim()))) },
                    label = { Text("Model") },
                    placeholder = { Text(p.defaultModel.ifBlank { "e.g. llama-4-70b" }) },
                    singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
                if (p.kind == ApiKind.OPENAI_COMPATIBLE) {
                    OutlinedTextField(
                        value = cfg.baseUrl,
                        onValueChange = { onChange(s.withConfig(cfg.copy(baseUrl = it.trim()))) },
                        label = { Text("Base URL") },
                        placeholder = { Text(p.defaultBaseUrl.ifBlank { "https://your-endpoint/v1" }) },
                        singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    )
                }
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onTest, enabled = cfg.apiKey.isNotBlank() && !testing) { Text("Test connection") }
                    if (p.keyUrl.isNotBlank()) TextButton(onClick = { runCatching { uri.openUri(p.keyUrl) } }) { Text("Get a key") }
                    if (cfg.apiKey.isNotBlank()) TextButton(onClick = { onChange(s.withConfig(cfg.copy(apiKey = ""))) }) { Text("Remove") }
                }
                when {
                    testing -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp); Text("  Testing…", style = MaterialTheme.typography.bodySmall)
                    }
                    test != null -> Text(
                        (if (test.ok) "✅ " else "❌ ") + test.message + " (${test.millis} ms)",
                        color = if (test.ok) Safe else Spark, style = MaterialTheme.typography.bodySmall
                    )
                }
                Text("Testing uses the values above — remember to Save profile.", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
