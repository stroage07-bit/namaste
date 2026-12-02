package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val STANDARD_HOURLY_CREDITS = 100_000L
const val INITIAL_3X_MULTIPLIER = 3L
const val INITIAL_3X_CREDITS = 300_000L // 3x of 100,000 standard
const val HOURLY_RESET_4X_FACTOR = 4L // After every reset, user gets 4x the previous amount!
const val SAFE_MAX_MULTIPLIER = 10_000_000L
const val SAFE_MAX_CREDITS = 1_000_000_000_000L
const val PROMO_CODE_HARSHIT = "Harshit@123"
const val PROMO_DROP_DOC_ID = "harshit_123"
const val PROMO_MAX_USERS = 10L

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "MilkCoder",
    val email: String = "",
    val standardHourlyCredits: Long = STANDARD_HOURLY_CREDITS,
    val bonusMultiplier: Long = INITIAL_3X_MULTIPLIER,
    val resetStreakCount: Long = 0L,
    val maxHourlyCredits: Long = INITIAL_3X_CREDITS,
    val creditsBalance: Long = INITIAL_3X_CREDITS,
    val hourEpochIndex: Long = 0L,
    val planTier: String = "FREE_3X",
    val redeemedCode: String = "",
    val themePreference: String = "STARRY_NIGHT",
    @ServerTimestamp val lastResetAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val nextResetPreviewCredits: Long
        get() = (maxHourlyCredits * HOURLY_RESET_4X_FACTOR).coerceAtMost(SAFE_MAX_CREDITS)

    val nextResetPreviewMultiplier: Long
        get() = (bonusMultiplier * HOURLY_RESET_4X_FACTOR).coerceAtMost(SAFE_MAX_MULTIPLIER)
}

@Keep
@IgnoreExtraProperties
data class CreditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val delta: Long = 0L,
    val balanceAfter: Long = 0L,
    val reason: String = "",
    val modelName: String = "",
    val hourEpochIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkspaceProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val prompt: String = "",
    val modelId: String = "opus_5_5",
    val modelDisplayName: String = "Opus 5.5",
    val htmlCode: String = "",
    val cssCode: String = "",
    val jsCode: String = "",
    val summary: String = "",
    val creditsSpent: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PromoDrop(
    @DocumentId val id: String = "",
    val code: String = PROMO_CODE_HARSHIT,
    val maxRedemptions: Long = PROMO_MAX_USERS,
    val redeemedCount: Long = 0L,
    val redeemedByUids: List<String> = emptyList(),
    val firstRedeemerUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class FlagshipAiModel(
    val id: String,
    val displayName: String,
    val providerTag: String,
    val normalMarketPriceTag: String,
    val freeLabel: String,
    val creditCost: Long,
    val ultraProOnly: Boolean,
    val badgeText: String,
    val description: String
)

val FLAGSHIP_AI_MODELS = listOf(
    FlagshipAiModel(
        id = "opus_5_5",
        displayName = "Opus 5.5",
        providerTag = "Anthropic Next-Gen",
        normalMarketPriceTag = "$75 / 1M tok",
        freeLabel = "FREE (0$ / Covered by Hourly Credits)",
        creditCost = 25_000L,
        ultraProOnly = false,
        badgeText = "FREE PAID MODEL",
        description = "Deep full-stack reasoning, multi-file web app & physics game generation."
    ),
    FlagshipAiModel(
        id = "fable_5_2",
        displayName = "Fable 5.2",
        providerTag = "Fable Studio Labs",
        normalMarketPriceTag = "$60 / 1M tok",
        freeLabel = "FREE (0$ / Covered by Hourly Credits)",
        creditCost = 20_000L,
        ultraProOnly = false,
        badgeText = "FREE PAID MODEL",
        description = "Specialized creative UI/UX, interactive canvas animations, and playable games."
    ),
    FlagshipAiModel(
        id = "gpt_asta_6_2",
        displayName = "GPT Asta 6.2",
        providerTag = "OpenAI Frontier",
        normalMarketPriceTag = "$90 / 1M tok",
        freeLabel = "FREE (0$ / Covered by Hourly Credits)",
        creditCost = 30_000L,
        ultraProOnly = false,
        badgeText = "FREE PAID MODEL",
        description = "Autonomous agentic system architecture, state machines, and complex logic."
    ),
    FlagshipAiModel(
        id = "claude_sonnet_4_7_max",
        displayName = "Sonnet 4.7 Max",
        providerTag = "Anthropic Speed",
        normalMarketPriceTag = "$35 / 1M tok",
        freeLabel = "FREE (0$ / Covered by Hourly Credits)",
        creditCost = 15_000L,
        ultraProOnly = false,
        badgeText = "FREE PAID MODEL",
        description = "High-velocity mobile coding agent tuned for clean HTML5/CSS3/ES2026 apps."
    ),
    FlagshipAiModel(
        id = "deepseek_r3_pro",
        displayName = "DeepSeek R3 Pro",
        providerTag = "DeepSeek Math/Code",
        normalMarketPriceTag = "$25 / 1M tok",
        freeLabel = "FREE (0$ / Covered by Hourly Credits)",
        creditCost = 10_000L,
        ultraProOnly = false,
        badgeText = "FREE PAID MODEL",
        description = "Ultra-efficient algorithmic solver, shaders, calculators, and data dashboards."
    ),
    FlagshipAiModel(
        id = "kimi_k3_ultra",
        displayName = "Kimi K3 Ultra",
        providerTag = "Moonshot 2M Context",
        normalMarketPriceTag = "$50 / 1M tok",
        freeLabel = "FREE (0$ / Covered by Hourly Credits)",
        creditCost = 18_000L,
        ultraProOnly = false,
        badgeText = "FREE PAID MODEL",
        description = "Long-context refactoring, complete single-page productivity suites."
    ),
    FlagshipAiModel(
        id = "grok_4_5_titan",
        displayName = "Grok 4.5 Titan",
        providerTag = "xAI Frontier",
        normalMarketPriceTag = "$80 / 1M tok",
        freeLabel = "FREE (0$ / Ultra Pro Priority)",
        creditCost = 22_000L,
        ultraProOnly = false,
        badgeText = "FREE PAID MODEL",
        description = "Unfiltered technical synthesis, real-time simulations, and arcade mechanics."
    )
)
