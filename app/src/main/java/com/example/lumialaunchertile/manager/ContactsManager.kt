package com.example.lumialaunchertile.manager

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.lumialaunchertile.model.LiveTileContent
import com.example.lumialaunchertile.model.LiveTileType

class ContactsManager(private val context: Context) {

    private fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun getRecentContacts(): LiveTileContent {
        if (!hasContactsPermission()) {
            Log.d("ContactsManager", "No contacts permission")
            return LiveTileContent(
                count = 0,
                text = "Contacts permission required",
                messages = emptyList(),
                contactPhotoUris = emptyList(),
                type = LiveTileType.CONTACTS
            )
        }

        try {
            val contactsList = mutableListOf<String>()
            val photoUris = mutableListOf<String>()

            val projection = arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME,
                ContactsContract.Contacts.HAS_PHONE_NUMBER,
                ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
                ContactsContract.Contacts.STARRED
            )

            // Query for starred/favorite contacts first
            val selection = "${ContactsContract.Contacts.STARRED} = 1"
            val sortOrder = "${ContactsContract.Contacts.DISPLAY_NAME} ASC"

            val cursor = context.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )

            cursor?.use {
                val nameIndex = it.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                val hasPhoneIndex = it.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)
                val photoUriIndex = it.getColumnIndex(ContactsContract.Contacts.PHOTO_THUMBNAIL_URI)

                // Fetch ALL favorite contacts (no limit)
                while (it.moveToNext()) {
                    val name = if (nameIndex >= 0) it.getString(nameIndex) else null
                    val hasPhone = if (hasPhoneIndex >= 0) it.getInt(hasPhoneIndex) > 0 else false
                    val photoUri = if (photoUriIndex >= 0) it.getString(photoUriIndex) else null

                    if (!name.isNullOrEmpty() && hasPhone) {
                        contactsList.add(name)
                        if (!photoUri.isNullOrEmpty()) {
                            photoUris.add(photoUri)
                        }
                    }
                }
            }

            val contactCount = contactsList.size
            val mainText = when (contactCount) {
                0 -> "No favorite contacts"
                1 -> contactsList.first()
                else -> "${contactsList.first()} and ${contactCount - 1} more"
            }

            Log.d("ContactsManager", "Found $contactCount favorite contacts, ${photoUris.size} with photos")

            return LiveTileContent(
                count = contactCount,
                text = mainText,
                messages = contactsList,
                contactPhotoUris = photoUris,
                type = LiveTileType.CONTACTS
            )

        } catch (e: Exception) {
            Log.e("ContactsManager", "Error reading contacts", e)
            return LiveTileContent(
                count = 0,
                text = "Contacts unavailable",
                messages = emptyList(),
                contactPhotoUris = emptyList(),
                type = LiveTileType.CONTACTS
            )
        }
    }
}
