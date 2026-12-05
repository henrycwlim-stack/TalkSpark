package app.talkspark.ui.screens.grow

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.talkspark.social.Expr
import app.talkspark.social.SceneKind
import kotlin.math.abs
import kotlin.random.Random

private val SKIN = listOf(Color(0xFFF1C27D), Color(0xFFE0AC69), Color(0xFFC68642), Color(0xFF8D5524), Color(0xFFFFDBAC), Color(0xFFD1A17A))
private val SHIRTS = listOf(Color(0xFF5B4BDB), Color(0xFFFF7A59), Color(0xFF1E9E7A), Color(0xFF2D7DD2), Color(0xFFE0A100), Color(0xFFB83B8A))
private val HAIR = listOf(Color(0xFF2B1B17), Color(0xFF4A2F1D), Color(0xFF111111), Color(0xFF7A4B2A), Color(0xFF3B3B3B))

/**
 * Procedurally drawn story illustration: a themed background, props and two characters whose
 * expressions follow the scene. [seed] keeps the "cast" consistent across a lesson.
 */
@Composable
fun SceneIllustration(
    scene: SceneKind,
    left: Expr,
    right: Expr,
    bubble: String,
    seed: Int,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxWidth().aspectRatio(1.6f).clip(RoundedCornerShape(20.dp))) {
        Canvas(Modifier.matchParentSize()) {
            background(scene, seed)
            if (scene == SceneKind.PHONE) {
                phone()
                person(size.width * 0.18f, left, seed, 0, scale = 0.8f)
            } else {
                person(size.width * 0.3f, left, seed, 0)
                person(size.width * 0.7f, right, seed, 1, facingLeft = true)
                foreground(scene)
            }
        }
        if (bubble.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(if (scene == SceneKind.PHONE) Alignment.Center else Alignment.TopCenter)
                    .padding(12.dp)
                    .widthIn(max = 260.dp)
            ) {
                Text(
                    bubble,
                    color = Color(0xFF1C1B22),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

private fun DrawScope.background(scene: SceneKind, seed: Int) {
    val (top, bottom) = when (scene) {
        SceneKind.CAFE -> Color(0xFFFFE3CF) to Color(0xFFD9A47E)
        SceneKind.OFFICE, SceneKind.MEETING -> Color(0xFFE6EEF7) to Color(0xFFB9C9DB)
        SceneKind.PARTY -> Color(0xFF7B5CFF) to Color(0xFFFF8FB1)
        SceneKind.PHONE -> Color(0xFFE6E0FF) to Color(0xFFFFE2D9)
        SceneKind.PARK -> Color(0xFFBFE6FF) to Color(0xFF9ED68B)
        SceneKind.DINNER -> Color(0xFF1F2A55) to Color(0xFF5B3A6E)
        SceneKind.STREET -> Color(0xFFDDE3EA) to Color(0xFF9AA5B1)
        SceneKind.HOME -> Color(0xFFFFF3E0) to Color(0xFFE8CFA8)
        SceneKind.TRAIN -> Color(0xFFDCE7F2) to Color(0xFF8FA7C0)
    }
    drawRect(Brush.verticalGradient(listOf(top, bottom)))
    val w = size.width; val h = size.height
    when (scene) {
        SceneKind.CAFE -> {
            drawRoundRect(Color.White.copy(alpha = 0.55f), Offset(w * 0.06f, h * 0.08f), Size(w * 0.26f, h * 0.3f), CornerRadius(12f))
            drawLine(Color(0xFFB07A52), Offset(w * 0.19f, h * 0.08f), Offset(w * 0.19f, h * 0.38f), 4f)
            drawRoundRect(Color(0xFF8B5E3C), Offset(w * 0.7f, h * 0.12f), Size(w * 0.22f, h * 0.06f), CornerRadius(6f))
        }
        SceneKind.OFFICE -> {
            repeat(3) { i -> drawRect(Color.White.copy(alpha = 0.6f), Offset(w * (0.08f + i * 0.12f), h * 0.1f), Size(w * 0.1f, h * 0.22f)) }
            drawRoundRect(Color(0xFF9DB4C8), Offset(w * 0.72f, h * 0.1f), Size(w * 0.2f, h * 0.06f), CornerRadius(6f))
        }
        SceneKind.MEETING -> {
            drawRoundRect(Color.White, Offset(w * 0.32f, h * 0.06f), Size(w * 0.36f, h * 0.26f), CornerRadius(8f))
            drawLine(Color(0xFF5B4BDB), Offset(w * 0.36f, h * 0.24f), Offset(w * 0.46f, h * 0.16f), 5f)
            drawLine(Color(0xFF5B4BDB), Offset(w * 0.46f, h * 0.16f), Offset(w * 0.54f, h * 0.2f), 5f)
            drawLine(Color(0xFF5B4BDB), Offset(w * 0.54f, h * 0.2f), Offset(w * 0.64f, h * 0.1f), 5f)
        }
        SceneKind.PARTY -> {
            val rnd = Random(seed)
            repeat(40) {
                drawCircle(SHIRTS[rnd.nextInt(SHIRTS.size)].copy(alpha = 0.8f), radius = 4f + rnd.nextFloat() * 5f,
                    center = Offset(rnd.nextFloat() * w, rnd.nextFloat() * h * 0.6f))
            }
            listOf(0.1f to Color(0xFFFFD166), 0.88f to Color(0xFF06D6A0)).forEach { (x, c) ->
                drawLine(Color.White.copy(alpha = 0.7f), Offset(w * x, h * 0.3f), Offset(w * x, h * 0.6f), 2f)
                drawCircle(c, radius = h * 0.08f, center = Offset(w * x, h * 0.22f))
            }
        }
        SceneKind.PARK -> {
            drawCircle(Color(0xFFFFE066), radius = h * 0.09f, center = Offset(w * 0.86f, h * 0.16f))
            drawRect(Color(0xFF8B5E3C), Offset(w * 0.08f, h * 0.3f), Size(w * 0.03f, h * 0.35f))
            drawCircle(Color(0xFF4CAF50), radius = h * 0.16f, center = Offset(w * 0.095f, h * 0.28f))
            drawRect(Color(0xFF7CC26B), Offset(0f, h * 0.82f), Size(w, h * 0.18f))
        }
        SceneKind.DINNER -> {
            val rnd = Random(seed + 7)
            repeat(25) { drawCircle(Color.White.copy(alpha = 0.7f), radius = 1.5f + rnd.nextFloat() * 2f, center = Offset(rnd.nextFloat() * w, rnd.nextFloat() * h * 0.4f)) }
            drawCircle(Color(0xFFFFE9A8).copy(alpha = 0.25f), radius = h * 0.2f, center = Offset(w * 0.5f, h * 0.62f))
        }
        SceneKind.STREET -> {
            val rnd = Random(seed + 3)
            var x = 0f
            while (x < w) {
                val bw = w * (0.08f + rnd.nextFloat() * 0.1f); val bh = h * (0.25f + rnd.nextFloat() * 0.35f)
                drawRect(Color(0xFF7D8894).copy(alpha = 0.55f), Offset(x, h * 0.75f - bh), Size(bw, bh))
                x += bw + 4f
            }
            drawRect(Color(0xFF6B7480), Offset(0f, h * 0.85f), Size(w, h * 0.15f))
        }
        SceneKind.HOME -> {
            drawRoundRect(Color(0xFFB5838D), Offset(w * 0.15f, h * 0.62f), Size(w * 0.7f, h * 0.2f), CornerRadius(18f))
            drawLine(Color(0xFF6D597A), Offset(w * 0.9f, h * 0.2f), Offset(w * 0.9f, h * 0.8f), 4f)
            drawCircle(Color(0xFFFFE066), radius = h * 0.06f, center = Offset(w * 0.9f, h * 0.18f))
        }
        SceneKind.TRAIN -> {
            repeat(4) { i -> drawRoundRect(Color(0xFFEAF6FF), Offset(w * (0.04f + i * 0.245f), h * 0.1f), Size(w * 0.2f, h * 0.24f), CornerRadius(10f)) }
            drawLine(Color(0xFFB0BEC5), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), 6f)
            drawRect(Color(0xFF546E7A), Offset(0f, h * 0.86f), Size(w, h * 0.14f))
        }
        SceneKind.PHONE -> Unit
    }
}

private fun DrawScope.foreground(scene: SceneKind) {
    val w = size.width; val h = size.height
    when (scene) {
        SceneKind.CAFE, SceneKind.DINNER -> {
            val cloth = if (scene == SceneKind.DINNER) Color(0xFFF5F5F5) else Color(0xFF8B5E3C)
            drawRoundRect(cloth, Offset(w * 0.33f, h * 0.76f), Size(w * 0.34f, h * 0.06f), CornerRadius(8f))
            drawRect(cloth.copy(alpha = 0.85f), Offset(w * 0.48f, h * 0.82f), Size(w * 0.04f, h * 0.18f))
            if (scene == SceneKind.DINNER) {
                drawRect(Color(0xFFFFF8E1), Offset(w * 0.495f, h * 0.66f), Size(w * 0.012f, h * 0.1f))
                drawCircle(Color(0xFFFFC107), radius = h * 0.018f, center = Offset(w * 0.501f, h * 0.645f))
            } else {
                drawRoundRect(Color.White, Offset(w * 0.4f, h * 0.71f), Size(w * 0.04f, h * 0.05f), CornerRadius(4f))
                drawRoundRect(Color.White, Offset(w * 0.56f, h * 0.71f), Size(w * 0.04f, h * 0.05f), CornerRadius(4f))
            }
        }
        SceneKind.OFFICE, SceneKind.MEETING -> {
            drawRoundRect(Color(0xFF90A4AE), Offset(w * 0.3f, h * 0.78f), Size(w * 0.4f, h * 0.05f), CornerRadius(6f))
            drawRoundRect(Color(0xFF37474F), Offset(w * 0.44f, h * 0.62f), Size(w * 0.12f, h * 0.14f), CornerRadius(6f))
            drawRoundRect(Color(0xFF80DEEA), Offset(w * 0.452f, h * 0.635f), Size(w * 0.096f, h * 0.1f), CornerRadius(4f))
        }
        else -> Unit
    }
}

private fun DrawScope.phone() {
    val w = size.width; val h = size.height
    val pw = h * 0.52f; val ph = h * 0.92f
    val left = w * 0.5f - pw / 2; val top = h * 0.04f
    drawRoundRect(Color(0xFF222233), Offset(left, top), Size(pw, ph), CornerRadius(28f))
    drawRoundRect(Color(0xFFF7F5FF), Offset(left + 8f, top + 8f), Size(pw - 16f, ph - 16f), CornerRadius(22f))
    drawRoundRect(Color(0xFFE6E0FF), Offset(left + 16f, top + ph * 0.16f), Size(pw * 0.55f, h * 0.07f), CornerRadius(14f))
    drawRoundRect(Color(0xFF5B4BDB).copy(alpha = 0.8f), Offset(left + pw * 0.35f, top + ph * 0.72f), Size(pw * 0.55f, h * 0.07f), CornerRadius(14f))
}

private fun DrawScope.person(cx: Float, expr: Expr, seed: Int, slot: Int, facingLeft: Boolean = false, scale: Float = 1f) {
    val h = size.height
    val rnd = Random(seed * 31 + slot * 7)
    val skin = SKIN[rnd.nextInt(SKIN.size)]
    val shirt = SHIRTS[(abs(seed) + slot * 2) % SHIRTS.size]
    val hair = HAIR[rnd.nextInt(HAIR.size)]
    val r = h * 0.1f * scale
    val headY = h * 0.47f + (1 - scale) * h * 0.3f
    val bodyTop = headY + r * 0.9f
    val bodyW = r * 2.3f
    val bodyH = h - bodyTop

    // Body + neck
    drawRoundRect(shirt, Offset(cx - bodyW / 2, bodyTop), Size(bodyW, bodyH + 20f), CornerRadius(r * 0.9f))
    drawRect(skin, Offset(cx - r * 0.25f, headY + r * 0.7f), Size(r * 0.5f, r * 0.4f))
    // Head + hair
    drawCircle(skin, radius = r, center = Offset(cx, headY))
    drawArc(hair, 180f, 180f, useCenter = true, topLeft = Offset(cx - r * 1.05f, headY - r * 1.1f), size = Size(r * 2.1f, r * 1.5f))

    // Face
    val look = if (facingLeft) -r * 0.12f else r * 0.12f
    val eyeY = headY + r * 0.05f
    val ink = Color(0xFF2B2B2B)
    val eyeR = if (expr == Expr.SURPRISED) r * 0.12f else r * 0.09f
    drawCircle(ink, eyeR, Offset(cx - r * 0.35f + look, eyeY))
    drawCircle(ink, eyeR, Offset(cx + r * 0.35f + look, eyeY))
    val mouthY = headY + r * 0.45f
    val stroke = Stroke(width = r * 0.09f)
    when (expr) {
        Expr.HAPPY -> drawArc(ink, 15f, 150f, useCenter = false, topLeft = Offset(cx - r * 0.38f + look, mouthY - r * 0.3f), size = Size(r * 0.76f, r * 0.42f), style = stroke)
        Expr.NEUTRAL -> drawLine(ink, Offset(cx - r * 0.25f + look, mouthY), Offset(cx + r * 0.25f + look, mouthY), r * 0.09f)
        Expr.NERVOUS -> {
            drawArc(ink, 200f, 140f, useCenter = false, topLeft = Offset(cx - r * 0.28f + look, mouthY - r * 0.02f), size = Size(r * 0.56f, r * 0.3f), style = stroke)
            drawCircle(Color(0xFF64B5F6), r * 0.13f, Offset(cx + (if (facingLeft) -r else r) * 1.05f, headY - r * 0.35f))
        }
        Expr.SURPRISED -> {
            drawCircle(ink, r * 0.14f, Offset(cx + look, mouthY), style = Stroke(r * 0.07f))
            drawLine(ink, Offset(cx - r * 0.5f + look, eyeY - r * 0.3f), Offset(cx - r * 0.2f + look, eyeY - r * 0.38f), r * 0.06f)
            drawLine(ink, Offset(cx + r * 0.2f + look, eyeY - r * 0.38f), Offset(cx + r * 0.5f + look, eyeY - r * 0.3f), r * 0.06f)
        }
        Expr.THINKING -> {
            drawLine(ink, Offset(cx - r * 0.22f + look, mouthY + r * 0.04f), Offset(cx + r * 0.25f + look, mouthY - r * 0.05f), r * 0.09f)
            val dir = if (facingLeft) -1f else 1f
            listOf(0.18f to 1.2f, 0.12f to 1.55f, 0.08f to 1.85f).forEach { (rr, d) ->
                drawCircle(Color.White.copy(alpha = 0.9f), r * rr, Offset(cx + dir * r * d * 0.7f, headY - r * d))
            }
        }
    }
    // Cheeks for happy
    if (expr == Expr.HAPPY) {
        drawCircle(Color(0xFFFF8A80).copy(alpha = 0.35f), r * 0.14f, Offset(cx - r * 0.55f + look, mouthY - r * 0.12f))
        drawCircle(Color(0xFFFF8A80).copy(alpha = 0.35f), r * 0.14f, Offset(cx + r * 0.55f + look, mouthY - r * 0.12f))
    }
}
