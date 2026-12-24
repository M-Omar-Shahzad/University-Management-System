package edu.ums.app.utils

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder

object DialogHelper {

    fun confirm(
        context: Context,
        title: String,
        message: String,
        positiveLabel: String = "Confirm",
        negativeLabel: String = "Cancel",
        onConfirm: () -> Unit
    ) {
        MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton(negativeLabel, null)
            .setPositiveButton(positiveLabel) { _, _ -> onConfirm() }
            .show()
    }

    fun info(context: Context, title: String, message: String) {
        MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
}
