package com.example.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

object MediaFileHelper {

    fun createTempVideoCaptureUri(context: Context): Pair<Uri, String> {
        val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
        val file = File(mediaDir, "vid_${UUID.randomUUID()}.mp4")
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return contentUri to file.absolutePath
    }

    fun copyPickedMediaToAppStorage(context: Context, sourceUri: Uri, extension: String): String? {
        return runCatching {
            val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
            val destFile = File(mediaDir, "media_${UUID.randomUUID()}.$extension")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (destFile.exists() && destFile.length() > 0L) destFile.absolutePath else null
        }.getOrNull()
    }
}
