package com.example.otpverification

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.otpverification.data.PharmacyRepository
import com.example.otpverification.ui.EmailViewModel
import com.example.otpverification.ui.UiState
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val repository by lazy { PharmacyRepository(applicationContext) }
    private lateinit var emailContainer: TextInputLayout
    private lateinit var emailInput: TextInputEditText
    private lateinit var sendOtpButton: MaterialButton
    private lateinit var progressBar: ProgressBar
    private lateinit var messageText: TextView
    private var requestedEmail: String = ""

    private val viewModel: EmailViewModel by viewModels {
        EmailViewModel.Factory(
            OtpRepository(repository)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        emailContainer = findViewById(R.id.emailContainer)
        emailInput = findViewById(R.id.emailInput)
        sendOtpButton = findViewById(R.id.sendOtpButton)
        progressBar = findViewById(R.id.progressBar)
        messageText = findViewById(R.id.messageText)

        emailInput.doAfterTextChanged {
            emailContainer.error = null
            messageText.visibility = View.GONE
        }

        sendOtpButton.setOnClickListener {
            val email = emailInput.text?.toString()?.trim().orEmpty()
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailContainer.error = getString(R.string.invalid_email)
                return@setOnClickListener
            }

            emailContainer.error = null
            maybeAcceptTermsThenSendOtp(email)
        }

        viewModel.emailState.observe(this) { state ->
            when (state) {
                is UiState.Loading -> showLoading(true)
                is UiState.Success -> {
                    showLoading(false)
                    emailContainer.error = null
                    messageText.setTextColor(
                        ContextCompat.getColor(this, android.R.color.holo_green_dark)
                    )
                    messageText.text = state.message
                    messageText.visibility = View.VISIBLE
                    showDemoCodeDialog(state.message)
                }
                is UiState.Error -> {
                    showLoading(false)
                    emailContainer.error = state.message
                    messageText.setTextColor(
                        ContextCompat.getColor(this, android.R.color.holo_red_dark)
                    )
                    messageText.text = state.message
                    messageText.visibility = View.VISIBLE
                }
                else -> showLoading(false)
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        sendOtpButton.isEnabled = !isLoading
    }

    private fun maybeAcceptTermsThenSendOtp(email: String) {
        lifecycleScope.launch {
            if (repository.hasAcceptedTerms(email)) {
                requestedEmail = email
                viewModel.sendOtp(email)
            } else {
                showTermsDialog(email)
            }
        }
    }

    private fun navigateToVerify(email: String) {
        val intent = Intent(this, VerifyActivity::class.java)
        intent.putExtra(VerifyActivity.EXTRA_EMAIL, email)
        startActivity(intent)
    }

    private fun showDemoCodeDialog(message: String) {
        val code = Regex("\\b\\d{6}\\b").find(message)?.value ?: message
        VerificationCodeDialog.show(
            context = this,
            code = code,
            title = getString(R.string.demo_code_title),
            positiveButtonText = getString(R.string.continue_label)
        ) {
                navigateToVerify(requestedEmail)
        }
    }

    private fun showTermsDialog(email: String) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_terms_conditions, null, false)
        val termsCheck = dialogView.findViewById<MaterialCheckBox>(R.id.termsAgreeCheck)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.terms_title)
            .setView(dialogView)
            .setNegativeButton(R.string.cancel_label, null)
            .setPositiveButton(R.string.agree_and_continue, null)
            .create()

        dialog.setOnShowListener {
            val positiveButton = dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
            positiveButton.setOnClickListener {
                if (!termsCheck.isChecked) {
                    termsCheck.error = getString(R.string.terms_validation_message)
                    return@setOnClickListener
                }

                lifecycleScope.launch {
                    repository.acceptTerms(email)
                    requestedEmail = email
                    dialog.dismiss()
                    viewModel.sendOtp(email)
                }
            }
        }

        dialog.show()
    }
}
