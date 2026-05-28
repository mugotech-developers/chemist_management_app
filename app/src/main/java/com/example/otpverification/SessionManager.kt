package com.example.otpverification

import android.content.Context

class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveVerifiedEmail(email: String) {
        saveVerifiedUser(email, getRoleLabel().ifBlank { defaultRoleFor(email) })
    }

    fun saveVerifiedUser(email: String, roleLabel: String) {
        prefs.edit()
            .putString(KEY_EMAIL, email.trim().lowercase())
            .putString(KEY_ROLE, roleLabel.trim())
            .apply()
    }

    fun getVerifiedEmail(): String {
        return prefs.getString(KEY_EMAIL, "").orEmpty()
    }

    fun getRoleLabel(): String {
        return prefs.getString(KEY_ROLE, "").orEmpty()
    }

    fun hasSeenWalkthrough(email: String): Boolean {
        val normalizedEmail = email.trim().lowercase()
        if (normalizedEmail.isBlank()) return true
        return prefs.getBoolean(walkthroughKeyFor(normalizedEmail), false)
    }

    fun markWalkthroughSeen(email: String) {
        val normalizedEmail = email.trim().lowercase()
        if (normalizedEmail.isBlank()) return
        prefs.edit()
            .putBoolean(walkthroughKeyFor(normalizedEmail), true)
            .apply()
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_EMAIL)
            .remove(KEY_ROLE)
            .apply()
    }

    fun isAdmin(): Boolean {
        return getRoleLabel().equals("Admin", ignoreCase = true) ||
            getVerifiedEmail().equals(ADMIN_EMAIL, ignoreCase = true)
    }

    private fun defaultRoleFor(email: String): String {
        return if (email.trim().equals(ADMIN_EMAIL, ignoreCase = true)) "Admin" else "User"
    }

    private fun walkthroughKeyFor(email: String): String {
        return "${KEY_WALKTHROUGH_PREFIX}_$email"
    }

    companion object {
        const val ADMIN_EMAIL = "admin@medistock.ke"

        private const val PREFS_NAME = "medistock_session"
        private const val KEY_EMAIL = "verified_email"
        private const val KEY_ROLE = "verified_role"
        private const val KEY_WALKTHROUGH_PREFIX = "walkthrough_seen"
    }
}
