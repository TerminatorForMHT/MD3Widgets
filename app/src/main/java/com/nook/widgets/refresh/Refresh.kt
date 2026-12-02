package com.nook.widgets.refresh

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.nook.widgets.data.BatteryRepository
import com.nook.widgets.data.City
import com.nook.widgets.data.NewsRepository
import com.nook.widgets.data.NookStore
import com.nook.widgets.data.StoreKeys
import com.nook.widgets.data.WeatherRepository
import com.nook.widgets.data.nookDataStore
import com.nook.widgets.widget.agenda.AgendaWidget
import com.nook.widgets.widget.alarm.AlarmWidget
import com.nook.widgets.widget.battery.BatteryWidget
import com.nook.widgets.widget.clock.ClockWidget
import com.nook.widgets.widget.media.MediaWidget
import com.nook.widgets.widget.news.NewsWidget
import com.nook.widgets.widget.weather.WeatherWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import java.util.concurrent.TimeUnit

object WidgetRefresh {

    const val CLOCK_TICK_ACTION = "com.nook.widgets.action.CLOCK_TICK"
    private const val CLOCK_TICK_REQUEST = 4711
    private const val PERIODIC_WORK = "nook.periodic.refresh"

    private val widgets: List<GlanceAppWidget>
        get() = listOf(
            ClockWidget(), AlarmWidget(), WeatherWidget(), MediaWidget(),
            AgendaWidget(), NewsWidget(), BatteryWidget(),
        )

    suspend fun updateAll(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        widgets.forEach { widget ->
            manager.getGlanceIds(widget.javaClass).forEach { glanceId ->
                runCatching { widget.update(context, glanceId) }
            }
        }
    }

    suspend fun <T : GlanceAppWidget> updateType(context: Context, widget: T, clazz: Class<T>) {
        val manager = GlanceAppWidgetManager(context)
        manager.getGlanceIds(clazz).forEach { glanceId ->
            runCatching { widget.update(context, glanceId) }
        }
    }

    fun scheduleClockTick(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val next = (System.currentTimeMillis() / 60_000L + 1L) * 60_000L
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            CLOCK_TICK_REQUEST,
            Intent(context, ClockTickReceiver::class.java).setAction(CLOCK_TICK_ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (manager.canScheduleExactAlarms()) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pendingIntent)
        } else {
            manager.set(AlarmManager.RTC_WAKEUP, next, pendingIntent)
        }
    }

    fun schedulePeriodic(context: Context, minutes: Int) {
        val interval = minutes.coerceAtLeast(15).toLong()
        val request = PeriodicWorkRequestBuilder<RefreshWorker>(interval, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.REPLACE,
            request,
        )
    }
}

/** Minute-aligned redraw for the analog clock; no updatePeriodMillis is used. */
class ClockTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                WidgetRefresh.updateType(appContext, ClockWidget(), ClockWidget::class.java)
                WidgetRefresh.scheduleClockTick(appContext)
            } finally {
                pending.finish()
            }
        }
    }
}

class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                when (intent.action) {
                    Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_DATE_CHANGED -> {
                        WidgetRefresh.scheduleClockTick(appContext)
                        WidgetRefresh.schedulePeriodic(appContext, NookStore.global(appContext).refreshMinutes)
                        WidgetRefresh.updateAll(appContext)
                    }
                    Intent.ACTION_POWER_CONNECTED, Intent.ACTION_POWER_DISCONNECTED,
                    Intent.ACTION_BATTERY_LOW, Intent.ACTION_BATTERY_OKAY ->
                        WidgetRefresh.updateType(appContext, BatteryWidget(), BatteryWidget::class.java)
                    AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED ->
                        WidgetRefresh.updateType(appContext, AlarmWidget(), AlarmWidget::class.java)
                    else -> WidgetRefresh.updateAll(appContext)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val global = NookStore.global(context)

        if (BatteryRepository.isPowerSaving(context)) {
            WidgetRefresh.updateAll(context)
            return Result.success()
        }

        val cities = City.listFromJson(context.nookDataStore.data.first()[StoreKeys.CITIES])
        val snapshots = WeatherRepository.cached(context)
        val staleAfter = global.refreshMinutes * 60_000L
        cities.filter { city ->
            val fetchedAt = snapshots[city.id]?.fetchedAt ?: 0L
            System.currentTimeMillis() - fetchedAt > staleAfter
        }.forEach { city ->
            runCatching { WeatherRepository.refresh(context, city) }
        }

        val feeds = NewsRepository.feeds(context)
        if (feeds.any { System.currentTimeMillis() - it.lastFetch > staleAfter }) {
            runCatching { NewsRepository.refresh(context) }
        }

        WidgetRefresh.updateAll(context)
        return Result.success()
    }
}
