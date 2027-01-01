package com.example.data.remote

import android.content.Context

/**
 * Temporarily holds new user registration details entered on the Quick Sign-Up form
 * until the one-tap Google Sign-In session completes, then clears immediately after
 * persisting them into Firestore /users/{uid}.
 */
data class PendingSignupData(
    val displayName: String,
    val storeName: String,
    val phoneEt: String,
    val email: String,
    val isBusinessAccount: Boolean,
    val signupMethod: String // "phone", "email", or "both"
)

object PendingSignupStore {
    private const val PREFS_NAME = "mella_pending_signup"
    private const val KEY_HAS_DATA = "has_data"
    private const val KEY_NAME = "display_name"
    private const val KEY_STORE = "store_name"
    private const val KEY_PHONE = "phone_et"
    private const val KEY_EMAIL = "email"
    private const val KEY_BUSINESS = "is_business"
    private const val KEY_METHOD = "signup_method"

    fun save(context: Context, data: PendingSignupData) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_HAS_DATA, true)
            .putString(KEY_NAME, data.displayName.trim().take(80))
            .putString(KEY_STORE, data.storeName.trim().take(80))
            .putString(KEY_PHONE, data.phoneEt.trim().take(30))
            .putString(KEY_EMAIL, data.email.trim().take(160))
            .putBoolean(KEY_BUSINESS, data.isBusinessAccount)
            .putString(KEY_METHOD, data.signupMethod.takeIf { it in setOf("google", "phone", "email", "both") } ?: "google")
            .apply()
    }

    fun consume(context: Context): PendingSignupData? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_HAS_DATA, false)) return null
        val data = PendingSignupData(
            displayName = prefs.getString(KEY_NAME, "").orEmpty().trim().take(80),
            storeName = prefs.getString(KEY_STORE, "").orEmpty().trim().take(80),
            phoneEt = prefs.getString(KEY_PHONE, "").orEmpty().trim().take(30),
            email = prefs.getString(KEY_EMAIL, "").orEmpty().trim().take(160),
            isBusinessAccount = prefs.getBoolean(KEY_BUSINESS, true),
            signupMethod = prefs.getString(KEY_METHOD, "google")
                .takeIf { it in setOf("google", "phone", "email", "both") } ?: "google"
        )
        prefs.edit().clear().apply()
        return data
    }

    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}
