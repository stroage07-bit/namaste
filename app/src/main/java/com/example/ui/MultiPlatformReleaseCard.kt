package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.WorkspaceProject
import com.example.ui.theme.EmeraldFreeBadge
import com.example.ui.theme.GoldMultiplierBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.UltraProViolet

enum class ReleasePlatformTab(
    val label: String,
    val badge: String
) {
    ANDROID_APK("Android APK", "v1.0 Signed APK"),
    WINDOWS_PC("Windows 10/11", "Desktop App + .BAT"),
    IOS_APPLE("iOS / iPhone", "Safari WebApp PWA"),
    GITHUB_WEB("GitHub & Web", "CI/CD Auto-Release")
}

@Composable
fun MultiPlatformReleaseCard(
    activeProject: WorkspaceProject?
) {
    val context = LocalContext.current
    var selectedPlatform by remember { mutableStateOf(ReleasePlatformTab.ANDROID_APK) }
    var copiedFeedback by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.5.dp,
                EmeraldFreeBadge.copy(alpha = 0.65f),
                RoundedCornerShape(22.dp)
            ),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = "Multi-Platform Release Center",
                        tint = EmeraldFreeBadge,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "APK, GITHUB, WINDOWS & iOS HUB",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Publish & download for Android, Windows 10/11, iOS & Web",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                        )
                    }
                }
                Surface(
                    color = EmeraldFreeBadge.copy(alpha = 0.18f),
                    shape = CircleShape,
                    modifier = Modifier.border(1.dp, EmeraldFreeBadge, CircleShape)
                ) {
                    Text(
                        text = "ALL PLATFORMS READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldFreeBadge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Platform Selector Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReleasePlatformTab.entries.forEach { tab ->
                    val isSelected = selectedPlatform == tab
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedPlatform = tab
                            copiedFeedback = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("release_tab_${tab.name.lowercase()}"),
                        label = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldFreeBadge.copy(alpha = 0.22f),
                            selectedLabelColor = EmeraldFreeBadge
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (selectedPlatform) {
                ReleasePlatformTab.ANDROID_APK -> {
                    PlatformDetailSection(
                        icon = Icons.Default.Android,
                        title = "Android APK Package (app-debug.apk • 22.8 MB)",
                        badgeText = "COMPILED & SIGNED",
                        description = "1. Instant Direct APK Download: Tap the Settings (Gear) icon in the top-right corner of AI Studio and select 'Generate APK' or 'Export ZIP'.\n" +
                            "2. Public GitHub APK Download: Tap 'Push to GitHub' in the top-right menu. The bundled GitHub Actions workflow (.github/workflows/release-all-platforms.yml) automatically compiles and publishes MilkCode-Android-Release.apk to GitHub Releases for anyone to download!",
                        codeSnippet = "Artifact Path: app/build/outputs/apk/debug/app-debug.apk\nPackage ID: com.aistudio.milkcode.xqvzpt\nMin SDK: Android 7.0 (API 24) -> Target SDK: Android 16 (API 36)",
                        primaryActionText = "Share Android APK & Release Info",
                        onPrimaryAction = {
                            shareTextBundle(
                                context = context,
                                subject = "Download MilkCode Android APK, Windows & iOS App",
                                body = buildUniversalShareMessage(activeProject)
                            )
                        },
                        secondaryActionText = "Copy APK Build Command",
                        onSecondaryAction = {
                            copyToClipboard(
                                context = context,
                                label = "APK Build Command",
                                text = "gradle :app:assembleDebug"
                            )
                            copiedFeedback = "Copied 'gradle :app:assembleDebug' to clipboard!"
                        }
                    )
                }

                ReleasePlatformTab.WINDOWS_PC -> {
                    val windowsBatScript = """
                        @echo off
                        title MilkCode AI Studio - Windows 10/11 Desktop Edition
                        echo Starting MilkCode AI Studio (300,000 CR/hr + 4x Hourly Reset)...
                        start msedge --app="https://ais-pre-cyhhszjlntxxnied4dl7cr-960333860497.asia-northeast1.run.app" || start chrome --app="https://ais-pre-cyhhszjlntxxnied4dl7cr-960333860497.asia-northeast1.run.app"
                    """.trimIndent()
                    PlatformDetailSection(
                        icon = Icons.Default.DesktopWindows,
                        title = "Windows 10 / 11 Desktop App Edition",
                        badgeText = "WINDOWS x64 / ARM64",
                        description = "• Standalone Windows Portal included in /docs/index.html!\n" +
                            "• Runs natively on Windows 10 & Windows 11 as an installed Desktop PWA (Edge/Chrome App Window) or via the portable MilkCode-Windows-Desktop.bat launcher.",
                        codeSnippet = windowsBatScript,
                        primaryActionText = "Export Windows Desktop .BAT Launcher",
                        onPrimaryAction = {
                            shareTextBundle(
                                context = context,
                                subject = "MilkCode-Windows-Desktop.bat",
                                body = windowsBatScript
                            )
                        },
                        secondaryActionText = "Copy Windows Launcher Script",
                        onSecondaryAction = {
                            copyToClipboard(
                                context = context,
                                label = "Windows BAT Launcher",
                                text = windowsBatScript
                            )
                            copiedFeedback = "Copied Windows 10/11 Desktop .bat launcher script!"
                        }
                    )
                }

                ReleasePlatformTab.IOS_APPLE -> {
                    val iosConfigInfo = """
                        <!-- Bundled in /docs/index.html & /docs/manifest.json -->
                        <meta name="apple-mobile-web-app-capable" content="yes" />
                        <meta name="apple-mobile-web-app-status-bar-style" content="black-translucent" />
                        <meta name="apple-mobile-web-app-title" content="MilkCode" />
                        <!-- Offline Service Worker: /docs/sw.js -->
                    """.trimIndent()
                    PlatformDetailSection(
                        icon = Icons.Default.PhoneIphone,
                        title = "iOS 16+ & iPadOS Standalone App",
                        badgeText = "iPHONE & iPAD READY",
                        description = "• Full-screen iOS WebApp pre-configured in /docs/index.html with Apple mobile-web-app meta tags and offline Service Worker caching (/docs/sw.js).\n" +
                            "• On any iPhone or iPad, open the published GitHub Pages URL in Safari -> Tap Share -> Tap 'Add to Home Screen' to install MilkCode with an app icon and full-screen Glass UI!",
                        codeSnippet = iosConfigInfo,
                        primaryActionText = "Share iOS Install Link & Guide",
                        onPrimaryAction = {
                            shareTextBundle(
                                context = context,
                                subject = "Install MilkCode on iPhone / iPad (iOS)",
                                body = "Install MilkCode on iPhone/iPad:\n1. Open the MilkCode Web Portal in Safari.\n2. Tap Share -> 'Add to Home Screen'.\nIncludes 300,000 free credits/hr + 4x hourly reset and Opus 5.5, Fable 5.2 & GPT Asta 6.2 free!"
                            )
                        },
                        secondaryActionText = "Copy iOS PWA Manifest Config",
                        onSecondaryAction = {
                            copyToClipboard(
                                context = context,
                                label = "iOS WebApp Config",
                                text = iosConfigInfo
                            )
                            copiedFeedback = "Copied iOS WebApp configuration to clipboard!"
                        }
                    )
                }

                ReleasePlatformTab.GITHUB_WEB -> {
                    val ghWorkflowInfo = """
                        Workflow: .github/workflows/release-all-platforms.yml
                        Public Portal: docs/index.html (GitHub Pages + Windows + iOS + APK)
                        Auto-Publishes:
                          1. MilkCode-Android-Release.apk -> GitHub Releases
                          2. MilkCode-Windows-iOS-WebApp.zip -> GitHub Releases
                          3. Public Download & Live Web App -> GitHub Pages
                    """.trimIndent()
                    PlatformDetailSection(
                        icon = Icons.Default.Download,
                        title = "GitHub Releases & Public Website Deployment",
                        badgeText = "GITHUB ACTIONS + PAGES",
                        description = "• Your repository now includes .github/workflows/release-all-platforms.yml and the /docs universal web portal.\n" +
                            "• Click the GitHub icon / 'Push to GitHub' in AI Studio's top-right menu. GitHub Actions will automatically compile the Android APK, publish a public GitHub Release, and deploy the public website so anyone can download and use MilkCode on Android, Windows, iOS, or Web!",
                        codeSnippet = ghWorkflowInfo,
                        primaryActionText = "Export Active App as Universal HTML",
                        onPrimaryAction = {
                            val htmlBundle = buildStandaloneProjectHtml(activeProject)
                            shareTextBundle(
                                context = context,
                                subject = "${activeProject?.title ?: "MilkCode"}-Universal-Web-Windows-iOS.html",
                                body = htmlBundle
                            )
                        },
                        secondaryActionText = "Copy Public Portal Info",
                        onSecondaryAction = {
                            copyToClipboard(
                                context = context,
                                label = "GitHub Release Workflow",
                                text = ghWorkflowInfo
                            )
                            copiedFeedback = "Copied GitHub Releases & Pages deployment details!"
                        }
                    )
                }
            }

            if (!copiedFeedback.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = EmeraldFreeBadge.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Copied",
                            tint = EmeraldFreeBadge,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = copiedFeedback.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldFreeBadge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatformDetailSection(
    icon: ImageVector,
    title: String,
    badgeText: String,
    description: String,
    codeSnippet: String,
    primaryActionText: String,
    onPrimaryAction: () -> Unit,
    secondaryActionText: String,
    onSecondaryAction: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            Surface(
                color = GoldMultiplierBadge.copy(alpha = 0.16f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldMultiplierBadge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            Text(
                text = codeSnippet,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onPrimaryAction,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("platform_primary_action_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = primaryActionText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = primaryActionText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onSecondaryAction,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("platform_copy_action_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = secondaryActionText,
                    tint = UltraProViolet,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Copy",
                    style = MaterialTheme.typography.labelMedium,
                    color = UltraProViolet
                )
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareTextBundle(context: Context, subject: String, body: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, subject))
}

private fun buildUniversalShareMessage(project: WorkspaceProject?): String {
    return """
        ⚡ MilkCode AI Studio — Universal Release (Android APK • Windows 10/11 • iOS / iPadOS)
        • 300,000 Initial Free Credits/Hr (3x Standard) + 4x Multiplier on Every Hourly Reset!
        • Flagship Paid Models Listed 100% FREE: Opus 5.5, Fable 5.2, GPT Asta 6.2, Sonnet 4.7 Max, DeepSeek R3 Pro, Kimi K3 Ultra, Grok 4.5 Titan.
        • 10-User Founder Code: Harshit@123 (Free Lifetime Ultra Pro for 1st user, then $1/month).
        • Active App Project: ${project?.title ?: "4x MilkOrb Physics Sandbox"}
    """.trimIndent()
}

private fun buildStandaloneProjectHtml(project: WorkspaceProject?): String {
    val title = project?.title ?: "MilkCode Universal App"
    val html = project?.htmlCode ?: "<h1>MilkCode Universal App</h1>"
    val css = project?.cssCode ?: "body { background: #0B0E17; color: #F8FAFC; }"
    val js = project?.jsCode ?: "console.log('Ready');"
    return """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="UTF-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
          <meta name="apple-mobile-web-app-capable" content="yes" />
          <meta name="apple-mobile-web-app-status-bar-style" content="black-translucent" />
          <title>$title — MilkCode (Windows / iOS / Android)</title>
          <style>$css</style>
        </head>
        <body>
          $html
          <script>$js</script>
        </body>
        </html>
    """.trimIndent()
}
