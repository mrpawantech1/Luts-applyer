package com.example.lutapply

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    private lateinit var spinnerPreset: Spinner
    private lateinit var switchAdvanced: Switch
    private lateinit var layoutAdvanced: LinearLayout
    private lateinit var editCrf: EditText
    private lateinit var spinnerCustomPreset: Spinner
    private lateinit var txtCurrentSummary: TextView
    private lateinit var txtPresetDescription: TextView

    private var isBinding = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Quality Settings"

        spinnerPreset = findViewById(R.id.spinnerPreset)
        switchAdvanced = findViewById(R.id.switchAdvanced)
        layoutAdvanced = findViewById(R.id.layoutAdvanced)
        editCrf = findViewById(R.id.editCrf)
        spinnerCustomPreset = findViewById(R.id.spinnerCustomPreset)
        txtCurrentSummary = findViewById(R.id.txtCurrentSummary)
        txtPresetDescription = findViewById(R.id.txtPresetDescription)

        setupPresetSpinner()
        setupAdvancedMode()
        setupCustomPresetSpinner()
        setupCrfInput()
        setupResetButton()

        updateUiVisibility()
        updateSummary()
    }

    // ---------- Simple Preset Spinner ----------

    private fun setupPresetSpinner() {
        val presets = QualityPreset.values()
        val labels = presets.map { it.displayName }

        spinnerPreset.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            labels
        )

        isBinding = true
        spinnerPreset.setSelection(SettingsManager.getPreset(this).ordinal)
        isBinding = false

        spinnerPreset.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?, view: View?, position: Int, id: Long
            ) {
                if (isBinding) return
                val preset = presets[position]
                SettingsManager.setPreset(this@SettingsActivity, preset)
                txtPresetDescription.text = preset.description
                updateSummary()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        txtPresetDescription.text = SettingsManager.getPreset(this).description
    }

    // ---------- Advanced Mode Switch ----------

    private fun setupAdvancedMode() {
        isBinding = true
        switchAdvanced.isChecked = SettingsManager.isAdvancedMode(this)
        isBinding = false

        switchAdvanced.setOnCheckedChangeListener { _, isChecked ->
            if (isBinding) return@setOnCheckedChangeListener
            SettingsManager.setAdvancedMode(this, isChecked)
            updateUiVisibility()
            updateSummary()
        }
    }

    // ---------- Custom FFmpeg Preset Spinner ----------

    private fun setupCustomPresetSpinner() {
        spinnerCustomPreset.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            SettingsManager.FFMPEG_PRESETS
        )

        val currentIndex = SettingsManager.FFMPEG_PRESETS
            .indexOf(SettingsManager.getCustomPreset(this))
            .coerceAtLeast(0)

        isBinding = true
        spinnerCustomPreset.setSelection(currentIndex)
        isBinding = false

        spinnerCustomPreset.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?, view: View?, position: Int, id: Long
            ) {
                if (isBinding) return
                SettingsManager.setCustomPreset(
                    this@SettingsActivity,
                    SettingsManager.FFMPEG_PRESETS[position]
                )
                updateSummary()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    // ---------- Custom CRF Input ----------

    private fun setupCrfInput() {
        editCrf.setText(SettingsManager.getCustomCrf(this).toString())

        editCrf.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val value = s?.toString()?.toIntOrNull()
                if (value == null) return
                if (value !in 0..51) {
                    editCrf.error = "CRF 0 se 51 ke beech hona chahiye"
                    return
                }
                editCrf.error = null
                SettingsManager.setCustomCrf(this@SettingsActivity, value)
                updateSummary()
            }
        })

        // Focus hatne par out-of-range ko correct kar do
        editCrf.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val value = editCrf.text.toString().toIntOrNull() ?: 16
                val safe = value.coerceIn(0, 51)
                if (safe != value) {
                    editCrf.setText(safe.toString())
                    Toast.makeText(
                        this@SettingsActivity,
                        "CRF $safe par set kiya (0-51 allowed)",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    // ---------- Reset Button ----------

    private fun setupResetButton() {
        findViewById<Button>(R.id.btnReset).setOnClickListener {
            SettingsManager.resetToDefaults(this)
            isBinding = true
            spinnerPreset.setSelection(QualityPreset.BALANCED.ordinal)
            switchAdvanced.isChecked = false
            spinnerCustomPreset.setSelection(SettingsManager.FFMPEG_PRESETS.indexOf("medium"))
            editCrf.setText("16")
            isBinding = false

            txtPresetDescription.text = QualityPreset.BALANCED.description
            updateUiVisibility()
            updateSummary()
            Toast.makeText(this, "Settings reset ho gayi", Toast.LENGTH_SHORT).show()
        }
    }

    // ---------- UI Updates ----------

    private fun updateUiVisibility() {
        val advanced = SettingsManager.isAdvancedMode(this)
        layoutAdvanced.visibility = if (advanced) View.VISIBLE else View.GONE
        spinnerPreset.isEnabled = !advanced
        txtPresetDescription.visibility = if (advanced) View.GONE else View.VISIBLE
    }

    private fun updateSummary() {
        val (crf, preset) = SettingsManager.getEffectiveSettings(this)
        txtCurrentSummary.text = "Current: CRF $crf, preset \"$preset\""
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
