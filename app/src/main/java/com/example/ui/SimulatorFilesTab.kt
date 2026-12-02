package com.example.ui

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.WorkspaceProject
import com.example.ui.theme.EmeraldFreeBadge
import com.example.ui.theme.GoldMultiplierBadge
import com.example.ui.theme.JetBrainsMonoFontFamily

enum class VirtualCodeFile(val fileName: String) {
    HTML("index.html"),
    CSS("styles.css"),
    JS("app.js"),
    README("README.md")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SimulatorFilesTab(
    activeProject: WorkspaceProject?,
    showCodeEditorMode: Boolean,
    onSwitchToEditor: () -> Unit,
    onSwitchToSimulator: () -> Unit,
    onSaveFiles: (projectId: String, html: String, css: String, js: String) -> Unit,
    onNavigateBack: () -> Unit
) {
    BackHandler {
        onNavigateBack()
    }

    if (activeProject == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No project loaded yet. Use the Agent tab to generate an app with Opus 5.5, Fable 5.2, or GPT Asta 6.2!",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
            )
        }
        return
    }

    var selectedFile by remember { mutableStateOf(VirtualCodeFile.HTML) }
    var htmlDraft by remember(activeProject.id, activeProject.htmlCode) {
        mutableStateOf(activeProject.htmlCode)
    }
    var cssDraft by remember(activeProject.id, activeProject.cssCode) {
        mutableStateOf(activeProject.cssCode)
    }
    var jsDraft by remember(activeProject.id, activeProject.jsCode) {
        mutableStateOf(activeProject.jsCode)
    }
    var reloadNonce by remember { mutableIntStateOf(0) }
    val consoleLogs = remember { mutableStateListOf<String>() }
    var showConsoleDrawer by remember { mutableStateOf(false) }

    LaunchedEffect(activeProject.id) {
        htmlDraft = activeProject.htmlCode
        cssDraft = activeProject.cssCode
        jsDraft = activeProject.jsCode
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        // Header Toolbar
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                    RoundedCornerShape(16.dp)
                ),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = activeProject.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = EmeraldFreeBadge.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = activeProject.modelDisplayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldFreeBadge,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = if (showCodeEditorMode) "Virtual File Inspector & Hot-Reload Editor" else "Live Android WebView App Simulator",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!showCodeEditorMode) {
                        IconButton(
                            onClick = { showConsoleDrawer = !showConsoleDrawer },
                            modifier = Modifier.testTag("toggle_console_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = "Toggle JS Console",
                                tint = if (showConsoleDrawer) GoldMultiplierBadge else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { reloadNonce++ },
                            modifier = Modifier.testTag("reload_simulator_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reload Simulator",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = onSwitchToEditor) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = "View Code Files",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        IconButton(onClick = onSwitchToSimulator) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = "Open Simulator",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!showCodeEditorMode) {
            // LIVE WEBVIEW SIMULATOR
            val combinedHtmlDocument = remember(htmlDraft, cssDraft, jsDraft, reloadNonce) {
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
                  <style>
                    $cssDraft
                  </style>
                </head>
                <body>
                  $htmlDraft
                  <script>
                    try {
                      $jsDraft
                    } catch (err) {
                      console.error("Runtime JS Error: " + err.message);
                    }
                  </script>
                </body>
                </html>
                """.trimIndent()
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        1.5.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        RoundedCornerShape(20.dp)
                    )
                    .background(MaterialTheme.colorScheme.background)
            ) {
                key(activeProject.id, reloadNonce) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("simulator_webview"),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                webViewClient = WebViewClient()
                                webChromeClient = object : WebChromeClient() {
                                    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                        consoleMessage?.let { msg ->
                                            val entry = "[${msg.messageLevel()}] L${msg.lineNumber()}: ${msg.message()}"
                                            if (consoleLogs.size > 30) consoleLogs.removeAt(0)
                                            consoleLogs.add(entry)
                                        }
                                        return true
                                    }
                                }
                                loadDataWithBaseURL(
                                    "https://milkcode.simulator.local/",
                                    combinedHtmlDocument,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            }
                        }
                    )
                }
            }

            if (showConsoleDrawer) {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .border(1.dp, GoldMultiplierBadge.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "SIMULATOR JS CONSOLE (${consoleLogs.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldMultiplierBadge
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        if (consoleLogs.isEmpty()) {
                            Text(
                                text = "No console warnings or errors. App running cleanly.",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldFreeBadge
                            )
                        } else {
                            consoleLogs.takeLast(4).forEach { logLine ->
                                Text(
                                    text = logLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // VIRTUAL FILES INSPECTOR & CODE EDITOR
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VirtualCodeFile.entries.forEach { fileTab ->
                    FilterChip(
                        selected = selectedFile == fileTab,
                        onClick = { selectedFile = fileTab },
                        label = {
                            Text(
                                text = fileTab.fileName,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val currentFileText = when (selectedFile) {
                VirtualCodeFile.HTML -> htmlDraft
                VirtualCodeFile.CSS -> cssDraft
                VirtualCodeFile.JS -> jsDraft
                VirtualCodeFile.README -> """
                    # ${activeProject.title}
                    - Built with: ${activeProject.modelDisplayName} (FREE Paid Model on MilkCode)
                    - Prompt: ${activeProject.prompt}
                    - Credits Invested: ${activeProject.creditsSpent} CR
                    
                    ## Architecture Summary
                    ${activeProject.summary}
                """.trimIndent()
            }

            OutlinedTextField(
                value = currentFileText,
                onValueChange = { updated ->
                    when (selectedFile) {
                        VirtualCodeFile.HTML -> htmlDraft = updated
                        VirtualCodeFile.CSS -> cssDraft = updated
                        VirtualCodeFile.JS -> jsDraft = updated
                        VirtualCodeFile.README -> {}
                    }
                },
                readOnly = selectedFile == VirtualCodeFile.README,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("code_editor_textfield"),
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily
                ),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onSaveFiles(activeProject.id, htmlDraft, cssDraft, jsDraft)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_code_files_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = "Save & Sync Files",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Save & Sync to Cloud",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Button(
                    onClick = {
                        onSaveFiles(activeProject.id, htmlDraft, cssDraft, jsDraft)
                        onSwitchToSimulator()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldMultiplierBadge,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.PhoneAndroid,
                        contentDescription = "Preview in Simulator",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Run in Simulator",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
