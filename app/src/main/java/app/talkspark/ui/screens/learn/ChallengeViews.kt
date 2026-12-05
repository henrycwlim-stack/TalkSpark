package app.talkspark.ui.screens.learn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.talkspark.learn.Challenge
import app.talkspark.learn.ChallengeType
import app.talkspark.ui.theme.Safe
import app.talkspark.ui.theme.Spark

/**
 * Renders one active-recall mini-game. Calls [onResolved] once (correct, firstTry) when finished,
 * then shows the explanation and a Continue button that calls [onContinue].
 */
@Composable
fun ChallengeView(challenge: Challenge, onResolved: (correct: Boolean, firstTry: Boolean) -> Unit, onContinue: () -> Unit) {
    var resolved by remember(challenge) { mutableStateOf<Boolean?>(null) }
    val resolve: (Boolean, Boolean) -> Unit = { correct, first ->
        if (resolved == null) { resolved = correct; onResolved(correct, first) }
    }

    Column(Modifier.fillMaxWidth()) {
        Text("🎯 ${challenge.type.label}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        when (challenge.type) {
            ChallengeType.MATCH -> MatchGame(challenge, resolve)
            ChallengeType.ORDER -> OrderGame(challenge, resolve)
            else -> ChoiceGame(challenge, resolve)
        }
        resolved?.let { ok ->
            Spacer(Modifier.height(12.dp))
            Card(colors = CardDefaults.cardColors(containerColor = (if (ok) Safe else Spark).copy(alpha = 0.14f))) {
                Column(Modifier.padding(14.dp)) {
                    Text(if (ok) "✅ Nailed it" else "💡 Here's the answer", fontWeight = FontWeight.Bold)
                    if (challenge.explanation.isNotBlank()) Text(challenge.explanation, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text("Continue") }
        }
    }
}

// ----------------------------------------------------------------- QUIZ / FILL_BLANK / FIX_MISTAKE

@Composable
private fun ChoiceGame(ch: Challenge, resolve: (Boolean, Boolean) -> Unit) {
    val wrong = remember(ch) { mutableStateListOf<Int>() }
    var done by remember(ch) { mutableStateOf(false) }

    PromptText(ch)
    Spacer(Modifier.height(10.dp))
    ch.options.forEachIndexed { i, opt ->
        val isAnswer = i == ch.answerIndex
        val color = when {
            done && isAnswer -> Safe
            i in wrong -> Spark
            else -> MaterialTheme.colorScheme.outline
        }
        OutlinedButton(
            onClick = {
                if (done || i in wrong) return@OutlinedButton
                if (isAnswer) { done = true; resolve(true, wrong.isEmpty()) }
                else {
                    wrong += i
                    // After two misses (or when only the answer is left), reveal it.
                    if (wrong.size >= 2 || wrong.size >= ch.options.size - 1) { done = true; resolve(false, false) }
                }
            },
            border = BorderStroke(if (done && isAnswer || i in wrong) 2.dp else 1.dp, color),
            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
        ) { Text(opt, textAlign = TextAlign.Center, color = if (done && isAnswer) Safe else if (i in wrong) Spark else Color.Unspecified) }
    }
    if (wrong.isNotEmpty() && !done) {
        Text("Not quite — try again", color = Spark, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun PromptText(ch: Challenge) {
    if (ch.type == ChallengeType.FILL_BLANK && "____" in ch.prompt) {
        val parts = ch.prompt.split("____", limit = 2)
        Text(buildAnnotatedString {
            append(parts[0])
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)) { append(" ______ ") }
            append(parts.getOrElse(1) { "" })
        }, style = MaterialTheme.typography.titleMedium)
    } else {
        Text(ch.prompt, style = MaterialTheme.typography.titleMedium)
    }
}

// ----------------------------------------------------------------- MATCH

@Composable
private fun MatchGame(ch: Challenge, resolve: (Boolean, Boolean) -> Unit) {
    val rights = remember(ch) { ch.pairs.map { it.right }.shuffled() }
    val matched = remember(ch) { mutableStateListOf<Int>() }       // indices into ch.pairs
    var selectedLeft by remember(ch) { mutableStateOf<Int?>(null) }
    var mistakes by remember(ch) { mutableIntStateOf(0) }
    var flashWrong by remember(ch) { mutableStateOf<String?>(null) }

    Text(ch.prompt.ifBlank { "Match the pairs" }, style = MaterialTheme.typography.titleMedium)
    Text("Tap one on the left, then its partner on the right", style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            ch.pairs.forEachIndexed { i, p ->
                val isMatched = i in matched
                OutlinedButton(
                    onClick = { if (!isMatched) selectedLeft = i },
                    border = BorderStroke(if (selectedLeft == i || isMatched) 2.dp else 1.dp,
                        if (isMatched) Safe else if (selectedLeft == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                ) { Text(p.left, color = if (isMatched) Safe else Color.Unspecified) }
            }
        }
        Column(Modifier.weight(1f)) {
            rights.forEach { r ->
                val pairIndex = ch.pairs.indexOfFirst { it.right == r }
                val isMatched = pairIndex in matched
                OutlinedButton(
                    onClick = {
                        val l = selectedLeft ?: return@OutlinedButton
                        if (isMatched) return@OutlinedButton
                        if (ch.pairs[l].right == r) {
                            matched += l; selectedLeft = null; flashWrong = null
                            if (matched.size == ch.pairs.size) resolve(true, mistakes == 0)
                        } else {
                            mistakes++; flashWrong = r
                        }
                    },
                    border = BorderStroke(if (isMatched || flashWrong == r) 2.dp else 1.dp,
                        if (isMatched) Safe else if (flashWrong == r) Spark else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                ) { Text(r, color = if (isMatched) Safe else Color.Unspecified) }
            }
        }
    }
    if (mistakes > 0 && matched.size < ch.pairs.size) {
        Text("$mistakes miss${if (mistakes > 1) "es" else ""} so far", color = Spark, style = MaterialTheme.typography.bodySmall)
    }
}

// ----------------------------------------------------------------- ORDER

@Composable
private fun OrderGame(ch: Challenge, resolve: (Boolean, Boolean) -> Unit) {
    val shuffled = remember(ch) {
        var s = ch.items.shuffled()
        if (s == ch.items) s = ch.items.reversed()
        s
    }
    val picked = remember(ch) { mutableStateListOf<String>() }
    var mistakes by remember(ch) { mutableIntStateOf(0) }
    var flashWrong by remember(ch) { mutableStateOf<String?>(null) }

    Text(ch.prompt.ifBlank { "Put these in the right order" }, style = MaterialTheme.typography.titleMedium)
    Text("Tap them from first to last", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    shuffled.forEach { item ->
        val pos = picked.indexOf(item)
        OutlinedButton(
            onClick = {
                if (item in picked) return@OutlinedButton
                if (ch.items[picked.size] == item) {
                    picked += item; flashWrong = null
                    if (picked.size == ch.items.size) resolve(true, mistakes == 0)
                } else {
                    mistakes++; flashWrong = item
                    if (mistakes >= 3) {
                        // Reveal the correct order.
                        picked.clear(); picked.addAll(ch.items); resolve(false, false)
                    }
                }
            },
            border = BorderStroke(if (pos >= 0 || flashWrong == item) 2.dp else 1.dp,
                if (pos >= 0) Safe else if (flashWrong == item) Spark else MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
        ) {
            Text((if (pos >= 0) "${pos + 1}.  " else "") + item, color = if (pos >= 0) Safe else Color.Unspecified)
        }
    }
}
