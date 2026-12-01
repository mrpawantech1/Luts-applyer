package com.example.lutapply

import java.io.File

object LutManager {

    /**
     * .cube file ko validate karta hai.
     * Valid hone ke liye:
     * - File exist kare aur empty na ho
     * - Extension .cube ho
     * - Andar "LUT_3D_SIZE" ya "LUT_1D_SIZE" line ho
     */
    fun isValidLutFile(file: File): Boolean {
        if (!file.exists() || file.length() == 0L) return false
        if (!file.name.endsWith(".cube", ignoreCase = true)) return false

        return try {
            file.bufferedReader().useLines { lines ->
                lines.any { line ->
                    val t = line.trim()
                    t.startsWith("LUT_3D_SIZE") || t.startsWith("LUT_1D_SIZE")
                }
            }
        } catch (e: Exception) {
            false
        }
    }

    fun getLutSize(file: File): Int? {
        return try {
            file.bufferedReader().useLines { lines ->
                lines.firstOrNull { it.trim().startsWith("LUT_3D_SIZE") }
                    ?.trim()
                    ?.split("\\s+".toRegex())
                    ?.getOrNull(1)
                    ?.toIntOrNull()
            }
        } catch (e: Exception) {
            null
        }
    }
}
