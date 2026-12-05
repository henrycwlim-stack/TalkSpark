package app.talkspark.ui.screens.grow

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.social.Curriculum
import app.talkspark.social.Ending
import app.talkspark.social.ExecLanguage
import app.talkspark.social.Frameworks
import app.talkspark.social.PacingReport
import app.talkspark.social.StakeType
import app.talkspark.social.StoryAnalyzer
import app.talkspark.social.StoryBuild
import app.talkspark.social.StoryProgram
import app.talkspark.social.StoryReport
import app.talkspark.social.VocalAnalyzer
import app.talkspark.ui.GrowScreen
import app.talkspark.ui.SocialViewModel
import app.talkspark.ui.theme.Caution
import app.talkspark.ui.theme.Safe
import app.talkspark.ui.theme.Spark
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

internal val StoryFrameworkIds = setOf("scr", "abt", "dti")
internal val StoryLessonIds = setOf("ex-scr", "ex-abt", "ex-dti", "ex-inaction")

// =============================================================================== hub

@Composable
fun StoryHubScreen(vm: SocialViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BackHeader("📚 Persuasive Storytelling", "Decision-driven strategic framing") { vm.go(GrowScreen.Exec) }
        Text(
            "Senior executives don't buy chronological accounts of how the work was done. They buy stories that diagnose an " +
                "urgent business tension, quantify the stakes and present a clear resolution.",
            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 20.dp)
        )
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HubTile("🏗️", "Story builder", "Deck → SCR/ABT", Modifier.weight(1f)) { vm.openStory(null); vm.go(GrowScreen.StoryBuilder) }
            HubTile("🎙️", "Pacing lab", "Pauses & pitch", Modifier.weight(1f)) { vm.go(GrowScreen.StoryPacing) }
            HubTile("🗓️", "15-min routine", "${state.routineStreak} wk streak", Modifier.weight(1f)) { vm.go(GrowScreen.StoryRoutine) }
        }

        SectionTitle("The three structures")
        Frameworks.all.filter { it.id in StoryFrameworkIds }.forEach { f ->
            val (label, target) = when (f.id) {
                "abt" -> "Practise an ABT sentence" to GrowScreen.Drill("dr-st-abt")
                "scr" -> "Practise a de-chronologised opening" to GrowScreen.Drill("dr-st-scr")
                else -> "Practise quantifying the stakes" to GrowScreen.StorySoWhat
            }
            FrameworkCard(f, label) { if (target == GrowScreen.StorySoWhat) vm.startLadder(); vm.go(target) }
        }

        SectionTitle("Four progressive drills")
        StoryProgram.stages.forEach { st ->
            val done = state.storyStages[st.id]
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable {
                when (st.id) {
                    "dechrono" -> vm.go(GrowScreen.StoryDechrono)
                    "oneslide" -> vm.go(GrowScreen.StoryOneSlide)
                    "stakes" -> { vm.startLadder(); vm.go(GrowScreen.StorySoWhat) }
                    else -> vm.go(GrowScreen.StoryPacing)
                }
            }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (done != null) "✅" else st.emoji, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${st.number}. ${st.title}", fontWeight = FontWeight.SemiBold)
                        Text(st.goal, style = MaterialTheme.typography.bodySmall)
                        done?.let {
                            Text("Last done ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it))}",
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        SectionTitle("The research")
        Curriculum.lessons.filter { it.id in StoryLessonIds }.forEach { l ->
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
        Curriculum.drills.filter { it.id.startsWith("dr-st-") }.forEach { d ->
            val best = state.drills.filter { it.drillId == d.id }.maxOfOrNull { it.feedback.score }
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp).clickable {
                if (d.id == "dr-st-oneslide") vm.go(GrowScreen.StoryOneSlide) else vm.go(GrowScreen.Drill(d.id))
            }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🎙️ ${d.title}", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    best?.let { Text("best $it", style = MaterialTheme.typography.labelMedium) }
                }
            }
        }

        if (state.stories.isNotEmpty()) {
            SectionTitle("Your stories")
            state.stories.take(10).forEach { b ->
                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp).clickable { vm.openStory(b); vm.go(GrowScreen.StoryBuilder) }) {
                    Row(Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(b.abt.ifBlank { b.complication }.ifBlank { b.original }, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium)
                            Text(DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(b.createdAt)),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { vm.deleteStory(b.id) }) { Icon(Icons.Filled.Delete, "Delete") }
                    }
                }
            }
        }

        SectionTitle("Go deeper: programmes")
        StoryProgram.programs.forEach { p ->
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text(p.name, fontWeight = FontWeight.SemiBold)
                    Text(p.focus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text(p.bestFor, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { runCatching { uri.openUri(p.url) } }) { Text("Visit website") }
                }
            }
        }
        Text("External programmes are listed for reference only; TalkSpark isn't affiliated with them.",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp))
        Spacer(Modifier.height(16.dp))
    }
}

