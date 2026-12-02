package com.nook.widgets

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.nook.widgets.data.GlobalConfig
import com.nook.widgets.data.NookStore
import com.nook.widgets.refresh.WidgetRefresh
import com.nook.widgets.ui.AppearanceScreen
import com.nook.widgets.ui.GalleryScreen
import com.nook.widgets.ui.NewsScreen
import com.nook.widgets.ui.NookAppTheme
import com.nook.widgets.ui.WeatherScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (intent.getStringExtra("request_permission") == "calendar" &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR), 1001)
        }

        val initialTab = when (intent.getStringExtra("open")) {
            "news" -> 1
            "weather" -> 1
            else -> 0
        }

        setContent { NookRoot(this, initialTab) }
    }
}

@Composable
private fun NookRoot(
    activity: ComponentActivity,
    initialTab: Int,
) {
    val context = activity
    val global by NookStore.globalFlow(context).collectAsState(initial = GlobalConfig())
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(initialTab) }
    var dataTab by remember { mutableIntStateOf(0) }

    NookAppTheme(
        context = context,
        colorMode = global.colorMode,
        themeMode = global.appThemeMode,
    ) {
        val save: (GlobalConfig) -> Unit = { updated ->
            scope.launch {
                NookStore.updateGlobal(context) { updated }
                WidgetRefresh.schedulePeriodic(context, updated.refreshMinutes)
                WidgetRefresh.updateAll(context)
            }
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    NavigationBarItem(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        icon = { Icon(painterResource(R.drawable.ic_grid), null, Modifier.size(24.dp)) },
                        label = { Text("组件") },
                    )
                    NavigationBarItem(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        icon = { Icon(painterResource(R.drawable.ic_article), null, Modifier.size(24.dp)) },
                        label = { Text("数据源") },
                    )
                    NavigationBarItem(
                        selected = tab == 2,
                        onClick = { tab = 2 },
                        icon = { Icon(painterResource(R.drawable.ic_tune), null, Modifier.size(24.dp)) },
                        label = { Text("外观") },
                    )
                }
            },
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                when (tab) {
                    0 -> GalleryScreen(context) { target ->
                        activity.startActivity(
                            android.content.Intent(context, com.nook.widgets.config.WidgetConfigActivity::class.java)
                                .putExtra("provider", target.name)
                        )
                    }
                    1 -> androidx.compose.foundation.layout.Column {
                        androidx.compose.material3.TabRow(
                            selectedTabIndex = dataTab,
                            containerColor = MaterialTheme.colorScheme.background,
                            contentColor = MaterialTheme.colorScheme.primary,
                        ) {
                            androidx.compose.material3.Tab(
                                selected = dataTab == 0,
                                onClick = { dataTab = 0 },
                                modifier = Modifier.height(52.dpValue()),
                            ) {
                                Text("天气", style = MaterialTheme.typography.titleSmall)
                            }
                            androidx.compose.material3.Tab(
                                selected = dataTab == 1,
                                onClick = { dataTab = 1 },
                                modifier = Modifier.height(52.dpValue()),
                            ) {
                                Text("新闻", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                        if (dataTab == 0) WeatherScreen(context, global, save)
                        else NewsScreen(context)
                    }
                    else -> AppearanceScreen(context, global, save)
                }
            }
        }
    }
}

private fun Int.dpValue() = androidx.compose.ui.unit.Dp(this.toFloat())
