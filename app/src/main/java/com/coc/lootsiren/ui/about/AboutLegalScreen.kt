package com.coc.lootsiren.ui.about

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coc.lootsiren.ui.theme.*
import com.coc.lootsiren.utils.AppUpdater

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutLegalScreen(
    onBack: () -> Unit,
    onCheckUpdate: () -> Unit
) {
    val context = LocalContext.current
    val pkgInfo = remember {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
        } catch (_: Exception) {
            null
        }
    }

    val versionName = pkgInfo?.versionName ?: AppUpdater.CURRENT_VERSION
    val versionCode = if (pkgInfo != null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode.toString()
        else @Suppress("DEPRECATION") pkgInfo.versionCode.toString()
    } else "1"
    val packageName = context.packageName

    var expandedLegalIdx by remember { mutableIntStateOf(-1) }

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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ObsidianCard)
                        .border(1.dp, ClashGold.copy(alpha = 0.35f), CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ClashGold)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("About, Changelog & Legal", color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Text("LootSiren CoC • Version & Maintenance Logs", color = TextSecondary, fontSize = 12.sp)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. APP INFORMATION
            SectionCard(title = "App Information", icon = Icons.Default.Info) {
                InfoKeyValueRow("App Name", "LootSiren CoC")
                InfoKeyValueRow("Current Version", "v$versionName")
                InfoKeyValueRow("Version Code", versionCode)
                InfoKeyValueRow("Package Name", packageName)
                InfoKeyValueRow("Official Website", "Coming Soon")
            }

            // 2. VERSION CHANGELOG HISTORY
            SectionCard(title = "Version Changelog", icon = Icons.Default.History) {
                ChangelogVersionEntry(
                    version = "v1.5 (Latest Build)",
                    date = "05 Dec 2026",
                    changes = "• 3D Real-Physics Liquid Water Loot Sliders (2L–10L+) & Switches\n• Anti-Game-Booster System Overlay Shield\n• Working Notification Bar Controls & Persistent Stats\n• Maintenance History & Mandatory Post-Maintenance Tour"
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                ChangelogVersionEntry(
                    version = "v1.1",
                    date = "04 Dec 2026",
                    changes = "• 120Hz / 120FPS Native Display Mode Lock\n• Tamper-Proof IST Server Maintenance Countdown\n• Premium Floating Overflow Menu & Capsule Bottom Nav"
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                ChangelogVersionEntry(
                    version = "v1.0",
                    date = "03 Dec 2026",
                    changes = "• Initial Release with Google ML Kit Offline OCR\n• Draggable Floating HUD & Resizable Crop Box\n• Police/Nuclear Sirens, TTS Voice & Flashlight Alerts"
                )
            }

            // 3. MAINTENANCE HISTORY LOG
            SectionCard(title = "Server Maintenance History", icon = Icons.Default.Engineering) {
                ChangelogVersionEntry(
                    version = "Last Maintenance • 05 Dec 2026 (05:30 PM IST)",
                    date = "Completed",
                    changes = "Upgraded optical radar thresholds (2L–10L+), 3D liquid UI physics, and real-time GitHub config sync."
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                ChangelogVersionEntry(
                    version = "Previous • 04 Dec 2026 (09:00 PM IST)",
                    date = "Completed",
                    changes = "Added IST server clock sync and Clash of Clans full-screen landscape overlay improvements."
                )
            }

            // 4. DEVELOPER INFORMATION
            SectionCard(title = "Developed By", icon = Icons.Default.Code) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ClashGold, ClashGoldDark))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("JT", color = ObsidianBg, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Jay Tailor", color = TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        Text("Android App Developer", color = ClashGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text(
                    "© 2026 Jay Tailor. Independent fair-play utility. Not affiliated with, endorsed, or sponsored by Supercell.",
                    color = TextSecondary.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }

            // 5. UPDATE CHECK BUTTONS (Website Disabled as Coming Soon)
            SectionCard(title = "Update Information", icon = Icons.Default.SystemUpdate) {
                InfoKeyValueRow("Installed Version", "v$versionName (Build $versionCode)")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onCheckUpdate,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                    ) {
                        Text("Check Updates", color = ObsidianBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Website (Coming Soon)", color = TextSecondary.copy(alpha = 0.5f), fontSize = 11.sp)
                    }
                }
            }

            // 6. LEGAL & SUPPORT
            SectionCard(title = "Legal & Support", icon = Icons.Default.VerifiedUser) {
                ExpandableLegalItem(
                    title = "Privacy Policy",
                    body = "LootSiren CoC processes all screen frames strictly locally in device memory using Google ML Kit. Zero screenshots, account tokens, or personal data are transmitted to any external server.",
                    expanded = expandedLegalIdx == 0,
                    onToggle = { expandedLegalIdx = if (expandedLegalIdx == 0) -1 else 0 }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                ExpandableLegalItem(
                    title = "Terms & Conditions",
                    body = "This application functions exclusively as a passive visual screen-reading assistant. It does not modify game binaries, automate touch input, or interact with Supercell game servers.",
                    expanded = expandedLegalIdx == 1,
                    onToggle = { expandedLegalIdx = if (expandedLegalIdx == 1) -1 else 1 }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                ExpandableLegalItem(
                    title = "Open Source Licenses",
                    body = "• Jetpack Compose & Material 3 (Apache License 2.0)\n• AndroidX DataStore & Core KTX (Apache License 2.0)\n• Google ML Kit Text Recognition (Google APIs Terms of Service)",
                    expanded = expandedLegalIdx == 2,
                    onToggle = { expandedLegalIdx = if (expandedLegalIdx == 2) -1 else 2 }
                )
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ChangelogVersionEntry(version: String, date: String, changes: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(version, color = EmeraldGreen, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            Text(date, color = ClashGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(changes, color = TextSecondary, fontSize = 11.5.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = ClashGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, color = ClashGold, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
            content()
        }
    }
}

@Composable
private fun InfoKeyValueRow(key: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(key, color = TextSecondary, fontSize = 12.sp)
        Text(value, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ExpandableLegalItem(
    title: String,
    body: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Icon(
                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = ClashGold
            )
        }
        AnimatedVisibility(visible = expanded) {
            Text(
                body,
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
