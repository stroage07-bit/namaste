package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CreditLog
import com.example.data.INITIAL_3X_CREDITS
import com.example.data.PROMO_CODE_HARSHIT
import com.example.data.PROMO_MAX_USERS
import com.example.data.PromoDrop
import com.example.data.UserProfile
import com.example.data.WorkspaceProject
import com.example.ui.theme.EmeraldFreeBadge
import com.example.ui.theme.GoldMultiplierBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MilkThemeStyle
import com.example.ui.theme.UltraProViolet
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreditsVaultTab(
    profileState: UiState<UserProfile?>,
    creditLogsState: UiState<List<CreditLog>>,
    promoDropState: UiState<PromoDrop?>,
    activeProject: WorkspaceProject?,
    secondsUntilNextHour: Long,
    promoFeedback: String?,
    promoError: String?,
    activeThemeStyle: MilkThemeStyle,
    onTrigger4xReset: () -> Unit,
    onRedeemFounderCode: (String) -> Unit,
    onActivateOneDollarPlan: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onClearPromoMessages: () -> Unit,
    onSignOut: () -> Unit,
    onNavigateBack: () -> Unit
) {
    BackHandler {
        onNavigateBack()
    }

    val fmt = remember { NumberFormat.getNumberInstance(Locale.US) }
    val profile = (profileState as? UiState.Success)?.data
    val promoDrop = (promoDropState as? UiState.Success)?.data
    val logs = (creditLogsState as? UiState.Success)?.data.orEmpty()

    var codeInput by rememberSaveable { mutableStateOf(PROMO_CODE_HARSHIT) }
    var showCronBlueprint by rememberSaveable { mutableStateOf(false) }

    val currentBalance = profile?.creditsBalance ?: INITIAL_3X_CREDITS
    val currentMax = profile?.maxHourlyCredits ?: INITIAL_3X_CREDITS
    val next4xAmount = profile?.nextResetPreviewCredits ?: (INITIAL_3X_CREDITS * 4L)
    val afterNext4xAmount = (next4xAmount * 4L).coerceAtMost(1_000_000_000_000L)
    val streak = profile?.resetStreakCount ?: 0L
    val multiplier = profile?.bonusMultiplier ?: 3L

    val mins = secondsUntilNextHour / 60L
    val secs = secondsUntilNextHour % 60L
    val countdownClock = String.format("%02d:%02d", mins, secs)
    val timerSweepRatio = ((3600L - secondsUntilNextHour).coerceIn(0L, 3600L)).toFloat() / 3600f

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // 1. 4x Compounding Hourly Credit Dashboard & Circular Countdown Gauge
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.5.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                        RoundedCornerShape(24.dp)
                    ),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "3X START + 4X EVERY HOURLY RESET",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldMultiplierBadge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${fmt.format(currentBalance)} CR",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Current Cap: ${fmt.format(currentMax)} CR/hr (${multiplier}x standard 100k)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                            )
                        }

                        // Circular Hourly Countdown Ring
                        val primaryColor = MaterialTheme.colorScheme.primary
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        Box(
                            modifier = Modifier.size(94.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 8.dp.toPx()
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = primaryColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * timerSweepRatio,
                                    useCenter = false,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = countdownClock,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = GoldMultiplierBadge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "TO 4X",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4x Compounding Formula Breakdown Banner
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                GoldMultiplierBadge.copy(alpha = 0.45f),
                                RoundedCornerShape(14.dp)
                            )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "YOUR 4X COMPOUNDING RESET LADDER (STREAK #$streak)",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldMultiplierBadge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "• Current Hour: ${fmt.format(currentMax)} CR\n" +
                                    "• Next Hourly Reset (4x): ${fmt.format(next4xAmount)} CR\n" +
                                    "• Following Reset (16x): ${fmt.format(afterNext4xAmount)} CR",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onTrigger4xReset,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("vault_trigger_4x_reset_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldMultiplierBadge,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Simulate 4x Hourly Reset",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Trigger Next Hour 4x Refill Now (-> ${fmt.format(next4xAmount)} CR)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 1B. Multi-Platform Release Hub (Android APK, GitHub Releases, Windows 10/11 & iOS)
            MultiPlatformReleaseCard(activeProject = activeProject)

            Spacer(modifier = Modifier.height(16.dp))

            // 2. 10-User-Only Founder Code "Harshit@123" & $1/Month Ultra Pro Card
            val redeemedCount = promoDrop?.redeemedCount ?: 0L
            val seatsLeft = (PROMO_MAX_USERS - redeemedCount).coerceAtLeast(0L)
            val isFounderUnlocked = profile?.planTier == "ULTRA_PRO_FOUNDER"
            val isOneUsdUnlocked = profile?.planTier == "ULTRA_PRO_1USD"

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.5.dp,
                        UltraProViolet.copy(alpha = 0.65f),
                        RoundedCornerShape(22.dp)
                    ),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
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
                                imageVector = Icons.Default.LockOpen,
                                contentDescription = "10-User Founder Pass",
                                tint = UltraProViolet,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "10-USER FOUNDER CODE: Harshit@123",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            color = UltraProViolet.copy(alpha = 0.2f),
                            shape = CircleShape,
                            modifier = Modifier.border(1.dp, UltraProViolet, CircleShape)
                        ) {
                            Text(
                                text = "$seatsLeft / 10 SEATS LEFT",
                                style = MaterialTheme.typography.labelSmall,
                                color = UltraProViolet,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "• First user (#1/10) to redeem code Harshit@123 unlocks FREE Lifetime Ultra Pro usage + instant 4x credit boost!\n" +
                            "• Limited strictly to 10 users total across Firestore, then $1 / month for unlimited Ultra Pro priority.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.84f)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (!promoFeedback.isNullOrBlank()) {
                        Surface(
                            color = EmeraldFreeBadge.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .border(1.dp, EmeraldFreeBadge, RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "Success",
                                    tint = EmeraldFreeBadge,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = promoFeedback,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldFreeBadge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (!promoError.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            Text(
                                text = promoError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = {
                                onClearPromoMessages()
                                codeInput = it
                            },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("promo_code_input"),
                            label = { Text("Founder Code (10 Users Max)") },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = UltraProViolet,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )

                        Button(
                            onClick = { onRedeemFounderCode(codeInput) },
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("redeem_harshit_code_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = UltraProViolet,
                                contentColor = MaterialTheme.colorScheme.background
                            )
                        ) {
                            Text(
                                text = if (isFounderUnlocked) "Claimed!" else "Redeem",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // $1 / Month Ultra Pro Tier Option
                    OutlinedButton(
                        onClick = onActivateOneDollarPlan,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("activate_1usd_plan_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "$1 per month tier",
                            tint = EmeraldFreeBadge,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isOneUsdUnlocked) {
                                "Active: Ultra Pro $1/Month Plan"
                            } else {
                                "Or Activate Ultra Pro for $1 / Month (+4x Instant Credit Multiplier)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldFreeBadge
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. FreeMilk Glass UI Theme Switcher (4 Themes)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        RoundedCornerShape(20.dp)
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Glass UI Themes",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "FREEMILK GLASS UI THEMES",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MilkThemeStyle.entries.forEach { style ->
                            val selected = style == activeThemeStyle
                            Surface(
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSelectTheme(style.id) }
                                    .testTag("theme_chip_${style.id.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Active Theme",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Column {
                                        Text(
                                            text = style.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = style.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Serverless Cron & Cloud Architecture Inspector (Firebase Cloud Functions v2 + Supabase pg_cron)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        RoundedCornerShape(20.dp)
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = "Backend Cron Architecture",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "HOURLY 4X CRON & FIRESTORE ARCHITECTURE",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = if (showCronBlueprint) "Hide Code" else "Inspect Cron",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { showCronBlueprint = !showCronBlueprint }
                        )
                    }

                    if (showCronBlueprint) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val cronCode = """
                            // Firebase Cloud Functions v2 Scheduled Hourly 4x Reset ("0 * * * *")
                            export const hourly4xCreditReset = onSchedule("0 * * * *", async () => {
                              const db = getFirestore("ai-studio-android-milkdrop");
                              const nowEpoch = Math.floor(Date.now() / 3600000);
                              const snap = await db.collection("users")
                                .where("hourEpochIndex", "<", nowEpoch).get();
                              const batch = db.batch();
                              snap.docs.forEach((doc) => {
                                const d = doc.data();
                                const nextMult = Math.min((d.bonusMultiplier || 3) * 4, 10000000);
                                const nextCredits = 100000 * nextMult; // 4x previous hourly grant!
                                batch.update(doc.ref, {
                                  bonusMultiplier: nextMult,
                                  resetStreakCount: (d.resetStreakCount || 0) + 1,
                                  maxHourlyCredits: nextCredits,
                                  creditsBalance: nextCredits,
                                  hourEpochIndex: nowEpoch,
                                  lastResetAt: FieldValue.serverTimestamp(),
                                  updatedAt: FieldValue.serverTimestamp()
                                });
                              });
                              await batch.commit();
                            });
                        """.trimIndent()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = cronCode,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = EmeraldFreeBadge
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 5. Real-Time Credit Transaction Audit Ledger
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        RoundedCornerShape(20.dp)
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Credit Ledger",
                            tint = GoldMultiplierBadge,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "REAL-TIME FIRESTORE CREDIT LEDGER (${logs.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (logs.isEmpty()) {
                        Text(
                            text = "No credit transactions logged yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    } else {
                        logs.take(10).forEach { entry ->
                            val isPositive = entry.delta >= 0
                            val deltaColor = if (isPositive) EmeraldFreeBadge else GoldMultiplierBadge
                            val prefix = if (isPositive) "+" else ""
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${entry.modelName} • Balance: ${fmt.format(entry.balanceAfter)} CR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "$prefix${fmt.format(entry.delta)} CR",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = deltaColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 6. Account Info & Sign Out Button
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Sign Out",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Sign Out (${profile?.email?.ifBlank { profile.displayName } ?: "Google Account"})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
