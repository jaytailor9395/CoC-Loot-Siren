package com.coc.lootsiren.ui.locks

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.coc.lootsiren.data.LootHistoryStore
import com.coc.lootsiren.service.MaintenanceReminderReceiver
import com.coc.lootsiren.ui.theme.*
import com.coc.lootsiren.utils.AppUpdater
import com.coc.lootsiren.utils.AppUtils
import com.coc.lootsiren.utils.RemoteServerState
import kotlinx.coroutines.delay

@Composable
fun NoInternetLockScreen(onRetry: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = ObsidianBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(AlertRed.copy(alpha = 0.16f))
                    .border(2.dp, AlertRed, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.WifiOff, contentDescription = null, tint = AlertRed, modifier = Modifier.size(48.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text("Internet Connection Required", color = TextPrimary, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(
                "LootSiren CoC requires an active internet connection to verify server status and run live radar. Please turn on Mobile Data or Wi-Fi.",
                color = TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ClashGold)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = ObsidianBg)
                Spacer(Modifier.width(8.dp))
                Text("Retry Connection", color = ObsidianBg, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
fun MaintenanceLockScreen(
    serverState: RemoteServerState,
    onRefreshStatus: () -> Unit,
    onAdminBypassUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val logs by LootHistoryStore.logs.collectAsState()
    val scannedCount by LootHistoryStore.basesScanned.collectAsState()

    var remainingSec by remember(serverState) { mutableLongStateOf(serverState.remainingSeconds()) }
    var progress by remember(serverState) { mutableFloatStateOf(serverState.progressFraction()) }
    var reminderSet by remember { mutableStateOf(false) }
    var logoTapCount by remember { mutableIntStateOf(0) }
    var showPinDialog by remember { mutableStateOf(false) }
    var tipIndex by remember { mutableIntStateOf(0) }

    val farmingTips = listOf(
        "💡 Crystal & Master Leagues (2000–2800 trophies) have the highest number of full dead-base collectors.",
        "💡 Enable TTS Voice Announcer so you can tap 'Next' without staring at the loot numbers.",
        "💡 Use 'Set Crop Box' in landscape battle search to frame only Gold & Elixir digits for 2x faster OCR.",
        "💡 Turn on Headphone-Only Mode when farming late at night without disturbing anyone."
    )

    // Feature 1, 3, 4: Tamper-proof IST countdown + progress bar + auto-unlock at 00:00:00
    LaunchedEffect(serverState) {
        var autoTriggered = false
        while (true) {
            val rem = serverState.remainingSeconds()
            remainingSec = rem
            progress = serverState.progressFraction()
            if (rem == 0L && serverState.endTimeEpochMs > 0L && !autoTriggered) {
                autoTriggered = true
                onRefreshStatus()
            }
            delay(1000L)
        }
    }

    // Feature 9: Auto-sliding CoC farming tips carousel
    LaunchedEffect(Unit) {
        while (true) {
            delay(5000L)
            tipIndex = (tipIndex + 1) % farmingTips.size
        }
    }

    val hrs = remainingSec / 3600
    val mins = (remainingSec % 3600) / 60
    val secs = remainingSec % 60
    val countdownText = String.format("%02d : %02d : %02d", hrs, mins, secs)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = ObsidianBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Feature 8: Tap icon 5 times for Secret Admin PIN Bypass
            Box(
                modifier = Modifier
                    .size(82.dp)
                    .clip(CircleShape)
                    .background(ClashGold.copy(alpha = 0.16f))
                    .border(2.dp, ClashGold, CircleShape)
                    .clickable {
                        logoTapCount++
                        if (logoTapCount >= 5) {
                            logoTapCount = 0
                            showPinDialog = true
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Engineering, contentDescription = null, tint = ClashGold, modifier = Modifier.size(42.dp))
            }

            // Feature 5: Dynamic Maintenance Reason Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .background(ClashGold.copy(alpha = 0.18f))
                    .border(1.dp, ClashGold.copy(alpha = 0.6f), RoundedCornerShape(50.dp))
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(serverState.maintenanceBadge, color = ClashGold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }

            Text(serverState.maintenanceTitle, color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Text(serverState.maintenanceMessage, color = TextSecondary, fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 19.sp)

            // Feature 1 & 4: IST Countdown + Animated Progress Bar (%)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ClashGold.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("ESTIMATED TIME REMAINING (IST)", color = TextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (serverState.endTimeEpochMs > 0L) countdownText else "PAUSED BY ADMIN",
                        color = ClashGold,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (serverState.endTimeIstFormatted.isNotBlank()) {
                        Text("Ends at: ${serverState.endTimeIstFormatted}", color = EmeraldGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = ClashGold,
                        trackColor = Color.White.copy(alpha = 0.1f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("${(progress * 100).toInt()}% Maintenance Completed", color = TextSecondary, fontSize = 11.sp)
                }
            }

            // Feature 2 & 7 & 10: Notify Me When Live + Download APK + Community Link
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        scheduleLiveReminder(context, remainingSec)
                        reminderSet = true
                        Toast.makeText(context, "Reminder set! You will get a notification when live.", Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (reminderSet) EmeraldGreen else ClashGold)
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (reminderSet) "Reminder Set ✓" else "Notify Me Live", color = ObsidianBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = { AppUpdater.openWebsite(context) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = ClashGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Release / APK", color = ClashGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            // Feature 6: What's Being Fixed Changelog Card
            if (serverState.maintenanceFixes.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("🛠️ What's Being Upgraded", color = ClashGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        serverState.maintenanceFixes.forEach { fix ->
                            Text("• $fix", color = TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Feature 9: Read-Only Offline Session Stats & Farming Tips
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("📊 Last Session Summary: $scannedCount Bases Scanned • ${logs.size} Jackpots", color = EmeraldGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(farmingTips[tipIndex], color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }

            OutlinedButton(
                onClick = onRefreshStatus,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Sync, contentDescription = null, tint = ClashGold)
                Spacer(Modifier.width(8.dp))
                Text("Check Server Status Now", color = ClashGold, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Developer Admin Bypass", color = ClashGold, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it },
                    placeholder = { Text("Enter Admin PIN") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pinInput == serverState.adminBypassPin) {
                            showPinDialog = false
                            onAdminBypassUnlocked()
                        } else {
                            Toast.makeText(context, "Invalid Admin PIN", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                ) { Text("Unlock", color = ObsidianBg, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

private fun scheduleLiveReminder(context: Context, remainingSec: Long) {
    try {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, MaintenanceReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(context, 777, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val triggerAt = System.currentTimeMillis() + (remainingSec.coerceAtLeast(10L) * 1000L)
        am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
    } catch (_: Exception) {}
}

// COMPULSORY POST-MAINTENANCE CHANGELOG & GUIDED TOUR OVERLAY (Cannot be dismissed without completing!)
@Composable
fun MandatoryPostMaintenanceTourDialog(
    serverState: RemoteServerState,
    onCompleteTourAndNavigate: (Int) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }

    val tourSteps = listOf(
        Triple(
            "Step 1/3: Review Maintenance Changes",
            serverState.postMaintenanceTitle,
            serverState.postMaintenanceChanges.ifEmpty {
                listOf(
                    "⚡ 120Hz High-Refresh UI & Overlay Sync activated",
                    "🎯 Enhanced Clash of Clans optical loot box detection",
                    "🚨 Real-time server status & instant siren alerts ready"
                )
            }
        ),
        Triple(
            "Step 2/3: Verify Loot Targets & Siren",
            "Radar & Audio Calibration",
            listOf(
                "• Adjust Gold, Elixir, and Dark Elixir sliders in the Radar tab.",
                "• Tap 'Test' next to Siren Tone to verify alarm volume.",
                "• Use 1-tap presets (Farming 8L+, Mega 12L+, Dark Rush)."
            )
        ),
        Triple(
            "Step 3/3: Ready to Launch Clash of Clans",
            "Start Live Optical HUD",
            listOf(
                "• Tap the green 'START LOOT & LAUNCH CLASH OF CLANS' button.",
                "• Align the green Crop Box over enemy loot numbers once.",
                "• Enjoy hands-free clouding with instant siren alerts!"
            )
        )
    )

    Dialog(
        onDismissRequest = { /* Mandatory: Cannot dismiss until tour completes */ },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.5.dp,
                    Brush.verticalGradient(listOf(ClashGold, EmeraldGreen)),
                    RoundedCornerShape(24.dp)
                )
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ClashGold)
                    Spacer(Modifier.width(8.dp))
                    Text(tourSteps[step].first, color = ClashGold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }

                Text(tourSteps[step].second, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianBg)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        tourSteps[step].third.forEach { line ->
                            Text(line, color = TextPrimary, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                }

                Button(
                    onClick = {
                        if (step < tourSteps.lastIndex) {
                            step++
                        } else {
                            onCompleteTourAndNavigate(serverState.forceTourTab)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                ) {
                    Text(
                        if (step < tourSteps.lastIndex) "Next: Guided Tour →" else "Finish Tour & Open App ✓",
                        color = ObsidianBg,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ForceUpdateLockScreen() {
    val context = LocalContext.current
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = ObsidianBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(20.dp))
            Text("Mandatory Update Required", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(
                "This version (v${AppUpdater.CURRENT_VERSION}) is no longer supported. Please update to the latest version to continue using LootSiren CoC.",
                color = TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { AppUpdater.openWebsite(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
            ) {
                Text("Download Latest Update", color = ObsidianBg, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
