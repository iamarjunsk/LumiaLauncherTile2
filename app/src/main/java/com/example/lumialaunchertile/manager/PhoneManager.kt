package com.example.lumialaunchertile.manager

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.lumialaunchertile.model.LiveTileContent
import com.example.lumialaunchertile.model.LiveTileType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PhoneManager(private val context: Context) {

    private fun hasCallLogPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun getRecentCalls(): LiveTileContent {
        if (!hasCallLogPermission()) {
            Log.d("PhoneManager", "No call log permission")
            return LiveTileContent(
                count = 0,
                text = "Call log permission required",
                messages = emptyList(),
                type = LiveTileType.PHONE
            )
        }

        try {
            val callsList = mutableListOf<String>()

            val projection = arrayOf(
                CallLog.Calls._ID,
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.NUMBER,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION
            )

            val sortOrder = "${CallLog.Calls.DATE} DESC LIMIT 5"

            val cursor = context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )

            cursor?.use {
                val nameIndex = it.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val numberIndex = it.getColumnIndex(CallLog.Calls.NUMBER)
                val typeIndex = it.getColumnIndex(CallLog.Calls.TYPE)
                val dateIndex = it.getColumnIndex(CallLog.Calls.DATE)

                while (it.moveToNext() && callsList.size < 5) {
                    val name = if (nameIndex >= 0) it.getString(nameIndex) else null
                    val number = if (numberIndex >= 0) it.getString(numberIndex) else null
                    val type = if (typeIndex >= 0) it.getInt(typeIndex) else CallLog.Calls.INCOMING_TYPE
                    val date = if (dateIndex >= 0) it.getLong(dateIndex) else 0L

                    val displayName = name ?: number ?: "Unknown"

                    val typeIcon = when (type) {
                        CallLog.Calls.OUTGOING_TYPE -> "↗"
                        CallLog.Calls.INCOMING_TYPE -> "↙"
                        CallLog.Calls.MISSED_TYPE -> "✕"
                        else -> "○"
                    }

                    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                    val timeStr = timeFormat.format(Date(date))

                    callsList.add("$typeIcon $displayName\n$timeStr")
                }
            }

            val callCount = callsList.size
            val mainText = when {
                callCount == 0 -> "No recent calls"
                else -> callsList.first()
            }

            Log.d("PhoneManager", "Found $callCount recent calls")

            return LiveTileContent(
                count = callCount,
                text = mainText,
                messages = callsList,
                type = LiveTileType.PHONE
            )

        } catch (e: Exception) {
            Log.e("PhoneManager", "Error reading call log", e)
            return LiveTileContent(
                count = 0,
                text = "Call log unavailable",
                messages = emptyList(),
                type = LiveTileType.PHONE
            )
        }
    }
}
