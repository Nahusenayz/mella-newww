package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.ReportEntity
import com.example.data.model.ReportStatus
import com.example.data.model.UserProfileEntity
import com.example.data.model.isValidEthiopianPhone
import com.example.i18n.MellaCopy
import com.example.ui.theme.BerryMagenta
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DarkTeal
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.FreshEmeraldSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MellaBackground
import com.example.ui.theme.MellaBorder
import com.example.ui.theme.MellaSurface
import com.example.ui.theme.VibrantViolet
import com.example.ui.theme.VibrantVioletSoft

@Composable
fun AccountModerationScreen(
    profile: UserProfileEntity,
    language: AppLanguage,
    reports: List<ReportEntity>,
    strings: MellaCopy,
    onBack: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSaveProfile: (String, String, String, Boolean) -> Unit,
    onUpdateReportStatus: (String, String) -> Unit,
    onOpenAdminConsole: () -> Unit
) {
    BackHandler { onBack() }

    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var storeName by remember(profile.storeName) { mutableStateOf(profile.storeName) }
    var phone by remember(profile.phoneEt) { mutableStateOf(profile.phoneEt) }
    var isBusiness by remember(profile.isBusinessAccount) { mutableStateOf(profile.isBusinessAccount) }
    var phoneError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MellaBackground)
    ) {
        Surface(color = MellaSurface, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("account_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = InkPrimary
                    )
                }
                Text(
                    text = strings.accountSettings,
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkPrimary
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Real-Time Admin Console Launch Card
            item {
                Button(
                    onClick = onOpenAdminConsole,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VibrantViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("open_admin_console_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (language == AppLanguage.AM) "የአስተዳዳሪ ማዕከልን ክፈት" else "Open Real-Time Admin Console",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Honest local storage status banner
            item {
                Surface(
                    color = VibrantVioletSoft,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = VibrantViolet,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.localStorageNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                    }
                }
            }

            // Language selector
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MellaSurface,
                    border = BorderStroke(1.dp, MellaBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = strings.languageLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = language == AppLanguage.EN,
                                onClick = { onSetLanguage(AppLanguage.EN) },
                                label = { Text("English") },
                                modifier = Modifier.testTag("lang_en_chip")
                            )
                            FilterChip(
                                selected = language == AppLanguage.AM,
                                onClick = { onSetLanguage(AppLanguage.AM) },
                                label = { Text("አማርኛ") },
                                modifier = Modifier.testTag("lang_am_chip")
                            )
                        }
                    }
                }
            }

            // Profile form
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MellaSurface,
                    border = BorderStroke(1.dp, MellaBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.verifiedSeller,
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                            Surface(color = FreshEmeraldSoft, shape = RoundedCornerShape(50)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = FreshEmerald,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = profile.verificationStatus.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkTeal,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text(strings.displayNameLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = storeName,
                            onValueChange = { storeName = it },
                            label = { Text(strings.storeNameLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it; phoneError = null },
                            label = { Text(strings.phoneLabel) },
                            isError = phoneError != null,
                            supportingText = phoneError?.let { { Text(it) } },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (language == AppLanguage.AM) "የንግድ መለያ" else "Business seller profile",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary
                            )
                            Switch(checked = isBusiness, onCheckedChange = { isBusiness = it })
                        }
                        Button(
                            onClick = {
                                if (!isValidEthiopianPhone(phone)) {
                                    phoneError = "Enter valid +251 9XX XXX XXX format"
                                } else {
                                    onSaveProfile(displayName, storeName, phone, isBusiness)
                                }
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = BerryMagenta),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_profile_button")
                        ) {
                            Text(strings.saveProfile)
                        }
                    }
                }
            }

            // Admin Moderation Preview Queue
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = null,
                        tint = BerryMagenta,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${strings.moderationQueue} (${reports.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                }
            }

            if (reports.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MellaSurface,
                        border = BorderStroke(1.dp, MellaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.noReportsTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(reports, key = { it.id }) { rep ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MellaSurface,
                        border = BorderStroke(1.dp, MellaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = rep.listingTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkPrimary
                                )
                                Text(
                                    text = rep.status.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (rep.status == ReportStatus.PENDING.key) CoralAlert else FreshEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = rep.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                            if (rep.status == ReportStatus.PENDING.key) {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onUpdateReportStatus(rep.id, ReportStatus.DISMISSED.key) },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(strings.dismiss)
                                    }
                                    Button(
                                        onClick = { onUpdateReportStatus(rep.id, ReportStatus.RESOLVED.key) },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(strings.resolve)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
