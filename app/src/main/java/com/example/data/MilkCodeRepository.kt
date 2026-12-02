package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MilkCodeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    // CRITICAL: Always initialize with R.string.firestore_database_id
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun currentHourEpoch(nowMillis: Long = System.currentTimeMillis()): Long {
        return nowMillis / 3_600_000L
    }

    // 1. Observe UserProfile in real time
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated UID mismatch." }
        val docPath = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docPath)
                    }
                    throw error
                }
        )
    }

    // 2. Observe Credit Audit Logs in real time
    fun observeCreditLogs(userId: String): Flow<List<CreditLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated UID mismatch." }
        val path = "users/$uid/credit_logs"
        emitAll(
            db.collection("users").document(uid).collection("credit_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CreditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // 3. Observe Workspace Projects in real time
    fun observeProjects(userId: String): Flow<List<WorkspaceProject>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated UID mismatch." }
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users").document(uid).collection("projects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WorkspaceProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // 4. Observe 10-User Founder Promo Drop Status (/promo_drops/harshit_123)
    fun observePromoDrop(): Flow<PromoDrop?> = flow {
        val uid = requireUserId()
        val path = "promo_drops/$PROMO_DROP_DOC_ID"
        emitAll(
            db.collection("promo_drops").document(PROMO_DROP_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(PromoDrop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    // 5. Ensure User Wallet & Starter Project are initialized on Sign-In, or perform 4x Hourly Reset if epoch advanced
    suspend fun ensureWalletAndCheckHourlyReset(user: FirebaseUser): Result<UserProfile> {
        val uid = user.uid
        val userDocRef = db.collection("users").document(uid)
        val nowEpoch = currentHourEpoch()
        val safeName = (user.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "MilkCoder").take(100)
        val safeEmail = (user.email?.trim() ?: "").take(150)

        return try {
            val snap = userDocRef.get().await()
            if (!snap.exists()) {
                // First time sign-in: Grant 300,000 free credits (3x of 100,000 standard)
                val initialPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "standardHourlyCredits" to STANDARD_HOURLY_CREDITS,
                    "bonusMultiplier" to INITIAL_3X_MULTIPLIER,
                    "resetStreakCount" to 0L,
                    "maxHourlyCredits" to INITIAL_3X_CREDITS,
                    "creditsBalance" to INITIAL_3X_CREDITS,
                    "hourEpochIndex" to nowEpoch,
                    "planTier" to "FREE_3X",
                    "redeemedCode" to "",
                    "themePreference" to "STARRY_NIGHT",
                    "lastResetAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDocRef.set(initialPayload).await()

                recordCreditLogInternal(
                    uid = uid,
                    delta = INITIAL_3X_CREDITS,
                    balanceAfter = INITIAL_3X_CREDITS,
                    reason = "Welcome 3x Hourly Credit Grant (300,000 CR)",
                    modelName = "SYSTEM_3X_INIT",
                    hourEpochIndex = nowEpoch
                )

                // Seed a playable starter project so Simulator & Files tabs are immediately rich
                seedStarterProjectIfEmpty(uid)

                val createdProfile = userDocRef.get().await()
                    .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid, displayName = safeName, email = safeEmail, hourEpochIndex = nowEpoch)
                Result.success(createdProfile)
            } else {
                val existingProfile = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(userId = uid, displayName = safeName, email = safeEmail, hourEpochIndex = nowEpoch)

                if (existingProfile.hourEpochIndex < nowEpoch) {
                    // Hourly boundary crossed! Grant 4x the previous hourly grant!
                    trigger4xHourlyResetInternal(uid, existingProfile, nowEpoch)
                } else {
                    Result.success(existingProfile)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDocRef.path)
            Result.failure(e)
        }
    }

    // 6. Execute 4x Compounding Hourly Credit Reset
    suspend fun execute4xHourlyReset(
        profile: UserProfile,
        forceSimulateNextHour: Boolean = false
    ): Result<Long> {
        val uid = requireUserId()
        val userDocRef = db.collection("users").document(uid)
        val targetEpoch = if (forceSimulateNextHour) {
            maxOf(currentHourEpoch(), profile.hourEpochIndex + 1L)
        } else {
            currentHourEpoch()
        }

        if (!forceSimulateNextHour && profile.hourEpochIndex >= targetEpoch) {
            return Result.success(profile.creditsBalance)
        }

        return try {
            val updatedProfile = trigger4xHourlyResetInternal(uid, profile, targetEpoch).getOrThrow()
            Result.success(updatedProfile.creditsBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userDocRef.path)
            Result.failure(e)
        }
    }

    private suspend fun trigger4xHourlyResetInternal(
        uid: String,
        currentProfile: UserProfile,
        newEpoch: Long
    ): Result<UserProfile> {
        val userDocRef = db.collection("users").document(uid)
        return try {
            val prevMultiplier = currentProfile.bonusMultiplier.coerceAtLeast(INITIAL_3X_MULTIPLIER)
            val newMultiplier = (prevMultiplier * HOURLY_RESET_4X_FACTOR).coerceAtMost(SAFE_MAX_MULTIPLIER)
            val newMaxCredits = STANDARD_HOURLY_CREDITS * newMultiplier
            val newStreak = (currentProfile.resetStreakCount + 1L).coerceAtMost(5000L)

            val updateMap = mapOf(
                "bonusMultiplier" to newMultiplier,
                "resetStreakCount" to newStreak,
                "maxHourlyCredits" to newMaxCredits,
                "creditsBalance" to newMaxCredits,
                "hourEpochIndex" to newEpoch,
                "lastResetAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDocRef.update(updateMap).await()

            val fmt = NumberFormat.getNumberInstance(Locale.US)
            val prevFormatted = fmt.format(currentProfile.maxHourlyCredits)
            val newFormatted = fmt.format(newMaxCredits)

            recordCreditLogInternal(
                uid = uid,
                delta = newMaxCredits,
                balanceAfter = newMaxCredits,
                reason = "4x Hourly Reset #$newStreak ($prevFormatted x 4 = $newFormatted CR)",
                modelName = "SYSTEM_4X_RESET",
                hourEpochIndex = newEpoch
            )

            val refreshed = currentProfile.copy(
                bonusMultiplier = newMultiplier,
                resetStreakCount = newStreak,
                maxHourlyCredits = newMaxCredits,
                creditsBalance = newMaxCredits,
                hourEpochIndex = newEpoch
            )
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userDocRef.path)
            Result.failure(e)
        }
    }

    // 7. Deduct Free Hourly Credits for an AI Model Generation Prompt
    suspend fun consumeCreditsForModel(
        profile: UserProfile,
        model: FlagshipAiModel,
        promptSummary: String
    ): Result<Long> {
        val uid = requireUserId()
        val userDocRef = db.collection("users").document(uid)
        val nowEpoch = currentHourEpoch()

        return try {
            // First check if an automatic 4x hourly reset is due
            val activeProfile = if (profile.hourEpochIndex < nowEpoch) {
                trigger4xHourlyResetInternal(uid, profile, nowEpoch).getOrThrow()
            } else {
                profile
            }

            if (activeProfile.creditsBalance < model.creditCost) {
                return Result.failure(
                    IllegalStateException(
                        "Insufficient credits (${activeProfile.creditsBalance} CR left). Wait for the next 4x hourly reset or trigger an instant 4x refill!"
                    )
                )
            }

            val newBalance = (activeProfile.creditsBalance - model.creditCost).coerceAtLeast(0L)
            userDocRef.update(
                mapOf(
                    "creditsBalance" to newBalance,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val cleanReason = "Built with ${model.displayName} (FREE): ${promptSummary.take(120)}".take(240)
            recordCreditLogInternal(
                uid = uid,
                delta = -model.creditCost,
                balanceAfter = newBalance,
                reason = cleanReason,
                modelName = model.displayName.take(80),
                hourEpochIndex = activeProfile.hourEpochIndex
            )

            Result.success(newBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userDocRef.path)
            Result.failure(e)
        }
    }

    // 8. Save or Update Workspace Project
    suspend fun saveProject(
        existingProjectId: String?,
        title: String,
        prompt: String,
        model: FlagshipAiModel,
        htmlCode: String,
        cssCode: String,
        jsCode: String,
        summary: String,
        creditsSpent: Long
    ): Result<String> {
        val uid = requireUserId()
        val projectsCol = db.collection("users").document(uid).collection("projects")
        var docPath = projectsCol.path

        return try {
            val safeTitle = title.trim().ifEmpty { "MilkCode App" }.take(120)
            val safePrompt = prompt.trim().ifEmpty { "Interactive Web App" }.take(4000)
            val safeHtml = htmlCode.take(150_000)
            val safeCss = cssCode.take(100_000)
            val safeJs = jsCode.take(150_000)
            val safeSummary = summary.take(4000)

            if (existingProjectId.isNullOrBlank()) {
                val docRef = projectsCol.document()
                docPath = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "prompt" to safePrompt,
                    "modelId" to model.id.take(60),
                    "modelDisplayName" to model.displayName.take(80),
                    "htmlCode" to safeHtml,
                    "cssCode" to safeCss,
                    "jsCode" to safeJs,
                    "summary" to safeSummary,
                    "creditsSpent" to creditsSpent.coerceIn(0L, SAFE_MAX_CREDITS),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(docRef.id)
            } else {
                val docRef = projectsCol.document(existingProjectId)
                docPath = docRef.path
                val updatePayload = mapOf(
                    "title" to safeTitle,
                    "prompt" to safePrompt,
                    "modelId" to model.id.take(60),
                    "modelDisplayName" to model.displayName.take(80),
                    "htmlCode" to safeHtml,
                    "cssCode" to safeCss,
                    "jsCode" to safeJs,
                    "summary" to safeSummary,
                    "creditsSpent" to creditsSpent.coerceIn(0L, SAFE_MAX_CREDITS),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
                Result.success(existingProjectId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // 9. Update Code Files directly from the Files Tab Editor
    suspend fun updateProjectFiles(
        projectId: String,
        htmlCode: String,
        cssCode: String,
        jsCode: String
    ): Result<Unit> {
        val uid = requireUserId()
        require(projectId.isNotBlank()) { "Project ID must not be blank" }
        val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
        return try {
            docRef.update(
                mapOf(
                    "htmlCode" to htmlCode.take(150_000),
                    "cssCode" to cssCode.take(100_000),
                    "jsCode" to jsCode.take(150_000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // 10. Redeem 10-User-Only Founder Code "Harshit@123"
    // Unlocks FREE Ultra Pro for the 1st user (and up to 10 founder seats total), then $1/month after!
    suspend fun redeemFounderCode(
        codeInput: String,
        currentProfile: UserProfile
    ): Result<String> {
        val uid = requireUserId()
        val trimmed = codeInput.trim()
        if (trimmed != PROMO_CODE_HARSHIT) {
            return Result.failure(IllegalArgumentException("Invalid founder code. Enter exact code: Harshit@123"))
        }

        val dropDocRef = db.collection("promo_drops").document(PROMO_DROP_DOC_ID)
        val userDocRef = db.collection("users").document(uid)

        return try {
            val dropSnap = dropDocRef.get().await()
            val seatNumber: Long
            val isFirstFounder: Boolean

            if (!dropSnap.exists()) {
                // First user ever (#1 Founder) to use Harshit@123!
                seatNumber = 1L
                isFirstFounder = true
                val createDropPayload = mapOf(
                    "code" to PROMO_CODE_HARSHIT,
                    "maxRedemptions" to PROMO_MAX_USERS,
                    "redeemedCount" to 1L,
                    "redeemedByUids" to listOf(uid),
                    "firstRedeemerUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                dropDocRef.set(createDropPayload).await()
            } else {
                val existingUids = (dropSnap.get("redeemedByUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                val existingCount = dropSnap.getLong("redeemedCount") ?: existingUids.size.toLong()
                val firstUid = dropSnap.getString("firstRedeemerUid") ?: existingUids.firstOrNull().orEmpty()

                if (uid in existingUids) {
                    val mySeat = existingUids.indexOf(uid) + 1
                    return Result.success("You already unlocked Founder Seat #$mySeat/10 with Harshit@123!")
                }

                if (existingCount >= PROMO_MAX_USERS || existingUids.size >= PROMO_MAX_USERS.toInt()) {
                    return Result.failure(
                        IllegalStateException("All 10/10 Founder seats for Harshit@123 are claimed! You can still upgrade to Ultra Pro for $1/month.")
                    )
                }

                val updatedUids = existingUids + uid
                seatNumber = updatedUids.size.toLong()
                isFirstFounder = (firstUid == uid)

                dropDocRef.update(
                    mapOf(
                        "redeemedCount" to seatNumber,
                        "redeemedByUids" to updatedUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Upgrade user profile to ULTRA_PRO_FOUNDER and immediately apply a 4x Ultra Pro credit boost!
            val boostedMultiplier = (currentProfile.bonusMultiplier * HOURLY_RESET_4X_FACTOR)
                .coerceAtLeast(12L)
                .coerceAtMost(SAFE_MAX_MULTIPLIER)
            val boostedMaxCredits = STANDARD_HOURLY_CREDITS * boostedMultiplier

            userDocRef.update(
                mapOf(
                    "planTier" to "ULTRA_PRO_FOUNDER",
                    "redeemedCode" to PROMO_CODE_HARSHIT,
                    "bonusMultiplier" to boostedMultiplier,
                    "maxHourlyCredits" to boostedMaxCredits,
                    "creditsBalance" to boostedMaxCredits,
                    "lastResetAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val fmt = NumberFormat.getNumberInstance(Locale.US)
            val statusLabel = if (isFirstFounder) {
                "Founder #1/10 FREE Lifetime Ultra Pro Unlocked (Harshit@123)!"
            } else {
                "Founder Seat #$seatNumber/10 Ultra Pro Unlocked (Harshit@123 — $1/mo tier after intro)!"
            }

            recordCreditLogInternal(
                uid = uid,
                delta = boostedMaxCredits,
                balanceAfter = boostedMaxCredits,
                reason = "$statusLabel + 4x Boost (${fmt.format(boostedMaxCredits)} CR/hr)",
                modelName = "PROMO_HARSHIT_123",
                hourEpochIndex = currentProfile.hourEpochIndex
            )

            Result.success(statusLabel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, dropDocRef.path)
            Result.failure(e)
        }
    }

    // 11. Activate $1 / Month Ultra Pro Subscription Plan
    suspend fun activateOneDollarUltraPro(currentProfile: UserProfile): Result<String> {
        val uid = requireUserId()
        val userDocRef = db.collection("users").document(uid)
        return try {
            val boostedMultiplier = (currentProfile.bonusMultiplier * HOURLY_RESET_4X_FACTOR)
                .coerceAtLeast(12L)
                .coerceAtMost(SAFE_MAX_MULTIPLIER)
            val boostedMaxCredits = STANDARD_HOURLY_CREDITS * boostedMultiplier

            userDocRef.update(
                mapOf(
                    "planTier" to "ULTRA_PRO_1USD",
                    "bonusMultiplier" to boostedMultiplier,
                    "maxHourlyCredits" to boostedMaxCredits,
                    "creditsBalance" to boostedMaxCredits,
                    "lastResetAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val fmt = NumberFormat.getNumberInstance(Locale.US)
            recordCreditLogInternal(
                uid = uid,
                delta = boostedMaxCredits,
                balanceAfter = boostedMaxCredits,
                reason = "Activated $1/Month Ultra Pro Plan (${fmt.format(boostedMaxCredits)} CR/hr + 4x Hourly Compounding)",
                modelName = "ULTRA_PRO_1USD",
                hourEpochIndex = currentProfile.hourEpochIndex
            )

            Result.success("Ultra Pro ($1/month) activated! All paid models (Opus 5.5, Fable 5.2, GPT Asta 6.2) unlocked with 4x hourly resets.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userDocRef.path)
            Result.failure(e)
        }
    }

    // 12. Update Glass UI Theme Preference
    suspend fun updateThemePreference(themeId: String): Result<Unit> {
        val uid = requireUserId()
        val userDocRef = db.collection("users").document(uid)
        return try {
            userDocRef.update(
                mapOf(
                    "themePreference" to themeId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userDocRef.path)
            Result.failure(e)
        }
    }

    private suspend fun recordCreditLogInternal(
        uid: String,
        delta: Long,
        balanceAfter: Long,
        reason: String,
        modelName: String,
        hourEpochIndex: Long
    ) {
        val logRef = db.collection("users").document(uid).collection("credit_logs").document()
        try {
            val payload = mapOf(
                "userId" to uid,
                "delta" to delta.coerceIn(-SAFE_MAX_CREDITS, SAFE_MAX_CREDITS),
                "balanceAfter" to balanceAfter.coerceIn(0L, SAFE_MAX_CREDITS),
                "reason" to reason.take(240),
                "modelName" to modelName.take(80),
                "hourEpochIndex" to hourEpochIndex.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp()
            )
            logRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, logRef.path)
        }
    }

    private suspend fun seedStarterProjectIfEmpty(uid: String) {
        val projectsCol = db.collection("users").document(uid).collection("projects")
        try {
            val existing = projectsCol.limit(1).get().await()
            if (existing.isEmpty) {
                val docRef = projectsCol.document()
                val starterHtml = """
                    <div class="milk-card">
                      <div class="badge">OPUS 5.5 • FABLE 5.2 • GPT ASTA 6.2</div>
                      <h1>MilkCode 4x Compounding Arcade</h1>
                      <p class="sub">Starts at 300,000 CR/hr (3x) and multiplies by <strong>4x</strong> every hourly reset!</p>
                      <div class="score-box">
                        <span>ENERGY ORBS COLLECTED</span>
                        <h2 id="score">0</h2>
                      </div>
                      <canvas id="orbCanvas" width="320" height="200"></canvas>
                      <div class="btn-row">
                        <button id="boostBtn">⚡ Spawn 4x Milk Orbs</button>
                        <button id="gravityBtn">🌌 Toggle Zero-G</button>
                      </div>
                    </div>
                """.trimIndent()

                val starterCss = """
                    * { box-sizing: border-box; margin: 0; padding: 0; font-family: system-ui, sans-serif; }
                    body { background: radial-gradient(circle at top, #172038, #0B0E17); color: #F8FAFC; min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 16px; }
                    .milk-card { background: rgba(20, 26, 41, 0.85); border: 1px solid rgba(92, 225, 230, 0.35); border-radius: 20px; padding: 20px; width: 100%; max-width: 380px; text-align: center; box-shadow: 0 12px 32px rgba(0,0,0,0.45); }
                    .badge { display: inline-block; background: rgba(255, 209, 102, 0.16); color: #FFD166; border: 1px solid #FFD166; padding: 4px 10px; border-radius: 999px; font-size: 11px; font-weight: 700; margin-bottom: 10px; }
                    h1 { font-size: 20px; margin-bottom: 6px; color: #5CE1E6; }
                    .sub { font-size: 13px; color: #94A3B8; margin-bottom: 14px; }
                    .score-box { background: rgba(11, 14, 23, 0.7); border-radius: 14px; padding: 10px; margin-bottom: 12px; border: 1px solid rgba(255,255,255,0.08); }
                    .score-box span { font-size: 10px; letter-spacing: 1px; color: #94A3B8; }
                    .score-box h2 { font-size: 28px; color: #FFD166; margin-top: 2px; }
                    canvas { width: 100%; height: 200px; background: #070A10; border-radius: 14px; border: 1px solid rgba(92, 225, 230, 0.25); margin-bottom: 14px; cursor: pointer; }
                    .btn-row { display: flex; gap: 10px; }
                    button { flex: 1; background: linear-gradient(135deg, #5CE1E6, #38BDF8); color: #041C20; border: none; padding: 11px 12px; border-radius: 12px; font-weight: 700; font-size: 13px; cursor: pointer; transition: transform 0.15s; }
                    button:active { transform: scale(0.96); }
                    #gravityBtn { background: rgba(255, 209, 102, 0.18); color: #FFD166; border: 1px solid #FFD166; }
                """.trimIndent()

                val starterJs = """
                    const canvas = document.getElementById('orbCanvas');
                    const ctx = canvas.getContext('2d');
                    const scoreEl = document.getElementById('score');
                    let score = 0;
                    let zeroG = false;
                    const orbs = [];

                    function spawnOrbs(count) {
                      for (let i = 0; i < count; i++) {
                        orbs.push({
                          x: Math.random() * (canvas.width - 24) + 12,
                          y: Math.random() * (canvas.height - 24) + 12,
                          vx: (Math.random() - 0.5) * 4,
                          vy: (Math.random() - 0.5) * 4,
                          r: Math.random() * 6 + 6,
                          color: i % 2 === 0 ? '#5CE1E6' : '#FFD166'
                        });
                      }
                    }

                    spawnOrbs(8);

                    canvas.addEventListener('pointerdown', (e) => {
                      const rect = canvas.getBoundingClientRect();
                      const scaleX = canvas.width / rect.width;
                      const scaleY = canvas.height / rect.height;
                      const px = (e.clientX - rect.left) * scaleX;
                      const py = (e.clientY - rect.top) * scaleY;
                      orbs.forEach(o => {
                        const dx = o.x - px;
                        const dy = o.y - py;
                        if (Math.hypot(dx, dy) < o.r + 18) {
                          score += 400;
                          scoreEl.textContent = score.toLocaleString();
                          o.vx = (Math.random() - 0.5) * 8;
                          o.vy = -Math.random() * 6;
                        }
                      });
                    });

                    document.getElementById('boostBtn').addEventListener('click', () => {
                      spawnOrbs(4);
                      score += 1200;
                      scoreEl.textContent = score.toLocaleString();
                    });

                    document.getElementById('gravityBtn').addEventListener('click', () => {
                      zeroG = !zeroG;
                    });

                    function loop() {
                      ctx.fillStyle = 'rgba(7, 10, 16, 0.35)';
                      ctx.fillRect(0, 0, canvas.width, canvas.height);
                      orbs.forEach(o => {
                        if (!zeroG) o.vy += 0.12;
                        o.x += o.vx;
                        o.y += o.vy;
                        if (o.x - o.r < 0 || o.x + o.r > canvas.width) o.vx *= -0.9;
                        if (o.y - o.r < 0 || o.y + o.r > canvas.height) {
                          o.y = Math.min(canvas.height - o.r, Math.max(o.r, o.y));
                          o.vy *= -0.85;
                        }
                        ctx.beginPath();
                        ctx.arc(o.x, o.y, o.r, 0, Math.PI * 2);
                        ctx.fillStyle = o.color;
                        ctx.shadowColor = o.color;
                        ctx.shadowBlur = 12;
                        ctx.fill();
                        ctx.shadowBlur = 0;
                      });
                      requestAnimationFrame(loop);
                    }
                    loop();
                """.trimIndent()

                val payload = mapOf(
                    "userId" to uid,
                    "title" to "4x MilkOrb Physics Sandbox",
                    "prompt" to "Interactive neon physics sandbox celebrating 300k initial credits and 4x compounding hourly resets",
                    "modelId" to "opus_5_5",
                    "modelDisplayName" to "Opus 5.5",
                    "htmlCode" to starterHtml,
                    "cssCode" to starterCss,
                    "jsCode" to starterJs,
                    "summary" to "Pre-loaded interactive HTML5 Canvas physics game built with Opus 5.5. Tap orbs or spawn 4x clusters in the Simulator tab, or inspect the source code in the Files tab.",
                    "creditsSpent" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, projectsCol.path)
        }
    }
}
