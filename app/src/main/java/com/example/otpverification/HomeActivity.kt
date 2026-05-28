package com.example.otpverification

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.otpverification.data.PharmacyRepository
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

class HomeActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_EMAIL = "extra_email"
    }

    private val repository by lazy { PharmacyRepository(applicationContext) }
    private val sessionManager by lazy { SessionManager(applicationContext) }

    private lateinit var pharmacyNameText: TextView
    private lateinit var summaryText: TextView
    private lateinit var welcomeText: TextView
    private lateinit var roleChipText: TextView
    private lateinit var emailValueText: TextView
    private lateinit var settingsQuickAction: View
    private lateinit var openCatalogButton: MaterialButton
    private lateinit var openCartButton: MaterialButton
    private lateinit var openNotesButton: MaterialButton
    private lateinit var openAboutButton: MaterialButton
    private lateinit var cartFab: FloatingActionButton
    private lateinit var addMedicineFab: FloatingActionButton
    private var hasCheckedWalkthrough = false
    private var currentEmail = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        pharmacyNameText = findViewById(R.id.pharmacyNameText)
        summaryText = findViewById(R.id.summaryText)
        welcomeText = findViewById(R.id.welcomeText)
        roleChipText = findViewById(R.id.roleChipText)
        emailValueText = findViewById(R.id.emailValueText)
        settingsQuickAction = findViewById(R.id.settingsQuickAction)
        openCatalogButton = findViewById(R.id.openCatalogButton)
        openCartButton = findViewById(R.id.openCartButton)
        openNotesButton = findViewById(R.id.openNotesButton)
        openAboutButton = findViewById(R.id.openAboutButton)
        cartFab = findViewById(R.id.cartFab)
        addMedicineFab = findViewById(R.id.addMedicineFab)

        val email = intent.getStringExtra(EXTRA_EMAIL).orEmpty()
            .ifBlank { sessionManager.getVerifiedEmail() }
        currentEmail = email
        emailValueText.text = email.ifBlank { getString(R.string.no_email_label) }
        welcomeText.text = getString(R.string.home_welcome, buildDisplayName(email))
        renderRoleState(sessionManager.isAdmin())

        if (email.isNotBlank()) {
            lifecycleScope.launch {
                val sessionUser = repository.getOrCreateUserForSession(email) ?: return@launch
                sessionManager.saveVerifiedUser(sessionUser.email, sessionUser.roleLabel)
                renderRoleState(sessionManager.isAdmin())
            }
        }

        openCatalogButton.setOnClickListener {
            startActivity(Intent(this, MedicineCatalogActivity::class.java))
        }

        openCartButton.setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }

        openNotesButton.setOnClickListener {
            startActivity(Intent(this, NotesActivity::class.java))
        }

        openAboutButton.setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }

        cartFab.setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }

        addMedicineFab.setOnClickListener {
            startActivity(Intent(this, AddMedicineActivity::class.java))
        }

        settingsQuickAction.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

    }

    override fun onResume() {
        super.onResume()
        loadDashboard()
        maybeShowWalkthrough()
    }

    private fun loadDashboard() {
        lifecycleScope.launch {
            repository.ensureInitialData()
            val settings = repository.getSettings()

            pharmacyNameText.text = settings.pharmacyName
            summaryText.text = getString(
                R.string.home_dashboard_summary,
                settings.branchLocation,
                settings.attendantName
            )
        }
    }

    private fun renderRoleState(isAdmin: Boolean) {
        roleChipText.text = getString(
            if (isAdmin) R.string.home_role_admin else R.string.home_role_user
        )
        addMedicineFab.visibility = if (isAdmin) View.VISIBLE else View.GONE
    }

    private fun maybeShowWalkthrough() {
        if (hasCheckedWalkthrough) return

        val email = currentEmail.ifBlank { sessionManager.getVerifiedEmail() }
        if (email.isBlank() || sessionManager.hasSeenWalkthrough(email)) {
            hasCheckedWalkthrough = true
            return
        }

        hasCheckedWalkthrough = true
        AppWalkthroughDialog.show(this) {
            sessionManager.markWalkthroughSeen(email)
        }
    }

    private fun buildDisplayName(email: String): String {
        if (email.isBlank()) return getString(R.string.app_name)

        val localPart = email.substringBefore('@')
            .replace('.', ' ')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()

        if (localPart.isBlank()) return email

        return localPart.split(Regex("\\s+"))
            .joinToString(" ") { segment ->
                segment.lowercase().replaceFirstChar { char ->
                    if (char.isLowerCase()) char.titlecase() else char.toString()
                }
            }
    }
}
