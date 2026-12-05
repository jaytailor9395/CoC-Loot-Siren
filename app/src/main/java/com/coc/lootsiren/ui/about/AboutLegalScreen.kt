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
                    Text("About & Legal", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("LootSiren CoC • App & Fair-Play Info", color = TextSecondary, fontSize = 12.sp)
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
            // 1. APP INFORMATION CARD
            SectionCard(title = "App Information", icon = Icons.Default.Info) {
                InfoKeyValueRow("App Name", "LootSiren CoC")
                InfoKeyValueRow("Current Version", "v$versionName")
                InfoKeyValueRow("Version Code", versionCode)
                InfoKeyValueRow("Package Name", packageName)
                InfoKeyValueRow("Release Channel", "Official GitHub Release Build")
            }

            // 2. DEVELOPER INFORMATION CARD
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
                    "Credits: Built with Kotlin, Jetpack Compose Material 3, and Google ML Kit offline optical recognition for fair-play Clash of Clans farming.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "© 2026 Jay Tailor. Independent fan-made utility. Not affiliated with, endorsed, or sponsored by Supercell.",
                    color = TextSecondary.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }

            // 3. UPDATE INFORMATION CARD
            SectionCard(title = "Update Information", icon = Icons.Default.SystemUpdate) {
                InfoKeyValueRow("Installed Version", "v$versionName (Build $versionCode)")
                Text(
                    "What's New in v$versionName:\n• Premium Dark Gaming UI & Floating Overflow Menu\n• Exclusive Clash of Clans Full-Screen Radar\n• Built-in Police/Nuclear Siren & Custom MP3 Picker\n• In-App Direct APK & Website Dual Updater",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
                Spacer(Modifier.height(8.dp))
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
                        onClick = { AppUpdater.openWebsite(context) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Release Page", color = ClashGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // 4. LEGAL & SUPPORT CARD (Expandable Accordions)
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
                HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { AppUpdater.openWebsite(context) }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Contact & Support", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("GitHub Issues & Official Release Portal", color = ClashGold, fontSize = 11.sp)
                    }
                    Icon(Icons.Default.OpenInNew, contentDescription = null, tint = ClashGold, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(20.dp))
        }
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