// =============================================================================== shared analysis card

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StoryReportCard(r: StoryReport, showOpening: Boolean = true) {
    Card(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${r.score}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold,
                    color = when { r.score >= 75 -> Safe; r.score >= 50 -> Caution; else -> Spark })
                Text(" / 100 decision-readiness · ~${r.seconds}s spoken", style = MaterialTheme.typography.bodyMedium)
            }
            Text(r.verdict, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Check(r.openingHasTension, "Complication in the first 20 seconds")
            Check(r.openingHasResolution || r.hasResolution, if (r.openingHasResolution) "Resolution in the first 20 seconds" else "Clear resolution / ask")
            Check(r.journeySentences.isEmpty(), if (r.journeySentences.isEmpty()) "No chronology" else "${r.journeySentences.size} journey sentence(s) — cut them")
            Check(r.stakes.quantified, "Stakes quantified")
            Check(r.stakes.types.any { it != StakeType.OPERATIONAL }, "Business impact (financial / regulatory / reputational)")
            Check(r.stakes.contrast, "Contrast — now vs. must-be, or cost of inaction")
            Check(r.stakes.urgency, "Timeframe / urgency")
            if (r.stakes.types.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                    r.stakes.types.forEach { AssistChip(onClick = {}, label = { Text("${it.emoji} ${it.label}") }) }
                }
            }
            if (showOpening && r.opening.isNotBlank()) {
                Text("Your first 20 seconds", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                Text("“${r.opening}…”", fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodySmall)
            }
            if (r.journeySentences.isNotEmpty()) {
                Text("✂️ Journey to cut", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                r.journeySentences.take(6).forEach {
                    Text(it, style = MaterialTheme.typography.bodySmall, textDecoration = TextDecoration.LineThrough,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Check(ok: Boolean, label: String) {
    Text((if (ok) "✅ " else "➕ ") + label, style = MaterialTheme.typography.bodyMedium)
}

// =============================================================================== story builder

@Composable
fun StoryBuilderScreen(vm: SocialViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        BackHeader("🏗️ Story builder", "From a deck or notes to a decision-ready story") { vm.back() }
        val b = ui.story
        if (b != null) {
            StoryResult(vm, b)
        } else {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Restructure my material") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Write SCR myself") })
            }
            if (tab == 0) BuildFromMaterial(vm) else ScrComposer(vm)
        }
    }
}

