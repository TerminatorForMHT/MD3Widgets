package com.nook.widgets.widget.clock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.PathParser
import com.nook.widgets.design.SilhouetteKind
import com.nook.widgets.widget.ShapePaths
import com.nook.widgets.widget.WidgetTheme
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The analog face is rendered once per update into a compact bitmap: the silhouette
 * stays vector-sharp and the hands need no custom RemoteViews view class.
 */
object ClockFaceRenderer {

    private const val MAX_SIDE_PX = 460
    private val pathCache = mutableMapOf<SilhouetteKind, Path>()

    private fun pathFor(silhouette: SilhouetteKind): Path = pathCache.getOrPut(silhouette) {
        val data = when (silhouette) {
            SilhouetteKind.FLOWER_11 -> ShapePaths.FLOWER11
            SilhouetteKind.FLOWER_10 -> ShapePaths.FLOWER10
            SilhouetteKind.BLOB -> ShapePaths.BLOB
            SilhouetteKind.PILL -> ShapePaths.PILL
            else -> ShapePaths.FLOWER13
        }
        PathParser.createPathFromPathData(data)
    }

    fun render(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        theme: WidgetTheme,
        showSeconds: Boolean,
        dateLabel: String,
        nextAlarm: String,
    ): Bitmap {
        val scale = min(1f, MAX_SIDE_PX.toFloat() / maxOf(widthPx, heightPx).toFloat())
        val width = (widthPx * scale).toInt().coerceAtLeast(32)
        val height = (heightPx * scale).toInt().coerceAtLeast(32)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val size = min(width, height).toFloat()
        val cx = width / 2f
        val cy = height / 2f

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val hand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }

        canvas.save()
        fill.color = theme.cardColor.toArgb()
        if (theme.silhouette == SilhouetteKind.SQUIRCLE) {
            val radius = 28f * context.resources.displayMetrics.density * scale
            canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, fill)
        } else {
            canvas.scale(width / 100f, height / 100f)
            canvas.drawPath(pathFor(theme.silhouette), fill)
        }
        canvas.restore()

        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR) % 12
        val minute = calendar.get(Calendar.MINUTE)
        val second = calendar.get(Calendar.SECOND)

        hand.color = theme.onSurface.toArgb()
        hand.strokeWidth = size * 0.07f
        drawHand(canvas, hand, cx, cy, size * 0.19f, (hour + minute / 60f) * 30f)

        hand.color = theme.accent.toArgb()
        hand.strokeWidth = size * 0.064f
        drawHand(canvas, hand, cx, cy, size * 0.27f, (minute + second / 60f) * 6f)

        if (showSeconds) {
            val radians = Math.toRadians((second * 6f - 90f).toDouble())
            val radius = size * 0.30f
            fill.color = theme.tertiary.toArgb()
            canvas.drawCircle(
                cx + (radius * cos(radians)).toFloat(),
                cy + (radius * sin(radians)).toFloat(),
                size * 0.023f,
                fill,
            )
        }

        fill.color = theme.onSurface.toArgb()
        canvas.drawCircle(cx, cy, size * 0.017f, fill)

        if (dateLabel.isNotEmpty()) {
            text.color = theme.onSurfaceVariant.toArgb()
            text.textSize = size * 0.105f
            val radians = Math.toRadians(148.0)
            val radius = size * 0.335f
            val tx = cx + (radius * cos(radians)).toFloat()
            val ty = cy + (radius * sin(radians)).toFloat() + text.textSize * 0.35f
            canvas.save()
            canvas.rotate(-68f, tx, ty)
            canvas.drawText(dateLabel, tx, ty, text)
            canvas.restore()
        }

        if (nextAlarm.isNotEmpty()) {
            text.color = theme.onSurfaceVariant.toArgb()
            text.textSize = size * 0.072f
            canvas.drawText(nextAlarm, cx, cy + size * 0.34f, text)
        }

        return bitmap
    }

    private fun drawHand(canvas: Canvas, paint: Paint, cx: Float, cy: Float, length: Float, angle: Float) {
        canvas.save()
        canvas.rotate(angle, cx, cy)
        canvas.drawLine(cx, cy, cx, cy - length, paint)
        canvas.restore()
    }
}
