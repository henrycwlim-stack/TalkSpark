package app.talkspark.learn

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint

/** Draws a saveable 1080×1350 summary card for a course, and saves it to the gallery. */
object InfographicRenderer {

    private const val W = 1080
    private const val H = 1350
    private const val PAD = 72f

    fun render(course: Course): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        // Background gradient
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, W.toFloat(), H.toFloat(), Color.parseColor("#4335B8"), Color.parseColor("#FF7A59"), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)

        var y = PAD
        // Header: emoji + depth chip
        y = text(c, course.emoji, 110f, Color.WHITE, y, bold = false) + 6f
        y = text(c, course.title, 64f, Color.WHITE, y, bold = true, maxLines = 3) + 8f
        if (course.tagline.isNotBlank()) y = text(c, course.tagline, 34f, Color.argb(230, 255, 255, 255), y, maxLines = 2) + 10f
        y = chip(c, "${course.depth.emoji} ${course.depth.label} · ${course.lessons.size} lessons · ${course.minutes} min", y) + 28f

        // White card with key points
        val cardTop = y
        val card = RectF(PAD - 16f, cardTop, W - PAD + 16f, H - 170f)
        c.drawRoundRect(card, 40f, 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        y = cardTop + 40f
        y = text(c, "KEY POINTS", 28f, Color.parseColor("#5B4BDB"), y, bold = true, inset = 24f) + 10f
        course.summary.keyPoints.take(4).forEachIndexed { i, p ->
            if (y < card.bottom - 260f) y = text(c, "${i + 1}.  $p", 32f, Color.parseColor("#1C1B22"), y, inset = 24f, maxLines = 3) + 12f
        }
        course.summary.talkingPoints.firstOrNull()?.let {
            if (y < card.bottom - 200f) {
                y += 8f
                y = text(c, "💬  BRING IT UP", 28f, Color.parseColor("#E0603C"), y, bold = true, inset = 24f) + 6f
                y = text(c, it, 32f, Color.parseColor("#1C1B22"), y, inset = 24f, maxLines = 3) + 12f
            }
        }
        course.summary.questionsToAsk.firstOrNull()?.let {
            if (y < card.bottom - 140f) {
                y += 4f
                y = text(c, "❓  ASK THEM", 28f, Color.parseColor("#1E9E7A"), y, bold = true, inset = 24f) + 6f
                text(c, it, 32f, Color.parseColor("#1C1B22"), y, inset = 24f, maxLines = 2)
            }
        }

        // Footer: fun fact + brand
        if (course.summary.funFact.isNotBlank()) {
            text(c, "✨ ${course.summary.funFact}", 28f, Color.WHITE, H - 150f, maxLines = 2)
        }
        text(c, "TalkSpark · Learn", 26f, Color.argb(200, 255, 255, 255), H - 60f, bold = true)
        return bmp
    }

    private fun text(
        c: Canvas, s: String, size: Float, color: Int, top: Float,
        bold: Boolean = false, maxLines: Int = 4, inset: Float = 0f
    ): Float {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; textSize = size
            typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
        }
        val width = (W - 2 * PAD - 2 * inset).toInt()
        val layout = StaticLayout.Builder.obtain(s, 0, s.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.05f)
            .setMaxLines(maxLines)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
            .build()
        c.save()
        c.translate(PAD + inset, top)
        layout.draw(c)
        c.restore()
        return top + layout.height
    }

    private fun chip(c: Canvas, s: String, top: Float): Float {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 30f }
        val w = paint.measureText(s) + 48f
        val r = RectF(PAD, top, PAD + w, top + 56f)
        c.drawRoundRect(r, 28f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 255, 255, 255) })
        c.drawText(s, PAD + 24f, top + 39f, paint)
        return r.bottom
    }

    /** Saves to Pictures/TalkSpark. Returns the content URI (for sharing) or null on failure. */
    @Suppress("DEPRECATION")
    fun save(context: Context, bmp: Bitmap, name: String): Uri? = runCatching {
        val safe = name.replace(Regex("[^A-Za-z0-9 _-]"), "").take(40).ifBlank { "course" }
        val display = "TalkSpark_${safe}_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, display)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/TalkSpark")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching null
            resolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } else {
            MediaStore.Images.Media.insertImage(context.contentResolver, bmp, display, "TalkSpark summary")?.let { Uri.parse(it) }
        }
    }.getOrNull()
}
