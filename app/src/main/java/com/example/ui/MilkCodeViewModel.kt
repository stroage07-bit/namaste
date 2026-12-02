package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiCodeBuilderService
import com.example.data.CreditLog
import com.example.data.FLAGSHIP_AI_MODELS
import com.example.data.FlagshipAiModel
import com.example.data.MilkCodeRepository
import com.example.data.PromoDrop
import com.example.data.UserProfile
import com.example.data.WorkspaceProject
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MilkCodeViewModel"
private const val STOP_TIMEOUT_MILLIS = 5000L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface GenerationBannerState {
    data object Idle : GenerationBannerState
    data class Building(val modelName: String, val creditCost: Long) : GenerationBannerState
    data class Success(val message: String) : GenerationBannerState
    data class Error(val message: String) : GenerationBannerState
}

enum class WorkspaceTab(val title: String) {
    AGENT("Agent"),
    SIMULATOR("Simulator"),
    FILES("Files"),
    VAULT("Credits & Pro")
}

class MilkCodeViewModel(
    private val repository: MilkCodeRepository,
    private val aiBuilderService: AiCodeBuilderService,
    private val currentUserId: String
) : ViewModel() {

    // 1. Two-tier Flow error handling for UserProfile
    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing userProfile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load user credit profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    // 2. Two-tier Flow error handling for Credit Audit Logs
    val creditLogsState: StateFlow<UiState<List<CreditLog>>> = repository.observeCreditLogs(currentUserId)
        .map<List<CreditLog>, UiState<List<CreditLog>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing creditLogs", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load credit history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    // 3. Two-tier Flow error handling for Workspace Projects
    val projectsState: StateFlow<UiState<List<WorkspaceProject>>> = repository.observeProjects(currentUserId)
        .map<List<WorkspaceProject>, UiState<List<WorkspaceProject>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing projects", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load workspace projects"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    // 4. Two-tier Flow error handling for 10-User Founder Promo Drop
    val promoDropState: StateFlow<UiState<PromoDrop?>> = repository.observePromoDrop()
        .map<PromoDrop?, UiState<PromoDrop?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing promoDrop", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load promo drop status"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _selectedTab = MutableStateFlow(WorkspaceTab.AGENT)
    val selectedTab: StateFlow<WorkspaceTab> = _selectedTab.asStateFlow()

    private val _selectedModel = MutableStateFlow(FLAGSHIP_AI_MODELS.first())
    val selectedModel: StateFlow<FlagshipAiModel> = _selectedModel.asStateFlow()

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    private val _secondsUntilNextHour = MutableStateFlow(3600L)
    val secondsUntilNextHour: StateFlow<Long> = _secondsUntilNextHour.asStateFlow()

    private val _generationBannerState = MutableStateFlow<GenerationBannerState>(GenerationBannerState.Idle)
    val generationBannerState: StateFlow<GenerationBannerState> = _generationBannerState.asStateFlow()

    private val _promoFeedbackMessage = MutableStateFlow<String?>(null)
    val promoFeedbackMessage: StateFlow<String?> = _promoFeedbackMessage.asStateFlow()

    private val _promoErrorMessage = MutableStateFlow<String?>(null)
    val promoErrorMessage: StateFlow<String?> = _promoErrorMessage.asStateFlow()

    init {
        initializeWalletAndStartHourlyTicker()
    }

    private fun initializeWalletAndStartHourlyTicker() {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null && user.uid == currentUserId) {
                repository.ensureWalletAndCheckHourlyReset(user)
            }
        }

        // 1-second precision countdown ticker that triggers the 4x hourly reset at the top of every hour
        viewModelScope.launch {
            var lastCheckedHourEpoch = repository.currentHourEpoch()
            while (true) {
                val nowMillis = System.currentTimeMillis()
                val currentEpoch = nowMillis / 3_600_000L
                val nextHourMillis = (currentEpoch + 1L) * 3_600_000L
                val remainingSec = ((nextHourMillis - nowMillis) / 1000L).coerceAtLeast(0L)
                _secondsUntilNextHour.value = remainingSec

                // If the real-time clock crossed into a new hour while the app is open, auto-trigger 4x reset!
                val currentProfile = (userProfileState.value as? UiState.Success)?.data
                if (currentProfile != null && (currentEpoch > lastCheckedHourEpoch || currentProfile.hourEpochIndex < currentEpoch)) {
                    lastCheckedHourEpoch = currentEpoch
                    val resetResult = repository.execute4xHourlyReset(currentProfile, forceSimulateNextHour = false)
                    resetResult.onSuccess { newBal ->
                        val fmt = NumberFormat.getNumberInstance(Locale.US)
                        _generationBannerState.value = GenerationBannerState.Success(
                            "4x Hourly Reset Complete! Balance multiplied by 4x to ${fmt.format(newBal)} CR!"
                        )
                    }
                }
                delay(1000L)
            }
        }
    }

    fun selectTab(tab: WorkspaceTab) {
        _selectedTab.value = tab
    }

    fun selectModel(model: FlagshipAiModel) {
        _selectedModel.value = model
    }

    fun selectProject(projectId: String?) {
        _selectedProjectId.value = projectId
    }

    fun clearBanner() {
        _generationBannerState.value = GenerationBannerState.Idle
    }

    fun clearPromoMessages() {
        _promoFeedbackMessage.value = null
        _promoErrorMessage.value = null
    }

    // Build or Iterate on an App using the selected Free Flagship Paid Model (Opus 5.5, Fable 5.2, GPT Asta 6.2, etc.)
    fun buildAppWithAi(
        prompt: String,
        createNewProject: Boolean = false
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            _generationBannerState.value = GenerationBannerState.Error("Please enter a prompt to build or update your app.")
            return
        }

        val profile = (userProfileState.value as? UiState.Success)?.data
        if (profile == null) {
            _generationBannerState.value = GenerationBannerState.Error("Your credit wallet is still syncing. Please wait a moment.")
            return
        }

        val model = _selectedModel.value
        val allProjects = (projectsState.value as? UiState.Success)?.data.orEmpty()
        val activeProject = if (createNewProject) {
            null
        } else {
            allProjects.firstOrNull { it.id == _selectedProjectId.value } ?: allProjects.firstOrNull()
        }

        viewModelScope.launch {
            _generationBannerState.value = GenerationBannerState.Building(
                modelName = model.displayName,
                creditCost = model.creditCost
            )

            // 1. Atomically verify hourly window (auto-4x-reset if needed) & deduct free credits
            val deductResult = repository.consumeCreditsForModel(
                profile = profile,
                model = model,
                promptSummary = cleanPrompt
            )

            if (deductResult.isFailure) {
                val err = deductResult.exceptionOrNull()?.localizedMessage ?: "Failed to deduct credits."
                _generationBannerState.value = GenerationBannerState.Error(err)
                return@launch
            }

            // 2. Call Firebase AI Logic (gemini-3.8-flash) with structured JSON schema
            val aiResult = aiBuilderService.generateInteractiveApp(
                userPrompt = cleanPrompt,
                selectedModel = model,
                existingProject = activeProject
            )

            aiResult.fold(
                onSuccess = { bundle ->
                    val cumulativeCredits = (activeProject?.creditsSpent ?: 0L) + model.creditCost
                    val saveResult = repository.saveProject(
                        existingProjectId = activeProject?.id,
                        title = bundle.title,
                        prompt = cleanPrompt,
                        model = model,
                        htmlCode = bundle.htmlCode,
                        cssCode = bundle.cssCode,
                        jsCode = bundle.jsCode,
                        summary = bundle.summary,
                        creditsSpent = cumulativeCredits
                    )

                    saveResult.fold(
                        onSuccess = { savedId ->
                            _selectedProjectId.value = savedId
                            val fmt = NumberFormat.getNumberInstance(Locale.US)
                            _generationBannerState.value = GenerationBannerState.Success(
                                "Built '${bundle.title}' with ${model.displayName} (FREE • -${fmt.format(model.creditCost)} CR)!"
                            )
                            _selectedTab.value = WorkspaceTab.SIMULATOR
                        },
                        onFailure = { saveErr ->
                            _generationBannerState.value = GenerationBannerState.Error(
                                saveErr.localizedMessage ?: "Generated app but failed to save to Firestore."
                            )
                        }
                    )
                },
                onFailure = { aiErr ->
                    _generationBannerState.value = GenerationBannerState.Error(
                        aiErr.localizedMessage ?: "AI generation failed."
                    )
                }
            )
        }
    }

    // Instant 4x Hourly Refill Simulation (Allows testing the 4x compounding multiplier on demand)
    fun triggerInstant4xHourlyReset() {
        val profile = (userProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val result = repository.execute4xHourlyReset(profile, forceSimulateNextHour = true)
            result.fold(
                onSuccess = { newBalance ->
                    val fmt = NumberFormat.getNumberInstance(Locale.US)
                    _generationBannerState.value = GenerationBannerState.Success(
                        "4x Hourly Reset Triggered! Your hourly allowance multiplied 4x to ${fmt.format(newBalance)} CR!"
                    )
                },
                onFailure = { err ->
                    _generationBannerState.value = GenerationBannerState.Error(
                        err.localizedMessage ?: "Failed to execute 4x hourly reset."
                    )
                }
            )
        }
    }

    // Save manual code edits from the Files tab
    fun saveManualCodeEdits(
        projectId: String,
        htmlCode: String,
        cssCode: String,
        jsCode: String
    ) {
        viewModelScope.launch {
            val result = repository.updateProjectFiles(
                projectId = projectId,
                htmlCode = htmlCode,
                cssCode = cssCode,
                jsCode = jsCode
            )
            result.fold(
                onSuccess = {
                    _generationBannerState.value = GenerationBannerState.Success(
                        "Saved file changes to cloud & hot-reloaded Simulator!"
                    )
                },
                onFailure = { err ->
                    _generationBannerState.value = GenerationBannerState.Error(
                        err.localizedMessage ?: "Failed to save file changes."
                    )
                }
            )
        }
    }

    // Redeem 10-User-Only Code "Harshit@123"
    fun redeemHarshitFounderCode(codeInput: String) {
        val profile = (userProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _promoErrorMessage.value = null
            _promoFeedbackMessage.value = null
            val result = repository.redeemFounderCode(codeInput, profile)
            result.fold(
                onSuccess = { msg ->
                    _promoFeedbackMessage.value = msg
                },
                onFailure = { err ->
                    _promoErrorMessage.value = err.localizedMessage ?: "Failed to redeem code."
                }
            )
        }
    }

    // Upgrade to $1/month Ultra Pro Plan
    fun activateOneDollarMonthPlan() {
        val profile = (userProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _promoErrorMessage.value = null
            _promoFeedbackMessage.value = null
            val result = repository.activateOneDollarUltraPro(profile)
            result.fold(
                onSuccess = { msg ->
                    _promoFeedbackMessage.value = msg
                },
                onFailure = { err ->
                    _promoErrorMessage.value = err.localizedMessage ?: "Failed to activate $1/mo plan."
                }
            )
        }
    }

    // Switch FreeMilk Glass UI Theme
    fun selectTheme(themeId: String) {
        viewModelScope.launch {
            repository.updateThemePreference(themeId)
        }
    }
}