@Composable
private fun BuildFromMaterial(vm: SocialViewModel) {
    var material by rememberSaveable { mutableStateOf("") }
    var audience by rememberSaveable { mutableStateOf("") }
    var decision by rememberSaveable { mutableStateOf("") }
    val report = remember(material) { if (material.isBlank()) null else StoryAnalyzer.analyze(material) }
    Column(Modifier.padding(16.dp)) {
        OutlinedTextField(audience, { audience = it }, label = { Text("Audience (e.g. CRO, steering committee)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(decision, { decision = it }, label = { Text("Decision you need") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
        OutlinedTextField(material, { material = it }, label = { Text("Paste slide text, speaker notes or your draft update") },
            minLines = 6, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
        report?.let { StoryReportCard(it) }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.buildStory(material, audience, decision, useAi = true) }, enabled = material.isNotBlank()) {
                Text(if (vm.aiAvailable) "✨ Rebuild with AI" else "Restructure")
            }
            if (vm.aiAvailable) OutlinedButton(onClick = { vm.buildStory(material, audience, decision, useAi = false) }, enabled = material.isNotBlank()) {
                Text("Offline")
            }
        }
        Text("The AI never invents figures — missing numbers come back as [ADD: …] placeholders for you to fill.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun ScrComposer(vm: SocialViewModel) {
    var s by rememberSaveable { mutableStateOf("") }
    var c by rememberSaveable { mutableStateOf("") }
    var r by rememberSaveable { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    Column(Modifier.padding(16.dp)) {
        ScrField("S · Situation", "Our regional control environment met all regulatory benchmarks last year.", s, StoryAnalyzer.checkSituation(s)) { s = it }
        ScrField("C · Complication", "However, rapid AI deployment across three business lines has outpaced our legacy review cycle, creating a blind spot.", c, StoryAnalyzer.checkComplication(c)) { c = it }
        ScrField("R · Resolution", "Transitioning to continuous, risk-based assurance closes this gap within two quarters.", r, StoryAnalyzer.checkResolution(r)) { r = it }
        val composed = StoryAnalyzer.composeScr(s, c, r)
        if (composed.isNotBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text(composed, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyLarge)
            }
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { clipboard.setText(AnnotatedString(composed)) }) { Text("Copy") }
                OutlinedButton(onClick = { vm.rehearse(composed) }) { Text("Hear it") }
                FilledTonalButton(onClick = { vm.setPacingScript(composed); vm.go(GrowScreen.StoryPacing) }) { Text("Practise delivery") }
            }
        }
    }
}

@Composable
private fun ScrField(label: String, example: String, value: String, check: StoryAnalyzer.ScrCheck, onChange: (String) -> Unit) {
    OutlinedTextField(value, onChange, label = { Text(label) }, placeholder = { Text(example, style = MaterialTheme.typography.bodySmall) },
        minLines = 2, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
    Text((if (check.ok) "✅ " else "💡 ") + check.tip, style = MaterialTheme.typography.bodySmall,
        color = if (check.ok) Safe else MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun StoryResult(vm: SocialViewModel, b: StoryBuild) {
    val clipboard = LocalClipboardManager.current
    val report = remember(b.id) { StoryAnalyzer.analyze(b.script.ifBlank { listOf(b.situation, b.complication, b.resolution).joinToString(" ") }) }
    Column(Modifier.padding(16.dp)) {
        Text(b.engine, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (b.abt.isNotBlank()) Block("➡️ ABT — your message in one sentence", b.abt, highlight = true)
        Block("S · Situation", b.situation)
        Block("C · Complication", b.complication)
        Block("R · Resolution", b.resolution)
        val t = b.tension
        if (listOf(t.metric, t.now, t.mustBe, t.costOfInaction, t.upside, t.example).any { it.isNotBlank() }) {
            Card(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text("📈 Data → Tension → Insight", fontWeight = FontWeight.Bold)
                    Kv("Metric", t.metric); Kv("Now", t.now); Kv("Must be", t.mustBe)
                    Kv("Cost of inaction", t.costOfInaction); Kv("Upside of action", t.upside); Kv("Human example", t.example)
                }
            }
        }
        if (b.opening20s.isNotBlank()) Block("⏱️ Say this in the first 20 seconds", b.opening20s, highlight = true)
        if (b.script.isNotBlank()) {
            Block("🎤 2-minute spoken version", b.script)
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { clipboard.setText(AnnotatedString(b.script)) }) { Icon(Icons.Filled.ContentCopy, "Copy") }
                OutlinedButton(onClick = { vm.rehearse(b.script) }) { Icon(Icons.Filled.PlayArrow, null); Text("Hear it") }
                FilledTonalButton(onClick = { vm.setPacingScript(b.script); vm.go(GrowScreen.StoryPacing) }) { Text("Practise delivery") }
            }
        }
        if (b.visualAnchor.isNotBlank()) Block("🖼️ Your single visual anchor", b.visualAnchor)
        if (b.journeyCut.isNotEmpty()) {
            Text("✂️ Cut from the original (journey, not decision)", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
            b.journeyCut.forEach { Text(it, textDecoration = TextDecoration.LineThrough, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (b.soWhat.isNotEmpty()) {
            Text("🧐 Expect these challenges", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
            b.soWhat.forEach { q ->
                Card(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(q.challenge, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text(q.answer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        Text("Check of the rebuilt story", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp))
        StoryReportCard(report, showOpening = false)
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.openStory(null) }) { Text("New story") }
            OutlinedButton(onClick = { vm.go(GrowScreen.StoryHub) }) { Text("Done") }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun Block(title: String, body: String, highlight: Boolean = false) {
    if (body.isNotBlank()) BlockContent(title, body, highlight)
}

@Composable
private fun BlockContent(title: String, body: String, highlight: Boolean) {
    Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
    Card(
        colors = if (highlight) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer) else CardDefaults.cardColors(),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
    ) { Text(body, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium) }
}

@Composable
private fun Kv(k: String, v: String) {
    if (v.isNotBlank()) Text(buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("$k: ") }
        append(v)
    }, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 3.dp))
}

// =============================================================================== drill 1: de-chronologise

@Composable
fun DechronoScreen(vm: SocialViewModel) {
    var text by rememberSaveable { mutableStateOf("") }
    val report = remember(text) { if (text.isBlank()) null else StoryAnalyzer.analyze(text) }
    val clipboard = LocalClipboardManager.current
    val stage = StoryProgram.stages[0]
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        BackHeader("${stage.emoji} Drill 1 · ${stage.title}", stage.goal) { vm.back() }
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text(stage.how, style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(text, { text = it }, label = { Text("Your upcoming management update") }, minLines = 6,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            report?.let { r ->
                StoryReportCard(r)
                val pass = r.openingHasTension && r.openingHasResolution && r.journeySentences.isEmpty()
                if (r.journeySentences.isNotEmpty() || !r.openingHasTension) {
                    val reordered = remember(text) { StoryAnalyzer.reorder(text) }
                    Text("Quick reorder (tension first, journey cut)", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                    Card(Modifier.fillMaxWidth().padding(top = 4.dp)) { Text(reordered, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        OutlinedButton(onClick = { text = reordered }) { Text("Use this") }
                        OutlinedButton(onClick = { clipboard.setText(AnnotatedString(reordered)) }) { Text("Copy") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
                    Button(onClick = { vm.completeStage("dechrono") }, enabled = pass) { Text(if (pass) "Mark drill complete" else "Pass all three opening checks") }
                    if (vm.aiAvailable) OutlinedButton(onClick = { vm.buildStory(text, "", "", useAi = true) }) { Text("✨ AI rebuild") }
                }
                FilledTonalButton(onClick = { vm.setPacingScript(text); vm.go(GrowScreen.StoryPacing) }, modifier = Modifier.padding(top = 6.dp)) {
                    Text("Record the opening in the Pacing lab")
                }
            }
            Text("Target: in roughly 47 words (20 seconds at a measured 140 wpm), the room knows the problem and what you want done.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
        }
    }
}

// =============================================================================== drill 2: one slide

@Composable
fun OneSlideScreen(vm: SocialViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val drill = remember { Curriculum.drill("dr-st-oneslide")!! }
    var visual by rememberSaveable { mutableStateOf("") }
    var transcript by rememberSaveable { mutableStateOf("") }
    var showExample by rememberSaveable { mutableStateOf(false) }
    val stage = StoryProgram.stages[1]
    val dictate = rememberSpeechInput(vm.locale, "Keep talking — tap again to continue") { said ->
        transcript = (transcript.trim() + " " + said).trim()
    }
    val words = transcript.split(Regex("\\s+")).count { it.isNotBlank() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        BackHeader("${stage.emoji} Drill 2 · ${stage.title}", stage.goal) { vm.back() }
        Column(Modifier.padding(horizontal = 16.dp)) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Rules", fontWeight = FontWeight.Bold)
                    Text("• One slide. No bullets. One chart, diagram or number.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Two minutes (≈220–340 words). Your voice carries Situation → Complication → Resolution.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Point at the visual at least once: “This line shows…”.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            OutlinedTextField(visual, { visual = it }, label = { Text("Your single visual (e.g. line: risk-visibility lag vs 5-day target)") },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            TextButton(onClick = { showExample = !showExample }) { Text(if (showExample) "Hide example" else "Show a model pitch") }
            if (showExample) Text("“${drill.example}”", fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodySmall)
            Button(onClick = { dictate() }, modifier = Modifier.fillMaxWidth().height(56.dp).padding(top = 4.dp)) {
                Icon(Icons.Filled.Mic, null); Spacer(Modifier.width(8.dp)); Text(if (transcript.isBlank()) "Speak your pitch" else "Keep going (appends)")
            }
            OutlinedTextField(transcript, { transcript = it }, label = { Text("Transcript — $words words (~${words * 60 / 140}s)") }, minLines = 6,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            LinearProgressIndicator(progress = { (words / 280f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                color = if (words in drill.targetWords) Safe else Caution)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                FilledTonalButton(onClick = { vm.submitDrill(drill, transcript) }, enabled = words >= 20) { Text("Score my pitch") }
                OutlinedButton(onClick = { transcript = "" }) { Text("Clear") }
            }
            ui.lastDrill?.takeIf { it.drillId == drill.id }?.let { DrillFeedbackCard(it, ui.drillAiLoading) }
            OutlinedButton(onClick = { vm.setPacingScript(transcript); vm.go(GrowScreen.StoryPacing) }, enabled = transcript.isNotBlank(),
                modifier = Modifier.padding(top = 8.dp)) { Text("Record the delivery in the Pacing lab") }
            Text("A score of 70+ completes this drill. Speech recognition pauses on silence — tap the mic again to continue; text is appended.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
        }
    }
}

// =============================================================================== drill 3: so what?

private val starterObservations = listOf(
    "Vendor reviews are behind schedule.",
    "Our testing coverage is lower than last year.",
    "The model inventory is incomplete.",
    "Data quality issues keep appearing in risk reports.",
    "Issue remediation is taking longer than planned."
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoWhatScreen(vm: SocialViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var input by rememberSaveable { mutableStateOf("") }
    val stage = StoryProgram.stages[2]
    val dictate = rememberSpeechInput(vm.locale, "Answer the executive") { said -> input = said }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        BackHeader("${stage.emoji} Drill 3 · ${stage.title}", stage.goal) { vm.back() }
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text(stage.how, style = MaterialTheme.typography.bodyMedium)
            if (ui.ladder.isEmpty()) {
                Text("Start with a passive observation:", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    starterObservations.forEach { o -> AssistChip(onClick = { vm.ladderSay(o) }, label = { Text(o, style = MaterialTheme.typography.labelSmall) }) }
                }
            }
            ui.ladder.forEachIndexed { i, step ->
                Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("You · round ${i + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(step.answer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (step.challenge.isNotBlank()) {
                    val landedHere = ui.ladderLanded && i == ui.ladder.lastIndex
                    Card(
                        colors = CardDefaults.cardColors(containerColor = if (landedHere) Safe.copy(alpha = 0.15f) else MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 24.dp)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(if (landedHere) "✅ It lands" else "🧐 Executive", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text(step.challenge, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (ui.ladderThinking) Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)); Text("Thinking about the business impact…")
            }
            if (ui.ladderLanded) {
                Text("You moved from an observation to executive stakes in ${ui.ladder.size} round(s).", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.startLadder() }) { Text("Another observation") }
                    OutlinedButton(onClick = { vm.setPacingScript(ui.ladder.last().answer); vm.go(GrowScreen.StoryPacing) }) { Text("Say it out loud") }
                }
            } else {
                val live = remember(input) { if (input.isBlank()) null else StoryAnalyzer.stakes(input) }
                OutlinedTextField(input, { input = it }, label = { Text(if (ui.ladder.isEmpty()) "…or type your own observation" else "Answer: quantify the impact") },
                    minLines = 2, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                live?.let { st ->
                    Text(
                        listOf(
                            (if (st.quantified) "✅" else "▫️") + " number",
                            (if (st.types.any { it != StakeType.OPERATIONAL }) "✅" else "▫️") + " business impact",
                            (if (st.urgency) "✅" else "▫️") + " timeframe",
                            (if (st.contrast) "✅" else "▫️") + " contrast"
                        ).joinToString("   "), style = MaterialTheme.typography.labelSmall
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    Button(onClick = { vm.ladderSay(input); input = "" }, enabled = input.isNotBlank() && !ui.ladderThinking) { Text("Say it") }
                    OutlinedButton(onClick = { dictate() }) { Icon(Icons.Filled.Mic, null); Text("Speak") }
                    if (ui.ladder.isNotEmpty()) TextButton(onClick = { vm.startLadder() }) { Text("Restart") }
                }
            }
            Text(
                if (vm.aiAvailable) "The sceptical executive is played by your AI provider; it pushes until financial, regulatory or reputational impact is quantified."
                else "Offline coach: add an AI key in Profile for a more realistic sceptical executive.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp)
            )
        }
    }
}

// =============================================================================== drill 4: pacing lab

private val videoChecks = listOf(
    "Opened with the tension, not the background",
    "~2-second pause right after the Complication",
    "Pitch dropped at each key takeaway",
    "Steady eye line to the camera at the numbers",
    "Still posture; hands only for emphasis",
    "Ended on the ask — no “any questions?” trail-off"
)

@Composable
fun PacingLabScreen(vm: SocialViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val rec by vm.recorder.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val stage = StoryProgram.stages[3]
    var videoUri by rememberSaveable { mutableStateOf<String?>(null) }
    val ticked = remember { mutableStateListOf<Int>() }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.startRecording() else Toast.makeText(context, "Microphone permission is needed to analyse your delivery", Toast.LENGTH_LONG).show()
    }
    val video = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val u = res.data?.data
        if (u != null) { videoUri = u.toString(); ticked.clear() }
        else if (res.resultCode == android.app.Activity.RESULT_OK) Toast.makeText(context, "The camera app didn't return the video", Toast.LENGTH_LONG).show()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        BackHeader("${stage.emoji} Drill 4 · Pacing lab", stage.goal) { vm.back() }
        Column(Modifier.padding(horizontal = 16.dp)) {
            OutlinedTextField(ui.pacingScript, { vm.setPacingScript(it) }, label = { Text("Script (optional — enables pace & Complication-pause checks)") },
                minLines = 3, maxLines = 8, modifier = Modifier.fillMaxWidth())
            val compIdx = remember(ui.pacingScript) { StoryAnalyzer.complicationWordIndex(ui.pacingScript) }
            if (compIdx != null) {
                val upTo = ui.pacingScript.split(Regex("\\s+")).filter { it.isNotBlank() }.take(compIdx).takeLast(8).joinToString(" ")
                Text("⏸️ Pause ~2 s after: “…$upTo”", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
            }

            Spacer(Modifier.height(12.dp))
            if (rec.recording) {
                Button(onClick = { vm.stopRecording() }, colors = ButtonDefaults.buttonColors(containerColor = Spark), modifier = Modifier.fillMaxWidth().height(60.dp)) {
                    Icon(Icons.Filled.Stop, null); Spacer(Modifier.width(8.dp))
                    Text("Stop · ${rec.seconds.roundToInt()}s / 90s")
                }
                LinearProgressIndicator(progress = { rec.level.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                LinearProgressIndicator(progress = { (rec.seconds / 90.0).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), color = Caution)
            } else {
                Button(onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) vm.startRecording()
                    else permission.launch(Manifest.permission.RECORD_AUDIO)
                }, enabled = !ui.analysing, modifier = Modifier.fillMaxWidth().height(60.dp)) {
                    Icon(Icons.Filled.Mic, null); Spacer(Modifier.width(8.dp)); Text("Record a 90-second delivery")
                }
            }
            if (ui.analysing) Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)); Text("Measuring pauses and pitch…")
            }

            ui.pacing?.let { r ->
                PacingCard(r)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    if (rec.playing) OutlinedButton(onClick = { vm.recorder.stopPlayback() }) { Icon(Icons.Filled.Stop, null); Text("Stop") }
                    else OutlinedButton(onClick = { vm.recorder.play() }) { Icon(Icons.Filled.PlayArrow, null); Text("Play back") }
                }
            }

            SectionTitleInline("🎥 Video playback")
            Text("Record yourself on camera (90 s max), then watch it back against the checklist. The video stays in your camera app's storage.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = {
                val i = Intent(MediaStore.ACTION_VIDEO_CAPTURE).putExtra(MediaStore.EXTRA_DURATION_LIMIT, 90)
                try { video.launch(i) } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, "No camera app available", Toast.LENGTH_LONG).show()
                } catch (e: SecurityException) {
                    Toast.makeText(context, "Camera unavailable", Toast.LENGTH_LONG).show()
                }
            }, modifier = Modifier.padding(top = 6.dp)) { Text(if (videoUri == null) "Record video" else "Record again") }
            videoUri?.let { u ->
                AndroidView(
                    factory = { ctx -> VideoView(ctx).apply { val mc = MediaController(ctx); mc.setAnchorView(this); setMediaController(mc) } },
                    update = { v -> if (v.tag != u) { v.tag = u; v.setVideoURI(Uri.parse(u)); v.seekTo(1) } },
                    modifier = Modifier.fillMaxWidth().aspectRatio(9f / 16f).padding(top = 8.dp)
                )
                Text("Review checklist", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                videoChecks.forEachIndexed { i, label ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { if (i in ticked) ticked.remove(i) else ticked.add(i) }) {
                        Checkbox(checked = i in ticked, onCheckedChange = { if (it) ticked.add(i) else ticked.remove(i) })
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                FilledTonalButton(onClick = { vm.videoReviewed(ticked.size); videoUri = null }) { Text("Finish review (${ticked.size}/6)") }
            }

            if (state.pacingRuns.isNotEmpty()) {
                SectionTitleInline("Recent runs")
                state.pacingRuns.take(8).forEach { r ->
                    Text(
                        "${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(r.at))} · score ${r.score}" +
                            (r.wpm?.let { " · $it wpm" } ?: "") + " · ${r.strategicPauses} strategic pause(s) · ${r.fallingPct}% falling",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Text("Audio is analysed on your phone and never uploaded. Pitch tracking is an estimate — use it as a mirror, not a verdict.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
        }
    }
}

@Composable
private fun SectionTitleInline(t: String) {
    Text(t, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 18.dp, bottom = 4.dp))
}

@Composable
private fun PacingCard(r: PacingReport) {
    Card(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${r.score}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold,
                    color = when { r.score >= 75 -> Safe; r.score >= 50 -> Caution; else -> Spark })
                Text(" / 100 delivery · ${r.durationSec.roundToInt()}s", style = MaterialTheme.typography.bodyMedium)
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Stat("Pace", r.wpm?.let { "$it wpm" } ?: "—", r.wpm == null || r.wpm in 125..165, Modifier.weight(1f))
                Stat("Pauses 1.5s+", "${r.strategicPauses}", r.strategicPauses > 0, Modifier.weight(1f))
                Stat("Longest run", "${r.longestRunSec.roundToInt()}s", r.longestRunSec <= VocalAnalyzer.RUSH_RUN, Modifier.weight(1f))
                Stat("Pitch drops", "${r.fallingPct}%", r.fallingPct >= 60, Modifier.weight(1f))
            }
            Timeline(r)
            Text("Green = phrase ends with a pitch drop · orange = rises · grey = flat. Gaps are pauses; the dashed marker is where your Complication ends.",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            r.notes.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp)) }
        }
    }
}

@Composable
private fun Stat(name: String, value: String, good: Boolean, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, color = if (good) Safe else Spark)
        Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun Timeline(r: PacingReport) {
    val flat = MaterialTheme.colorScheme.outline
    val marker = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.fillMaxWidth().height(44.dp).padding(vertical = 8.dp)) {
        val total = r.durationSec.coerceAtLeast(0.1)
        fun x(t: Double) = (t / total * size.width).toFloat()
        r.phrases.forEach { p ->
            val c = when (p.ending) { Ending.FALLING -> Safe; Ending.RISING -> Spark; Ending.FLAT -> flat }
            drawRoundRect(c, topLeft = Offset(x(p.startSec), 0f), size = Size((x(p.endSec) - x(p.startSec)).coerceAtLeast(2f), size.height),
                cornerRadius = CornerRadius(6f, 6f))
        }
        r.expectedComplicationSec?.let { e ->
            var y = 0f
            while (y < size.height) { drawLine(marker, Offset(x(e), y), Offset(x(e), (y + 6f).coerceAtMost(size.height)), strokeWidth = 3f); y += 10f }
        }
    }
}

// =============================================================================== 15-minute weekly routine

private val QUALIFIERS = Regex("\\b(basically|essentially|actually|literally|i feel like|i think|i guess|kind of|sort of|just|maybe|perhaps|probably|a bit|somewhat|quite|really|very)\\b,?\\s*", RegexOption.IGNORE_CASE)

@Composable
fun RoutineScreen(vm: SocialViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    var abt by rememberSaveable { mutableStateOf(state.routineAbt) }
    var recorded by rememberSaveable { mutableStateOf(false) }
    var delivered by rememberSaveable { mutableStateOf<String?>(null) }
    val qualifiers = remember(abt) { QUALIFIERS.findAll(abt).map { it.value.trim().trimEnd(',') }.toList() }
    val isAbt = remember(abt) { StoryAnalyzer.isAbt(abt) }
    val thisWeek = StoryProgram.weekKey() in state.routineWeeks
    val deliver = rememberSpeechInput(vm.locale, "Say your ABT sentence — no notes") { said -> delivered = said }
    val recall = delivered?.let { overlap(abt, it) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        BackHeader("🗓️ 15-minute weekly routine", "Streak: ${state.routineStreak} week(s)" + if (thisWeek) " · this week done ✅" else "") { vm.back() }
        Column(Modifier.padding(horizontal = 16.dp)) {
            RoutineStep(1, StoryProgram.routine[0], abt.isNotBlank() && isAbt)
            OutlinedTextField(abt, { abt = it }, label = { Text("[fact] and [fact], but [tension], therefore [action]") }, minLines = 3,
                modifier = Modifier.fillMaxWidth())
            Text(if (isAbt) "✅ And → But → Therefore in order" else "💡 Needs “and…”, then “but…”, then “therefore / so…” in one sentence",
                style = MaterialTheme.typography.bodySmall, color = if (isAbt) Safe else MaterialTheme.colorScheme.onSurfaceVariant)

            RoutineStep(2, StoryProgram.routine[1], recorded)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { vm.saveRoutineAbt(abt); vm.setPacingScript(abt); recorded = true; vm.go(GrowScreen.StoryPacing) }, enabled = abt.isNotBlank()) {
                    Text("Open the Pacing lab")
                }
                TextButton(onClick = { recorded = !recorded }) { Text(if (recorded) "Recorded ✓" else "I recorded it elsewhere") }
            }

            RoutineStep(3, StoryProgram.routine[2], abt.isNotBlank() && qualifiers.isEmpty())
            if (qualifiers.isEmpty()) Text(if (abt.isBlank()) "Write your sentence first." else "✅ No qualifiers found.", style = MaterialTheme.typography.bodySmall)
            else {
                Text("Found: " + qualifiers.joinToString { "“$it”" }, style = MaterialTheme.typography.bodySmall, color = Spark)
                OutlinedButton(onClick = { abt = QUALIFIERS.replace(abt, "").replace(Regex("\\s{2,}"), " ").trim().replaceFirstChar { it.uppercase() } }) {
                    Text("Cut them")
                }
            }

            RoutineStep(4, StoryProgram.routine[3], (recall ?: 0) >= 70)
            Button(onClick = { deliver() }, enabled = abt.isNotBlank()) { Icon(Icons.Filled.Mic, null); Spacer(Modifier.width(6.dp)); Text("Deliver without notes") }
            delivered?.let { d ->
                Text("You said: “$d”", fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                Text("Recall: ${recall ?: 0}% of your key words" + if ((recall ?: 0) >= 70) " ✅" else " — try once more",
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }

            HorizontalDivider(Modifier.padding(vertical = 14.dp))
            Button(onClick = { vm.completeRoutine(abt) }, enabled = abt.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Text(if (thisWeek) "Log another rep" else "Complete this week's routine")
            }
            if (state.routineWeeks.isNotEmpty()) {
                Text("Weeks done: " + state.routineWeeks.takeLast(8).joinToString(" · "), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun RoutineStep(n: Int, text: String, done: Boolean) {
    Row(Modifier.padding(top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (done) "✅" else "$n.", fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

/** % of the script's content words (4+ letters) that appear in what was said. */
private fun overlap(script: String, said: String): Int {
    fun words(s: String) = s.lowercase().split(Regex("[^a-z0-9%]+")).filter { it.length >= 4 }.toSet()
    val key = words(script)
    if (key.isEmpty()) return 0
    return (words(said).intersect(key).size * 100 / key.size)
}
