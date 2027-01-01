package com.example.data.remote

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Normalizes Ethiopian local phone formats (e.g. 0911234567, 911234567) to E.164 (+251911234567),
 * while preserving explicit international numbers starting with +.
 */
fun normalizePhoneForFirebase(raw: String): String {
    val cleaned = raw.trim().replace(Regex("[\\s\\-()]+"), "")
    return when {
        cleaned.startsWith("+") -> cleaned
        cleaned.startsWith("00") -> "+" + cleaned.drop(2)
        cleaned.startsWith("251") && cleaned.length >= 12 -> "+$cleaned"
        cleaned.startsWith("0") && cleaned.length == 10 -> "+251" + cleaned.drop(1)
        cleaned.length == 9 && (cleaned.startsWith("9") || cleaned.startsWith("7")) -> "+251$cleaned"
        else -> cleaned
    }
}

internal fun friendlyPhoneError(e: Exception, isAmharic: Boolean): String {
    val msg = e.localizedMessage.orEmpty()
    val code = (e as? FirebaseAuthException)?.errorCode.orEmpty()
    val lower = "$code $msg".lowercase()
    return when {
        lower.contains("sms unable to be sent") ||
            lower.contains("17006") ||
            lower.contains("region enabled") ->
            if (isAmharic) {
                "ለዚህ አገር/ክልል የSMS መልዕክት ገና አልነቃም። በFirebase Console → Authentication → Settings → SMS region policy ውስጥ ኢትዮጵያን (+251) ያንቁ — ወይም በGoogle ይግቡ።"
            } else {
                "SMS is not enabled for this region yet. Allow Ethiopia (+251) in Firebase Console → Authentication → Settings → SMS region policy, or continue with Google."
            }
        lower.contains("web operation was canceled") ||
            lower.contains("recaptcha") ||
            lower.contains("integrity") ||
            lower.contains("cannot_bind_to_service") ->
            if (isAmharic) {
                "የደህንነት ማረጋገጫው ተቋርጧል። እባክዎ እንደገና ይሞክሩ እና ማረጋገጫውን ያጠናቅቁ — ወይም በGoogle ይግቡ።"
            } else {
                "Verification check was canceled or could not complete on this device. Please try again, or continue with Google."
            }
        lower.contains("operation-not-allowed") ||
            lower.contains("error_operation_not_allowed") ||
            lower.contains("provider is disabled") ->
            if (isAmharic) {
                "በስልክ መግባት በFirebase Console ውስጥ አልነቃም (Authentication → Sign-in method → Phone)።"
            } else {
                "Phone Sign-In isn't enabled yet. Turn it on in Firebase Console → Authentication → Sign-in method → Phone."
            }
        lower.contains("invalid-phone-number") ||
            lower.contains("error_invalid_phone_number") ||
            lower.contains("e.164") ->
            if (isAmharic) {
                "ትክክለኛ ስልክ ቁጥር ያስገቡ (ለምሳሌ +251911234567)።"
            } else {
                "Enter a valid phone number in international format (e.g. +251911234567)."
            }
        lower.contains("too-many-requests") ||
            lower.contains("error_quota_exceeded") ||
            lower.contains("quota") ||
            lower.contains("billing") ->
            if (isAmharic) {
                "የSMS ገደብ ተሞልቷል። እባክዎ ትንሽ ቆይተው እንደገና ይሞክሩ ወይም በGoogle ይግቡ።"
            } else {
                "SMS request limit reached. Please wait a moment, add a test phone number in Firebase Console, or continue with Google."
            }
        lower.contains("session-expired") || lower.contains("expired") ->
            if (isAmharic) {
                "የማረጋገጫ ኮዱ ጊዜው አልፏል። እባክዎ አዲስ ኮድ ይጠይቁ።"
            } else {
                "The verification code expired. Please request a new SMS code."
            }
        e is FirebaseAuthInvalidCredentialsException ||
            lower.contains("invalid-verification-code") ||
            lower.contains("error_invalid_verification_code") ->
            if (isAmharic) {
                "የማረጋገጫ ኮዱ ትክክል አይደለም። እንደገና ይሞክሩ።"
            } else {
                "Invalid verification code. Please check the 6-digit SMS code."
            }
        else -> msg.ifBlank {
            if (isAmharic) "በስልክ መግባት አልተሳካም።" else "Phone verification failed. Please try again."
        }
    }
}

/**
 * Starts real Firebase Phone Number verification (Sign Up & Sign In use the same SMS OTP flow).
 */
fun startPhoneNumberVerification(
    context: Context,
    rawPhoneNumber: String,
    scope: CoroutineScope,
    isAmharic: Boolean,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAuthError: (String) -> Unit
) {
    val activity = context.findActivity() ?: run {
        onAuthError(if (isAmharic) "ስልክ ማረጋገጥ አልተቻለም።" else "Unable to start phone verification without an Activity.")
        return
    }
    val phone = normalizePhoneForFirebase(rawPhoneNumber)
    if (!Regex("^\\+[1-9]\\d{7,14}$").matches(phone)) {
        onAuthError(
            if (isAmharic) {
                "ትክክለኛ የስልክ ቁጥር ያስገቡ (ለምሳሌ +251 911 234 567 ወይም 0911234567)።"
            } else {
                "Enter a valid phone number (e.g. +251 911 234 567 or 0911234567)."
            }
        )
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            signInWithPhoneCredential(
                credential = credential,
                scope = scope,
                isAmharic = isAmharic,
                onAuthSuccess = onAuthSuccess,
                onAuthError = onAuthError
            )
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.e("Auth", "Phone verification failed", e)
            onAuthError(friendlyPhoneError(e, isAmharic))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token)
        }
    }

    val optionsBuilder = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber(phone)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)
    if (resendToken != null) {
        optionsBuilder.setForceResendingToken(resendToken)
    }
    PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
}

/**
 * Verifies a 6-digit SMS code received from Firebase Phone Auth and signs the user in.
 */
fun verifyPhoneCode(
    verificationId: String,
    code: String,
    scope: CoroutineScope,
    isAmharic: Boolean,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAuthError: (String) -> Unit
) {
    val trimmed = code.trim()
    if (trimmed.length < 6) {
        onAuthError(
            if (isAmharic) "ባለ 6 አሃዝ የማረጋገጫ ኮድ ያስገቡ።" else "Please enter the 6-digit SMS verification code."
        )
        return
    }
    val credential = PhoneAuthProvider.getCredential(verificationId, trimmed)
    signInWithPhoneCredential(credential, scope, isAmharic, onAuthSuccess, onAuthError)
}

private fun signInWithPhoneCredential(
    credential: PhoneAuthCredential,
    scope: CoroutineScope,
    isAmharic: Boolean,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAuthError: (String) -> Unit
) {
    scope.launch {
        try {
            val result = Firebase.auth.signInWithCredential(credential).await()
            val user = result.user
            if (user != null) onAuthSuccess(user)
            else onAuthError(if (isAmharic) "መግባት አልተሳካም።" else "Sign-in did not return a user account.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Phone credential sign-in failed", e)
            onAuthError(friendlyPhoneError(e, isAmharic))
        }
    }
}
