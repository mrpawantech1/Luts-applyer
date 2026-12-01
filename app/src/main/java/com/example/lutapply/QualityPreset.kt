package com.example.lutapply

enum class QualityPreset(
    val displayName: String,
    val crf: Int,
    val preset: String,
    val description: String
) {
    BEST_QUALITY(
        "Best Quality (Slow)",
        10,
        "veryslow",
        "Visually lossless. Bada file, slow processing."
    ),
    BALANCED(
        "Balanced (Recommended)",
        16,
        "medium",
        "Best speed-quality ratio. Daily use ke liye perfect."
    ),
    FAST(
        "Fast (Small Size)",
        20,
        "fast",
        "Quick processing, chhoti file. Preview ke liye."
    );

    companion object {
        fun fromName(name: String?): QualityPreset =
            values().firstOrNull { it.name == name } ?: BALANCED
    }
}
