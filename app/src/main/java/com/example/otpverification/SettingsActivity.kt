package com.example.otpverification

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.example.otpverification.data.PharmacyRepository
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {

    private val repository by lazy { PharmacyRepository(applicationContext) }
    private val sessionManager by lazy { SessionManager(applicationContext) }

    private lateinit var toolbar: Toolbar
    private lateinit var accountSummaryText: TextView
    private lateinit var emailValueText: TextView
    private lateinit var roleChipText: TextView
    private lateinit var termsStatusText: TextView
    private lateinit var notesButton: MaterialButton
    private lateinit var aboutButton: MaterialButton
    private lateinit var pharmacyProfileButton: MaterialButton
    private lateinit var adminUsersButton: MaterialButton
    private lateinit var logoutButton: MaterialButton
    private val isAdmin by lazy { sessionManager.isAdmin() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        toolbar = findViewById(R.id.settingsToolbar)
        accountSummaryText = findViewById(R.id.settingsAccountSummaryText)
        emailValueText = findViewById(R.id.settingsEmailValueText)
        roleChipText = findViewById(R.id.settingsRoleChipText)
        termsStatusText = findViewById(R.id.settingsTermsStatusText)
        notesButton = findViewById(R.id.settingsNotesButton)
        aboutButton = findViewById(R.id.settingsAboutButton)
        pharmacyProfileButton = findViewById(R.id.settingsPharmacyProfileButton)
        adminUsersButton = findViewById(R.id.settingsAdminUsersButton)
        logoutButton = findViewById(R.id.logoutButton)

        toolbar.setNavigationOnClickListener { finish() }

        notesButton.setOnClickListener {
            startActivity(Intent(this, NotesActivity::class.java))
        }

        aboutButton.setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }

        pharmacyProfileButton.setOnClickListener {
            startActivity(Intent(this, PharmacyProfileActivity::class.java))
        }

        adminUsersButton.setOnClickListener {
            startActivity(Intent(this, UsersActivity::class.java))
        }

        logoutButton.setOnClickListener {
            sessionManager.clearSession()
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
        }

        applyAccessState()
    }

    override fun onResume() {
        super.onResume()
        loadAccount()
    }

    private fun applyAccessState() {
        adminUsersButton.visibility = if (isAdmin) View.VISIBLE else View.GONE
        pharmacyProfileButton.visibility = if (isAdmin) View.VISIBLE else View.GONE
        roleChipText.text = getString(if (isAdmin) R.string.home_role_admin else R.string.home_role_user)
    }

    private fun loadAccount() {
        lifecycleScope.launch {
            val settings = repository.getSettings()
            val email = sessionManager.getVerifiedEmail().ifBlank { getString(R.string.no_email_label) }
            val user = repository.getUserByEmail(sessionManager.getVerifiedEmail())

            emailValueText.text = email
            accountSummaryText.text = getString(
                R.string.settings_account_summary,
                settings.pharmacyName,
                settings.branchLocation
            )
            termsStatusText.text = getString(
                if (user?.acceptedTerms == true) R.string.terms_status_accepted
                else R.string.terms_status_pending
            )
        }
    }
}
