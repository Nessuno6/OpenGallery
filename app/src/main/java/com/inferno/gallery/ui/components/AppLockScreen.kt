// Samsung One UI 9 App Lock PIN & Biometric keypad screen (references/01 Utility/Keypad, 07 §3, 08 §4).
package com.inferno.gallery.ui.components

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.inferno.gallery.R
import com.inferno.gallery.data.AppLockAuthManager
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.OneUiTextButton
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class AppLockDialogMode {
    SETUP,
    CHANGE_PIN,
    VERIFY_TO_DISABLE,
    VERIFY_TO_ENABLE_BIOMETRIC,
    VERIFY_TO_DISABLE_BIOMETRIC,
}

private enum class AppLockPinStage {
    VERIFY_CURRENT_PIN,
    ENTER_NEW_PIN,
    CONFIRM_NEW_PIN,
}

private suspend fun runPinErrorShake(shakeOffset: Animatable<Float, *>) {
    shakeOffset.animateTo(18f, tween(OneUiDuration.RecoilPress, easing = OneUiEasing.Default))
    shakeOffset.animateTo(-18f, tween(OneUiDuration.RecoilPress, easing = OneUiEasing.Default))
    shakeOffset.animateTo(10f, tween(OneUiDuration.RecoilPress, easing = OneUiEasing.Default))
    shakeOffset.animateTo(0f, tween(OneUiDuration.Short, easing = OneUiEasing.Default))
}

/**
 * Full-screen One UI 9 lock screen blocking access until unlocked via 4-digit PIN or biometrics.
 */
@Composable
fun AppLockOverlay(
    authManager: AppLockAuthManager,
    biometricEnabled: Boolean,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val c = OneUi.colors

    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lockoutSeconds by remember { mutableIntStateOf(authManager.getRemainingLockoutSeconds(context)) }
    var hasPromptedThisLockSession by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }
    val canUseBiometrics = remember(biometricEnabled, context) {
        biometricEnabled && authManager.canAuthenticateWithBiometrics(context)
    }

    BackHandler { (context as? Activity)?.finish() }

    val isLockedOut = lockoutSeconds > 0
    LaunchedEffect(isLockedOut) {
        if (isLockedOut) {
            while (lockoutSeconds > 0) {
                delay(500L)
                lockoutSeconds = authManager.getRemainingLockoutSeconds(context)
            }
            errorMessage = null
        }
    }

    fun triggerBiometricIfReady() {
        if (canUseBiometrics && activity != null && !hasPromptedThisLockSession &&
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        ) {
            hasPromptedThisLockSession = true
            authManager.authenticateWithBiometrics(
                activity = activity,
                onSuccess = {
                    enteredPin = ""
                    errorMessage = null
                    onUnlocked()
                },
                onNegativeButton = {},
                onFailure = {},
            )
        }
    }

    LaunchedEffect(canUseBiometrics) { triggerBiometricIfReady() }

    DisposableEffect(lifecycleOwner, canUseBiometrics) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> triggerBiometricIfReady()
                Lifecycle.Event.ON_STOP -> hasPromptedThisLockSession = false
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val cancelText = stringResource(R.string.action_cancel)
    val incorrectPinText = stringResource(R.string.toast_pin_incorrect)
    val activeSubtitle = when {
        lockoutSeconds > 0 -> stringResource(R.string.applock_lockout_wait, lockoutSeconds)
        errorMessage != null -> errorMessage!!
        canUseBiometrics -> stringResource(R.string.applock_prompt_pin_biometric)
        else -> stringResource(R.string.applock_prompt_pin_only)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.background)
            .pointerInput(Unit) {}
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        SecurityPinKeypad(
            title = stringResource(R.string.applock_locked_title),
            subtitle = activeSubtitle,
            isErrorSubtitle = errorMessage != null || lockoutSeconds > 0,
            stepLabel = null,
            enteredPin = enteredPin,
            showBiometricKey = canUseBiometrics,
            shakeOffset = shakeOffset.value,
            onDigitPress = { digit ->
                if (lockoutSeconds > 0) return@SecurityPinKeypad
                if (enteredPin.length < 4) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    errorMessage = null
                    val newPin = enteredPin + digit
                    enteredPin = newPin

                    if (newPin.length == 4) {
                        val currentLockout = authManager.getRemainingLockoutSeconds(context)
                        if (currentLockout > 0) {
                            lockoutSeconds = currentLockout
                            enteredPin = ""
                        } else if (authManager.verifyPin(context, newPin)) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            enteredPin = ""
                            errorMessage = null
                            onUnlocked()
                        } else {
                            coroutineScope.launch {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                runPinErrorShake(shakeOffset)
                                enteredPin = ""
                                val newLockout = authManager.getRemainingLockoutSeconds(context)
                                if (newLockout > 0) lockoutSeconds = newLockout else errorMessage = incorrectPinText
                            }
                        }
                    }
                }
            },
            onBackspace = {
                if (enteredPin.isNotEmpty()) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    enteredPin = enteredPin.dropLast(1)
                }
            },
            onBiometricPress = {
                activity?.let {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    authManager.authenticateWithBiometrics(
                        activity = it,
                        negativeButtonText = cancelText,
                        onSuccess = {
                            enteredPin = ""
                            errorMessage = null
                            onUnlocked()
                        },
                        onNegativeButton = {},
                        onFailure = {},
                    )
                }
            },
        )
    }
}

