package app.talkspark.ui.screens.learn

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.learn.TopicCard
import app.talkspark.ui.LearnScreen
import app.talkspark.ui.LearnViewModel
import app.talkspark.ui.theme.Safe
import app.talkspark.ui.theme.Spark
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun DiscoverScreen(vm: LearnViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.go(LearnScreen.Home) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Column(Modifier.weight(1f)) {
                Text("Discover", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Swipe right to save, left to skip · ${state.liked.size} saved", style = MaterialTheme.typography.bodySmall)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
            when {
                ui.deckLoading && ui.deck.isEmpty() -> CircularProgressIndicator()
                ui.deck.isEmpty() -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("You've seen everything for now 🎉", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { vm.loadDeck() }) { Text("Reload deck") }
                }
                else -> {
                    // Draw the next card underneath for depth.
                    ui.deck.getOrNull(1)?.let { next ->
                        TopicCardView(next, Modifier.graphicsLayer { scaleX = 0.94f; scaleY = 0.94f; translationY = 28f; alpha = 0.7f })
                    }
                    val top = ui.deck.first()
                    SwipeableCard(top, onSwiped = { liked -> vm.swipe(top, liked) })
                }
            }
        }
        ui.deck.firstOrNull()?.let { top ->
            Row(Modifier.fillMaxWidth().padding(bottom = 20.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                FilledIconButton(
                    onClick = { vm.swipe(top, false) }, modifier = Modifier.size(64.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Spark)
                ) { Icon(Icons.Filled.Close, "Skip", Modifier.size(30.dp)) }
                OutlinedButton(onClick = { vm.swipe(top, true); vm.generateCourse(top.topic, context = top.reason.ifBlank { top.hook }) }) {
                    Text("Learn now")
                }
                FilledIconButton(
                    onClick = { vm.swipe(top, true) }, modifier = Modifier.size(64.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Safe)
                ) { Icon(Icons.Filled.Favorite, "Save", Modifier.size(30.dp)) }
            }
        }
    }
}

@Composable
private fun SwipeableCard(card: TopicCard, onSwiped: (Boolean) -> Unit) {
    val scope = rememberCoroutineScope()
    val offsetX = remember(card.topic) { Animatable(0f) }
    val offsetY = remember(card.topic) { Animatable(0f) }
    val threshold = 300f

    TopicCardView(
        card,
        Modifier
            .graphicsLayer {
                translationX = offsetX.value
                translationY = offsetY.value
                rotationZ = (offsetX.value / 40f).coerceIn(-18f, 18f)
            }
            .pointerInput(card.topic) {
                detectDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (abs(offsetX.value) > threshold) {
                                val right = offsetX.value > 0
                                offsetX.animateTo(if (right) 1600f else -1600f, tween(220))
                                onSwiped(right)
                            } else {
                                launch { offsetX.animateTo(0f, tween(200)) }
                                offsetY.animateTo(0f, tween(200))
                            }
                        }
                    }
                ) { change, drag ->
                    change.consume()
                    scope.launch {
                        offsetX.snapTo(offsetX.value + drag.x)
                        offsetY.snapTo(offsetY.value + drag.y)
                    }
                }
            },
        hint = when {
            offsetX.value > 80f -> "SAVE"
            offsetX.value < -80f -> "SKIP"
            else -> null
        }
    )
}

@Composable
private fun TopicCardView(card: TopicCard, modifier: Modifier = Modifier, hint: String? = null) {
    Card(
        modifier = modifier.fillMaxWidth().aspectRatio(0.72f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(Modifier.fillMaxSize().padding(24.dp)) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(card.emoji, fontSize = 72.sp)
                Spacer(Modifier.height(12.dp))
                Text(card.topic, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(card.hook, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            }
            Text(
                listOf(card.category, card.reason).filter { it.isNotBlank() }.distinct().joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.align(Alignment.TopCenter)
            )
            if (hint != null) {
                Text(
                    hint,
                    color = if (hint == "SAVE") Safe else Spark,
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.align(if (hint == "SAVE") Alignment.TopStart else Alignment.TopEnd)
                )
            }
        }
    }
}
