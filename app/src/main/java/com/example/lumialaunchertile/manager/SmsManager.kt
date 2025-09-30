package com.example.lumialaunchertile.manager

import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.example.lumialaunchertile.model.LiveTileContent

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
            return LiveTileContent(count = 0, text = "Grant SMS permission")
        }

        try {
            val uri = Uri.parse("content://sms/inbox")
            val projection = arrayOf(
                Telephony.Sms._ID,
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.READ
            )
            val selection = "${Telephony.Sms.READ} = ?"
            val selectionArgs = arrayOf("0")
            val sortOrder = "${Telephony.Sms.DATE} DESC"

            val cursor: Cursor? = context.contentResolver.query(
                uri,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )

            cursor?.use {
                val unreadCount = it.count

                if (unreadCount == 0) {
                    return LiveTileContent(count = 0, text = "No new messages")
                }

                // Get the most recent unread message
                if (it.moveToFirst()) {
                    val bodyIndex = it.getColumnIndex(Telephony.Sms.BODY)
                    val addressIndex = it.getColumnIndex(Telephony.Sms.ADDRESS)

                    val body = if (bodyIndex != -1) it.getString(bodyIndex) ?: "" else ""
                    val address = if (addressIndex != -1) it.getString(addressIndex) ?: "Unknown" else "Unknown"

                    // Format: "Sender: Message preview"
                    val displayText = "$address: $body"

                    return LiveTileContent(
                        count = unreadCount,
                        text = displayText
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return LiveTileContent(count = 0, text = "Error reading SMS")
        }

        return LiveTileContent(count = 0, text = "No messages")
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