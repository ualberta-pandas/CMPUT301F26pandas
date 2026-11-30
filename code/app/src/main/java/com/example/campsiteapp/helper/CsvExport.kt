package com.example.campsiteapp.helper

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/**
 * Saves [csv] as [fileName] in the device's Downloads folder and returns where it went,
 * or null if it couldn't be saved. Uses MediaStore on Android 10+ (no storage permission
 * needed) and the app's own Downloads folder before that.
 */
fun saveCsvToDownloads(context: Context, fileName: String, csv: String): Uri? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "text/csv")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: return null
        context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
        uri
    } else {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return null
        val file = File(dir, fileName)
        file.writeText(csv)
        Uri.fromFile(file)
    }
}.getOrNull()
