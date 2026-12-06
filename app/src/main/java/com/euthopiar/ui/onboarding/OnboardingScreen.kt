package com.euthopiar.ui.onboarding

import android.app.Activity
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.euthopiar.core.model.ContentRegionPreset
import com.euthopiar.core.util.TmdbBridge
import com.euthopiar.data.preferences.CardScaleMode
import com.euthopiar.data.preferences.NavbarStyle
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.data.profile.ProfileManager
import com.euthopiar.data.profile.ProfileType
import com.euthopiar.data.profile.hashPin
import com.euthopiar.data.sync.supabase.SupabaseSyncManager
import com.euthopiar.tv.companion.PortalSection
import com.euthopiar.tv.companion.TvCompanionQrDialog
import com.euthopiar.ui.profile.PinCreatorDialog
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.rememberWindowDimensions
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 3-Step First-Launch TV Onboarding Flow for Euthopiar.
 *
 * Step 1: Welcome (Split hero + poster wall + Guest / Google Sign-In / Skip)
 * Step 2: Profile Creation (Presets + Companion Phone QR avatar + name/role/PIN)
 * Step 3: Customize (Live OLED Pure Black vs Ambient Dark & density preview + regional catalog)
 */
@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = viewModel(),
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val postersState by viewModel.postersState.collectAsState()
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val isSystemAmoled = LocalAmoledMode.current
    val windowDims = rememberWindowDimensions()
    val tvHorizontalMargin = Dimens.tvHorizontalMargin(windowDims.widthDp)

    val profileManager = remember { ProfileManager.getInstance(context) }
    val preferencesRepository = remember { PreferencesRepository.getInstance(context) }

    val initialCardScale by preferencesRepository.cardScaleMode.collectAsState(initial = CardScaleMode.FLAGSHIP)
    val preferenceAmoled by preferencesRepository.amoledMode.collectAsState(initial = isSystemAmoled)

    var currentPage by remember { mutableIntStateOf(0) }
    var previousPage by remember { mutableIntStateOf(0) }
    val syncManager = remember { SupabaseSyncManager.getInstance(context) }
    var isSigningInWithGoogle by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }

    var profileName by remember { mutableStateOf("") }
    var profileAvatarId by remember { mutableStateOf("avatar_1") }
    var profileRole by remember { mutableStateOf(ProfileType.ADMIN) }
    var isKidsProfile by remember { mutableStateOf(false) }
    var profilePinHash by remember { mutableStateOf<String?>(null) }
    var profilePlainPin by remember { mutableStateOf<String?>(null) }

    val initialRegionPreset by preferencesRepository.contentRegionPreset.collectAsState(initial = ContentRegionPreset.GLOBAL)
    var selectedRegionPreset by remember(initialRegionPreset) { mutableStateOf(initialRegionPreset) }

    var selectedCardScale by remember(initialCardScale) { mutableStateOf(initialCardScale) }
    var isAmoledActive by remember(preferenceAmoled) { mutableStateOf(preferenceAmoled) }

    var isSubmitting by remember { mutableStateOf(false) }
    val hazeState = remember { HazeState() }

    var isActionInProgress by remember { mutableStateOf(false) }
    fun executeDebounced(action: () -> Unit) {
        if (isActionInProgress || isSubmitting) return
        isActionInProgress = true
        action()
        coroutineScope.launch {
            delay(350)
            isActionInProgress = false
        }
    }

    fun finishOnboarding() {
        if (isSubmitting) return
        isSubmitting = true
        coroutineScope.launch {
            profileManager.setInitialPrimaryProfile(
                name = profileName.trim().ifEmpty { "Cinephile" },
                avatarId = profileAvatarId,
                type = if (isKidsProfile) ProfileType.KIDS else profileRole,
                isLocked = !profilePinHash.isNullOrBlank() || !profilePlainPin.isNullOrBlank(),
                pin = profilePlainPin,
                pinHash = profilePinHash
            )

            preferencesRepository.setNavbarStyle(NavbarStyle.FLOATING)
            preferencesRepository.setCardScaleMode(selectedCardScale)
            preferencesRepository.setAmoledMode(isAmoledActive)
            preferencesRepository.setContentRegionPreset(selectedRegionPreset)
            TmdbBridge.activeRegionPreset = selectedRegionPreset

            syncManager.scheduleSync(500L)
            preferencesRepository.setFirstRunCompleted(true)

            withContext(Dispatchers.IO) {
                context.getSharedPreferences("euthopiar_settings", Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean("first_run_completed", true)
                    .commit()
            }

            onComplete()
        }
    }

    fun navigateToPage(page: Int) {
        if (page != currentPage) {
            previousPage = currentPage
            currentPage = page
        }
    }

    fun launchGoogleSignIn() {
        val act = context as? Activity
        if (act == null) {
            authErrorMessage = "Google Sign-In requires an active window. Continue as Guest and sign in later in Settings."
            return
        }
        authErrorMessage = null
        isSigningInWithGoogle = true
        coroutineScope.launch {
            val res = syncManager.signInWithGoogle(act)
            isSigningInWithGoogle = false
            if (res.isSuccess) {
                val session = res.getOrThrow()
                val restoredPrimary = profileManager.profiles.value.firstOrNull { it.id == "default_user" }
                val restoredName = restoredPrimary?.name?.takeIf { it.isNotBlank() && it != "Primary" }
                    ?: session.displayName
                    ?: session.email?.substringBefore("@")
                    ?: "Primary"
                profileName = restoredName
                if (restoredPrimary != null) {
                    profileAvatarId = restoredPrimary.avatarId
                    profileRole = restoredPrimary.type
                    isKidsProfile = restoredPrimary.isKidsProfile
                    profilePinHash = restoredPrimary.pinHash
                }
                runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                navigateToPage(1)
            } else {
                val exception = res.exceptionOrNull()
                val rawMessage = exception?.message.orEmpty()
                val isCancelled = rawMessage.contains("cancel", ignoreCase = true)
                val isOffline = exception is java.io.IOException ||
                    rawMessage.contains("network", ignoreCase = true) ||
                    rawMessage.contains("offline", ignoreCase = true) ||
                    rawMessage.contains("Unable to resolve host", ignoreCase = true)
                val isUnsupported = rawMessage.contains("NoCredential", ignoreCase = true) ||
                    rawMessage.contains("unavailable", ignoreCase = true) ||
                    rawMessage.contains("Play Services", ignoreCase = true) ||
                    rawMessage.contains("not configured", ignoreCase = true)
                authErrorMessage = when {
                    isCancelled -> null
                    isOffline -> "No internet connection. Check Wi-Fi or continue as Guest."
                    isUnsupported -> "Google Sign-In isn't available on this device. Continue as Guest and sign in later in Settings."
                    else -> rawMessage.ifBlank { "Google Sign-In couldn't complete right now. Continue as Guest." }
                }
            }
        }
    }

    var armedStepBackKeyDown by remember { mutableStateOf(false) }
    LaunchedEffect(currentPage) {
        armedStepBackKeyDown = false
    }

    BackHandler(enabled = currentPage > 0 && !armedStepBackKeyDown) {
        if (currentPage > 0) {
            runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
            navigateToPage(currentPage - 1)
        }
    }

    val movingForward = currentPage >= previousPage

    Box(
        modifier = modifier
            .fillMaxSize()
            .onKeyEvent { event ->
                if (currentPage > 0 && (event.key == Key.Back || event.key == Key.Escape)) {
                    when (event.type) {
                        KeyEventType.KeyDown -> {
                            if (event.nativeKeyEvent.repeatCount == 0) {
                                armedStepBackKeyDown = true
                            }
                            true
                        }
                        KeyEventType.KeyUp -> {
                            if (armedStepBackKeyDown) {
                                armedStepBackKeyDown = false
                                if (!event.nativeKeyEvent.isCanceled) {
                                    executeDebounced {
                                        runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                                        navigateToPage(currentPage - 1)
                                    }
                                }
                            }
                            true
                        }
                        else -> true
                    }
                } else {
                    false
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onboardingTvBackground(isAmoled = isAmoledActive)
                .then(
                    if (com.euthopiar.ui.navigation.NavChrome.useLiveBlur) {
                        Modifier.hazeSource(state = hazeState)
                    } else {
                        Modifier
                    }
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            val tvHeaderBackFocus = remember { FocusRequester() }
            val tvProfileEntryFocus = remember { FocusRequester() }
            val tvCustomizeEntryFocus = remember { FocusRequester() }
            var tvBackReturnFocus by remember(currentPage) { mutableStateOf<FocusRequester?>(null) }

            OnboardingTvTopHeader(
                currentStep = currentPage + 1,
                totalSteps = 3,
                showBackButton = currentPage > 0,
                onBack = {
                    executeDebounced {
                        runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        navigateToPage(currentPage - 1)
                    }
                },
                hazeState = hazeState,
                isAmoled = isAmoledActive,
                horizontalMargin = tvHorizontalMargin,
                backFocusRequester = tvHeaderBackFocus,
                backDownFocusRequester = tvBackReturnFocus ?: when (currentPage) {
                    1 -> tvProfileEntryFocus
                    2 -> tvCustomizeEntryFocus
                    else -> null
                },
            )

            AnimatedContent(
                targetState = currentPage,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(animationSpec = tween(120)) togetherWith fadeOut(animationSpec = tween(100))
                    } else if (movingForward) {
                        (fadeIn(animationSpec = tween(300, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f))) +
                            slideInHorizontally(animationSpec = EuthopiarMotionTokens.SpringSpatial) { it / 3 })
                            .togetherWith(
                                fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(animationSpec = EuthopiarMotionTokens.SpringSpatial) { -it / 4 }
                            )
                    } else {
                        (fadeIn(animationSpec = tween(300, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f))) +
                            slideInHorizontally(animationSpec = EuthopiarMotionTokens.SpringSpatial) { -it / 3 })
                            .togetherWith(
                                fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(animationSpec = EuthopiarMotionTokens.SpringSpatial) { it / 4 }
                            )
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "onboardingTvPageTransition",
            ) { targetPage ->
                when (targetPage) {
                    0 -> OnboardingTvWelcomeStage(
                        postersState = postersState,
                        isAmoled = isAmoledActive,
                        hazeState = hazeState,
                        isActive = currentPage == 0,
                        isSigningIn = isSigningInWithGoogle,
                        authErrorMessage = authErrorMessage,
                        onGoogleSignIn = ::launchGoogleSignIn,
                        onContinueAsGuest = {
                            executeDebounced {
                                authErrorMessage = null
                                runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                                navigateToPage(1)
                            }
                        },
                        onSkip = {
                            executeDebounced {
                                authErrorMessage = null
                                runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                                finishOnboarding()
                            }
                        },
                        horizontalMargin = tvHorizontalMargin,
                    )

                    1 -> OnboardingTvProfileStageHost(
                        profileName = profileName,
                        onProfileNameChange = { profileName = it },
                        avatarId = profileAvatarId,
                        onAvatarIdChange = { profileAvatarId = it },
                        role = profileRole,
                        onRoleChange = {
                            profileRole = it
                            isKidsProfile = (it == ProfileType.KIDS)
                        },
                        pinHash = profilePinHash,
                        onPinChange = { hash, plain ->
                            profilePinHash = hash
                            profilePlainPin = plain
                        },
                        onContinue = {
                            executeDebounced {
                                runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                                navigateToPage(2)
                            }
                        },
                        hazeState = hazeState,
                        isAmoled = isAmoledActive,
                        isActive = currentPage == 1,
                        horizontalMargin = tvHorizontalMargin,
                        entryFocusRequester = tvProfileEntryFocus,
                        headerBackFocus = tvHeaderBackFocus,
                        onUpdateBackReturnFocus = { tvBackReturnFocus = it },
                    )

                    2 -> OnboardingTvCustomizeStage(
                        selectedRegionPreset = selectedRegionPreset,
                        onRegionSelect = { selectedRegionPreset = it },
                        selectedCardScale = selectedCardScale,
                        onCardScaleSelect = { selectedCardScale = it },
                        isAmoled = isAmoledActive,
                        onAmoledChange = { enabled ->
                            isAmoledActive = enabled
                            coroutineScope.launch {
                                preferencesRepository.setAmoledMode(enabled)
                            }
                        },
                        previewPosters = postersState.previewPosters,
                        profileAvatarId = profileAvatarId,
                        isSubmitting = isSubmitting,
                        isActive = currentPage == 2,
                        onFinish = {
                            executeDebounced {
                                runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                                finishOnboarding()
                            }
                        },
                        horizontalMargin = tvHorizontalMargin,
                        regionCodeResolver = ::getRegionCode,
                        entryFocusRequester = tvCustomizeEntryFocus,
                        headerBackFocus = tvHeaderBackFocus,
                        onUpdateBackReturnFocus = { tvBackReturnFocus = it },
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingTvProfileStageHost(
    profileName: String,
    onProfileNameChange: (String) -> Unit,
    avatarId: String,
    onAvatarIdChange: (String) -> Unit,
    role: ProfileType,
    onRoleChange: (ProfileType) -> Unit,
    pinHash: String?,
    onPinChange: (String?, String?) -> Unit,
    onContinue: () -> Unit,
    hazeState: HazeState,
    isAmoled: Boolean,
    isActive: Boolean,
    horizontalMargin: Dp,
    entryFocusRequester: FocusRequester,
    headerBackFocus: FocusRequester,
    onUpdateBackReturnFocus: (FocusRequester) -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current

    var validationError by remember { mutableStateOf<String?>(null) }
    var validationErrorTick by remember { mutableIntStateOf(0) }
    var showPinCreator by remember { mutableStateOf(false) }
    var pinDialogDismissTick by remember { mutableIntStateOf(0) }
    var showAvatarQrDialog by remember { mutableStateOf(false) }
    var avatarQrDismissTick by remember { mutableIntStateOf(0) }

    OnboardingTvProfileStage(
        avatarId = avatarId,
        onAvatarChange = onAvatarIdChange,
        onPickCustomAvatar = { showAvatarQrDialog = true },
        profileName = profileName,
        onNameChange = { updated ->
            onProfileNameChange(updated)
            if (validationError != null && updated.isNotBlank()) {
                validationError = null
            }
        },
        role = role,
        onRoleChange = onRoleChange,
        pinHash = pinHash,
        onOpenPinCreator = { showPinCreator = true },
        onRemovePin = { onPinChange(null, null) },
        validationError = validationError,
        validationErrorTick = validationErrorTick,
        customAvatarHint = null,
        onContinue = {
            if (profileName.trim().isEmpty()) {
                validationError = "Enter a profile name to continue"
                validationErrorTick += 1
                runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
            } else {
                validationError = null
                focusManager.clearFocus()
                keyboardController?.hide()
                onContinue()
            }
        },
        hazeState = hazeState,
        isAmoled = isAmoled,
        isActive = isActive,
        horizontalMargin = horizontalMargin,
        entryFocusRequester = entryFocusRequester,
        pinDialogDismissTick = pinDialogDismissTick,
        headerBackFocus = headerBackFocus,
        onUpdateBackReturnFocus = onUpdateBackReturnFocus,
        onCustomizeViaPhoneQr = { showAvatarQrDialog = true },
        avatarQrDismissTick = avatarQrDismissTick,
    )

    if (showPinCreator) {
        PinCreatorDialog(
            onDismissRequest = {
                showPinCreator = false
                pinDialogDismissTick += 1
            },
            onPinConfirmed = { confirmedPin ->
                onPinChange(hashPin(confirmedPin), confirmedPin)
                showPinCreator = false
                pinDialogDismissTick += 1
            },
            hazeState = null,
            isAmoled = isAmoled,
        )
    }

    if (showAvatarQrDialog) {
        TvCompanionQrDialog(
            initialSection = PortalSection.AVATAR,
            onDismiss = {
                showAvatarQrDialog = false
                avatarQrDismissTick += 1
            },
            onAvatarApplied = { appliedAvatarId ->
                onAvatarIdChange(appliedAvatarId)
                showAvatarQrDialog = false
                avatarQrDismissTick += 1
            },
        )
    }
}

private fun getRegionCode(preset: ContentRegionPreset): String = when (preset) {
    ContentRegionPreset.GLOBAL -> "GL"
    ContentRegionPreset.INDIA_ALL -> "IN"
    ContentRegionPreset.SOUTH_INDIA_ALL -> "IN"
    ContentRegionPreset.SOUTH_INDIA_TELUGU -> "TE"
    ContentRegionPreset.SOUTH_INDIA_TAMIL -> "TA"
    ContentRegionPreset.SOUTH_INDIA_MALAYALAM -> "ML"
    ContentRegionPreset.SOUTH_INDIA_KANNADA -> "KN"
    ContentRegionPreset.NORTH_INDIA_HINDI -> "HI"
    ContentRegionPreset.UNITED_STATES -> "US"
    ContentRegionPreset.UNITED_KINGDOM -> "UK"
    ContentRegionPreset.SOUTH_KOREA -> "KR"
    ContentRegionPreset.JAPAN -> "JP"
}
