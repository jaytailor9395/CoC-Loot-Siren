package com.coc.lootsiren.ui.dashboard

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.coc.lootsiren.data.LootConfig
import com.coc.lootsiren.data.LootHistoryStore
import com.coc.lootsiren.data.LootLogEntry
import com.coc.lootsiren.data.PrefsManager
import com.coc.lootsiren.service.LootScannerService
import com.coc.lootsiren.ui.about.AboutLegalScreen
import com.coc.lootsiren.ui.components.LiquidWater3DSwitch
import com.coc.lootsiren.ui.components.LiquidWaterLootSlider
import com.coc.lootsiren.ui.overlay.GlobalHudHolder
import com.coc.lootsiren.ui.theme.*
import com.coc.lootsiren.utils.AppUpdater
import com.coc.lootsiren.utils.AppUtils
import com.coc.lootsiren.utils.SirenAudioEngine
import com.coc.lootsiren.utils.UpdateInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(prefs: PrefsManager) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val config by prefs.configFlow.collectAsState(initial = LootConfig())
    val logs by LootHistoryStore.logs.collectAsState()
    val scannedCount by LootHistoryStore.basesScanned.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showHelpSheet by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showAboutScreen by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }

    if (showAboutScreen) {
        BackHandler { showAboutScreen = false }
        AboutLegalScreen(
            onBack = { showAboutScreen = false },
            onCheckUpdate = {
                scope.launch {
                    Toast.makeText(context, "Checking server for updates...", Toast.LENGTH_SHORT).show()
                    updateInfo = AppUpdater.checkForUpdate()
                }
            }
        )
        updateInfo?.let { info ->
            PremiumUpdatePopupDialog(
                info = info,
                onDismiss = { updateInfo = null },
                onDirectInstall = {
                    AppUpdater.downloadAndInstallDirect(context, info.apkDownloadUrl)
                    updateInfo = null
                }
            )
        }
        return
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            scope.launch {
                prefs.setCustomSiren(uri.toString())
                prefs.updateAlerts(3, config.ttsEnabled, config.flashEnabled, config.vibrateEnabled, config.vibePattern, config.headphoneOnly)
            }
            Toast.makeText(context, "Custom MP3 Siren Selected!", Toast.LENGTH_SHORT).show()
        }
    }

    val projectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val svcIntent = Intent(context, LootScannerService::class.java).apply {
                action = LootScannerService.ACTION_START
                putExtra(LootScannerService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(LootScannerService.EXTRA_DATA, result.data)
            }
            GlobalHudHolder.showImmediately(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(svcIntent)
            } else {
                context.startService(svcIntent)
            }

            val launched = AppUtils.launchCoCOnly(context)
            if (!launched) {
                Toast.makeText(context, "Clash of Clans is not installed! Opening Play Store...", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(context, "Full-screen capture permission required.", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        containerColor = ObsidianBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Brush.linearGradient(listOf(ClashGold, ClashGoldDark))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(23.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("LOOTSIREN CoC", color = TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, letterSpacing = 0.6.sp)
                        Text("v${AppUpdater.CURRENT_VERSION} • 120Hz Tactical Radar", color = ClashGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(ObsidianCard)
                            .border(1.dp, ClashGold.copy(alpha = 0.35f), CircleShape)
                            .clickable { showHelpSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = "Help Guide", tint = ClashGold, modifier = Modifier.size(20.dp))
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (menuExpanded) ClashGold.copy(alpha = 0.22f) else ObsidianCard)
                                .border(1.dp, if (menuExpanded) ClashGold else Color.White.copy(alpha = 0.14f), CircleShape)
                                .clickable { menuExpanded = !menuExpanded },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More Options", tint = if (menuExpanded) ClashGold else TextPrimary, modifier = Modifier.size(20.dp))
                        }

                        if (menuExpanded) {
                            PremiumOverflowPopupMenu(
                                onDismiss = { menuExpanded = false },
                                onCheckUpdate = {
                                    menuExpanded = false
                                    scope.launch {
                                        Toast.makeText(context, "Checking for updates...", Toast.LENGTH_SHORT).show()
                                        updateInfo = AppUpdater.checkForUpdate()
                                    }
                                },
                                onSharePreset = {
                                    menuExpanded = false
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("CoC Preset", config.toShareCode()))
                                    Toast.makeText(context, "Copied: ${config.toShareCode()}", Toast.LENGTH_SHORT).show()
                                },
                                onImportPreset = {
                                    menuExpanded = false
                                    showImportDialog = true
                                },
                                onReplayTour = {
                                    menuExpanded = false
                                    scope.launch { prefs.setOnboardingDone(false) }
                                },
                                onAbout = {
                                    menuExpanded = false
                                    showAboutScreen = true
                                }
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.96f), ObsidianBg)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (!AppUtils.hasOverlayPermission(context)) {
                            AppUtils.openOverlaySettings(context)
                            return@Button
                        }
                        if (!AppUtils.isCoCInstalled(context)) {
                            Toast.makeText(context, "Clash of Clans not found on device!", Toast.LENGTH_SHORT).show()
                            AppUtils.launchCoCOnly(context)
                            return@Button
                        }
                        projectionLauncher.launch(AppUtils.createFullScreenCaptureIntent(context))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .shadow(12.dp, RoundedCornerShape(16.dp), ambientColor = EmeraldGreen, spotColor = EmeraldGreen),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(EmeraldGreen, Color(0xFF27AE60)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("START LOOT & LAUNCH CLASH OF CLANS", fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, color = ObsidianBg, letterSpacing = 0.4.sp)
                        }
                    }
                }

                PremiumFloatingBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it }
                )
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
            label = "tabTransition"
        ) { tab ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (tab) {
                    0 -> RadarTabContent(config, prefs, onPickCustomAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) })
                    1 -> StatsTabContent(scannedCount, logs, config.thLevel)
                    2 -> ProSettingsTabContent(config, prefs)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    updateInfo?.let { info ->
        PremiumUpdatePopupDialog(
            info = info,
            onDismiss = { updateInfo = null },
            onDirectInstall = {
                AppUpdater.downloadAndInstallDirect(context, info.apkDownloadUrl)
                updateInfo = null
            }
        )
    }

    if (showImportDialog) {
        var codeInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Import Clanmate Preset", color = ClashGold, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it },
                    placeholder = { Text("COC#800000#800000#6000#25#0") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val ok = prefs.importShareCode(codeInput)
                            Toast.makeText(context, if (ok) "Preset Applied!" else "Invalid Code", Toast.LENGTH_SHORT).show()
                            if (ok) showImportDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClashGold)
                ) { Text("Apply", color = ObsidianBg, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    if (showHelpSheet) {
        ModalBottomSheet(
            onDismissRequest = { showHelpSheet = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("📖 Pro Setup & Troubleshooting Guide", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = ClashGold)
                HelpStepCard("1. Anti-Game-Booster Overlay Shield", "Go to Pro Settings -> Enable Anti-Game-Booster Overlay Shield -> turn ON LootSiren CoC so Samsung/Xiaomi boosters can never hide the floating pill.")
                HelpStepCard("2. Quick Tile Shortcut (Inside Game)", "Pull down your Android notification control panel -> tap 'Show Overlay' anytime inside CoC to bring the floating HUD on top!")
                HelpStepCard("3. Calibrate Green Scan Box", "In CoC attack search, tap the top radar pill -> 'Set Crop Box'. Drag & resize the green box over Gold/Elixir numbers and tap SAVE.")
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PremiumUpdatePopupDialog(
    info: UpdateInfo,
    onDismiss: () -> Unit,
    onDirectInstall: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF121822)),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(24.dp, RoundedCornerShape(24.dp))
                .border(
                    1.5.dp,
                    Brush.verticalGradient(listOf(ClashGold, EmeraldGreen.copy(alpha = 0.5f))),
                    RoundedCornerShape(24.dp)
                )
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (info.hasUpdate) EmeraldGreen.copy(alpha = 0.18f) else ClashGold.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (info.hasUpdate) Icons.Default.RocketLaunch else Icons.Default.Verified,
                            contentDescription = null,
                            tint = if (info.hasUpdate) EmeraldGreen else ClashGold,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            if (info.hasUpdate) "New Update Available!" else "LootSiren CoC Up to Date",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "Current: v${AppUpdater.CURRENT_VERSION}  →  Latest: v${info.latestVersion}",
                            color = ClashGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianBg)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("WHAT'S NEW IN THIS RELEASE", color = ClashGold, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text(info.releaseNotes, color = TextPrimary, fontSize = 12.5.sp, lineHeight = 18.sp)
                    }
                }

                if (info.hasUpdate) {
                    Button(
                        onClick = onDirectInstall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                    ) {
                        Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = ObsidianBg)
                        Spacer(Modifier.width(8.dp))
                        Text("Direct Update (In-App)", color = ObsidianBg, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                }

                // Greyed-out Coming Soon Website Option
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = TextSecondary.copy(alpha = 0.45f), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Download via Official Website", color = TextSecondary.copy(alpha = 0.45f), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text("COMING SOON", color = TextSecondary.copy(alpha = 0.65f), fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Close", color = ClashGold, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PremiumOverflowPopupMenu(
    onDismiss: () -> Unit,
    onCheckUpdate: () -> Unit,
    onSharePreset: () -> Unit,
    onImportPreset: () -> Unit,
    onReplayTour: () -> Unit,
    onAbout: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Popup(
        alignment = Alignment.TopEnd,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = tween(180)),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.92f, animationSpec = tween(140))
        ) {
            Surface(
                modifier = Modifier
                    .padding(top = 50.dp, end = 4.dp)
                    .width(272.dp)
                    .shadow(24.dp, RoundedCornerShape(22.dp))
                    .border(
                        1.dp,
                        Brush.verticalGradient(listOf(ClashGold.copy(alpha = 0.65f), Color.White.copy(alpha = 0.08f))),
                        RoundedCornerShape(22.dp)
                    ),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xF8111722)
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        "COMMAND MENU",
                        color = ClashGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                    OverflowMenuItemRow(Icons.Default.SystemUpdate, "Check for Updates", "Direct in-app APK updater", EmeraldGreen, onCheckUpdate)

                    // Greyed-out Coming Soon Official Website Item
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.05f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = TextSecondary.copy(alpha = 0.4f), modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Open Official Website", color = TextSecondary.copy(alpha = 0.45f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Web release portal", color = TextSecondary.copy(alpha = 0.35f), fontSize = 10.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text("COMING SOON", color = TextSecondary.copy(alpha = 0.6f), fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f), modifier = Modifier.padding(vertical = 4.dp))
                    OverflowMenuItemRow(Icons.Default.Share, "Copy Preset Share Code", "Share loot config with clan", ElixirPurple, onSharePreset)
                    OverflowMenuItemRow(Icons.Default.Download, "Import Preset Code", "Load clanmate loot targets", DarkElixirBlue, onImportPreset)
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f), modifier = Modifier.padding(vertical = 4.dp))
                    OverflowMenuItemRow(Icons.Default.Slideshow, "Replay App Tour", "View onboarding walkthrough", TextSecondary, onReplayTour)
                    OverflowMenuItemRow(Icons.Default.VerifiedUser, "About, Changelog & Legal", "Version logs, maintenance & info", ClashGold, onAbout)
                }
            }
        }
    }
}

