package com.example.otpverification

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.LayoutInflater
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder

object VerificationCodeDialog {

    fun show(
        context: Context,
        code: String,
        title: String,
        positiveButtonText: String,
        onPositiveClick: (() -> Unit)? = null
    ) {
        val dialogView = LayoutInflater.from(context)
            .inflate(R.layout.dialog_verification_code, null, false)
        val codeValueText = dialogView.findViewById<TextView>(R.id.codeValueText)
        val copyCodeButton = dialogView.findViewById<MaterialButton>(R.id.copyCodeButton)

        codeValueText.text = code
        copyCodeButton.setOnClickListener {
            copyCodeToClipboard(context, code)
        }

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setView(dialogView)
            .setPositiveButton(positiveButtonText) { _, _ ->
                onPositiveClick?.invoke()
            }
            .show()

        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
    }

    private fun copyCodeToClipboard(context: Context, code: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("verification_code", code))
        Toast.makeText(context, R.string.code_copied, Toast.LENGTH_SHORT).show()
    }
}
