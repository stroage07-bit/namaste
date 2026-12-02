package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Stars
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AiCodeBuilderService
import com.example.data.INITIAL_3X_CREDITS
import com.example.data.MilkCodeRepository
import com.example.data.UserProfile
import com.example.ui.theme.EmeraldFreeBadge
import com.example.ui.theme.GoldMultiplierBadge
import com.example.ui.theme.MilkCodeTheme
import com.example.ui.theme.MilkThemeStyle
import com.example.ui.theme.UltraProViolet
import com.google.firebase.firestore.FirebaseFirestore
import java.text.NumberFormat
import java.util.Locale

@Composable
fun MainWorkspaceScreen(
    currentUserId: String,
    onSignedOut: () -> Unit
) {
    val viewModel: MilkCodeViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MilkCodeViewModel(
                    repository = MilkCodeRepository(db),
                    aiBuilderService = AiCodeBuilderService(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val creditLogsState by viewModel.creditLogsState.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val promoDropState by viewModel.promoDropState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedModel by viewModel.selectedModel.collectAsStateWithLifecycle()
    val selectedProjectId by viewModel.selectedProjectId.collectAsStateWithLifecycle()
    val secondsUntilNextHour by viewModel.secondsUntilNextHour.collectAsStateWithLifecycle()
    val bannerState by viewModel.generationBannerState.collectAsStateWithLifecycle()
    val promoFeedback by viewModel.promoFeedbackMessage.collectAsStateWithLifecycle()
    val promoError by viewModel.promoErrorMessage.collectAsStateWithLifecycle()

    val currentProfile = (userProfileState as? UiState.Success)?.data
    val activeThemeStyle = MilkThemeStyle.fromId(currentProfile?.themePreference)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val activeProject = projects.firstOrNull { it.id == selectedProjectId } ?: projects.firstOrNull()

    MilkCodeTheme(themeStyle = activeThemeStyle) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                CreditHudTopBar(
                    profile = currentProfile,
                    secondsUntilNextHour = secondsUntilNextHour,
                    onInstant4xResetClick = { viewModel.triggerInstant4xHourlyReset() },
                    onVaultBadgeClick = { viewModel.selectTab(WorkspaceTab.VAULT) }
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    tonalElevation = 8.dp,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    WorkspaceTab.entries.forEach { tab ->
                        val isSelected = selectedTab == tab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { viewModel.selectTab(tab) },
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            icon = {
                                val iconVector = when (tab) {
                                    WorkspaceTab.AGENT -> if (isSelected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                                    WorkspaceTab.SIMULATOR -> if (isSelected) Icons.Filled.PhoneAndroid else Icons.Outlined.PhoneAndroid
                                    WorkspaceTab.FILES -> if (isSelected) Icons.Filled.Code else Icons.Outlined.Code
                                    WorkspaceTab.VAULT -> if (isSelected) Icons.Filled.Stars else Icons.Outlined.Stars
                                }
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = tab.title
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Status Banner for AI Generation or 4x Refill Notifications
                AnimatedVisibility(visible = bannerState !is GenerationBannerState.Idle) {
                    GenerationStatusBanner(
                        state = bannerState,
                        onDismiss = { viewModel.clearBanner() }
                    )
                }

                // Active Workspace Tab Content
                Box(modifier = Modifier.fillMaxSize()) {
                    when (selectedTab) {
                        WorkspaceTab.AGENT -> {
                            AgentBuilderTab(
                                profile = currentProfile,
                                selectedModel = selectedModel,
                                projects = projects,
                                activeProject = activeProject,
                                isBuilding = bannerState is GenerationBannerState.Building,
                                onSelectModel = { viewModel.selectModel(it) },
                                onSelectProject = { viewModel.selectProject(it) },
                                onBuildApp = { prompt, createNew ->
                                    viewModel.buildAppWithAi(prompt, createNew)
                                },
                                onOpenSimulator = { viewModel.selectTab(WorkspaceTab.SIMULATOR) }
                            )
                        }
                        WorkspaceTab.SIMULATOR -> {
                            SimulatorFilesTab(
                                activeProject = activeProject,
                                showCodeEditorMode = false,
                                onSwitchToEditor = { viewModel.selectTab(WorkspaceTab.FILES) },
                                onSwitchToSimulator = { viewModel.selectTab(WorkspaceTab.SIMULATOR) },
                                onSaveFiles = { id, html, css, js ->
                                    viewModel.saveManualCodeEdits(id, html, css, js)
                                },
                                onNavigateBack = { viewModel.selectTab(WorkspaceTab.AGENT) }
                            )
                        }
                        WorkspaceTab.FILES -> {
                            SimulatorFilesTab(
                                activeProject = activeProject,
                                showCodeEditorMode = true,
                                onSwitchToEditor = { viewModel.selectTab(WorkspaceTab.FILES) },
                                onSwitchToSimulator = { viewModel.selectTab(WorkspaceTab.SIMULATOR) },
                                onSaveFiles = { id, html, css, js ->
                                    viewModel.saveManualCodeEdits(id, html, css, js)
                                },
                                onNavigateBack = { viewModel.selectTab(WorkspaceTab.AGENT) }
                            )
                        }
                        WorkspaceTab.VAULT -> {
                            CreditsVaultTab(
                                profileState = userProfileState,
                                creditLogsState = creditLogsState,
                                promoDropState = promoDropState,
                                activeProject = activeProject,
                                secondsUntilNextHour = secondsUntilNextHour,
                                promoFeedback = promoFeedback,
                                promoError = promoError,
                                activeThemeStyle = activeThemeStyle,
                                onTrigger4xReset = { viewModel.triggerInstant4xHourlyReset() },
                                onRedeemFounderCode = { code ->
                                    viewModel.redeemHarshitFounderCode(code)
                                },
                                onActivateOneDollarPlan = {
                                    viewModel.activateOneDollarMonthPlan()
                                },
                                onSelectTheme = { themeId ->
                                    viewModel.selectTheme(themeId)
                                },
                                onClearPromoMessages = { viewModel.clearPromoMessages() },
                                onSignOut = {
                                    signOut(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = onSignedOut
                                    )
                                },
                                onNavigateBack = { viewModel.selectTab(WorkspaceTab.AGENT) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditHudTopBar(
    profile: UserProfile?,
    secondsUntilNextHour: Long,
    onInstant4xResetClick: () -> Unit,
    onVaultBadgeClick: () -> Unit
) {
    val fmt = remember { NumberFormat.getNumberInstance(Locale.US) }
    val balance = profile?.creditsBalance ?: INITIAL_3X_CREDITS
    val maxCredits = (profile?.maxHourlyCredits ?: INITIAL_3X_CREDITS).coerceAtLeast(1L)
    val next4xCredits = profile?.nextResetPreviewCredits ?: (INITIAL_3X_CREDITS * 4L)
    val multiplier = profile?.bonusMultiplier ?: 3L
    val streak = profile?.resetStreakCount ?: 0L
    val planTier = profile?.planTier ?: "FREE_3X"

    val rawProgress = (balance.toFloat() / maxCredits.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(targetValue = rawProgress, label = "creditProgress")

    val mins = secondsUntilNextHour / 60L
    val secs = secondsUntilNextHour % 60L
    val timerText = String.format("%02dm %02ds", mins, secs)

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Brand + Plan Tier Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onVaultBadgeClick() }
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        GoldMultiplierBadge
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "MilkCode Boost",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "MilkCode",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val tierColor = if (planTier.startsWith("ULTRA_PRO")) UltraProViolet else GoldMultiplierBadge
                            val tierLabel = when (planTier) {
                                "ULTRA_PRO_FOUNDER" -> "FOUNDER PRO"
                                "ULTRA_PRO_1USD" -> "ULTRA PRO $1"
                                else -> "${multiplier}X BOOST"
                            }
                            Surface(
                                color = tierColor.copy(alpha = 0.18f),
                                shape = CircleShape,
                                modifier = Modifier.border(1.dp, tierColor.copy(alpha = 0.7f), CircleShape)
                            ) {
                                Text(
                                    text = tierLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tierColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Reset #$streak • Next hour 4x -> ${fmt.format(next4xCredits)} CR",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldFreeBadge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Live Countdown + Instant 4x Refill Trigger Button
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onInstant4xResetClick() }
                        .testTag("top_bar_4x_reset_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = "Hourly Countdown",
                            tint = GoldMultiplierBadge,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = timerText,
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldMultiplierBadge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tap: 4x Refill",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Trigger 4x Refill",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Credit Balance Counter & Animated Meter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${fmt.format(balance)} / ${fmt.format(maxCredits)} FREE CR",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("hud_credit_balance_text")
                )
                Text(
                    text = "All Paid Models $0 / Free",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldFreeBadge
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
private fun GenerationStatusBanner(
    state: GenerationBannerState,
    onDismiss: () -> Unit
) {
    val containerColor = when (state) {
        is GenerationBannerState.Building -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        is GenerationBannerState.Success -> EmeraldFreeBadge.copy(alpha = 0.18f)
        is GenerationBannerState.Error -> MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
        GenerationBannerState.Idle -> MaterialTheme.colorScheme.surface
    }
    val accentColor = when (state) {
        is GenerationBannerState.Building -> MaterialTheme.colorScheme.primary
        is GenerationBannerState.Success -> EmeraldFreeBadge
        is GenerationBannerState.Error -> MaterialTheme.colorScheme.error
        GenerationBannerState.Idle -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state is GenerationBannerState.Building) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = accentColor,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                val text = when (state) {
                    is GenerationBannerState.Building ->
                        "${state.modelName} is coding your app (FREE • -${NumberFormat.getNumberInstance(Locale.US).format(state.creditCost)} CR)..."
                    is GenerationBannerState.Success -> state.message
                    is GenerationBannerState.Error -> state.message
                    GenerationBannerState.Idle -> ""
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
            }
            if (state !is GenerationBannerState.Building) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss notification",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
