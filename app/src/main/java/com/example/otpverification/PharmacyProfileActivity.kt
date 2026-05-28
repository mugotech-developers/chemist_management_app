package com.example.otpverification

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.example.otpverification.data.PharmacyRepository
import com.example.otpverification.data.UserSettingsEntity
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class PharmacyProfileActivity : AppCompatActivity() {

    private val repository by lazy { PharmacyRepository(applicationContext) }
    private val sessionManager by lazy { SessionManager(applicationContext) }

    private lateinit var toolbar: Toolbar
    private lateinit var pharmacyNameInput: TextInputEditText
    private lateinit var attendantNameInput: TextInputEditText
    private lateinit var branchLocationInput: TextInputEditText
    private lateinit var currencyInput: TextInputEditText
    private lateinit var notificationsSwitch: SwitchMaterial
    private lateinit var saveButton: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pharmacy_profile)

        toolbar = findViewById(R.id.pharmacyProfileToolbar)
        pharmacyNameInput = findViewById(R.id.pharmacyNameInput)
        attendantNameInput = findViewById(R.id.attendantNameInput)
        branchLocationInput = findViewById(R.id.branchLocationInput)
        currencyInput = findViewById(R.id.currencyInput)
        notificationsSwitch = findViewById(R.id.notificationsSwitch)
        saveButton = findViewById(R.id.saveSettingsButton)

        toolbar.setNavigationOnClickListener { finish() }

        if (!sessionManager.isAdmin()) {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.admin_only_title)
                .setMessage(getString(R.string.settings_admin_only_message, SessionManager.ADMIN_EMAIL))
                .setPositiveButton(R.string.close_label) { _, _ -> finish() }
                .setCancelable(false)
                .show()
            return
        }

        saveButton.setOnClickListener {
            saveSettings()
        }
    }

    override fun onResume() {
        super.onResume()
        loadSettings()
    }

    private fun loadSettings() {
        lifecycleScope.launch {
            val settings = repository.getSettings()
            pharmacyNameInput.setText(settings.pharmacyName)
            attendantNameInput.setText(settings.attendantName)
            branchLocationInput.setText(settings.branchLocation)
            currencyInput.setText(settings.currency)
            notificationsSwitch.isChecked = settings.notificationsEnabled
        }
    }

    private fun saveSettings() {
        val pharmacyName = pharmacyNameInput.text?.toString()?.trim().orEmpty()
        val attendantName = attendantNameInput.text?.toString()?.trim().orEmpty()
        val branchLocation = branchLocationInput.text?.toString()?.trim().orEmpty()
        val currency = currencyInput.text?.toString()?.trim().orEmpty().uppercase()

        if (pharmacyName.isBlank() || attendantName.isBlank() || branchLocation.isBlank() || currency.isBlank()) {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.error_dialog_title)
                .setMessage(R.string.settings_validation_message)
                .setPositiveButton(R.string.close_label, null)
                .show()
            return
        }

        lifecycleScope.launch {
            repository.saveSettings(
                UserSettingsEntity(
                    pharmacyName = pharmacyName,
                    attendantName = attendantName,
                    branchLocation = branchLocation,
                    currency = currency,
                    notificationsEnabled = notificationsSwitch.isChecked
                )
            )

            MaterialAlertDialogBuilder(this@PharmacyProfileActivity)
                .setTitle(R.string.settings_saved_title)
                .setMessage(R.string.settings_saved_message)
                .setPositiveButton(R.string.close_label, null)
                .show()
        }
    }
}
