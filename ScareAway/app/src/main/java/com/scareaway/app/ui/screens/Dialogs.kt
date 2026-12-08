package com.scareaway.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scareaway.app.data.AppSettings
import com.scareaway.app.data.BlinkSpeed
import com.scareaway.app.data.SUPPORTED_EMERGENCY_NUMBERS
import com.scareaway.app.domain.EmergencyMode
import com.scareaway.app.ui.theme.ScareColors

@Composable
fun SettingsDialog(
    settings: AppSettings,
    onConfirmToggle: (Boolean) -> Unit,
    onBlinkSpeed: (BlinkSpeed) -> Unit,
    onEmergencyNumber: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ScareColors.Surface,
        titleContentColor = ScareColors.White,
        textContentColor = ScareColors.White,
        shape = RoundedCornerShape(28.dp),
        title = { Text("SETTINGS", fontWeight = FontWeight.Black, letterSpacing = 2.sp) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Confirm before activating", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Asks \"Are you sure?\" first, to prevent accidental activation. Off by default.",
                            color = ScareColors.Muted,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                    Switch(
                        checked = settings.confirmBeforeActivating,
                        onCheckedChange = onConfirmToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ScareColors.White,
                            checkedTrackColor = ScareColors.Red,
                            uncheckedThumbColor = ScareColors.Muted,
                            uncheckedTrackColor = ScareColors.SurfaceHigh,
                        ),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Flashlight blink speed", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BlinkSpeed.entries.forEach { speed ->
                            ChoiceChip(
                                label = speed.label,
                                selected = speed == settings.blinkSpeed,
                                onClick = { onBlinkSpeed(speed) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Emergency number", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SUPPORTED_EMERGENCY_NUMBERS.forEach { number ->
                            ChoiceChip(
                                label = number,
                                selected = number == settings.emergencyNumber,
                                onClick = { onEmergencyNumber(number) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Text(
                        "911 US/Canada, 112 EU and most countries, 999 UK, 000 Australia.",
                        color = ScareColors.Muted,
                        fontSize = 13.sp,
                    )
                }

                Text(
                    "Blink speed and number apply the next time you activate. Some phones cannot strobe " +
                        "their flashlight as fast as the fastest setting.",
                    color = ScareColors.Muted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("DONE", color = ScareColors.Red, fontWeight = FontWeight.Black)
            }
        },
    )
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) ScareColors.Red else ScareColors.SurfaceHigh)
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = ScareColors.White,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
        )
    }
}

@Composable
fun ConfirmActivationDialog(
    mode: EmergencyMode,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val body = when (mode) {
        EmergencyMode.FOLLOWING -> "This starts the loud alarm and the flashing flashlight."
        EmergencyMode.CALL_HELP ->
            "This starts the loud alarm and the flashing flashlight, and opens the phone dialer."
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ScareColors.Surface,
        titleContentColor = ScareColors.White,
        textContentColor = ScareColors.Muted,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Start emergency mode?", fontWeight = FontWeight.Black) },
        text = { Text(body) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("START", color = ScareColors.Red, fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = ScareColors.White, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}
