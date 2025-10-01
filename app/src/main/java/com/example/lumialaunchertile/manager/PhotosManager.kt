package com.example.lumialaunchertile.manager

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.lumialaunchertile.model.LiveTileContent
import com.example.lumialaunchertile.model.LiveTileType

class PhotosManager(private val context: Context) {

    private fun hasMediaPermission(): Boolean {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun getRecentPhotos(): LiveTileContent {
        if (!hasMediaPermission()) {
            Log.d("PhotosManager", "No media permission")
            return LiveTileContent(
                count = 0,
                text = "Photos permission required",
                photoUris = emptyList(),
                type = LiveTileType.PHOTOS
            )
        }

        try {
            val photoUris = mutableListOf<String>()

            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DATA,
                MediaStore.Images.Media.DATE_TAKEN
            )

            val sortOrder = "${MediaStore.Images.Media.DATE_TAKEN} DESC"

            val cursor = context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )

            cursor?.use {
                val dataIndex = it.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)

                // Get up to 20 recent photos
                while (it.moveToNext() && photoUris.size < 20) {
                    val photoPath = it.getString(dataIndex)
                    if (!photoPath.isNullOrEmpty()) {
                        photoUris.add("file://$photoPath")
                    }
                }
            }

            val photoCount = photoUris.size
            val mainText = when (photoCount) {
                0 -> "No photos found"
                1 -> "1 photo"
                else -> "$photoCount photos"
            }

            Log.d("PhotosManager", "Found $photoCount photos")

            return LiveTileContent(
                count = photoCount,
                text = mainText,
                photoUris = photoUris,
                type = LiveTileType.PHOTOS
            )

        } catch (e: Exception) {
            Log.e("PhotosManager", "Error reading photos", e)
            return LiveTileContent(
                count = 0,
                text = "Photos unavailable",
                photoUris = emptyList(),
                type = LiveTileType.PHOTOS
            )
        }
    }
}