/**
 * Full-screen One UI 9 dialog handling App Lock PIN setup, change, and verification.
 */
@Composable
fun AppLockPinFlowDialog(
    mode: AppLockDialogMode,
    authManager: AppLockAuthManager,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val c = OneUi.colors

    var stage by remember(mode) {
        mutableStateOf(
            when (mode) {
                AppLockDialogMode.SETUP -> AppLockPinStage.ENTER_NEW_PIN
                AppLockDialogMode.CHANGE_PIN,
                AppLockDialogMode.VERIFY_TO_DISABLE,
                AppLockDialogMode.VERIFY_TO_ENABLE_BIOMETRIC,
                AppLockDialogMode.VERIFY_TO_DISABLE_BIOMETRIC -> AppLockPinStage.VERIFY_CURRENT_PIN
            }
        )
    }
    var enteredPin by remember { mutableStateOf("") }
    var firstEnteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lockoutSeconds by remember { mutableIntStateOf(authManager.getRemainingLockoutSeconds(context)) }
    val shakeOffset = remember { Animatable(0f) }

    val isLockedOut = lockoutSeconds > 0
    LaunchedEffect(isLockedOut) {
        if (isLockedOut) {
            while (lockoutSeconds > 0) {
                delay(500L)
                lockoutSeconds = authManager.getRemainingLockoutSeconds(context)
            }
            errorMessage = null
        }
    }

    suspend fun triggerShake(message: String?) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        runPinErrorShake(shakeOffset)
        enteredPin = ""
        errorMessage = message
    }

    val title = when (stage) {
        AppLockPinStage.VERIFY_CURRENT_PIN -> when (mode) {
            AppLockDialogMode.VERIFY_TO_DISABLE -> stringResource(R.string.applock_disable_title)
            AppLockDialogMode.VERIFY_TO_ENABLE_BIOMETRIC -> stringResource(R.string.applock_enable_bio_title)
            AppLockDialogMode.VERIFY_TO_DISABLE_BIOMETRIC -> stringResource(R.string.applock_disable_bio_title)
            else -> stringResource(R.string.applock_verify_current_title)
        }
        AppLockPinStage.ENTER_NEW_PIN -> if (mode == AppLockDialogMode.CHANGE_PIN) {
            stringResource(R.string.applock_enter_new_title)
        } else {
            stringResource(R.string.applock_create_title)
        }
        AppLockPinStage.CONFIRM_NEW_PIN -> stringResource(R.string.applock_confirm_pin_title)
    }

    val isLockedOutInVerifyStage = stage == AppLockPinStage.VERIFY_CURRENT_PIN && lockoutSeconds > 0
    val subtitle = when {
        isLockedOutInVerifyStage -> stringResource(R.string.applock_lockout_wait, lockoutSeconds)
        errorMessage != null -> errorMessage!!
        stage == AppLockPinStage.VERIFY_CURRENT_PIN -> stringResource(R.string.applock_verify_current_sub)
        stage == AppLockPinStage.ENTER_NEW_PIN -> stringResource(R.string.applock_choose_new_sub)
        else -> stringResource(R.string.applock_reenter_sub)
    }

    val stepLabel = when (stage) {
        AppLockPinStage.ENTER_NEW_PIN -> stringResource(R.string.applock_step_1)
        AppLockPinStage.CONFIRM_NEW_PIN -> stringResource(R.string.applock_step_2)
        AppLockPinStage.VERIFY_CURRENT_PIN -> null
    }
    val incorrectPinText = stringResource(R.string.toast_pin_incorrect)
    val pinSavedText = stringResource(R.string.toast_applock_pin_saved)
    val pinMismatchText = stringResource(R.string.toast_pin_mismatch)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.background)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .size(44.dp)
                    .recoilClickable(RecoilKind.Button, CircleShape, onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Back),
                    contentDescription = stringResource(R.string.action_cancel),
                    tint = c.onSurface,
                    modifier = Modifier.size(OneUiDimens.IconSize),
                )
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                SecurityPinKeypad(
                    title = title,
                    subtitle = subtitle,
                    isErrorSubtitle = errorMessage != null || isLockedOutInVerifyStage,
                    stepLabel = stepLabel,
                    enteredPin = enteredPin,
                    showBiometricKey = false,
                    shakeOffset = shakeOffset.value,
                    onDigitPress = { digit ->
                        if (isLockedOutInVerifyStage) return@SecurityPinKeypad
                        if (enteredPin.length < 4) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            errorMessage = null
                            val newPin = enteredPin + digit
                            enteredPin = newPin

                            if (newPin.length == 4) {
                                when (stage) {
                                    AppLockPinStage.VERIFY_CURRENT_PIN -> {
                                        val currentLockout = authManager.getRemainingLockoutSeconds(context)
                                        if (currentLockout > 0) {
                                            lockoutSeconds = currentLockout
                                            enteredPin = ""
                                        } else if (authManager.verifyPin(context, newPin)) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            enteredPin = ""
                                            if (mode != AppLockDialogMode.CHANGE_PIN) {
                                                onSuccess()
                                            } else {
                                                stage = AppLockPinStage.ENTER_NEW_PIN
                                            }
                                        } else {
                                            coroutineScope.launch {
                                                val newLockout = authManager.getRemainingLockoutSeconds(context)
                                                if (newLockout > 0) {
                                                    lockoutSeconds = newLockout
                                                    triggerShake(null)
                                                } else {
                                                    triggerShake(incorrectPinText)
                                                }
                                            }
                                        }
                                    }

                                    AppLockPinStage.ENTER_NEW_PIN -> {
                                        firstEnteredPin = newPin
                                        enteredPin = ""
                                        stage = AppLockPinStage.CONFIRM_NEW_PIN
                                    }

                                    AppLockPinStage.CONFIRM_NEW_PIN -> {
                                        if (newPin == firstEnteredPin) {
                                            authManager.savePin(context, newPin)
                                            enteredPin = ""
                                            Toast.makeText(context, pinSavedText, Toast.LENGTH_SHORT).show()
                                            onSuccess()
                                        } else {
                                            coroutineScope.launch {
                                                firstEnteredPin = ""
                                                stage = AppLockPinStage.ENTER_NEW_PIN
                                                triggerShake(pinMismatchText)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    onBackspace = {
                        if (enteredPin.isNotEmpty()) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            enteredPin = enteredPin.dropLast(1)
                        }
                    },
                    onBiometricPress = {},
                )
            }
        }
    }
}

