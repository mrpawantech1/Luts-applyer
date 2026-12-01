package com.example.lutapply

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream

object FileHelper {

    /**
     * Content URI (gallery/file picker) se cache directory mein copy karta hai.
     * FFmpeg ko real file path chahiye hota hai.
     */
    fun copyToCache(context: Context, uri: Uri, fileName: String): File {
        val destFile = File(context.cacheDir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        } ?: throw RuntimeException("File copy nahi ho payi. URI: $uri")
        return destFile
    }

    /**
     * FFmpeg output ko gallery mein save karta hai.
     * Android 10+ ke liye MediaStore API, purane ke liye direct file + scan.
     * Return: gallery URI (share/preview ke liye).
     */
    fun saveToGallery(context: Context, sourceFile: File): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveViaMediaStore(context, sourceFile)
        } else {
            saveViaLegacyPath(context, sourceFile)
        }
    }

    private fun saveViaMediaStore(context: Context, sourceFile: File): Uri? {
        val displayName = "LUT_${System.currentTimeMillis()}.mp4"
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/LUTApply")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }

        val collection = MediaStore.Video.Media.getContentUri(
            MediaStore.VOLUME_EXTERNAL_PRIMARY
        )

        val uri = context.contentResolver.insert(collection, values)
            ?: throw RuntimeException("MediaStore mein entry nahi ban payi")

        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { inp -> inp.copyTo(out) }
            } ?: throw RuntimeException("Output stream nahi khula")

            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            return uri
        } catch (e: Exception) {
            context.contentResolver.delete(uri, null, null)
            throw e
        }
    }

    @Suppress("DEPRECATION")
    private fun saveViaLegacyPath(context: Context, sourceFile: File): Uri? {
        val moviesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
        val appDir = File(moviesDir, "LUTApply")
        if (!appDir.exists()) appDir.mkdirs()

        val destFile = File(appDir, "LUT_${System.currentTimeMillis()}.mp4")
        sourceFile.copyTo(destFile, overwrite = true)

        MediaScannerConnection.scanFile(
            context,
            arrayOf(destFile.absolutePath),
            arrayOf("video/mp4"),
            null
        )
        return Uri.fromFile(destFile)
    }

    fun clearCache(context: Context) {
        context.cacheDir.listFiles()?.forEach { it.delete() }
    }
}
