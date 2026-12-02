package com.nook.widgets.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

data class BatteryState(
    val percent: Int = 0,
    val charging: Boolean = false,
    val plugged: Int = 0,
    val temperatureC: Float = 0f,
) {
    val low: Boolean get() = percent in 1..19
}

object BatteryRepository {

    fun read(context: Context): BatteryState {
        val intent: Intent? = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        if (intent == null) {
            val manager = context.getSystemService(BatteryManager::class.java)
            val percent = manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 0
            return BatteryState(percent = percent)
        }
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val temperature = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
        return BatteryState(
            percent = (level * 100f / scale).toInt().coerceIn(0, 100),
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL,
            plugged = plugged,
            temperatureC = temperature,
        )
    }

    fun chargingLabel(state: BatteryState): String = when {
        state.plugged == BatteryManager.BATTERY_PLUGGED_AC -> "正在交流充电"
        state.plugged == BatteryManager.BATTERY_PLUGGED_USB -> "正在 USB 充电"
        state.plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS -> "正在无线充电"
        state.charging -> "正在充电"
        state.low -> "电量偏低"
        else -> "电池状态"
    }

    fun isPowerSaving(context: Context): Boolean {
        val manager = context.getSystemService(android.os.PowerManager::class.java)
        return manager?.isPowerSaveMode == true
    }
}
