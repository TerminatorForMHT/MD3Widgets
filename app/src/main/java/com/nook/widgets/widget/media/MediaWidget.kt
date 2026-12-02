package com.nook.widgets.widget.media

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.components.CircleIconButton
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import com.nook.widgets.R
import com.nook.widgets.data.MediaRepository
import com.nook.widgets.data.NowPlaying
import com.nook.widgets.data.NookStore
import com.nook.widgets.design.SilhouetteKind
import com.nook.widgets.design.TypeRole
import com.nook.widgets.widget.NookCard
import com.nook.widgets.widget.WidgetTheme
import com.nook.widgets.widget.glanceStyle
import com.nook.widgets.widget.provider
import com.nook.widgets.widget.resolveTheme

private val actionKey = ActionParameters.Key<String>("media_action")
private const val ACTION_TOGGLE = "toggle"
private const val ACTION_NEXT = "next"
private const val ACTION_PREVIOUS = "previous"
private const val ACTION_LIKE = "like"

class MediaWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val config = NookStore.widgetConfig(context, appWidgetId)
        val theme = resolveTheme(context, config, SilhouetteKind.BLOB)
        val permitted = MediaRepository.hasNotificationAccess(context)
        val nowPlaying = if (permitted) MediaRepository.current(context) else NowPlaying()
        provideContent { MediaContent(context, theme, permitted, nowPlaying) }
    }

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        NookStore.clearWidget(context, GlanceAppWidgetManager(context).getAppWidgetId(glanceId))
    }
}

@Composable
private fun MediaContent(
    context: Context,
    theme: WidgetTheme,
    permitted: Boolean,
    nowPlaying: NowPlaying,
) {
    val size = LocalSize.current
    val wide = size.width > size.height * 1.4f

    if (!permitted) {
        val openSettings = actionStartActivity(
            android.content.Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        NookCard(theme = theme, size = size) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "开启媒体访问",
                    style = TypeRole.TitleMedium.glanceStyle(color = theme.onSurface.provider(), emphasized = true),
                    maxLines = 1,
                    modifier = GlanceModifier.clickable(openSettings),
                )
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = "需要通知使用权",
                    style = TypeRole.LabelMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                    maxLines = 1,
                )
            }
        }
        return
    }

    if (!nowPlaying.hasSession) {
        NookCard(theme = theme, size = size) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "未在播放",
                    style = TypeRole.TitleMedium.glanceStyle(color = theme.onSurface.provider()),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = "打开最近使用的音乐应用",
                    style = TypeRole.LabelMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                    maxLines = 1,
                )
            }
        }
        return
    }

    NookCard(theme = theme, size = size) {
        if (!wide) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircleIconButton(
                        ImageProvider(R.drawable.ic_prev),
                        "上一首",
                        mediaAction(ACTION_PREVIOUS),
                        GlanceModifier.size(44.dp),
                        nowPlaying.canSkipPrevious,
                        theme.secondaryContainer.provider(),
                        theme.onSecondaryContainer.provider(),
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    CircleIconButton(
                        ImageProvider(if (nowPlaying.isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                        if (nowPlaying.isPlaying) "暂停" else "播放",
                        mediaAction(ACTION_TOGGLE),
                        GlanceModifier.size(56.dp),
                        true,
                        theme.accent.provider(),
                        theme.colors.onPrimary.provider(),
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    CircleIconButton(
                        ImageProvider(R.drawable.ic_next),
                        "下一首",
                        mediaAction(ACTION_NEXT),
                        GlanceModifier.size(44.dp),
                        nowPlaying.canSkipNext,
                        theme.secondaryContainer.provider(),
                        theme.onSecondaryContainer.provider(),
                    )
                }
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = nowPlaying.title.ifBlank { "正在播放" },
                    style = TypeRole.LabelMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                    maxLines = 1,
                )
            }
        } else {
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = nowPlaying.title.ifBlank { "未知曲目" },
                            style = TypeRole.TitleLarge.glanceStyle(color = theme.onSurface.provider(), emphasized = true),
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = nowPlaying.artist.ifBlank { "未知艺术家" },
                        style = TypeRole.BodyMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircleIconButton(
                            ImageProvider(R.drawable.ic_prev),
                            "上一首",
                            mediaAction(ACTION_PREVIOUS),
                            GlanceModifier.size(44.dp),
                            nowPlaying.canSkipPrevious,
                            theme.secondaryContainer.provider(),
                            theme.onSecondaryContainer.provider(),
                        )
                        Spacer(GlanceModifier.width(8.dp))
                        CircleIconButton(
                            ImageProvider(if (nowPlaying.isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                            if (nowPlaying.isPlaying) "暂停" else "播放",
                            mediaAction(ACTION_TOGGLE),
                            GlanceModifier.size(48.dp),
                            true,
                            theme.accent.provider(),
                            theme.colors.onPrimary.provider(),
                        )
                        Spacer(GlanceModifier.width(8.dp))
                        CircleIconButton(
                            ImageProvider(R.drawable.ic_next),
                            "下一首",
                            mediaAction(ACTION_NEXT),
                            GlanceModifier.size(44.dp),
                            nowPlaying.canSkipNext,
                            theme.secondaryContainer.provider(),
                            theme.onSecondaryContainer.provider(),
                        )
                        if (nowPlaying.ratingType != 0) {
                            Spacer(GlanceModifier.width(8.dp))
                            CircleIconButton(
                                ImageProvider(R.drawable.ic_heart),
                                "喜欢",
                                mediaAction(ACTION_LIKE),
                                GlanceModifier.size(40.dp),
                                nowPlaying.liked != false,
                                theme.tertiaryContainer.provider(),
                                theme.onTertiaryContainer.provider(),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun mediaAction(value: String): Action =
    actionRunCallback<MediaActionCallback>(actionParametersOf(actionKey to value))

class MediaActionCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        when (parameters[actionKey]) {
            ACTION_TOGGLE -> MediaRepository.togglePlayPause(context)
            ACTION_NEXT -> MediaRepository.next(context)
            ACTION_PREVIOUS -> MediaRepository.previous(context)
            ACTION_LIKE -> MediaRepository.toggleLike(context)
        }
        MediaWidget().update(context, glanceId)
    }
}

class MediaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MediaWidget()
}
