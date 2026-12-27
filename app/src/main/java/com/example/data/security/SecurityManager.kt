package com.example.data.security

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest

class SecurityManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("tablics_security_prefs", Context.MODE_PRIVATE)

    // In-memory unlocked state for current app session
    private var isSessionUnlocked: Boolean = false

    fun isPinSet(): Boolean {
        return prefs.getString("pin_hash", "").isNullOrBlank().not()
    }

    fun isSecurityEnabled(): Boolean {
        return prefs.getBoolean("security_enabled", false) && isPinSet()
    }

    fun isBiometricEnabled(): Boolean {
        return prefs.getBoolean("biometric_enabled", true)
    }

    fun isNotesLockEnabled(): Boolean {
        return prefs.getBoolean("notes_lock_enabled", true) && isSecurityEnabled()
    }

    fun isGradesLockEnabled(): Boolean {
        return prefs.getBoolean("grades_lock_enabled", true) && isSecurityEnabled()
    }

    fun isAppLockOnStartEnabled(): Boolean {
        return prefs.getBoolean("app_lock_start_enabled", false) && isSecurityEnabled()
    }

    fun verifyPin(inputPin: String): Boolean {
        val storedHash = prefs.getString("pin_hash", "") ?: ""
        if (storedHash.isEmpty()) return true
        val inputHash = hashString(inputPin)
        val matches = storedHash == inputHash
        if (matches) {
            isSessionUnlocked = true
        }
        return matches
    }

    fun setPin(newPin: String) {
        val hash = hashString(newPin)
        prefs.edit()
            .putString("pin_hash", hash)
            .putBoolean("security_enabled", true)
            .apply()
        isSessionUnlocked = true
    }

    fun removePin() {
        prefs.edit()
            .remove("pin_hash")
            .putBoolean("security_enabled", false)
            .apply()
        isSessionUnlocked = false
    }

    fun setSecurityEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("security_enabled", enabled).apply()
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("biometric_enabled", enabled).apply()
    }

    fun setNotesLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notes_lock_enabled", enabled).apply()
    }

    fun setGradesLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("grades_lock_enabled", enabled).apply()
    }

    fun setAppLockOnStartEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("app_lock_start_enabled", enabled).apply()
    }

    fun isUnlockedForSession(): Boolean {
        if (!isSecurityEnabled()) return true
        return isSessionUnlocked
    }

    fun unlockSession() {
        isSessionUnlocked = true
    }

    fun lockSession() {
        isSessionUnlocked = false
    }

    private fun hashString(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
