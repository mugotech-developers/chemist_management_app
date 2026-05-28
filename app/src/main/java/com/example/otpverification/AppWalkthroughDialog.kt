package com.example.otpverification

import android.content.Context
import android.view.LayoutInflater
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder

object AppWalkthroughDialog {

    private data class WalkthroughStep(
        val eyebrow: Int,
        val title: Int,
        val body: Int
    )

    private val steps = listOf(
        WalkthroughStep(
            eyebrow = R.string.walkthrough_step_one_label,
            title = R.string.walkthrough_step_one_title,
            body = R.string.walkthrough_step_one_body
        ),
        WalkthroughStep(
            eyebrow = R.string.walkthrough_step_two_label,
            title = R.string.walkthrough_step_two_title,
            body = R.string.walkthrough_step_two_body
        ),
        WalkthroughStep(
            eyebrow = R.string.walkthrough_step_three_label,
            title = R.string.walkthrough_step_three_title,
            body = R.string.walkthrough_step_three_body
        )
    )

    fun show(
        context: Context,
        onFinished: () -> Unit
    ) {
        val dialogView = LayoutInflater.from(context)
            .inflate(R.layout.dialog_app_walkthrough, null, false)

        val stepChipText = dialogView.findViewById<TextView>(R.id.walkthroughStepChipText)
        val stepCountText = dialogView.findViewById<TextView>(R.id.walkthroughStepCountText)
        val titleText = dialogView.findViewById<TextView>(R.id.walkthroughTitleText)
        val bodyText = dialogView.findViewById<TextView>(R.id.walkthroughBodyText)
        val backButton = dialogView.findViewById<MaterialButton>(R.id.walkthroughBackButton)
        val nextButton = dialogView.findViewById<MaterialButton>(R.id.walkthroughNextButton)

        var currentIndex = 0

        val dialog = MaterialAlertDialogBuilder(context)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        fun renderStep() {
            val step = steps[currentIndex]
            stepChipText.text = context.getString(step.eyebrow)
            stepCountText.text = context.getString(
                R.string.walkthrough_step_count,
                currentIndex + 1,
                steps.size
            )
            titleText.text = context.getString(step.title)
            bodyText.text = context.getString(step.body)

            backButton.isEnabled = currentIndex > 0
            backButton.alpha = if (currentIndex > 0) 1f else 0.5f
            nextButton.text = context.getString(
                if (currentIndex == steps.lastIndex) R.string.walkthrough_finish
                else R.string.walkthrough_next
            )
        }

        backButton.setOnClickListener {
            if (currentIndex > 0) {
                currentIndex -= 1
                renderStep()
            }
        }

        nextButton.setOnClickListener {
            if (currentIndex == steps.lastIndex) {
                dialog.dismiss()
                onFinished()
            } else {
                currentIndex += 1
                renderStep()
            }
        }

        renderStep()
        dialog.show()
    }
}
