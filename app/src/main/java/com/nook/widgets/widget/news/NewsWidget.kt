package com.nook.widgets.widget.news

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.text.Text
import com.nook.widgets.data.Article
import com.nook.widgets.data.NewsRepository
import com.nook.widgets.data.NookStore
import com.nook.widgets.design.SilhouetteKind
import com.nook.widgets.design.TypeRole
import com.nook.widgets.widget.NookCard
import com.nook.widgets.widget.WidgetTheme
import com.nook.widgets.widget.glanceStyle
import com.nook.widgets.widget.isLarge
import com.nook.widgets.widget.provider
import com.nook.widgets.widget.resolveTheme

private val linkKey = ActionParameters.Key<String>("article_link")

class NewsWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val config = NookStore.widgetConfig(context, appWidgetId)
        val theme = resolveTheme(context, config, SilhouetteKind.PILL)
        val articles = NewsRepository.articles(context)
            .let { all ->
                if (config.feedIds.isEmpty()) all else all.filter { it.feedId in config.feedIds }
            }
        provideContent { NewsContent(context, theme, articles) }
    }

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        NookStore.clearWidget(context, GlanceAppWidgetManager(context).getAppWidgetId(glanceId))
    }
}

@Composable
private fun NewsContent(context: Context, theme: WidgetTheme, articles: List<Article>) {
    val size = LocalSize.current
    val large = isLarge(size)

    if (articles.isEmpty()) {
        NookCard(theme = theme, size = size) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "添加第一个订阅源",
                    style = TypeRole.TitleMedium.glanceStyle(color = theme.onSurface.provider(), emphasized = true),
                    maxLines = 1,
                    modifier = GlanceModifier.clickable(
                        actionStartActivity(
                            android.content.Intent(context, com.nook.widgets.MainActivity::class.java)
                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                .putExtra("open", "news")
                        )
                    ),
                )
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = "支持 RSS 与 Atom",
                    style = TypeRole.LabelMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                    maxLines = 1,
                )
            }
        }
        return
    }

    val lead = articles.first()
    NookCard(theme = theme, size = size) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Text(
                text = lead.feedTitle,
                style = TypeRole.LabelMedium.glanceStyle(color = theme.tertiary.provider()),
                maxLines = 1,
            )
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = lead.title,
                style = TypeRole.HeadlineSmall.glanceStyle(color = theme.onSurface.provider(), emphasized = true),
                maxLines = if (large) 2 else 2,
                modifier = GlanceModifier.clickable(openArticle(lead)),
            )
            Spacer(GlanceModifier.height(2.dp))
            Text(
                text = "${NewsRepository.ageLabel(lead.publishedAt)} · " +
                    "${NewsRepository.readingMinutes(lead)} 分钟阅读",
                style = TypeRole.LabelSmall.glanceStyle(color = theme.outline.provider()),
                maxLines = 1,
            )
            if (large) {
                Spacer(GlanceModifier.height(8.dp))
                articles.drop(1).take(
                    when (theme.density) {
                        com.nook.widgets.design.Density.COMPACT -> 2
                        com.nook.widgets.design.Density.DETAILED -> 4
                        else -> 3
                    }
                ).forEach { article ->
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().height(24.dp)
                            .clickable(openArticle(article)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = article.title,
                            style = TypeRole.BodyMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight(),
                        )
                        Spacer(GlanceModifier.width(8.dp))
                        Text(
                            text = NewsRepository.ageLabel(article.publishedAt),
                            style = TypeRole.LabelSmall.glanceStyle(color = theme.outline.provider()),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private fun openArticle(article: Article) = actionStartActivity(
    android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(article.link))
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
)

class NewsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NewsWidget()
}
