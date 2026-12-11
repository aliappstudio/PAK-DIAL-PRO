package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.PakCarrier
import com.example.domain.PakOperatorDetector
import com.example.telecom.RealCallPhase
import com.example.telecom.RealCallUiState
import com.example.ui.UssdModalState
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.OperatorBadge
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceContainerLow
import com.example.ui.theme.SurfaceDeep
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UfoneAccent

private val inCallDtmfRows = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf("*", "0", "#")
)

@Composable
fun InCallScreen(
    callState: RealCallUiState,
    resolvedContactName: String?,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleHold: () -> Unit,
    onToggleKeypad: () -> Unit,
    onDtmfPress: (String) -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val carrier = callState.detectedOperator?.carrier ?: PakCarrier.UNKNOWN
    val displayTitle = resolvedContactName ?: callState.callerName
        ?: PakOperatorDetector.formatForDisplay(callState.phoneNumber)

    val infiniteTransition = rememberInfiniteTransition(label = "callPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val statusText = when (callState.phase) {
        RealCallPhase.DIALING -> stringResource(R.string.call_status_dialing)
        RealCallPhase.CONNECTING -> stringResource(R.string.call_status_connecting)
        RealCallPhase.RINGING_INCOMING -> stringResource(R.string.call_status_incoming)
        RealCallPhase.RINGING_OUTGOING -> stringResource(R.string.call_status_ringing)
        RealCallPhase.ACTIVE -> formatCallDuration(callState.elapsedSeconds)
        RealCallPhase.HOLDING -> stringResource(R.string.call_status_hold)
        RealCallPhase.DISCONNECTED -> stringResource(R.string.call_status_ended)
    }

    val isRinging = callState.phase == RealCallPhase.DIALING ||
        callState.phase == RealCallPhase.CONNECTING ||
        callState.phase == RealCallPhase.RINGING_INCOMING ||
        callState.phase == RealCallPhase.RINGING_OUTGOING

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        SurfaceContainerLow,
                        SurfaceDeep,
                        Color(0xFF0A140F)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Carrier Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (callState.detectedOperator != null) {
                    OperatorBadge(detected = callState.detectedOperator, compact = false)
                } else {
                    Surface(
                        color = NeonGreenContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonGreen,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Center Caller Identity & Animated Pulse Avatar
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(vertical = 12.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isRinging) {
                        Box(
                            modifier = Modifier
                                .size(132.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(NeonGreen.copy(alpha = 0.14f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .clip(CircleShape)
                            .background(carrier.containerColor.copy(alpha = 0.45f))
                            .border(2.dp, NeonGreen.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        InitialsAvatar(
                            name = displayTitle,
                            accentColor = carrier.accentColor,
                            containerColor = carrier.containerColor,
                            size = 94.dp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 26.sp
                    ),
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("incall_caller_name")
                )

                if (resolvedContactName != null || callState.callerName != null) {
                    Text(
                        text = PakOperatorDetector.formatForDisplay(callState.phoneNumber),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                }

                Surface(
                    color = when (callState.phase) {
                        RealCallPhase.ACTIVE -> NeonGreenContainer
                        RealCallPhase.HOLDING -> UfoneAccent.copy(alpha = 0.18f)
                        else -> SurfaceContainer
                    },
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = when (callState.phase) {
                            RealCallPhase.HOLDING -> UfoneAccent
                            RealCallPhase.ACTIVE -> NeonGreen
                            RealCallPhase.DISCONNECTED -> EmergencyRed
                            else -> TextPrimary
                        },
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("incall_status_text")
                    )
                }

                if (callState.dtmfHistory.isNotEmpty()) {
                    Text(
                        text = "DTMF: ${callState.dtmfHistory}",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonGreen
                    )
                }
            }

            // Bottom Controls Area
            if (callState.phase == RealCallPhase.RINGING_INCOMING) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onReject()
                                }
                                .testTag("incall_decline_button"),
                            color = EmergencyRed,
                            shape = CircleShape,
                            shadowElevation = 8.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CallEnd,
                                    contentDescription = stringResource(R.string.call_action_decline),
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.call_action_decline),
                            style = MaterialTheme.typography.labelLarge,
                            color = EmergencyRed
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onAnswer()
                                }
                                .testTag("incall_answer_button"),
                            color = NeonGreen,
                            shape = CircleShape,
                            shadowElevation = 8.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = stringResource(R.string.call_action_answer),
                                    tint = OnNeonGreen,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.call_action_answer),
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonGreen
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    AnimatedVisibility(
                        visible = callState.isKeypadExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, OutlineSubtle, RoundedCornerShape(24.dp)),
                            color = SurfaceContainer,
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                inCallDtmfRows.forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        row.forEach { digit ->
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onDtmfPress(digit)
                                                    },
                                                color = SurfaceContainerHigh,
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = digit,
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontFamily = PoppinsFontFamily,
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = TextPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        InCallActionButton(
                            icon = if (callState.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            label = stringResource(R.string.call_action_mute),
                            active = callState.isMuted,
                            onClick = onToggleMute,
                            testTag = "incall_mute_button"
                        )
                        InCallActionButton(
                            icon = Icons.Rounded.Dialpad,
                            label = stringResource(R.string.call_action_keypad),
                            active = callState.isKeypadExpanded,
                            onClick = onToggleKeypad,
                            testTag = "incall_keypad_button"
                        )
                        InCallActionButton(
                            icon = Icons.Rounded.VolumeUp,
                            label = stringResource(R.string.call_action_speaker),
                            active = callState.isSpeakerOn,
                            onClick = onToggleSpeaker,
                            testTag = "incall_speaker_button"
                        )
                        InCallActionButton(
                            icon = if (callState.phase == RealCallPhase.HOLDING) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            label = stringResource(R.string.call_action_hold),
                            active = callState.phase == RealCallPhase.HOLDING,
                            onClick = onToggleHold,
                            testTag = "incall_hold_button"
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onEndCall()
                            }
                            .testTag("incall_end_button"),
                        color = EmergencyRed,
                        shape = CircleShape,
                        shadowElevation = 8.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = stringResource(R.string.call_action_end),
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InCallActionButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .clickable { onClick() }
                .border(
                    width = 1.dp,
                    color = if (active) NeonGreen else OutlineSubtle,
                    shape = CircleShape
                )
                .testTag(testTag),
            color = if (active) NeonGreen else SurfaceContainer,
            shape = CircleShape
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) OnNeonGreen else TextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) NeonGreen else TextSecondary
        )
    }
}

@Composable
fun UssdResponseDialog(
    modalState: UssdModalState,
    onDismiss: () -> Unit,
    onOpenSystemDialer: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceContainer,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.ussd_dialog_title),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${modalState.carrierLabel} • ${modalState.code}",
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonGreen
                )
            }
        },
        text = {
            if (modalState.isLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(
                        color = NeonGreen,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp
                    )
                    Text(
                        text = stringResource(R.string.ussd_running),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            } else {
                Text(
                    text = modalState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenSystemDialer,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonGreen,
                    contentColor = OnNeonGreen
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.testTag("ussd_dialog_open_dialer")
            ) {
                Text(stringResource(R.string.ussd_open_phone_dialer))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("ussd_dialog_close")
            ) {
                Text(stringResource(R.string.close), color = TextMuted)
            }
        }
    )
}

private fun formatCallDuration(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}
