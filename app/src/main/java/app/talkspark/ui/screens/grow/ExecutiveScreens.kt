package app.talkspark.ui.screens.grow

import android.widget.Toast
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.social.Curriculum
import app.talkspark.social.ExecLanguage
import app.talkspark.social.Framework
import app.talkspark.social.Frameworks
import app.talkspark.social.Impromptu
import app.talkspark.social.ScriptContext
import app.talkspark.social.ScriptEdit
import app.talkspark.social.ScriptLength
import app.talkspark.social.ScriptMetrics
import app.talkspark.social.ShiftCategory
import app.talkspark.social.Track
import app.talkspark.ui.GrowScreen
import app.talkspark.ui.SocialViewModel
import app.talkspark.ui.theme.Caution
import app.talkspark.ui.theme.Safe
import app.talkspark.ui.theme.Spark
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

// =============================================================================== hub

@Composable
fun ExecHomeScreen(vm: SocialViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BackHeader("🎩 Executive Presence", "High-impact communication with gravitas") { vm.go(GrowScreen.Home) }
        Text(
            "Research on executive presence (Hewlett, 2014) found senior leaders weight gravitas — confidence, decisiveness, " +
                "composure — most heavily, with communication close behind. These tools train both.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HubTile("✍️", "Script Studio", "AI rewrite", Modifier.weight(1f)) { vm.openScript(null); vm.go(GrowScreen.ExecStudio) }
            HubTile("🔍", "Wording check", "Gravitas swaps", Modifier.weight(1f)) { vm.go(GrowScreen.ExecLanguage) }
            HubTile("⚡", "Impromptu", "PREP practice", Modifier.weight(1f)) { vm.newImpromptu(); vm.go(GrowScreen.ExecImpromptu) }
        }

        Card(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { vm.go(GrowScreen.StoryHub) },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("📚", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Persuasive Storytelling", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Decision-driven framing: SCR · ABT · Data–Tension–Insight. Story builder, 4 drills, pacing lab, weekly routine.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        SectionTitle("Frameworks")
        Frameworks.all.filter { it.id !in StoryFrameworkIds }.forEach { f -> FrameworkCard(f) { vm.newImpromptu(f.id); vm.go(GrowScreen.ExecImpromptu) } }

        SectionTitle("Story lessons")
        Curriculum.byTrack(Track.EXECUTIVE).filter { it.id !in StoryLessonIds }.forEach { l ->
            val done = l.id in state.completed
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp).clickable { vm.openLesson(l.id) }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (done) "✅" else "📖")
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text((vm.lesson(l.id) ?: l).title, fontWeight = FontWeight.SemiBold)
                        Text(l.study, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        SectionTitle("Speaking drills")
        Curriculum.drills.filter { it.track == Track.EXECUTIVE && !it.id.startsWith("dr-st-") }.forEach { d ->
            val best = state.drills.filter { it.drillId == d.id }.maxOfOrNull { it.feedback.score }
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp).clickable { vm.go(GrowScreen.Drill(d.id)) }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🎙️ ${d.title}", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    best?.let { Text("best $it", style = MaterialTheme.typography.labelMedium) }
                }
            }
        }

        SectionTitle("Scenario")
        Curriculum.scenarios.filter { it.track == Track.EXECUTIVE }.forEach { sc ->
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp).clickable { vm.startScenario(sc.id) }) {
                Column(Modifier.padding(14.dp)) {
                    Text("🎭 ${sc.title}", fontWeight = FontWeight.SemiBold)
                    Text(sc.setup, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
internal fun FrameworkCard(f: Framework, practiseLabel: String = "Practise with a live question", onPractise: () -> Unit) {
    var open by rememberSaveable(f.id) { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable { open = !open }) {
        Column(Modifier.padding(14.dp)) {
            Text("${f.emoji} ${f.name}", fontWeight = FontWeight.SemiBold)
            Text(f.whenToUse, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (open) {
                Spacer(Modifier.height(8.dp))
                f.steps.forEachIndexed { i, (label, template) ->
                    Text("${i + 1}. $label", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    Text(template, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 16.dp, bottom = 4.dp))
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.padding(top = 6.dp)) {
                    Text("“${f.example}”", fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                }
                Text("⚠️ ${f.watchOut}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                FilledTonalButton(onClick = onPractise, modifier = Modifier.padding(top = 6.dp)) { Text(practiseLabel) }
            } else {
                Text("Tap to see the template", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

// =============================================================================== wording check

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExecLanguageScreen(vm: SocialViewModel) {
    var text by rememberSaveable { mutableStateOf("") }
    val metrics = remember(text) { if (text.isBlank()) null else ExecLanguage.analyze(text) }
    var openCategory by rememberSaveable { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        BackHeader("🔍 Language that signals gravitas", "Paste or type anything you're about to say or send") { vm.go(GrowScreen.Exec) }
        Column(Modifier.padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                placeholder = { Text("e.g. Sorry to bother you, I just think maybe we should circle back on the budget?") },
                minLines = 4, modifier = Modifier.fillMaxWidth()
            )
            metrics?.let { m ->
                MetricsRow(m)
                Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text(highlighted(text, m), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(14.dp))
                }
                if (m.findings.isEmpty()) {
                    Text("✅ No weak language found. Check it opens with your bottom line.", color = Safe, modifier = Modifier.padding(top = 8.dp))
                }
                m.findings.forEach { f ->
                    Row(Modifier.padding(top = 8.dp)) {
                        Text("“${f.matched}”", fontWeight = FontWeight.SemiBold, color = categoryColor(f.shift.category), modifier = Modifier.width(120.dp))
                        Column {
                            Text("${f.shift.category.label}: ${f.shift.suggestion}", style = MaterialTheme.typography.bodyMedium)
                            Text("${f.shift.weak} → ${f.shift.strong}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                    OutlinedButton(onClick = { text = ExecLanguage.quickCleanUp(text) }) { Text("Quick fix") }
                    Button(onClick = { vm.openScript(null); vm.go(GrowScreen.ExecStudio) }) { Text("Full rewrite in Studio") }
                }
            }

            SectionTitle("Phrase swaps")
            Text("Small words carry status. Tap a category to see weak → strong swaps.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                ShiftCategory.entries.forEach { c ->
                    FilterChip(selected = openCategory == c.name, onClick = { openCategory = if (openCategory == c.name) null else c.name }, label = { Text(c.label) })
                }
            }
            openCategory?.let { name ->
                val cat = ShiftCategory.valueOf(name)
                Text(cat.why, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 6.dp))
                ExecLanguage.SHIFTS.filter { it.category == cat }.distinctBy { it.weak }.forEach { s ->
                    Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text(s.weak, style = MaterialTheme.typography.bodyMedium, textDecoration = TextDecoration.LineThrough, color = Spark)
                            Text(s.strong, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Safe)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun categoryColor(c: ShiftCategory): Color = when (c) {
    ShiftCategory.JARGON, ShiftCategory.PASSIVE -> Caution
    ShiftCategory.INTENSIFIER, ShiftCategory.FILLER -> Color(0xFF7E57C2)
    else -> Spark
}

private fun highlighted(text: String, m: ScriptMetrics): AnnotatedString = buildAnnotatedString {
    var i = 0
    m.findings.sortedBy { it.start }.forEach { f ->
        if (f.start < i || f.end > text.length) return@forEach
        append(text.substring(i, f.start))
        withStyle(SpanStyle(background = categoryColor(f.shift.category).copy(alpha = 0.22f), fontWeight = FontWeight.SemiBold)) {
            append(text.substring(f.start, f.end))
        }
        i = f.end
    }
    if (i < text.length) append(text.substring(i))
}

@Composable
private fun MetricsRow(m: ScriptMetrics, label: String = "") {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Metric("Gravitas", "${m.gravitas}", m.gravitas >= 75, Modifier.weight(1f))
        Metric("Plain English", "${m.plainEnglish}", m.plainEnglish >= 75, Modifier.weight(1f))
        Metric("BLUF", if (m.blufFirst) "✓" else "✗", m.blufFirst, Modifier.weight(1f))
        Metric("Spoken", "${m.speakingSeconds}s", true, Modifier.weight(1f))
    }
    if (label.isNotBlank()) Text(label, style = MaterialTheme.typography.labelSmall)
}

@Composable
private fun Metric(name: String, value: String, good: Boolean, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = (if (good) Safe else Spark).copy(alpha = 0.12f))) {
        Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (good) Safe else Spark)
            Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

// =============================================================================== script studio

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScriptStudioScreen(vm: SocialViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    var text by rememberSaveable { mutableStateOf("") }
    var audience by rememberSaveable { mutableStateOf("") }
    var context by rememberSaveable { mutableStateOf(ScriptContext.BOARD) }
    var length by rememberSaveable { mutableStateOf(ScriptLength.KEEP) }
    val before = remember(text) { if (text.isBlank()) null else ExecLanguage.analyze(text) }
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        BackHeader("✍️ Script Studio", "Natural, plain-English, high-gravitas scripts") { vm.go(GrowScreen.Exec) }
        val result = ui.script
        if (result != null) {
            ScriptResult(vm, result)
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { text = result.script; vm.openScript(null) }) { Text("Edit this version") }
                Button(onClick = { text = ""; vm.openScript(null) }) { Text("New script") }
            }
        } else {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text("Context", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScriptContext.entries.forEach { c -> FilterChip(selected = context == c, onClick = { context = c }, label = { Text(c.label) }) }
                }
                OutlinedTextField(
                    value = audience, onValueChange = { audience = it },
                    label = { Text("Audience (optional)") }, placeholder = { Text("e.g. Board risk committee, sceptical about timelines") },
                    singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
                Text("Length", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScriptLength.entries.forEach { l -> FilterChip(selected = length == l, onClick = { length = l }, label = { Text(l.label) }) }
                }
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    label = { Text("Your script, talking points or email") },
                    minLines = 8, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                before?.let { MetricsRow(it, "Current draft · ${it.findings.size} wording issue${if (it.findings.size == 1) "" else "s"}") }
                Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.editScript(text, context, audience, length, useAi = true) }, enabled = text.isNotBlank() && vm.aiAvailable) {
                        Text("✨ Edit with AI")
                    }
                    OutlinedButton(onClick = { vm.editScript(text, context, audience, length, useAi = false) }, enabled = text.isNotBlank()) {
                        Text("Quick clean-up")
                    }
                }
                if (!vm.aiAvailable) Text("Add an AI key in Profile for the full AI executive rewrite.", style = MaterialTheme.typography.bodySmall)
                Text("The editor never invents facts — where evidence would help, it adds a placeholder like [ADD: figure].",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (state.scripts.isNotEmpty()) {
                SectionTitle("Recent scripts")
                state.scripts.take(10).forEach { s ->
                    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp).clickable { vm.openScript(s) }) {
                        Row(Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                                Text(s.headline.ifBlank { s.context.label }, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("${s.context.label} · ${fmt.format(Date(s.createdAt))}", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { vm.deleteScript(s.id) }) { Icon(Icons.Filled.Delete, "Delete") }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ScriptResult(vm: SocialViewModel, r: ScriptEdit) {
    val clipboard = LocalClipboardManager.current
    val ctx = LocalContext.current
    val narr by vm.narrator.state.collectAsStateWithLifecycle()
    val before = remember(r.id) { ExecLanguage.analyze(r.original) }
    val after = remember(r.id) { ExecLanguage.analyze(r.script) }

    Column(Modifier.padding(horizontal = 16.dp)) {
        Text(r.engine, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (r.headline.isNotBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text("🎯 Bottom line", fontWeight = FontWeight.Bold)
                    Text(r.headline, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        Text("Before → after", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 10.dp))
        Text(
            "Gravitas ${before.gravitas} → ${after.gravitas} · Plain English ${before.plainEnglish} → ${after.plainEnglish} · " +
                "BLUF ${if (before.blufFirst) "✓" else "✗"} → ${if (after.blufFirst) "✓" else "✗"} · ${before.speakingSeconds}s → ${after.speakingSeconds}s",
            style = MaterialTheme.typography.bodyMedium
        )

        Card(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Your script", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { if (narr.playing) vm.narrator.pause() else vm.rehearse(r.script) }) {
                        Icon(if (narr.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Rehearse aloud")
                    }
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(r.script)); Toast.makeText(ctx, "Copied", Toast.LENGTH_SHORT).show()
                    }) { Icon(Icons.Filled.ContentCopy, "Copy") }
                }
                Text(r.script, style = MaterialTheme.typography.bodyLarge)
            }
        }

        if (r.changes.isNotEmpty()) {
            SectionTitle("Key changes")
            r.changes.forEach { c ->
                Column(Modifier.padding(vertical = 4.dp)) {
                    if (c.before.isNotBlank()) Text(c.before, textDecoration = TextDecoration.LineThrough, color = Spark, style = MaterialTheme.typography.bodyMedium)
                    if (c.after.isNotBlank()) Text(c.after, color = Safe, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    if (c.why.isNotBlank()) Text(c.why, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider()
            }
        }
        if (r.questions.isNotEmpty()) {
            SectionTitle("Tough questions to prepare (PREP answers)")
            r.questions.forEach { q ->
                Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("❓ ${q.question}", fontWeight = FontWeight.SemiBold)
                        Text(q.answer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        if (r.delivery.isNotEmpty()) {
            SectionTitle("Delivery")
            r.delivery.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp)) }
        }
    }
}

// =============================================================================== impromptu practice

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImpromptuScreen(vm: SocialViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { if (vm.ui.value.impromptu == null) vm.newImpromptu() }
    val q = ui.impromptu ?: return
    val drill = remember(q) { Impromptu.asDrill(q) }
    val fw = Frameworks.all.firstOrNull { it.id == q.framework }
    var answer by rememberSaveable(q.text) { mutableStateOf("") }
    var countdown by rememberSaveable(q.text) { mutableIntStateOf(-1) }
    var showTemplate by rememberSaveable(q.text) { mutableStateOf(false) }
    val speak = rememberSpeechInput(vm.locale, q.text) { t -> answer = t; vm.submitDrill(drill, t) }

    LaunchedEffect(countdown) {
        if (countdown > 0) { delay(1000); countdown -= 1 }
        else if (countdown == 0) { countdown = -1; speak() }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        BackHeader("⚡ Impromptu practice", "Think for 10 seconds, then answer out loud") { vm.go(GrowScreen.Exec) }
        Column(Modifier.padding(horizontal = 16.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = false, onClick = { vm.newImpromptu() }, label = { Text("🎲 Any") })
                Frameworks.all.forEach { f ->
                    FilterChip(selected = f.id == q.framework, onClick = { vm.newImpromptu(f.id) }, label = { Text(f.emoji + " " + f.name.substringBefore(" (")) })
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("Use: ${fw?.name ?: "PREP"}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(q.text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
            }
            TextButton(onClick = { showTemplate = !showTemplate }) { Text(if (showTemplate) "Hide template" else "Show template") }
            if (showTemplate && fw != null) {
                fw.steps.forEach { (label, t) -> Text("• $label — $t", style = MaterialTheme.typography.bodySmall) }
            }
            if (countdown > 0) {
                Text("Think… $countdown", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(vertical = 12.dp))
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                    Button(onClick = { countdown = 10 }) { Icon(Icons.Filled.Mic, null, Modifier.size(18.dp)); Text("  10s to think, then speak") }
                    OutlinedButton(onClick = { speak() }) { Text("Speak now") }
                }
            }
            OutlinedTextField(value = answer, onValueChange = { answer = it }, label = { Text("…or type your answer") },
                minLines = 3, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                FilledTonalButton(onClick = { vm.submitDrill(drill, answer) }, enabled = answer.isNotBlank()) { Text("Score my answer") }
                TextButton(onClick = { vm.newImpromptu(q.framework) }) { Text("Next question") }
            }
            ui.lastDrill?.takeIf { it.drillId == drill.id }?.let { r ->
                DrillFeedbackCard(r, ui.drillAiLoading)
                val m = remember(r.transcript) { ExecLanguage.analyze(r.transcript) }
                MetricsRow(m, "Gravitas & clarity of your spoken answer")
                if (m.findings.isNotEmpty()) {
                    Text("Wording to tighten: " + m.findings.joinToString { "“${it.matched}”" }, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// =============================================================================== shared bits

@Composable
internal fun SectionTitle(t: String) {
    Text(t, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 6.dp))
}

@Composable
internal fun HubTile(emoji: String, title: String, sub: String, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier.clickable { onClick() }) {
        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, style = MaterialTheme.typography.headlineSmall)
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
