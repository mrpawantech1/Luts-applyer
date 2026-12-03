package com.example.lutapply

import android.content.Context
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object PreviewGenerator {

    data class Preview(val original: File, val withLut: File)

    /**
     * Video ke ek frame (2 second mark se) ko extract karke:
     * - Original frame save karta hai
     * - LUT apply karke doosra frame save karta hai
     * Dono files return karta hai side-by-side comparison ke liye.
     *
     * Total time: ~2-3 seconds (chhoti JPG files hain)
     */
    suspend fun generate(
        context: Context,
        videoFile: File,
        lutFile: File,
        frameTimeSeconds: Int = 2
    ): Preview = withContext(Dispatchers.IO) {

        val originalFrame = File(context.cacheDir, "preview_original.jpg")
        val lutFrame = File(context.cacheDir, "preview_lut.jpg")

        // Purani preview files clean karo
        if (originalFrame.exists()) originalFrame.delete()
        if (lutFrame.exists()) lutFrame.delete()

        // Step 1: Video se ek frame extract karo (2 sec mark par)
        val extractCmd = "-y -ss $frameTimeSeconds -i \"${videoFile.absolutePath}\" " +
                "-frames:v 1 -q:v 2 \"${originalFrame.absolutePath}\""

        val extractSession = FFmpegKit.execute(extractCmd)
        if (!ReturnCode.isSuccess(extractSession.returnCode) || !originalFrame.exists()) {
            // Fallback: agar 2 sec par frame nahi mila (chhoti video), toh 0 sec try karo
            val fallbackCmd = "-y -i \"${videoFile.absolutePath}\" " +
                    "-frames:v 1 -q:v 2 \"${originalFrame.absolutePath}\""
            val fallbackSession = FFmpegKit.execute(fallbackCmd)
            if (!ReturnCode.isSuccess(fallbackSession.returnCode) || !originalFrame.exists()) {
                throw RuntimeException("Frame extract fail: ${extractSession.failStackTrace}")
            }
        }

        // Step 2: Us frame par LUT apply karo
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