@Composable
fun SecurityPinKeypad(
    title: String,
    subtitle: String,
    isErrorSubtitle: Boolean,
    stepLabel: String? = null,
    securityNote: String? = null,
    enteredPin: String,
    showBiometricKey: Boolean,
    shakeOffset: Float,
    onDigitPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onBiometricPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    Column(
        modifier = modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(c.surface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = OneUiIcons.painter(OneUiIcons.Lock),
                contentDescription = null,
                tint = c.accent,
                modifier = Modifier.size(26.dp),
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = title,
            style = OneUi.type.toolbarTitle.copy(fontSize = 22.sp),
            color = c.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = subtitle,
            style = OneUi.type.body.copy(fontFeatureSettings = "tnum"),
            color = if (isErrorSubtitle) c.negative else c.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )

        if (stepLabel != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(c.surfaceContainer, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 5.dp),
            ) {
                Text(
                    text = stepLabel,
                    style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = c.onSurfaceVariant,
                )
            }
        }

        if (!securityNote.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(OneUiShapes.TileSmall)
                    .background(c.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = securityNote,
                    style = OneUi.type.listSecondary,
                    color = c.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // PIN dots with smooth One UI decelerate scale
        Row(
            modifier = Modifier
                .offset(x = shakeOffset.dp)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(4) { index ->
                val isFilled = index < enteredPin.length
                val dotScale by animateFloatAsState(
                    targetValue = if (isFilled) 1.15f else 1f,
                    animationSpec = tween(OneUiDuration.Short, easing = OneUiEasing.Default),
                    label = "securityPinDotScale",
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .graphicsLayer { scaleX = dotScale; scaleY = dotScale }
                        .clip(CircleShape)
                        .background(
                            when {
                                isErrorSubtitle && !isFilled -> c.negative.copy(alpha = 0.25f)
                                isFilled -> c.accent
                                else -> c.surfaceContainerHigh
                            },
                            CircleShape,
                        ),
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // One UI 9 circular numeric keypad (72dp circles, flat neutral surface, RecoilKind.Button)
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                SecurityKeypadDigit("1") { onDigitPress("1") }
                SecurityKeypadDigit("2") { onDigitPress("2") }
                SecurityKeypadDigit("3") { onDigitPress("3") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                SecurityKeypadDigit("4") { onDigitPress("4") }
                SecurityKeypadDigit("5") { onDigitPress("5") }
                SecurityKeypadDigit("6") { onDigitPress("6") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                SecurityKeypadDigit("7") { onDigitPress("7") }
                SecurityKeypadDigit("8") { onDigitPress("8") }
                SecurityKeypadDigit("9") { onDigitPress("9") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                if (showBiometricKey) {
                    SecurityKeypadAction(
                        painter = painterResource(R.drawable.ic_ms_fingerprint), // ONEUI-FALLBACK: fingerprint
                        contentDescription = stringResource(R.string.applock_biometric_title),
                        containerColor = c.surface,
                        contentColor = c.accent,
                        onClick = onBiometricPress,
                    )
                } else {
                    Box(modifier = Modifier.size(72.dp))
                }

                SecurityKeypadDigit("0") { onDigitPress("0") }

                SecurityKeypadAction(
                    painter = painterResource(R.drawable.ic_ms_backspace), // ONEUI-FALLBACK: backspace
                    contentDescription = stringResource(R.string.cd_backspace),
                    containerColor = Color.Transparent,
                    contentColor = if (enteredPin.isNotEmpty()) c.onSurface else c.onSurfaceVariant.copy(alpha = 0.4f),
                    onClick = onBackspace,
                )
            }
        }

        if (showBiometricKey) {
            Spacer(modifier = Modifier.height(16.dp))
            OneUiTextButton(
                text = stringResource(R.string.applock_use_biometrics),
                onClick = onBiometricPress,
            )
        }
    }
}

@Composable
private fun SecurityKeypadDigit(
    digit: String,
    onClick: () -> Unit,
) {
    val c = OneUi.colors
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(c.surface, CircleShape)
            .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = digit,
            style = OneUi.type.hero.copy(
                fontSize = 26.sp,
                fontWeight = FontWeight.Normal,
                fontFeatureSettings = "tnum",
            ),
            color = c.onSurface,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun SecurityKeypadAction(
    painter: Painter,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(26.dp),
        )
    }
}