@Composable
private fun OverflowMenuItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = TextSecondary, fontSize = 10.5.sp)
        }
    }
}

@Composable
private fun PremiumFloatingBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    data class NavTab(val label: String, val icon: ImageVector)
    val tabs = listOf(
        NavTab("Radar", Icons.Default.Radar),
        NavTab("Stats & Logs", Icons.Default.BarChart),
        NavTab("Pro Settings", Icons.Default.Tune)
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(20.dp, RoundedCornerShape(28.dp))
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(ClashGold.copy(alpha = 0.45f), Color.White.copy(alpha = 0.1f), ClashGold.copy(alpha = 0.45f))),
                RoundedCornerShape(28.dp)
            ),
        shape = RoundedCornerShape(28.dp),
        color = Color(0xF6121822)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = selectedTab == index
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.03f else 0.97f,
                    animationSpec = tween(200),
                    label = "tabScale"
                )

                Row(
                    modifier = Modifier
                        .weight(if (selected) 1.25f else 1f)
                        .heightIn(min = 44.dp)
                        .scale(scale)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (selected) Brush.horizontalGradient(listOf(ClashGold.copy(alpha = 0.25f), ClashGoldDark.copy(alpha = 0.18f)))
                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) ClashGold.copy(alpha = 0.65f) else Color.Transparent,
                            shape = RoundedCornerShape(22.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(index) }
                        .padding(vertical = 10.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) ClashGold else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    if (selected) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            tab.label,
                            color = ClashGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarTabContent(config: LootConfig, prefs: PrefsManager, onPickCustomAudio: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PresetChip("Farming (8L+)", Modifier.weight(1f)) {
                scope.launch { prefs.updateTargets(800000, 800000, 5000, 20, false) }
            }
            PresetChip("Mega (10L+)", Modifier.weight(1f)) {
                scope.launch { prefs.updateTargets(1050000, 1050000, 8000, 25, false) }
            }
            PresetChip("Dark Rush", Modifier.weight(1f)) {
                scope.launch { prefs.updateTargets(400000, 400000, 10000, 15, true) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PresetChip("Builder Base", Modifier.weight(1f)) {
                scope.launch { prefs.updateTargets(300000, 300000, 2000, 25, true) }
            }
            PresetChip("Clan Capital", Modifier.weight(1f)) {
                scope.launch { prefs.updateTargets(200000, 200000, 2000, 10, true) }
            }
        }
    }

    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("3D Liquid Loot Thresholds", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 16.sp)

            LiquidWaterLootSlider(
                title = "Min Gold",
                value = config.minGold,
                minVal = 200_000,
                maxVal = 1_200_000,
                step = 50_000,
                waterColor = ClashGold,
                tickLabels = listOf("2L", "4L", "6L", "8L", "10L", "10L+")
            ) {
                scope.launch { prefs.updateTargets(it, config.minElixir, config.minDark, config.minTrophies, config.useOrLogic) }
            }

            LiquidWaterLootSlider(
                title = "Min Elixir",
                value = config.minElixir,
                minVal = 200_000,
                maxVal = 1_200_000,
                step = 50_000,
                waterColor = ElixirPurple,
                tickLabels = listOf("2L", "4L", "6L", "8L", "10L", "10L+")
            ) {
                scope.launch { prefs.updateTargets(config.minGold, it, config.minDark, config.minTrophies, config.useOrLogic) }
            }

            LiquidWaterLootSlider(
                title = "Min Dark Elixir",
                value = config.minDark,
                minVal = 1_000,
                maxVal = 15_000,
                step = 500,
                waterColor = DarkElixirBlue,
                tickLabels = listOf("1K", "3K", "6K", "9K", "12K", "12K+")
            ) {
                scope.launch { prefs.updateTargets(config.minGold, config.minElixir, it, config.minTrophies, config.useOrLogic) }
            }

            ToggleRow(
                title = "Trigger Mode: ${if (config.useOrLogic) "ANY (OR)" else "BOTH (AND)"}",
                sub = "OR = Any 1 resource hits target",
                checked = config.useOrLogic,
                accent = ClashGold
            ) {
                scope.launch { prefs.updateTargets(config.minGold, config.minElixir, config.minDark, config.minTrophies, it) }
            }
        }
    }

    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Siren Tone & 3D Alert Switches", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 16.sp)
                TextButton(onClick = {
                    scope.launch {
                        val tester = SirenAudioEngine(context)
                        tester.startSiren(config.sirenMode, false, config.customSirenUri)
                        delay(1500)
                        tester.stopSiren()
                    }
                }) { Text("🔊 Test", color = ClashGold, fontWeight = FontWeight.Bold) }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(selected = config.sirenMode == 1, onClick = {
                    scope.launch { prefs.updateAlerts(1, config.ttsEnabled, config.flashEnabled, config.vibrateEnabled, config.vibePattern, config.headphoneOnly) }
                }, label = { Text("Police", fontSize = 12.sp) })
                FilterChip(selected = config.sirenMode == 2, onClick = {
                    scope.launch { prefs.updateAlerts(2, config.ttsEnabled, config.flashEnabled, config.vibrateEnabled, config.vibePattern, config.headphoneOnly) }
                }, label = { Text("Nuclear", fontSize = 12.sp) })
                FilterChip(selected = config.sirenMode == 3, onClick = onPickCustomAudio, label = {
                    Text(if (config.customSirenUri.isNotBlank()) "MP3 ✓" else "Pick MP3", fontSize = 12.sp)
                })
            }

            ToggleRow("Voice Announcer (TTS)", "Speaks Gold & Elixir numbers", config.ttsEnabled, EmeraldGreen) {
                scope.launch { prefs.updateAlerts(config.sirenMode, it, config.flashEnabled, config.vibrateEnabled, config.vibePattern, config.headphoneOnly) }
            }
            ToggleRow("Camera Flashlight Blink", "Flashes LED torch on jackpot", config.flashEnabled, ClashGold) {
                scope.launch { prefs.updateAlerts(config.sirenMode, config.ttsEnabled, it, config.vibrateEnabled, config.vibePattern, config.headphoneOnly) }
            }
            ToggleRow("Headphone-Only Mode", "Plays alarm only in earphones", config.headphoneOnly, DarkElixirBlue) {
                scope.launch { prefs.updateAlerts(config.sirenMode, config.ttsEnabled, config.flashEnabled, config.vibrateEnabled, config.vibePattern, it) }
            }
        }
    }
}

