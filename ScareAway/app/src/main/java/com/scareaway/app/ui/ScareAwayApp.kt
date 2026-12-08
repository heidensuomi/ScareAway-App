package com.scareaway.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scareaway.app.domain.EmergencyMode
import com.scareaway.app.hardware.FlashlightController
import com.scareaway.app.ui.screens.ConfirmActivationDialog
import com.scareaway.app.ui.screens.EmergencyScreen
import com.scareaway.app.ui.screens.HomeScreen
import com.scareaway.app.ui.screens.SettingsDialog

@Composable
fun ScareAwayApp(viewModel: MainViewModel, notificationsEnabled: Boolean) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val pendingConfirmation by viewModel.pendingConfirmation.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val hasFlash = remember { FlashlightController.deviceHasFlash(context) }

    // The emergency screen is shown whenever a session is active, including when the user
    // comes back from the dialer or taps the notification.
    AnimatedContent(
        targetState = session.isActive,
        transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(200)) },
        label = "screens",
    ) { active ->
        if (active) {
            EmergencyScreen(
                state = session,
                emergencyNumber = settings.emergencyNumber,
                onStop = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.onStop()
                },
                onOpenDialer = viewModel::onOpenDialerRequested,
            )
        } else {
            HomeScreen(
                hasFlash = hasFlash,
                notificationsEnabled = notificationsEnabled,
                onFollowing = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.onEmergencyButton(EmergencyMode.FOLLOWING)
                },
                onCallHelp = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.onEmergencyButton(EmergencyMode.CALL_HELP)
                },
                onOpenSettings = { showSettings = true },
            )
        }
    }

    pendingConfirmation?.let { mode ->
        ConfirmActivationDialog(
            mode = mode,
            onConfirm = viewModel::onConfirmActivation,
            onDismiss = viewModel::onDismissConfirmation,
        )
    }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onConfirmToggle = viewModel::setConfirmBeforeActivating,
            onBlinkSpeed = viewModel::setBlinkSpeed,
            onEmergencyNumber = viewModel::setEmergencyNumber,
            onDismiss = { showSettings = false },
        )
    }
}
