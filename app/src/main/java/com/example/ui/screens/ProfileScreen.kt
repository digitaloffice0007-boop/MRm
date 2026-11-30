package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.curriculum.CurriculumCatalog
import com.example.i18n.AppStrings
import com.example.model.CertificateRecord
import com.example.model.UserNotification
import com.example.model.UserProfile
import com.example.model.XpTransaction
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralHeart
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.VioletGem
import com.example.util.WallpaperStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    strings: AppStrings,
    certificates: List<CertificateRecord>,
    notifications: List<UserNotification>,
    xpHistory: List<XpTransaction>,
    certVerifyStatus: String?,
    currentWallpaper: WallpaperStyle,
    onChangeLanguage: (String) -> Unit,
    onChangeTheme: (String) -> Unit,
    onChangeWallpaper: (WallpaperStyle) -> Unit,
    onSaveWallpaper: (WallpaperStyle) -> Unit,
    onUpdateProfile: (String, String, Long, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onRefillHearts: () -> Unit,
    onBuyStreakFreeze: () -> Unit,
    onExportCertificate: (CertificateRecord) -> Unit,
    onVerifyCertificateId: (String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val lang = profile.interfaceLanguage
    var showEditDialog by remember { mutableStateOf(false) }
    var showWallpaperPreview by remember { mutableStateOf(false) }
    var certLookupCode by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Identity Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (profile.photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = profile.photoUrl,
                                contentDescription = profile.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_codelingo_mascot),
                                contentDescription = "Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("@${profile.username} • ${profile.leagueTier}", style = MaterialTheme.typography.bodyMedium, color = EmeraldPrimary)
                            if (profile.email.isNotBlank()) {
                                Text(profile.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_profile_button")) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Profile")
                        }
                    }
                }
            }

            // 2. Stats Grid
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileMetricCard("${profile.xp}", strings.xpTotal, EmeraldPrimary, Modifier.weight(1f))
                    ProfileMetricCard("${profile.lessonsCompletedCount}", "Lessons", CyanSecondary, Modifier.weight(1f))
                    ProfileMetricCard("${profile.streakDays}d", strings.streakLabel, AmberGold, Modifier.weight(1f))
                }
            }

            // 3. Streak Calendar Strip (Last 7 days activity)
            item {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Streak Calendar & Protection (${profile.streakFreezes} Freezes)", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val recent = profile.activeDates.takeLast(7)
                            if (recent.isEmpty()) {
                                Text("Start a lesson today to begin your streak calendar!", style = MaterialTheme.typography.bodySmall)
                            } else {
                                recent.forEach { d ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = EmeraldPrimary.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = d.takeLast(5),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Gems Rewards Shop
            item {
                Text("${strings.rewardsShop} (${profile.gems} Gems)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onRefillHearts,
                        enabled = profile.gems >= 20L && profile.hearts < 5L,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shop_refill_hearts")
                    ) {
                        Icon(Icons.Filled.Favorite, contentDescription = null, tint = CoralHeart, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.heartRefillItem, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onBuyStreakFreeze,
                        enabled = profile.gems >= 30L,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shop_streak_freeze")
                    ) {
                        Icon(Icons.Filled.AcUnit, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.streakFreezeItem, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // 5. Multilingual & Appearance Settings
            item {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.languageSetting, style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("en" to "English", "bn" to "বাংলা", "hi" to "हिन्दी").forEach { (code, label) ->
                                FilterChip(
                                    selected = profile.interfaceLanguage == code,
                                    onClick = { onChangeLanguage(code) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("lang_chip_$code")
                                )
                            }
                        }
                        Text(strings.themeSetting, style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (mode, label) ->
                                FilterChip(
                                    selected = profile.darkModePreference == mode,
                                    onClick = { onChangeTheme(mode) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("theme_chip_$mode")
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Wallpaper, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                            Text("App Wallpaper Setup", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WallpaperStyle.entries.forEach { style ->
                                val selected = currentWallpaper == style
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) EmeraldPrimary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 106.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onChangeWallpaper(style) }
                                        .testTag("wallpaper_chip_${style.key}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(54.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF101C36)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (style.drawableResId != null) {
                                                Image(
                                                    painter = painterResource(id = style.drawableResId),
                                                    contentDescription = style.label,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = EmeraldPrimary,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(4.dp)
                                                        .size(18.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = style.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showWallpaperPreview = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("preview_wallpaper_button")
                            ) {
                                Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Preview")
                            }
                            Button(
                                onClick = { onSaveWallpaper(currentWallpaper) },
                                enabled = currentWallpaper.drawableResId != null,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("save_wallpaper_button")
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Wallpaper")
                            }
                        }
                    }
                }
            }

            // 6. Badges
            item {
                Text(strings.badgesTitle, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CurriculumCatalog.badges.forEach { badge ->
                        val unlocked = badge.id in profile.earnedBadges
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (unlocked) AmberGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.widthIn(min = 148.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Icon(
                                    Icons.Filled.Verified,
                                    contentDescription = null,
                                    tint = if (unlocked) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(badge.title.get(lang), style = MaterialTheme.typography.titleSmall)
                                Text(badge.description.get(lang), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // 7. Certificates & Public Verification
            item {
                Text(strings.certificatesTitle, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                if (certificates.isEmpty()) {
                    Text(
                        text = "Complete all lessons in any course to earn a verified PDF certificate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(certificates, key = { it.id }) { cert ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_certificate_seal),
                            contentDescription = null,
                            modifier = Modifier.size(48.dp).clip(CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cert.courseTitle, style = MaterialTheme.typography.titleMedium)
                            Text("ID: ${cert.verificationCode} • ${cert.completionDate}", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = { onExportCertificate(cert) }, shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Filled.Download, contentDescription = strings.downloadPdf)
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.verifyCertificate, style = MaterialTheme.typography.titleMedium)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = certLookupCode,
                                onValueChange = { certLookupCode = it },
                                label = { Text("Certificate ID (e.g. CL-...)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onVerifyCertificateId(certLookupCode) },
                                enabled = certLookupCode.isNotBlank()
                            ) { Text("Verify") }
                        }
                        if (certVerifyStatus != null) {
                            Text(certVerifyStatus, style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary)
                        }
                    }
                }
            }

            // 8. Notifications Inbox
            if (notifications.isNotEmpty()) {
                item {
                    Text(strings.notificationsTitle, style = MaterialTheme.typography.titleLarge)
                }
                items(notifications.take(5), key = { it.id }) { notif ->
                    Card(
                        onClick = { if (!notif.isRead) onMarkNotificationRead(notif.id) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (notif.isRead) MaterialTheme.colorScheme.surface else VioletGem.copy(alpha = 0.12f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = VioletGem)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(notif.title, style = MaterialTheme.typography.titleSmall)
                                Text(notif.body, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // 9. Recent Learning History
            if (xpHistory.isNotEmpty()) {
                item {
                    Text("Learning History", style = MaterialTheme.typography.titleLarge)
                }
                items(xpHistory.take(5), key = { it.id }) { tx ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(tx.description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(
                            text = "+${tx.xpDelta} XP / ${if (tx.gemsDelta >= 0) "+" else ""}${tx.gemsDelta} Gems",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldPrimary
                        )
                    }
                }
            }

            // 10. Sign Out
            item {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralHeart),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOut, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(profile.displayName) }
        var username by remember { mutableStateOf(profile.username) }
        var dailyGoal by remember { mutableStateOf(profile.dailyGoalXp.toString()) }
        var publicLb by remember { mutableStateOf(profile.isPublicLeaderboard) }
        var notifEnabled by remember { mutableStateOf(profile.notificationsEnabled) }
        var dailyRem by remember { mutableStateOf(profile.dailyReminderEnabled) }
        var streakRem by remember { mutableStateOf(profile.streakReminderEnabled) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile & Reminders") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true)
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true)
                    OutlinedTextField(value = dailyGoal, onValueChange = { dailyGoal = it.filter(Char::isDigit) }, label = { Text("Daily XP Goal") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Public Leaderboard", modifier = Modifier.weight(1f))
                        Switch(checked = publicLb, onCheckedChange = { publicLb = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Daily Reminders", modifier = Modifier.weight(1f))
                        Switch(checked = dailyRem, onCheckedChange = { dailyRem = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Streak Alerts", modifier = Modifier.weight(1f))
                        Switch(checked = streakRem, onCheckedChange = { streakRem = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(
                        name,
                        username,
                        dailyGoal.toLongOrNull() ?: 50L,
                        publicLb,
                        notifEnabled,
                        dailyRem,
                        streakRem
                    )
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showWallpaperPreview) {
        val previewStyle = if (currentWallpaper.drawableResId != null) {
            currentWallpaper
        } else {
            WallpaperStyle.FOX_MASCOT
        }
        Dialog(
            onDismissRequest = { showWallpaperPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .padding(20.dp)
                    .widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = previewStyle.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = previewStyle.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showWallpaperPreview = false },
                            modifier = Modifier.testTag("close_wallpaper_preview")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close preview")
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .aspectRatio(9f / 16f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF101C36))
                    ) {
                        previewStyle.drawableResId?.let { resId ->
                            Image(
                                painter = painterResource(id = resId),
                                contentDescription = previewStyle.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 14.dp)
                        ) {
                            Text(
                                text = "CodeLingo Wallpaper • 1080×1920",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onChangeWallpaper(previewStyle)
                                showWallpaperPreview = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Set in App")
                        }
                        Button(
                            onClick = { onSaveWallpaper(previewStyle) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileMetricCard(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
