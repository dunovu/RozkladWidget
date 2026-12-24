package com.artem.rozklad

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateOne(context, manager, it) }
        scheduleTick(context)
    }
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TICK) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(ComponentName(context, ScheduleWidget::class.java)).forEach { updateOne(context, manager, it) }
            scheduleTick(context)
        }
    }
    companion object {
        const val ACTION_TICK = "com.artem.rozklad.UPDATE"
        private val lessons = mapOf(
            Calendar.MONDAY to listOf("Биология", "Математика", "Английский язык", "Румынский язык", "Гражданское образование", "Физика", "Английский язык"),
            Calendar.TUESDAY to listOf("Украинский язык", "Украинская литература", "Физкультура", "Искусство/Технологии", "Математика", "Зарубежная литература", "География/Химия"),
            Calendar.WEDNESDAY to listOf("Всемирная история", "Защита Украины/История Украины", "Гражданское образование", "Украинский язык", "Английский язык", "Информатика", "Румынский язык"),
            Calendar.THURSDAY to listOf("Физика", "Зарубежная литература", "Химия", "Математика", "География", "Физкультура", "Биология"),
            Calendar.FRIDAY to listOf("Английский язык", "Физика", "Украинская литература", "Английский язык", "История Украины", "Физкультура", "Информатика")
        )
        private val times = listOf(540 to 585, 595 to 640, 650 to 695, 705 to 750, 775 to 820, 830 to 875, 885 to 930)
        private fun clock(m: Int) = "%02d:%02d".format(m / 60, m % 60)
        private fun updateOne(context: Context, manager: AppWidgetManager, id: Int) {
            val now = Calendar.getInstance()
            val day = now.get(Calendar.DAY_OF_WEEK)
            val minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val list = lessons[day].orEmpty()
            var active = -1
            var next = -1
            times.forEachIndexed { i, t ->
                if (minute >= t.first && minute < t.second) active = i
                if (next == -1 && minute < t.first) next = i
            }
            if (active >= 0) next = active + 1
            val current = when {
                list.isEmpty() -> "Выходной"
                active >= 0 -> list.getOrElse(active) { "Уроки закончились" }
                next >= 0 -> "Перемена"
                else -> "Уроки закончились"
            }
            val currentTime = if (active >= 0) "${clock(times[active].first)} – ${clock(times[active].second)}" else ""
            val countdown = when {
                active >= 0 -> "До конца: ${times[active].second - minute} мин"
                next >= 0 -> "До следующего: ${times[next].first - minute} мин"
                list.isEmpty() -> "Сегодня выходной"
                else -> "Уроки закончились"
            }
            val nextSubject = if (next in list.indices) list[next] else if (list.isEmpty()) "Выходной" else "Нет уроков"
            val nextTime = if (next in times.indices) clock(times[next].first) else "—"
            val views = RemoteViews(context.packageName, R.layout.widget)
            views.setTextViewText(R.id.current_subject, current)
            views.setTextViewText(R.id.current_time, currentTime)
            views.setTextViewText(R.id.countdown, countdown)
            views.setTextViewText(R.id.next_subject, nextSubject)
            views.setTextViewText(R.id.next_time, nextTime)
            manager.updateAppWidget(id, views)
        }
        fun scheduleTick(context: Context) {
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = PendingIntent.getBroadcast(context, 0, Intent(context, ScheduleWidget::class.java).setAction(ACTION_TICK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            alarm.setAndAllowWhileIdle(AlarmManager.RTC, System.currentTimeMillis() + 60_000L, intent)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, ScheduleWidget::class.java))
        val update = Intent(context, ScheduleWidget::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        context.sendBroadcast(update)
    }
}
