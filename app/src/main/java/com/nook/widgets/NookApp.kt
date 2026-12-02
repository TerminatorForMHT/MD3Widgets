package com.nook.widgets

import android.app.Application
import com.nook.widgets.data.NookStore
import com.nook.widgets.refresh.WidgetRefresh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NookApp : Application() {

    override fun onCreate() {
        super.onCreate()
        WidgetRefresh.scheduleClockTick(this)
        CoroutineScope(Dispatchers.Default).launch {
            WidgetRefresh.schedulePeriodic(this@NookApp, NookStore.global(this@NookApp).refreshMinutes)
        }
    }
}
