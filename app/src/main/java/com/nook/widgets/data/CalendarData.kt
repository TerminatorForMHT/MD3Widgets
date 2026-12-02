package com.nook.widgets.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

data class AgendaEvent(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val color: Int?,
)

object CalendarRepository {

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun today(context: Context): List<AgendaEvent> = withContext(Dispatchers.IO) {
        if (!hasPermission(context)) return@withContext emptyList()

        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val endOfDay = startOfDay + 24 * 60 * 60 * 1000

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_COLOR,
        )
        val selection = "${CalendarContract.Instances.BEGIN} >= ? AND ${CalendarContract.Instances.BEGIN} < ?"
        val events = mutableListOf<AgendaEvent>()
        runCatching {
            context.contentResolver.query(
                CalendarContract.Instances.CONTENT_URI.buildUpon()
                    .appendPath(startOfDay.toString())
                    .appendPath(endOfDay.toString())
                    .build(),
                projection,
                selection,
                arrayOf(startOfDay.toString(), endOfDay.toString()),
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { cursor ->
                while (cursor.moveToNext() && events.size < 12) {
                    val colorIndex = cursor.getColumnIndex(CalendarContract.Instances.EVENT_COLOR)
                    events += AgendaEvent(
                        id = cursor.getLong(0),
                        title = cursor.getString(1) ?: "未命名事件",
                        startMillis = cursor.getLong(2),
                        endMillis = cursor.getLong(3),
                        allDay = cursor.getInt(4) == 1,
                        color = if (colorIndex >= 0 && !cursor.isNull(colorIndex)) cursor.getInt(colorIndex) else null,
                    )
                }
            }
        }
        events
    }

    fun detailIntent(eventId: Long): android.content.Intent =
        android.content.Intent(android.content.Intent.ACTION_VIEW).setData(
            ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        )

    fun agendaIntent(): android.content.Intent =
        android.content.Intent(android.content.Intent.ACTION_VIEW).setData(
            CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
        )
}
