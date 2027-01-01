package com.example.ui.screens

import android.util.Patterns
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.data.remote.PendingSignupData
import com.example.data.remote.PendingSignupStore
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.normalizePhoneForFirebase
import com.example.data.remote.onGoogleSignInClicked
import com.example.ui.theme.BerryMagenta
import com.example.ui.theme.BerryMagentaBlush
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.FreshEmeraldSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MellaBackground
import com.example.ui.theme.MellaBorder
import com.example.ui.theme.MellaSurface
import com.example.ui.theme.MellaSurfaceSubtle
import com.google.firebase.auth.FirebaseUser

private enum class AuthMethodTab {
    SIGN_IN,
    QUICK_SIGN_UP
}

/**
 * Auth-gated Sign-In & Quick Sign-Up screen.
 * Quick Sign-Up records full name, store name, phone number, email address, and account type
 * directly into Firestore without requiring SMS OTP or email verification links.
 */
@Composable
fun GoogleAuthScreen(
    onAuthSuccess: (FirebaseUser) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isAmharic by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(AuthMethodTab.SIGN_IN) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Quick Sign-Up fields (no SMS OTP or email verification code required)
    var fullName by remember { mutableStateOf("") }
    var storeName by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("+251 ") }
    var emailInput by remember { mutableStateOf("") }
    var isBusinessAccount by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* Leave user on interactive Sign-In / Sign-Up screen */ }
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

            Spacer(Modifier.height(12.dp))

            AsyncImage(
                model = R.drawable.ic_mella_brand_logo,
                contentDescription = "Mella Logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
            )

            Spacer(Modifier.height(14.dp))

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
                    "ያለ SMS ኮድ ወይም የኢሜይል ማረጋገጫ በቀላሉ ይመዝገቡ ወይም በአንድ ንኪኪ ይግቡ።"
                } else {
                    "Sign up easily with your phone number or email — no SMS code or email verification required."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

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
                    // Segmented tab switcher: Sign In vs Quick Sign Up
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
                                label = if (isAmharic) "ግባ" else "Sign In",
                                icon = Icons.Filled.VerifiedUser,
                                selected = activeTab == AuthMethodTab.SIGN_IN,
                                testTag = "auth_tab_signin",
                                onClick = {
                                    activeTab = AuthMethodTab.SIGN_IN
                                    errorMessage = null
                                },
                                modifier = Modifier.weight(1f)
                            )
                            AuthMethodChip(
                                label = if (isAmharic) "ይመዝገቡ" else "Quick Sign Up",
                                icon = Icons.Filled.PersonAdd,
                                selected = activeTab == AuthMethodTab.QUICK_SIGN_UP,
                                testTag = "auth_tab_signup",
                                onClick = {
                                    activeTab = AuthMethodTab.QUICK_SIGN_UP
                                    errorMessage = null
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (activeTab == AuthMethodTab.SIGN_IN) {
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
                                isLoading = true
                                PendingSignupStore.clear(context)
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
                                activeTab = AuthMethodTab.QUICK_SIGN_UP
                                errorMessage = null
                            },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MellaBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("switch_to_signup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PersonAdd,
                                contentDescription = null,
                                tint = InkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isAmharic) "በስልክ ወይም በኢሜይል ይመዝገቡ" else "New user? Sign up with Phone or Email",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Surface(
                            color = FreshEmeraldSoft,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isAmharic) {
                                    "የSMS ኮድ ወይም የኢሜይል ማረጋገጫ አያስፈልግም — መረጃዎን አስገብተው ወዲያውኑ ይጀምሩ።"
                                } else {
                                    "No SMS code or email verification needed — enter your details to get started right away."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = FreshEmerald,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }

                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it; errorMessage = null },
                            label = { Text(if (isAmharic) "ሙሉ ስም *" else "Full name *") },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signup_name_input")
                        )

                        OutlinedTextField(
                            value = storeName,
                            onValueChange = { storeName = it; errorMessage = null },
                            label = { Text(if (isAmharic) "የመደብር / ንግድ ስም (አማራጭ)" else "Store / Business name (optional)") },
                            leadingIcon = { Icon(Icons.Filled.Storefront, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signup_store_input")
                        )

                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it; errorMessage = null },
                            label = { Text(if (isAmharic) "ስልክ ቁጥር (SMS አይላክም)" else "Phone number (no SMS sent)") },
                            placeholder = { Text("+251 911 234 567") },
                            leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signup_phone_input")
                        )

                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it; errorMessage = null },
                            label = { Text(if (isAmharic) "ኢሜይል (ማረጋገጫ አያስፈልግም)" else "Email address (no verification)") },
                            placeholder = { Text("name@example.com") },
                            leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signup_email_input")
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isAmharic) "የንግድ / ሻጭ መለያ" else "Business / Seller account",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isAmharic) "እቃዎችን እና አገልግሎቶችን ለመለጠፍ" else "Turn off for a personal buyer account",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                            Switch(
                                checked = isBusinessAccount,
                                onCheckedChange = { isBusinessAccount = it },
                                modifier = Modifier.testTag("signup_business_switch")
                            )
                        }

                        Button(
                            onClick = {
                                errorMessage = null
                                val cleanName = fullName.trim()
                                val rawPhone = phoneInput.trim()
                                val hasPhoneDigits = rawPhone.any { it.isDigit() } &&
                                    rawPhone.filter { it.isDigit() } != "251"
                                val normalizedPhone = if (hasPhoneDigits) normalizePhoneForFirebase(rawPhone) else ""
                                val cleanEmail = emailInput.trim()

                                if (cleanName.length < 2) {
                                    errorMessage = if (isAmharic) "እባክዎ ሙሉ ስምዎን ያስገቡ።" else "Please enter your full name."
                                    return@Button
                                }
                                if (normalizedPhone.isEmpty() && cleanEmail.isEmpty()) {
                                    errorMessage = if (isAmharic) {
                                        "እባክዎ ቢያንስ ስልክ ቁጥር ወይም ኢሜይል ያስገቡ።"
                                    } else {
                                        "Please enter at least a phone number or an email address."
                                    }
                                    return@Button
                                }
                                if (normalizedPhone.isNotEmpty() && !Regex("^\\+[1-9]\\d{7,14}$").matches(normalizedPhone)) {
                                    errorMessage = if (isAmharic) {
                                        "ትክክለኛ ስልክ ቁጥር ያስገቡ (ለምሳሌ 0911234567 ወይም +251 911 234 567)።"
                                    } else {
                                        "Enter a valid phone number (e.g. 0911234567 or +251 911 234 567)."
                                    }
                                    return@Button
                                }
                                if (cleanEmail.isNotEmpty() && !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                                    errorMessage = if (isAmharic) {
                                        "ትክክለኛ የኢሜይል አድራሻ ያስገቡ።"
                                    } else {
                                        "Please enter a valid email address."
                                    }
                                    return@Button
                                }

                                val method = when {
                                    normalizedPhone.isNotEmpty() && cleanEmail.isNotEmpty() -> "both"
                                    normalizedPhone.isNotEmpty() -> "phone"
                                    else -> "email"
                                }
                                PendingSignupStore.save(
                                    context,
                                    PendingSignupData(
                                        displayName = cleanName,
                                        storeName = storeName.trim().ifBlank { "$cleanName Store" },
                                        phoneEt = normalizedPhone,
                                        email = cleanEmail,
                                        isBusinessAccount = isBusinessAccount,
                                        signupMethod = method
                                    )
                                )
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
                                .testTag("quick_signup_submit_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    text = if (isAmharic) "መለያ ፍጠር እና ቀጥል" else "Save Details & Continue",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = if (isAmharic) {
                                "Google መግቢያ አንድ ጊዜ ብቻ መለያዎን እና ማስታወቂያዎችዎን ለመጠበቅ ያገለግላል፤ ምንም የSMS ወይም የኢሜይል ኮድ አይላክም።"
                            } else {
                                "One-tap Google sign-in secures your account so your profile and listings stay protected across Android and web — no SMS or email code is sent."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (errorMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CoralAlert.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = CoralAlert,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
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
