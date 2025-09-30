package com.example.lumialaunchertile.manager

import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.example.lumialaunchertile.model.LiveTileContent
import com.example.lumialaunchertile.model.LiveTileType

data class SmsMessage(
    val address: String,
    val body: String,
    val date: Long,
    val read: Boolean
)

class SmsManager(private val context: Context) {

    fun hasReadSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun getUnreadMessagesInfo(): LiveTileContent {
        if (!hasReadSmsPermission()) {
            return LiveTileContent(count = 0, text = "Grant SMS permission", messages = emptyList(), type = LiveTileType.MESSAGE)
        }

        try {
            val uri = Telephony.Sms.Inbox.CONTENT_URI
            // CRITICAL: Only count UNREAD messages (READ = 0 means unread)
            val selection = "${Telephony.Sms.READ} = ?"
            val selectionArgs = arrayOf("0")  // 0 = unread, 1 = read

            // Step 1: Get the actual total count of UNREAD messages ONLY (without LIMIT)
            val countCursor: Cursor? = context.contentResolver.query(
                uri,
                arrayOf(Telephony.Sms._ID),
                selection,
                selectionArgs,
                null
            )

            val actualUnreadCount = countCursor?.use { it.count } ?: 0
            countCursor?.close()

            android.util.Log.d("SmsManager", "Total UNREAD messages count: $actualUnreadCount")

            if (actualUnreadCount == 0) {
                return LiveTileContent(count = 0, text = "No new messages", messages = emptyList(), type = LiveTileType.MESSAGE)
            }

            // Step 2: Get the recent 5 UNREAD messages for display (still filtering READ = 0)
            val projection = arrayOf(
                Telephony.Sms._ID,
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.READ
            )
            val sortOrder = "${Telephony.Sms.DATE} DESC LIMIT 5"

            val messagesCursor: Cursor? = context.contentResolver.query(
                uri,
                projection,
                selection,  // Still using READ = 0 filter
                selectionArgs,
                sortOrder
            )

            val messagesList = mutableListOf<String>()

            messagesCursor?.use {
                android.util.Log.d("SmsManager", "Fetched ${it.count} recent UNREAD messages for preview")

                // Collect up to 5 recent UNREAD messages for display
                while (it.moveToNext() && messagesList.size < 5) {
                    val bodyIndex = it.getColumnIndex(Telephony.Sms.BODY)
                    val addressIndex = it.getColumnIndex(Telephony.Sms.ADDRESS)
                    val readIndex = it.getColumnIndex(Telephony.Sms.READ)

                    val body = if (bodyIndex != -1) it.getString(bodyIndex) ?: "" else ""
                    val address = if (addressIndex != -1) it.getString(addressIndex) ?: "Unknown" else "Unknown"
                    val isRead = if (readIndex != -1) it.getInt(readIndex) else 1

                    // Double-check: Only include if it's actually unread (READ = 0)
                    if (isRead == 0) {
                        // Format: "Sender: Message preview"
                        messagesList.add("$address: $body")
                        android.util.Log.d("SmsManager", "Added unread message from: $address")
                    }
                }
            }
            messagesCursor?.close()

            // Primary text is the most recent message
            val primaryText = messagesList.firstOrNull() ?: "No messages"

            android.util.Log.d("SmsManager", "Returning LiveTileContent with $actualUnreadCount UNREAD messages")

            return LiveTileContent(
                count = actualUnreadCount,  // ONLY UNREAD messages count
                text = primaryText,
                messages = messagesList,
                type = LiveTileType.MESSAGE
            )
        } catch (e: Exception) {
            e.printStackTrace()
            return LiveTileContent(count = 0, text = "Error reading SMS", messages = emptyList(), type = LiveTileType.MESSAGE)
        }

        return LiveTileContent(count = 0, text = "No messages", messages = emptyList(), type = LiveTileType.MESSAGE)
    }

    fun getAllMessages(limit: Int = 50): List<SmsMessage> {
        if (!hasReadSmsPermission()) {
            return emptyList()
        }

        val messages = mutableListOf<SmsMessage>()

        try {
            val uri = Uri.parse("content://sms/inbox")
            val projection = arrayOf(
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.READ
            )
            val sortOrder = "${Telephony.Sms.DATE} DESC LIMIT $limit"

            val cursor: Cursor? = context.contentResolver.query(
                uri,
                projection,
                null,
                null,
                sortOrder
            )

            cursor?.use {
                val addressIndex = it.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIndex = it.getColumnIndex(Telephony.Sms.BODY)
                val dateIndex = it.getColumnIndex(Telephony.Sms.DATE)
                val readIndex = it.getColumnIndex(Telephony.Sms.READ)

                while (it.moveToNext()) {
                    val address = if (addressIndex != -1) it.getString(addressIndex) ?: "Unknown" else "Unknown"
                    val body = if (bodyIndex != -1) it.getString(bodyIndex) ?: "" else ""
                    val date = if (dateIndex != -1) it.getLong(dateIndex) else 0L
                    val read = if (readIndex != -1) it.getInt(readIndex) == 1 else false

                    messages.add(SmsMessage(address, body, date, read))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return messages
    }
}