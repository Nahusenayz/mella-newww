package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.normalizePhoneForFirebase
import com.example.data.remote.onGoogleSignInClicked
import com.example.data.remote.startPhoneNumberVerification
import com.example.data.remote.verifyPhoneCode
import com.example.ui.theme.BerryMagenta
import com.example.ui.theme.BerryMagentaBlush
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MellaBackground
import com.example.ui.theme.MellaBorder
import com.example.ui.theme.MellaSurface
import com.example.ui.theme.MellaSurfaceSubtle
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthProvider

private enum class AuthMethodTab {
    GOOGLE,
    PHONE
}

/**
 * Auth-gated Sign-In & Sign-Up screen supporting Google (Email) via Jetpack Credential Manager
 * and Phone Number SMS OTP verification via Firebase Phone Auth.
 */
@Composable
fun GoogleAuthScreen(
    onAuthSuccess: (FirebaseUser) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isAmharic by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(AuthMethodTab.GOOGLE) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var phoneInput by remember { mutableStateOf("+251 ") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* Leave user on interactive Sign-In screen */ }
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MellaBackground)
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BerryMagentaBlush,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable { isAmharic = !isAmharic }
                        .testTag("auth_language_toggle")
                ) {
                    Text(
                        text = if (isAmharic) "EN" else "አማ",
                        style = MaterialTheme.typography.labelLarge,
                        color = BerryMagenta,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            AsyncImage(
                model = R.drawable.ic_mella_brand_logo,
                contentDescription = "Mella Logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
            )

            Spacer(Modifier.height(16.dp))

            Text(
                text = if (isAmharic) "ወደ ሜላ እንኳን በደህና መጡ" else "Welcome to Mella",
                style = MaterialTheme.typography.displaySmall,
                color = InkPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = if (isAmharic) {
                    "በGoogle (ኢሜይል) ወይም በስልክ ቁጥርዎ በመግባት በአቅራቢያዎ ያሉ እቃዎችን በቀጥታ ያግኙ።"
                } else {
                    "Sign in or create an account with Google (email) or your phone number to sync live across devices and web."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(22.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MellaSurface,
                border = BorderStroke(1.dp, MellaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    // Segmented tab switcher: Google (Email) vs Phone Number
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MellaSurfaceSubtle,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(4.dp)
                        ) {
                            AuthMethodChip(
                                label = if (isAmharic) "Google / ኢሜይል" else "Google / Email",
                                icon = Icons.Filled.Email,
                                selected = activeTab == AuthMethodTab.GOOGLE,
                                testTag = "auth_tab_google",
                                onClick = {
                                    activeTab = AuthMethodTab.GOOGLE
                                    errorMessage = null
                                    infoMessage = null
                                },
                                modifier = Modifier.weight(1f)
                            )
                            AuthMethodChip(
                                label = if (isAmharic) "ስልክ ቁጥር" else "Phone",
                                icon = Icons.Filled.Phone,
                                selected = activeTab == AuthMethodTab.PHONE,
                                testTag = "auth_tab_phone",
                                onClick = {
                                    activeTab = AuthMethodTab.PHONE
                                    errorMessage = null
                                    infoMessage = null
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (activeTab == AuthMethodTab.GOOGLE) {
                        Spacer(Modifier.height(2.dp))
                        FeatureBullet(
                            icon = Icons.Filled.CloudDone,
                            text = if (isAmharic) "በFirebase Firestore የቀጥታ ማመሳሰል" else "Real-time sync across devices & web"
                        )
                        FeatureBullet(
                            icon = Icons.Filled.LocationOn,
                            text = if (isAmharic) "የቀጥታ GPS አካባቢ ፍለጋ በኢትዮጵያ" else "Automatic GPS nearby discovery in Ethiopia"
                        )

                        Spacer(Modifier.height(4.dp))

                        Button(
                            onClick = {
                                errorMessage = null
                                infoMessage = null
                                isLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = { user ->
                                        isLoading = false
                                        onAuthSuccess(user)
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    },
                                    onAuthCancelled = {
                                        isLoading = false
                                    }
                                )
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    text = if (isAmharic) "በGoogle ይግቡ" else "Continue with Google",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                activeTab = AuthMethodTab.PHONE
                                errorMessage = null
                                infoMessage = null
                            },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MellaBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("switch_to_phone_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Phone,
                                contentDescription = null,
                                tint = InkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isAmharic) "በስልክ ቁጥር ይግቡ / ይመዝገቡ" else "Sign in / Sign up with Phone",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        val activeVerificationId = verificationId
                        if (activeVerificationId == null) {
                            Text(
                                text = if (isAmharic) {
                                    "በስልክ ቁጥርዎ አዲስ መለያ ይፍጠሩ ወይም ይግቡ — ባለ 6 አሃዝ የSMS ኮድ እንልክልዎታለን።"
                                } else {
                                    "Enter your phone number to sign up or log in. We'll send a 6-digit SMS verification code."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )

                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = {
                                    phoneInput = it
                                    errorMessage = null
                                },
                                label = { Text(if (isAmharic) "ስልክ ቁጥር" else "Phone number") },
                                placeholder = { Text("+251 911 234 567") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("phone_number_input")
                            )

                            Button(
                                onClick = {
                                    errorMessage = null
                                    infoMessage = null
                                    isLoading = true
                                    startPhoneNumberVerification(
                                        context = context,
                                        rawPhoneNumber = phoneInput,
                                        scope = scope,
                                        isAmharic = isAmharic,
                                        onCodeSent = { vId, token ->
                                            isLoading = false
                                            verificationId = vId
                                            resendToken = token
                                            val normalized = normalizePhoneForFirebase(phoneInput)
                                            infoMessage = if (isAmharic) {
                                                "የማረጋገጫ ኮድ ወደ $normalized ተልኳል።"
                                            } else {
                                                "Verification code sent to $normalized."
                                            }
                                        },
                                        onAuthSuccess = { user ->
                                            isLoading = false
                                            onAuthSuccess(user)
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        }
                                    )
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("send_otp_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Text(
                                        text = if (isAmharic) "የSMS ኮድ ላክ" else "Send Verification Code",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            if (infoMessage != null) {
                                Text(
                                    text = infoMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FreshEmerald,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = { next ->
                                    if (next.length <= 6 && next.all { it.isDigit() }) {
                                        otpCode = next
                                        errorMessage = null
                                    }
                                },
                                label = { Text(if (isAmharic) "ባለ 6 አሃዝ ኮድ" else "6-digit SMS code") },
                                placeholder = { Text("123456") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("otp_code_input")
                            )

                            Button(
                                onClick = {
                                    errorMessage = null
                                    isLoading = true
                                    verifyPhoneCode(
                                        verificationId = activeVerificationId,
                                        code = otpCode,
                                        scope = scope,
                                        isAmharic = isAmharic,
                                        onAuthSuccess = { user ->
                                            isLoading = false
                                            onAuthSuccess(user)
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        }
                                    )
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("verify_otp_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Text(
                                        text = if (isAmharic) "አረጋግጥ እና ግባ" else "Verify & Continue",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                TextButton(
                                    enabled = !isLoading,
                                    onClick = {
                                        verificationId = null
                                        otpCode = ""
                                        errorMessage = null
                                        infoMessage = null
                                    },
                                    modifier = Modifier.testTag("change_phone_button")
                                ) {
                                    Text(if (isAmharic) "ቁጥር ቀይር" else "Change number")
                                }
                                TextButton(
                                    enabled = !isLoading,
                                    onClick = {
                                        errorMessage = null
                                        isLoading = true
                                        startPhoneNumberVerification(
                                            context = context,
                                            rawPhoneNumber = phoneInput,
                                            scope = scope,
                                            isAmharic = isAmharic,
                                            resendToken = resendToken,
                                            onCodeSent = { vId, token ->
                                                isLoading = false
                                                verificationId = vId
                                                resendToken = token
                                                infoMessage = if (isAmharic) "አዲስ ኮድ ተልኳል።" else "A new SMS code was sent."
                                            },
                                            onAuthSuccess = { user ->
                                                isLoading = false
                                                onAuthSuccess(user)
                                            },
                                            onAuthError = { msg ->
                                                isLoading = false
                                                errorMessage = msg
                                            }
                                        )
                                    },
                                    modifier = Modifier.testTag("resend_otp_button")
                                ) {
                                    Text(if (isAmharic) "ኮድ እንደገና ላክ" else "Resend code")
                                }
                            }
                        }
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralAlert,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthMethodChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MellaSurface else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, MellaBorder) else null,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) FreshEmerald else InkSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) InkPrimary else InkSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FeatureBullet(
    icon: ImageVector,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = FreshEmerald,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = InkPrimary,
            fontWeight = FontWeight.Medium
        )
    }
}
