package com.nook.widgets.data

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NextAlarm(
    val hasAlarm: Boolean = false,
    val triggerAt: Long = 0L,
    val showIntent: android.app.PendingIntent? = null,
) {
    fun timeText(): String {
        if (!hasAlarm) return "未设置闹钟"
        val format = SimpleDateFormat("HH:mm", Locale.getDefault())
        return format.format(Date(triggerAt))
    }

    fun dayText(): String {
        if (!hasAlarm) return ""
        val target = java.util.Calendar.getInstance().apply { timeInMillis = triggerAt }
        val today = java.util.Calendar.getInstance()
        val sameDay = target.get(java.util.Calendar.YEAR) == today.get(java.util.Calendar.YEAR) &&
            target.get(java.util.Calendar.DAY_OF_YEAR) == today.get(java.util.Calendar.DAY_OF_YEAR)
        if (sameDay) return "今天"
        val tomorrow = (today.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_YEAR, 1) }
        val isTomorrow = target.get(java.util.Calendar.YEAR) == tomorrow.get(java.util.Calendar.YEAR) &&
            target.get(java.util.Calendar.DAY_OF_YEAR) == tomorrow.get(java.util.Calendar.DAY_OF_YEAR)
        if (isTomorrow) return "明天"
        return when (target.get(java.util.Calendar.DAY_OF_WEEK)) {
            java.util.Calendar.MONDAY -> "周一"
            java.util.Calendar.TUESDAY -> "周二"
            java.util.Calendar.WEDNESDAY -> "周三"
            java.util.Calendar.THURSDAY -> "周四"
            java.util.Calendar.FRIDAY -> "周五"
            java.util.Calendar.SATURDAY -> "周六"
            else -> "周日"
        }
    }

    fun countdownText(): String {
        if (!hasAlarm) return ""
        val diff = triggerAt - System.currentTimeMillis()
        if (diff <= 0) return "已到时间"
        val minutes = diff / 60_000L
        return when {
            minutes < 60 -> "$minutes 分钟后"
            minutes < 60 * 24 -> "${minutes / 60} 小时 ${minutes % 60} 分后"
            else -> "${minutes / (60 * 24)} 天后"
        }
    }
}

object AlarmRepository {

    fun next(context: Context): NextAlarm {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return NextAlarm()
        val info = manager.nextAlarmClock ?: return NextAlarm()
        return NextAlarm(
            hasAlarm = true,
            triggerAt = info.triggerTime,
            showIntent = info.showIntent,
        )
    }

    /** The system owns alarm state: the switch is a doorway, never a proxy. */
    fun openClockIntent(context: Context): Intent =
        Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun openClockApp(context: Context) {
        runCatching { context.startActivity(openClockIntent(context)) }
    }
}
