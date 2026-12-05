package app.talkspark.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.talkspark.MainActivity
import app.talkspark.R
import app.talkspark.data.AppJson
import app.talkspark.learn.Gamification
import app.talkspark.learn.LearnState
import app.talkspark.social.SocialRepository
import kotlinx.serialization.decodeFromString
import java.io.File

/** Home-screen streak widget: shows the daily streak, XP and today's practice challenge. */
class StreakWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, views(context)) }
    }

    companion object {
        /** Refreshes every placed instance. Safe to call from any thread. */
        fun updateAll(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, StreakWidget::class.java))
                if (ids.isNotEmpty()) {
                    val v = views(context)
                    ids.forEach { manager.updateAppWidget(it, v) }
                }
            }
        }

        private fun views(context: Context): RemoteViews {
            val learn = runCatching {
                AppJson.decodeFromString<LearnState>(File(File(context.filesDir, "learn"), "state.json").readText())
            }.getOrDefault(LearnState())
            val social = SocialRepository.readFile(SocialRepository.stateFile(context))
            val streak = Gamification.displayStreak(learn)
            val today = Gamification.today().toString()
            val doneToday = learn.lastActiveDay == today

            val v = RemoteViews(context.packageName, R.layout.widget_streak)
            v.setTextViewText(R.id.widget_streak, "🔥 $streak")
            v.setTextViewText(R.id.widget_label, "day streak")
            v.setTextViewText(R.id.widget_xp, "⭐ Lv ${learn.level} · ${learn.xp} XP" + if (learn.streakFreezes > 0) " · 🧊${learn.streakFreezes}" else "")
            v.setTextViewText(
                R.id.widget_practice,
                social.activeChallenges.firstOrNull()?.let { "Today: ${it.text}" }
                    ?: if (doneToday) "✓ Streak safe for today" else "Do a 2-minute lesson to keep your streak"
            )
            val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val pi = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            v.setOnClickPendingIntent(R.id.widget_root, pi)
            return v
        }
    }
}
