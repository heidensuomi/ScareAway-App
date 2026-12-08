package com.scareaway.app.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scareaway.app.domain.AlarmStatus
import com.scareaway.app.domain.DialerStatus
import com.scareaway.app.domain.EmergencyState
import com.scareaway.app.domain.FlashlightStatus
import com.scareaway.app.ui.components.AmbientGlow
import com.scareaway.app.ui.components.SosIndicator
import com.scareaway.app.ui.components.StatusCard
import com.scareaway.app.ui.components.Tone
import com.scareaway.app.ui.theme.ScareColors
import kotlinx.coroutines.delay

@Composable
fun EmergencyScreen(
    state: EmergencyState,
    emergencyNumber: String,
    onStop: () -> Unit,
    onOpenDialer: () -> Unit,
) {
    // Keep the screen on so STOP is always visible and reachable.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val elapsedSeconds = rememberElapsedSeconds(state.startedAtMillis)
    val titleAlpha by rememberInfiniteTransition(label = "title").animateFloat(
        initialValue = 1f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "titleAlpha",
    )

    Box(Modifier.fillMaxSize().background(ScareColors.Background)) {
        AmbientGlow(Modifier.fillMaxSize(), peakAlpha = 0.45f, periodMs = 900)

        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            val landscape = maxWidth > maxHeight

            if (landscape) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Column(
                        Modifier.weight(1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        TitleBlock(titleAlpha, elapsedSeconds)
                        Spacer(Modifier.height(12.dp))
                        SosIndicator(Modifier.size(130.dp))
                    }
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        Column(
                            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatusSection(state, emergencyNumber, onOpenDialer)
                        }
                        Spacer(Modifier.height(10.dp))
                        StopButton(onStop, compact = true)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    TitleBlock(titleAlpha, elapsedSeconds)
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Spacer(Modifier.height(4.dp))
                        SosIndicator(Modifier.size(190.dp))
                        StatusSection(state, emergencyNumber, onOpenDialer)
                    }
                    Spacer(Modifier.height(12.dp))
                    StopButton(onStop, compact = false)
                }
            }
        }
    }
}

@Composable
private fun TitleBlock(titleAlpha: Float, elapsedSeconds: Long) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "EMERGENCY MODE ACTIVE",
            color = ScareColors.Red,
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.5.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer { alpha = titleAlpha },
        )
        Text(
            text = "ACTIVE FOR %02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60),
            color = ScareColors.Muted,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.5.sp,
        )
    }
}

@Composable
private fun StatusSection(state: EmergencyState, emergencyNumber: String, onOpenDialer: () -> Unit) {
    val flash = state.flashlight.display()
    val alarm = state.alarm.display()
    val dialer = state.dialer.display(emergencyNumber)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StatusCard("FLASHLIGHT", flash.first, flash.second)
        StatusCard("ALARM", alarm.first, alarm.second)
        StatusCard("EMERGENCY CALL", dialer.first, dialer.second, detail = dialer.third)
        DialerButton(emergencyNumber, onOpenDialer)
    }
}

private fun FlashlightStatus.display(): Pair<String, Tone> = when (this) {
    FlashlightStatus.PENDING -> "STARTING..." to Tone.IDLE
    FlashlightStatus.FLASHING -> "FLASHING" to Tone.OK
    FlashlightStatus.NO_HARDWARE -> "NOT AVAILABLE ON THIS DEVICE" to Tone.WARN
    FlashlightStatus.BLOCKED -> "BLOCKED BY ANOTHER APP - RETRYING" to Tone.WARN
    FlashlightStatus.COOLING_DOWN -> "PAUSED - DEVICE IS HOT" to Tone.WARN
    FlashlightStatus.OFF -> "OFF" to Tone.IDLE
}

private fun AlarmStatus.display(): Pair<String, Tone> = when (this) {
    AlarmStatus.PENDING -> "STARTING..." to Tone.IDLE
    AlarmStatus.PLAYING -> "PLAYING AT MAX VOLUME" to Tone.OK
    AlarmStatus.INTERRUPTED -> "PAUSED - PHONE CALL OR AUDIO INTERRUPTION" to Tone.WARN
    AlarmStatus.ERROR -> "COULD NOT START" to Tone.BAD
    AlarmStatus.OFF -> "OFF" to Tone.IDLE
}

/** The honest wording matters: opening the dialer is not the same as reaching help. */
private fun DialerStatus.display(number: String): Triple<String, Tone, String> = when (this) {
    DialerStatus.NOT_REQUESTED -> Triple(
        "NO CALL PLACED",
        Tone.IDLE,
        "The alarm is on, but emergency services have NOT been contacted.",
    )
    DialerStatus.OPENED -> Triple(
        "DIALER OPENED - CALL NOT CONFIRMED",
        Tone.WARN,
        "Press the green call button in the phone app to call $number. Scare Away! cannot tell whether a call was placed.",
    )
    DialerStatus.FAILED -> Triple(
        "COULD NOT OPEN THE DIALER",
        Tone.BAD,
        "Dial $number manually.",
    )
}

@Composable
private fun DialerButton(number: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .border(2.dp, ScareColors.Red, shape)
            .clickable(
                onClickLabel = "Open the phone dialer with $number",
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Call, contentDescription = null, tint = ScareColors.White, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = "OPEN DIALER: $number",
            color = ScareColors.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
    }
}

/** Always pinned to the bottom of the screen, always the largest target. */
@Composable
private fun StopButton(onClick: () -> Unit, compact: Boolean) {
    val shape = RoundedCornerShape(32.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 72.dp else 108.dp)
            .clip(shape)
            .background(ScareColors.White)
            .clickable(
                onClickLabel = "Stop the alarm and the flashlight",
                role = Role.Button,
                onClick = onClick,
            ),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(if (compact) 24.dp else 32.dp).background(ScareColors.Red, RoundedCornerShape(6.dp)))
        Spacer(Modifier.width(18.dp))
        Text(
            text = "STOP",
            color = ScareColors.Background,
            fontSize = if (compact) 32.sp else 44.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 4.sp,
        )
    }
}

@Composable
private fun rememberElapsedSeconds(startedAtMillis: Long): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAtMillis) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    return ((now - startedAtMillis).coerceAtLeast(0L)) / 1_000L
}
