package com.example.lutapply

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : AppCompatActivity() {

    private var videoUri: Uri? = null
    private var lutUri: Uri? = null
    private var pendingAction: (() -> Unit)? = null

    private lateinit var progressBar: ProgressBar
    private lateinit var statusText: TextView

    private val pickVideo = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            videoUri = result.data?.data
            Toast.makeText(this, "✓ Video select ho gayi", Toast.LENGTH_SHORT).show()
        }
    }

    private val pickLut = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            lutUri = result.data?.data
            Toast.makeText(this, "✓ LUT select ho gayi", Toast.LENGTH_SHORT).show()
        }
    }

    private val requestPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingAction?.invoke()
        } else {
            Toast.makeText(this, "Permission ke bina save nahi hoga", Toast.LENGTH_LONG).show()
        }
        pendingAction = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        progressBar = findViewById(R.id.progressBar)
        statusText = findViewById(R.id.statusText)

        // Cache clean karo app start par
        FileHelper.clearCache(this)

        findViewById<Button>(R.id.btnPickVideo).setOnClickListener {
            pickVideo.launch(
                Intent(Intent.ACTION_GET_CONTENT).apply { type = "video/*" }
            )
        }

        findViewById<Button>(R.id.btnPickLut).setOnClickListener {
            pickLut.launch(
                Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "*/*"
                    // LUT files ka koi standard MIME type nahi hai
                }
            )
        }

        findViewById<Button>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        findViewById<Button>(R.id.btnApply).setOnClickListener {
            startApply()
        }
    }

    private fun startApply() {
        if (videoUri == null || lutUri == null) {
            Toast.makeText(this, "Pehle video aur LUT dono select karo", Toast.LENGTH_SHORT).show()
            return
        }

        // Purane Android (API 28-) par write permission chahiye
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            val perm = Manifest.permission.WRITE_EXTERNAL_STORAGE
            if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
                pendingAction = { applyLut() }
                requestPermission.launch(perm)
                return
            }
        }

        applyLut()
    }

    private fun applyLut() {
        val vUri = videoUri ?: return
        val lUri = lutUri ?: return

        progressBar.visibility = ProgressBar.VISIBLE
        statusText.text = "Taiyari ho rahi hai..."

        lifecycleScope.launch {
            try {
                // Step 1: Files ko cache mein copy karo
                statusText.text = "Files copy ho rahi hain..."
                val videoFile = FileHelper.copyToCache(this@MainActivity, vUri, "input_video.mp4")
                val lutFile = FileHelper.copyToCache(this@MainActivity, lUri, "input_lut.cube")

                // Step 2: LUT validate karo
                if (!LutManager.isValidLutFile(lutFile)) {
                    throw RuntimeException("Yeh valid .cube LUT file nahi hai. Koi aur file select karo.")
                }

                val lutSize = LutManager.getLutSize(lutFile)
                statusText.text = "LUT valid hai${lutSize?.let { " (${it}x${it}x$it)" } ?: ""}. Processing..."

                // Step 3: Process karo
                val result = VideoProcessor.applyLut(
                    context = this@MainActivity,
                    videoFile = videoFile,
                    lutFile = lutFile
                ) { progressMsg ->
                    runOnUiThread { statusText.text = progressMsg }
                }

                // Step 4: Success
                statusText.text = "✓ Ho gaya!\nGallery → Movies/LUTApply mein save hai."
                Toast.makeText(
                    this@MainActivity,
                    "Video gallery mein save ho gayi!",
                    Toast.LENGTH_LONG
                ).show()

            } catch (e: Exception) {
                statusText.text = "✗ Error: ${e.message}"
                Toast.makeText(
                    this@MainActivity,
                    "Error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                progressBar.visibility = ProgressBar.GONE
            }
        }
    }
}
