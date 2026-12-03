package com.example.lutapply

import android.content.Context
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object PreviewGenerator {

    data class Preview(val original: File, val withLut: File)

    suspend fun generate(
        context: Context,
        videoFile: File,
        lutFile: File,
        frameTimeSeconds: Int = 2
    ): Preview = withContext(Dispatchers.IO) {

        val originalFrame = File(context.cacheDir, "preview_original.jpg")
        val lutFrame = File(context.cacheDir, "preview_lut.jpg")

        if (originalFrame.exists()) originalFrame.delete()
        if (lutFrame.exists()) lutFrame.delete()

        val extractCmd = "-y -ss $frameTimeSeconds -i \"${videoFile.absolutePath}\" " +
                "-frames:v 1 -q:v 2 \"${originalFrame.absolutePath}\""

        val extractSession = FFmpegKit.execute(extractCmd)
        if (!ReturnCode.isSuccess(extractSession.returnCode) || !originalFrame.exists()) {
            val fallbackCmd = "-y -i \"${videoFile.absolutePath}\" " +
                    "-frames:v 1 -q:v 2 \"${originalFrame.absolutePath}\""
            val fallbackSession = FFmpegKit.execute(fallbackCmd)
            if (!ReturnCode.isSuccess(fallbackSession.returnCode) || !originalFrame.exists()) {
                throw RuntimeException("Frame extract fail: ${extractSession.failStackTrace}")
            }
        }

        val lutCmd = "-y -i \"${originalFrame.absolutePath}\" " +
                "-vf \"lut3d='${lutFile.absolutePath}'\" " +
                "-q:v 2 \"${lutFrame.absolutePath}\""

        val lutSession = FFmpegKit.execute(lutCmd)
        if (!ReturnCode.isSuccess(lutSession.returnCode) || !lutFrame.exists()) {
            throw RuntimeException("LUT apply fail: ${lutSession.failStackTrace}")
        }

        Preview(originalFrame, lutFrame)
    }

    fun clearCache(context: Context) {
        File(context.cacheDir, "preview_original.jpg").delete()
        File(context.cacheDir, "preview_lut.jpg").delete()
    }
}