@Composable
private fun StatsTabContent(scannedCount: Int, logs: List<LootLogEntry>, thLevel: Int) {
    val goldSpent = scannedCount * AppUtils.searchCostForTH(thLevel)

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        StatBox("Bases Scanned", scannedCount.toString(), ClashGold, Modifier.weight(1f))
        StatBox("Jackpots Found", logs.size.toString(), EmeraldGreen, Modifier.weight(1f))
        StatBox("Search Gold", AppUtils.formatCompact(goldSpent), ElixirPurple, Modifier.weight(1f))
    }

    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Live Jackpot History Log", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 16.sp)
                TextButton(onClick = { LootHistoryStore.resetSession() }) { Text("Reset", color = AlertRed) }
            }
            if (logs.isEmpty()) {
                Text(
                    "No jackpot bases recorded yet. Start radar in Clash of Clans to log scanned bases & jackpots in real time.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            } else {
                logs.forEach { log ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = ObsidianBg),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(log.timestamp, color = ClashGold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "G: ${AppUtils.formatCompact(log.gold)} | E: ${AppUtils.formatCompact(log.elixir)} | D: ${AppUtils.formatCompact(log.dark)}",
                                color = EmeraldGreen,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProSettingsTabContent(config: LootConfig, prefs: PrefsManager) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Device & Anti-Game-Booster Guards", fontWeight = FontWeight.Bold, color = ClashGold, fontSize = 16.sp)

            OutlinedButton(
                onClick = {
                    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("🛡️ Enable Anti-Game-Booster Overlay Shield", color = EmeraldGreen, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = { AppUtils.requestIgnoreBatteryOptimization(context) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (AppUtils.isBatteryOptimizedIgnored(context)) "✅ Battery Optimization Whitelisted" else "⚡ Allow Unrestricted Background Battery",
                    color = TextPrimary
                )
            }

            OutlinedButton(
                onClick = {
                    scope.launch { prefs.resetCropDefault() }
                    Toast.makeText(context, "Crop Box Reset to Default!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("🎯 Reset Crop Box Coordinates", color = ClashGold)
            }
        }
    }

    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Automation & HUD Tuning", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 16.sp)

            Text("Town Hall Level (Search Cost): TH ${config.thLevel}", color = TextSecondary, fontSize = 13.sp)
            Slider(
                value = config.thLevel.toFloat(),
                onValueChange = { scope.launch { prefs.updateProSettings(config.scanIntervalMs, it.toInt(), config.autoScreenshot, config.afkTimeoutMin, config.bubbleAlpha) } },
                valueRange = 8f..17f
            )

            Text("Floating Bubble Opacity: ${(config.bubbleAlpha * 100).toInt()}%", color = TextSecondary, fontSize = 13.sp)
            Slider(
                value = config.bubbleAlpha,
                onValueChange = { scope.launch { prefs.updateProSettings(config.scanIntervalMs, config.thLevel, config.autoScreenshot, config.afkTimeoutMin, it) } },
                valueRange = 0.25f..1.0f
            )

            ToggleRow("Auto-Screenshot on Jackpot", "Saves base photo in Pictures/CoCLootSiren", config.autoScreenshot, ClashGold) {
                scope.launch { prefs.updateProSettings(config.scanIntervalMs, config.thLevel, it, config.afkTimeoutMin, config.bubbleAlpha) }
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, color: Color, modifier: Modifier) {
    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard), modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Text(label, color = TextSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun PresetChip(label: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = ClashGold)) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ToggleRow(title: String, sub: String, checked: Boolean, accent: Color = ClashGold, onChecked: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(sub, color = TextSecondary, fontSize = 11.sp)
        }
        LiquidWater3DSwitch(checked = checked, accentColor = accent, onCheckedChange = onChecked)
    }
}

@Composable
private fun HelpStepCard(title: String, desc: String) {
    Card(colors = CardDefaults.cardColors(containerColor = ObsidianCard), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = EmeraldGreen, fontSize = 14.sp)
            Spacer(Modifier.height(4.dp))
            Text(desc, color = TextSecondary, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}
