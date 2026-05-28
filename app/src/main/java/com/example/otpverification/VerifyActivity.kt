package com.example.otpverification

import android.content.Intent
import android.os.CountDownTimer
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import com.example.otpverification.data.PharmacyRepository
import com.example.otpverification.ui.OtpViewModel
import com.example.otpverification.ui.UiState
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout
import com.google.android.material.textfield.TextInputEditText

class VerifyActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_EMAIL = "extra_email"
    }

    private lateinit var otpContainer: TextInputLayout
    private lateinit var otpInput: TextInputEditText
    private lateinit var verifyButton: MaterialButton
    private lateinit var resendButton: MaterialButton
    private lateinit var progressBar: ProgressBar
    private lateinit var resultText: TextView
    private lateinit var emailLabel: TextView
    private var lastActionWasVerification = false
    private var resendCooldownTimer: CountDownTimer? = null

    private val viewModel: OtpViewModel by viewModels {
        OtpViewModel.Factory(
            OtpRepository(PharmacyRepository(applicationContext))
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_verify)

        otpContainer = findViewById(R.id.otpContainer)
        otpInput = findViewById(R.id.otpInput)
        verifyButton = findViewById(R.id.verifyButton)
        resendButton = findViewById(R.id.resendButton)
        progressBar = findViewById(R.id.verifyProgress)
        resultText = findViewById(R.id.resultText)
        emailLabel = findViewById(R.id.emailLabel)

        val email = intent?.getStringExtra(EXTRA_EMAIL).orEmpty()
        emailLabel.text = getString(R.string.otp_sent_to, email)

        otpInput.doAfterTextChanged {
            otpContainer.error = null
            resultText.visibility = View.GONE
        }

        if (email.isBlank()) {
            showResult(getString(R.string.missing_email), android.R.color.holo_red_dark)
            verifyButton.isEnabled = false
            resendButton.isEnabled = false
            showErrorDialog(getString(R.string.missing_email))
        } else {
            startResendCooldown()
        }

        verifyButton.setOnClickListener {
            val otp = otpInput.text?.toString()?.trim().orEmpty()
            if (otp.length != 6) {
                otpContainer.error = getString(R.string.enter_otp)
                return@setOnClickListener
            }

            otpContainer.error = null
            lastActionWasVerification = true
            viewModel.verifyOtp(email, otp)
        }

        resendButton.setOnClickListener {
            lastActionWasVerification = false
            viewModel.resendOtp(email)
        }

        viewModel.otpState.observe(this) { state ->
            when (state) {
                is UiState.Loading -> showLoading(true)
                is UiState.Success -> {
                    showLoading(false)
                    otpContainer.error = null
                    showResult(state.message, android.R.color.holo_green_dark)
                    if (lastActionWasVerification) {
                        navigateToHome(email)
                    } else {
                        startResendCooldown()
                        val code = Regex("\\b\\d{6}\\b").find(state.message)?.value ?: state.message
                        VerificationCodeDialog.show(
                            context = this,
                            code = code,
                            title = getString(R.string.demo_code_title),
                            positiveButtonText = getString(R.string.use_code_label)
                        )
                    }
                }
                is UiState.Error -> {
                    showLoading(false)
                    if (lastActionWasVerification) {
                        otpContainer.error = state.message
                    }
                    showResult(state.message, android.R.color.holo_red_dark)
                }
                else -> showLoading(false)
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        verifyButton.isEnabled = !isLoading
        resendButton.isEnabled = !isLoading && resendCooldownTimer == null
    }

    private fun navigateToHome(email: String) {
        val intent = Intent(this, HomeActivity::class.java).apply {
            putExtra(HomeActivity.EXTRA_EMAIL, email)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
    }

    private fun startResendCooldown() {
        resendCooldownTimer?.cancel()
        resendButton.isEnabled = false
        resendCooldownTimer = object : CountDownTimer(30_000L, 1_000L) {
            override fun onTick(millisUntilFinished: Long) {
                val secondsRemaining = (millisUntilFinished / 1000L).toInt().coerceAtLeast(1)
                resendButton.text = getString(R.string.resend_in_seconds, secondsRemaining)
            }

            override fun onFinish() {
                resendCooldownTimer = null
                resendButton.isEnabled = true
                resendButton.text = getString(R.string.resend_otp)
            }
        }.start()
    }

    private fun showResult(message: String, colorResId: Int) {
        resultText.setTextColor(ContextCompat.getColor(this, colorResId))
        resultText.text = message
        resultText.visibility = View.VISIBLE
    }

    private fun showErrorDialog(message: String) {
        showInfoDialog(
            title = getString(R.string.error_dialog_title),
            message = message
        )
    }

    private fun showInfoDialog(title: String, message: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.error_dialog_action, null)
            .show()
    }

    override fun onDestroy() {
        resendCooldownTimer?.cancel()
        resendCooldownTimer = null
        super.onDestroy()
    }
}
