package com.scareaway.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scareaway.app.ui.components.AmbientGlow
import com.scareaway.app.ui.components.BigActionButton
import com.scareaway.app.ui.components.ShieldMark
import com.scareaway.app.ui.components.StatusPill
import com.scareaway.app.ui.theme.ScareColors

@Composable
fun HomeScreen(
    hasFlash: Boolean,
    notificationsEnabled: Boolean,
    onFollowing: () -> Unit,
    onCallHelp: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(ScareColors.Background)) {
        AmbientGlow(Modifier.fillMaxSize())

        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            val landscape = maxWidth > maxHeight

            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Header(compact = landscape)
                Spacer(Modifier.height(if (landscape) 8.dp else 20.dp))

                if (landscape) {
                    Row(
                        Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        FollowingButton(onFollowing, Modifier.weight(1f).fillMaxHeight())
                        CallHelpButton(onCallHelp, Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    Column(
                        Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        FollowingButton(onFollowing, Modifier.weight(1.25f).fillMaxWidth())
                        CallHelpButton(onCallHelp, Modifier.weight(1f).fillMaxWidth())
                    }
                }

                Spacer(Modifier.height(12.dp))
                Footer(hasFlash, notificationsEnabled)
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = ScareColors.Muted)
            }
        }
    }
}

@Composable
private fun FollowingButton(onClick: () -> Unit, modifier: Modifier) =
    BigActionButton(
        title = "SOMEONE IS FOLLOWING ME",
        icon = Icons.Filled.Warning,
        onClick = onClick,
        modifier = modifier,
        primary = true,
    )

@Composable
private fun CallHelpButton(onClick: () -> Unit, modifier: Modifier) =
    BigActionButton(
        title = "CALL HELP",
        icon = Icons.Filled.Call,
        onClick = onClick,
        modifier = modifier,
        primary = false,
    )

@Composable
private fun Header(compact: Boolean) {
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ShieldMark(Modifier.size(if (compact) 36.dp else 64.dp))
        Spacer(Modifier.height(if (compact) 4.dp else 12.dp))
        Text(
            text = "SCARE AWAY!",
            color = ScareColors.White,
            fontSize = if (compact) 24.sp else 34.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 3.sp,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = "YOUR PERSONAL SAFETY COMPANION",
            color = ScareColors.Muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Footer(hasFlash: Boolean, notificationsEnabled: Boolean) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (hasFlash) {
            StatusPill("SYSTEM READY", ScareColors.Green)
        } else {
            StatusPill("READY - ALARM ONLY, NO FLASHLIGHT", ScareColors.Amber)
        }
        if (!notificationsEnabled) {
            Text(
                text = "Notifications are off, so there is no STOP button on the lock screen.",
                color = ScareColors.Amber,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = "The alarm alerts people nearby. It does not contact emergency services by itself.",
            color = ScareColors.Muted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "YOUR SAFETY. ONE TAP AWAY.",
            color = ScareColors.White.copy(alpha = 0.55f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
        )
    }
}
