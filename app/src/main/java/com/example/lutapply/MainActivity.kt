package com.example.lutapply

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : AppCompatActivity() {

    private var videoUri: Uri? = null
    private var lutUri: Uri? = null
    private var pendingAction: (() -> Unit)? = null

    private var cachedVideoFile: File? = null
    private var cachedLutFile: File? = null
    private var cachedVideoUri: Uri? = null
    private var cachedLutUri: Uri? = null

    private lateinit var progressBar: ProgressBar
    private lateinit var statusText: TextView
    private lateinit var txtVideoName: TextView
    private lateinit var txtVideoMeta: TextView
    private lateinit var txtLutName: TextView
    private lateinit var txtLutMeta: TextView
    private lateinit var imgVideoCheck: ImageView
    private lateinit var imgLutCheck: ImageView
    private lateinit var txtSettingsSubtitle: TextView
    private lateinit var btnApply: MaterialButton
    private lateinit var btnPreview: MaterialButton

    private val pickVideo = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                videoUri = uri
                cachedVideoFile = null
                val name = FileHelper.getFileName(this, uri)
                val size = FileHelper.formatFileSize(FileHelper.getFileSize(this, uri))
                txtVideoName.text = name
                txtVideoMeta.text = size
                imgVideoCheck.visibility = View.VISIBLE
                updateButtons()
                Toast.makeText(this, "Video loaded", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val pickLut = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                lutUri = uri
                cachedLutFile = null
                val name = FileHelper.getFileName(this, uri)
                val size = FileHelper.formatFileSize(FileHelper.getFileSize(this, uri))
                txtLutName.text = name
                txtLutMeta.text = size
                imgLutCheck.visibility = View.VISIBLE
                updateButtons()
                Toast.makeText(this, "LUT loaded", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val requestPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) pendingAction?.invoke()
        else Toast.makeText(this, "Permission required", Toast.LENGTH_LONG).show()
        pendingAction = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        progressBar = findViewById(R.id.progressBar)
        statusText = findViewById(R.id.statusText)
        txtVideoName = findViewById(R.id.txtVideoName)
        txtVideoMeta = findViewById(R.id.txtVideoMeta)
        txtLutName = findViewById(R.id.txtLutName)
        txtLutMeta = findViewById(R.id.txtLutMeta)
        imgVideoCheck = findViewById(R.id.imgVideoCheck)
        imgLutCheck = findViewById(R.id.imgLutCheck)
        txtSettingsSubtitle = findViewById(R.id.txtSettingsSubtitle)
        btnApply = findViewById(R.id.btnApply)
        btnPreview = findViewById(R.id.btnPreview)

        FileHelper.clearCache(this)
        PreviewGenerator.clearCache(this)

        findViewById<MaterialButton>(R.id.btnPickVideo).setOnClickListener {
            pickVideo.launch(Intent(Intent.ACTION_GET_CONTENT).apply { type = "video/*" })
        }

        findViewById<MaterialButton>(R.id.btnPickLut).setOnClickListener {
            pickLut.launch(Intent(Intent.ACTION_GET_CONTENT).apply { type = "*/*" })
        }

        findViewById<MaterialCardView>(R.id.cardSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        btnPreview.setOnClickListener { showPreview() }
        btnApply.setOnClickListener { startApply() }
    }

    override fun onResume() {
        super.onResume()
        txtSettingsSubtitle.text = SettingsManager.getCurrentLabel(this)
    }

    private fun updateButtons() {
        val ready = videoUri != null && lutUri != null
        btnApply.isEnabled = ready
        btnPreview.isEnabled = ready
    }

    private fun showPreview() {
        val vUri = videoUri ?: return
        val lUri = lutUri ?: return

        progressBar.visibility = View.VISIBLE
        statusText.text = "Generating preview..."
        btnPreview.isEnabled = false
        btnApply.isEnabled = false

        lifecycleScope.launch {
            try {
                val videoFile = ensureVideoCached(vUri)
                val lutFile = ensureLutCached(lUri)

                if (!LutManager.isValidLutFile(lutFile)) {
                    throw RuntimeException("Invalid .cube LUT file")
                }

                val preview = PreviewGenerator.generate(this@MainActivity, videoFile, lutFile)

                statusText.text = ""
                progressBar.visibility = View.GONE
                showPreviewDialog(preview)

            } catch (e: Exception) {
                statusText.text = "✗ Preview error: ${e.message}"
                Toast.makeText(this@MainActivity, "Preview failed: ${e.message}", Toast.LENGTH_LONG).show()
                progressBar.visibility = View.GONE
            } finally {
                btnPreview.isEnabled = true
                btnApply.isEnabled = true
            }
        }
    }

    private fun showPreviewDialog(preview: PreviewGenerator.Preview) {
        val originalBitmap = BitmapFactory.decodeFile(preview.original.absolutePath)
        val lutBitmap = BitmapFactory.decodeFile(preview.withLut.absolutePath)

        if (originalBitmap == null || lutBitmap == null) {
            Toast.makeText(this, "Preview images load nahi hui", Toast.LENGTH_LONG).show()
            return
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(16, 16, 16, 16)
        }

        val origImage = ImageView(this).apply {
            setImageBitmap(originalBitmap)
            adjustViewBounds = true
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        val lutImage = ImageView(this).apply {
            setImageBitmap(lutBitmap)
            adjustViewBounds = true
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(8, 0, 0, 0)
        }

        container.addView(origImage)
        container.addView(lutImage)

        AlertDialog.Builder(this)
            .setTitle("Preview: Original (Left) → LUT (Right)")
            .setView(container)
            .setPositiveButton("Apply to Video") { _, _ -> startApply() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun ensureVideoCached(uri: Uri): File {
        if (cachedVideoUri != uri || cachedVideoFile == null || !cachedVideoFile!!.exists()) {
            cachedVideoFile = FileHelper.copyToCache(this, uri, "input_video.mp4")
            cachedVideoUri = uri
        }
        return cachedVideoFile!!
    }

    private fun ensureLutCached(uri: Uri): File {
        if (cachedLutUri != uri || cachedLutFile == null || !cachedLutFile!!.exists()) {
            cachedLutFile = FileHelper.copyToCache(this, uri, "input_lut.cube")
            cachedLutUri = uri
        }
        return cachedLutFile!!
    }

    private fun startApply() {
        if (videoUri == null || lutUri == null) {
            Toast.makeText(this, "Select both video and LUT first", Toast.LENGTH_SHORT).show()
            return
        }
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

        progressBar.visibility = View.VISIBLE
        statusText.text = "Preparing..."
        btnPreview.isEnabled = false
        btnApply.isEnabled = false

        lifecycleScope.launch {
            try {
                val videoFile = ensureVideoCached(vUri)
                val lutFile = ensureLutCached(lUri)

                if (!LutManager.isValidLutFile(lutFile)) {
                    throw RuntimeException("Invalid .cube LUT file")
                }

                statusText.text = "Processing full video..."
                VideoProcessor.applyLut(
                    context = this@MainActivity,
                    videoFile = videoFile,
                    lutFile = lutFile
                ) { msg -> runOnUiThread { statusText.text = msg } }

                statusText.text = "✓ Done!\nSaved to Gallery → Movies/LUTApply"
                Toast.makeText(this@MainActivity, "Saved to gallery!", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                statusText.text = "✗ Error: ${e.message}"
                Toast.makeText(this@MainActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                progressBar.visibility = View.GONE
                btnPreview.isEnabled = true
                btnApply.isEnabled = true
            }
        }
    }
} {
            try {
                val videoFile = ensureVideoCached(vUri)
                val lutFile = ensureLutCached(lUri)

                if (!LutManager.isValidLutFile(lutFile)) {
                    throw RuntimeException("Invalid .cube LUT file")
                }

                statusText.text = "Processing full video..."
                VideoProcessor.applyLut(
                    context = this@MainActivity,
                    videoFile = videoFile,
                    lutFile = lutFile
                ) { msg -> runOnUiThread { statusText.text = msg } }

                statusText.text = "✓ Done!\nSaved to Gallery → Movies/LUTApply"
                Toast.makeText(this@MainActivity, "Saved to gallery!", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                statusText.text = "✗ Error: ${e.message}"
                Toast.makeText(this@MainActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                progressBar.visibility = View.GONE
                btnPreview.isEnabled = true
                btnApply.isEnabled = true
            }
        }
    }
}
