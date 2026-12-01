package com.example.lutapply

import android.content.Context
import android.net.Uri
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object VideoProcessor {

    data class Result(val galleryUri: Uri?, val outputFile: File)

    /**
     * Video par LUT apply karta hai.
     * - CRF aur preset user settings se aate hain
     * - Audio bit-by-bit copy (100% preserved)
     * - Quality ~0% loss (visually lossless at CRF 10)
     */
    suspend fun applyLut(
        context: Context,
        videoFile: File,
        lutFile: File,
        onProgress: (String) -> Unit = {}
    ): Result = withContext(Dispatchers.IO) {

        // Settings check
        val (crf, preset) = SettingsManager.getEffectiveSettings(context)

        // Output file
        val outputFile = File(context.cacheDir, "output_${System.currentTimeMillis()}.mp4")

        // FFmpeg command build
        val cmd = buildString {
            append("-y ")
            append("-i \"${videoFile.absolutePath}\" ")
            append("-vf \"lut3d='${lutFile.absolutePath}'\" ")
            append("-c:v libx264 ")
            append("-crf $crf ")
            append("-preset $preset ")
            append("-pix_fmt yuv420p ")
            append("-movflags +faststart ")
            append("-c:a copy ")
            append("\"${outputFile.absolutePath}\"")
        }

        onProgress("FFmpeg start ho raha hai... (CRF $crf, $preset)")

        val session = FFmpegKit.execute(cmd)
        val returnCode = session.returnCode

        if (ReturnCode.isSuccess(returnCode)) {
            onProgress("Gallery mein save ho raha hai...")
            val galleryUri = try {
                FileHelper.saveToGallery(context, outputFile)
            } catch (e: Exception) {
                if (outputFile.exists()) outputFile.delete()
                throw RuntimeException("Gallery save fail: ${e.message}")
            }
            onProgress("Ho gaya!")
            Result(galleryUri, outputFile)
        } else {
            if (outputFile.exists()) outputFile.delete()
            val logs = session.failStackTrace ?: session.allLogsAsString ?: "Unknown error"
            throw RuntimeException("FFmpeg fail: $logs")
        }
    }
}
