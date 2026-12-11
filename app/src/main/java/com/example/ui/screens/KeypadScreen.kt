package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.data.ContactItem
import com.example.domain.PakCarrier
import com.example.ui.DialerUiState
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.OperatorBadge
import com.example.ui.components.ThemeTogglePill
import com.example.ui.theme.LocalPakDialExtras
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.themedColors

private data class KeypadKey(
    val digit: String,
    val letters: String
)

private val keypadRows = listOf(
    listOf(KeypadKey("1", "∞"), KeypadKey("2", "ABC"), KeypadKey("3", "DEF")),
    listOf(KeypadKey("4", "GHI"), KeypadKey("5", "JKL"), KeypadKey("6", "MNO")),
    listOf(KeypadKey("7", "PQRS"), KeypadKey("8", "TUV"), KeypadKey("9", "WXYZ")),
    listOf(KeypadKey("*", "USSD"), KeypadKey("0", "+"), KeypadKey("#", "RUN"))
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeypadScreen(
    state: DialerUiState,
    onKeyPress: (String) -> Unit,
    onZeroLongPress: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onTogglePlus92: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleTheme: () -> Unit,
    onDialCurrent: () -> Unit,
    onSelectContact: (ContactItem) -> Unit,
    onDialContact: (ContactItem) -> Unit,
    onCopyNumber: (String) -> Unit,
    onSaveToContacts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalPakDialExtras.current
    val isUssd = state.dialedDigits.startsWith("*") || state.dialedDigits.contains("#")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Header Bar with Day/Dark Toggle, +92 PK, and Sound Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(cs.primary)
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ThemeTogglePill(
                    isDarkTheme = state.isDarkTheme,
                    onToggle = onToggleTheme
                )

                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePlus92()
                        }
                        .border(
                            width = 1.dp,
                            color = if (state.usePlus92Format) cs.primary else cs.outlineVariant,
                            shape = RoundedCornerShape(50)
                        )
                        .testTag("toggle_plus92_button"),
                    color = if (state.usePlus92Format) cs.primaryContainer else cs.surfaceContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "+92 PK",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (state.usePlus92Format) cs.primary else cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }

                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("toggle_dtmf_sound_button")
                ) {
                    Icon(
                        imageVector = if (state.dtmfSoundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = stringResource(R.string.action_dtmf_sound),
                        tint = if (state.dtmfSoundEnabled) cs.primary else extras.textMuted
                    )
                }
            }
        }

        // Display Card & Real-Time Operator Auto-Detection Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val detectedColors = state.detectedOperator?.carrier?.themedColors()
            val glowColor = detectedColors?.accent ?: cs.primary

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = if (state.detectedOperator != null) {
                            glowColor.copy(alpha = if (extras.isDark) 0.35f else 0.25f)
                        } else {
                            cs.outlineVariant
                        },
                        shape = RoundedCornerShape(26.dp)
                    ),
                color = cs.surfaceContainerLow,
                shape = RoundedCornerShape(26.dp),
                shadowElevation = if (extras.isDark) 0.dp else 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    glowColor.copy(
                                        alpha = when {
                                            state.dialedDigits.isEmpty() -> if (extras.isDark) 0.05f else 0.04f
                                            extras.isDark -> 0.14f
                                            else -> 0.09f
                                        }
                                    ),
                                    cs.surfaceContainerLow
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Operator Badge
                    Box(
                        modifier = Modifier.height(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = state.detectedOperator,
                            transitionSpec = {
                                (fadeIn() + scaleIn(initialScale = 0.92f)) togetherWith
                                    (fadeOut() + scaleOut(targetScale = 0.92f))
                            },
                            label = "operatorBadgeAnim"
                        ) { detected ->
                            if (detected != null) {
                                OperatorBadge(
                                    detected = detected,
                                    modifier = Modifier.testTag("operator_detection_badge")
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.dial_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extras.textMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Number Readout
                    val displayStr = state.formattedDisplay
                    val fontSize = when {
                        displayStr.length <= 11 -> 34.sp
                        displayStr.length <= 15 -> 28.sp
                        else -> 22.sp
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (displayStr.isEmpty()) {
                            Text(
                                text = "0300 0000000",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 30.sp,
                                    color = extras.textMuted.copy(alpha = 0.35f)
                                ),
                                maxLines = 1
                            )
                        } else {
                            Text(
                                text = displayStr,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = fontSize,
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSurface,
                                    letterSpacing = 1.sp
                                ),
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 6.dp)
                                    .testTag("dialer_number_display")
                            )
                        }
                    }

                    // Quick Carrier Prefix Pills when empty
                    AnimatedVisibility(visible = state.dialedDigits.isEmpty()) {
                        val quickPrefixes = listOf(
                            Triple("Jazz", "0300", PakCarrier.JAZZ),
                            Triple("Telenor", "0345", PakCarrier.TELENOR),
                            Triple("Zong", "0312", PakCarrier.ZONG),
                            Triple("Ufone", "0333", PakCarrier.UFONE),
                            Triple("PTCL", "042", PakCarrier.PTCL)
                        )
                        LazyRow(
                            modifier = Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            items(quickPrefixes, key = { it.first }) { (name, prefix, carrier) ->
                                val carrierColors = carrier.themedColors()
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            prefix.forEach { ch -> onKeyPress(ch.toString()) }
                                        }
                                        .border(
                                            1.dp,
                                            carrierColors.accent.copy(alpha = 0.35f),
                                            RoundedCornerShape(50)
                                        )
                                        .testTag("quick_prefix_${name.lowercase()}"),
                                    color = carrierColors.container,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "$name $prefix",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = carrierColors.accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Quick Actions when digits entered (Save Contact / Copy)
                    AnimatedVisibility(visible = state.dialedDigits.isNotEmpty()) {
                        Row(
                            modifier = Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isUssd && state.dialedDigits.length >= 4) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onSaveToContacts() }
                                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(50))
                                        .testTag("quick_save_contact_chip"),
                                    color = cs.surfaceContainerHigh,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PersonAdd,
                                            contentDescription = stringResource(R.string.action_save_contact),
                                            tint = cs.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.action_save_contact),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = cs.onSurface
                                        )
                                    }
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onCopyNumber(state.dialedDigits) }
                                    .border(1.dp, cs.outlineVariant, RoundedCornerShape(50))
                                    .testTag("quick_copy_number_chip"),
                                color = cs.surfaceContainerHigh,
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Copy",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // T9 Smart Contact Matches Strip
            AnimatedVisibility(visible = state.t9Matches.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(state.t9Matches, key = { it.id }) { contact ->
                        val carrierColors = (contact.detectedOperator?.carrier ?: PakCarrier.UNKNOWN).themedColors()
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectContact(contact) }
                                .border(1.dp, cs.outlineVariant, RoundedCornerShape(16.dp))
                                .testTag("t9_match_${contact.id}"),
                            color = cs.surfaceContainerLow,
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = if (extras.isDark) 0.dp else 1.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                InitialsAvatar(
                                    name = contact.name,
                                    accentColor = carrierColors.accent,
                                    containerColor = carrierColors.container,
                                    size = 32.dp
                                )
                                Column(modifier = Modifier.width(105.dp)) {
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = contact.phoneNumber,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onDialContact(contact) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = "Call ${contact.name}",
                                        tint = cs.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // T9 Keypad Grid + Primary Action Row
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            keypadRows.forEach { rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowKeys.forEach { key ->
                        DialerKeyButton(
                            key = key,
                            isDark = extras.isDark,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onKeyPress(key.digit)
                            },
                            onLongClick = if (key.digit == "0") {
                                {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onZeroLongPress()
                                }
                            } else null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("keypad_key_${if (key.digit == "*") "star" else if (key.digit == "#") "hash" else key.digit}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Bottom Dial & Backspace Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.dialedDigits.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onClearAll()
                                }
                                .border(1.dp, cs.outlineVariant, CircleShape)
                                .testTag("keypad_clear_button"),
                            color = cs.surfaceContainer,
                            shape = CircleShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "CLR",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Primary Emerald Call / Run USSD Pill
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDialCurrent()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary
                    ),
                    shape = RoundedCornerShape(30.dp),
                    contentPadding = PaddingValues(horizontal = 30.dp, vertical = 14.dp),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = if (extras.isDark) 4.dp else 6.dp
                    ),
                    modifier = Modifier
                        .height(58.dp)
                        .testTag("dial_call_button")
                ) {
                    Icon(
                        imageVector = if (isUssd) Icons.Rounded.PlayArrow else Icons.Rounded.Call,
                        contentDescription = stringResource(if (isUssd) R.string.action_dial_ussd else R.string.action_call),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(if (isUssd) R.string.action_dial_ussd else R.string.action_call),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimary
                        )
                    )
                }

                // Backspace Button (Tap = delete 1, Long Press = clear all)
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .combinedClickable(
                            enabled = state.dialedDigits.isNotEmpty(),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onBackspace()
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onClearAll()
                            }
                        )
                        .testTag("keypad_backspace_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = stringResource(R.string.action_backspace),
                        tint = if (state.dialedDigits.isNotEmpty()) cs.onSurface else extras.textMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DialerKeyButton(
    key: KeypadKey,
    isDark: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(22.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .border(
                width = 1.dp,
                color = cs.outlineVariant,
                shape = RoundedCornerShape(22.dp)
            ),
        color = if (isDark) cs.surfaceContainer else cs.surfaceContainerLow,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = if (isDark) 0.dp else 1.5.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = key.digit,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 24.sp,
                    color = if (key.digit == "*" || key.digit == "#") cs.primary else cs.onSurface
                )
            )
            Text(
                text = key.letters,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 1.1.sp,
                    color = if (key.digit == "0") cs.primary else cs.onSurfaceVariant
                )
            )
        }
    }
}
