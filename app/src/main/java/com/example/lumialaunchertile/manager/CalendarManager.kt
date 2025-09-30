package com.example.lumialaunchertile.manager

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.lumialaunchertile.model.LiveTileContent
import com.example.lumialaunchertile.model.LiveTileType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CalendarManager(private val context: Context) {

    private fun hasCalendarPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun getUpcomingEvents(): LiveTileContent {
        if (!hasCalendarPermission()) {
            Log.d("CalendarManager", "No calendar permission")
            return LiveTileContent(
                count = 0,
                text = "Calendar permission required",
                messages = emptyList(),
                type = LiveTileType.CALENDAR
            )
        }

        try {
            val now = System.currentTimeMillis()
            val endTime = now + (7 * 24 * 60 * 60 * 1000L) // Next 7 days

            val projection = arrayOf(
                CalendarContract.Events._ID,
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.DTEND,
                CalendarContract.Events.EVENT_LOCATION,
                CalendarContract.Events.ALL_DAY
            )

            val selection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ?"
            val selectionArgs = arrayOf(now.toString(), endTime.toString())
            val sortOrder = "${CalendarContract.Events.DTSTART} ASC"

            val cursor = context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )

            val events = mutableListOf<String>()
            var nextEventText = ""
            var eventCount = 0

            cursor?.use {
                val titleIndex = it.getColumnIndex(CalendarContract.Events.TITLE)
                val startIndex = it.getColumnIndex(CalendarContract.Events.DTSTART)
                val locationIndex = it.getColumnIndex(CalendarContract.Events.EVENT_LOCATION)
                val allDayIndex = it.getColumnIndex(CalendarContract.Events.ALL_DAY)

                while (it.moveToNext() && events.size < 5) {
                    val title = it.getString(titleIndex) ?: "Untitled Event"
                    val startTime = it.getLong(startIndex)
                    val location = if (locationIndex >= 0) it.getString(locationIndex) else null
                    val isAllDay = if (allDayIndex >= 0) it.getInt(allDayIndex) == 1 else false

                    eventCount++

                    // Format the event
                    val timeFormatted = if (isAllDay) {
                        val dateFormat = SimpleDateFormat("MMM dd", Locale.getDefault())
                        dateFormat.format(startTime)
                    } else {
                        val cal = Calendar.getInstance()
                        val now = Calendar.getInstance()
                        cal.timeInMillis = startTime

                        if (cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) &&
                            cal.get(Calendar.YEAR) == now.get(Calendar.YEAR)) {
                            // Today
                            val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                            "Today, ${timeFormat.format(startTime)}"
                        } else if (cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) + 1 &&
                            cal.get(Calendar.YEAR) == now.get(Calendar.YEAR)) {
                            // Tomorrow
                            val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                            "Tomorrow, ${timeFormat.format(startTime)}"
                        } else {
                            // Other days
                            val dateTimeFormat = SimpleDateFormat("MMM dd, h:mm a", Locale.getDefault())
                            dateTimeFormat.format(startTime)
                        }
                    }

                    val eventText = if (location != null && location.isNotEmpty()) {
                        "$timeFormatted\n$title at $location"
                    } else {
                        "$timeFormatted\n$title"
                    }

                    events.add(eventText)

                    // Set the first event as the next event
                    if (nextEventText.isEmpty()) {
                        nextEventText = eventText
                    }
                }
            }

            Log.d("CalendarManager", "Found $eventCount upcoming events in next 7 days")

            return if (events.isEmpty()) {
                LiveTileContent(
                    count = 0,
                    text = "No upcoming events",
                    messages = emptyList(),
                    type = LiveTileType.CALENDAR
                )
            } else {
                LiveTileContent(
                    count = eventCount,
                    text = nextEventText,
                    messages = events,
                    type = LiveTileType.CALENDAR
                )
            }

        } catch (e: Exception) {
            Log.e("CalendarManager", "Error reading calendar events", e)
            return LiveTileContent(
                count = 0,
                text = "Calendar unavailable",
                messages = emptyList(),
                type = LiveTileType.CALENDAR
            )
        }
    }
}
