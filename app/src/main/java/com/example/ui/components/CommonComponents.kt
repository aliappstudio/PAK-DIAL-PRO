package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.DetectedOperator
import com.example.domain.PakCarrier
import com.example.domain.PakOperatorDetector
import com.example.ui.theme.themedColors

@Composable
fun ThemeTogglePill(
    isDarkTheme: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            }
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(50))
            .testTag("theme_toggle_button"),
        color = cs.surfaceContainer,
        shape = RoundedCornerShape(50),
        shadowElevation = if (isDarkTheme) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AnimatedContent(
                targetState = isDarkTheme,
                transitionSpec = {
                    (fadeIn() + scaleIn(initialScale = 0.85f)) togetherWith
                        (fadeOut() + scaleOut(targetScale = 0.85f))
                },
                label = "themeIcon"
            ) { dark ->
                Icon(
                    imageVector = if (dark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                    contentDescription = stringResource(
                        if (dark) R.string.action_switch_to_day else R.string.action_switch_to_dark
                    ),
                    tint = cs.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = stringResource(if (isDarkTheme) R.string.theme_dark else R.string.theme_day),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onSurface
            )
        }
    }
}

@Composable
fun OperatorBadge(
    detected: DetectedOperator,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = detected.carrier.themedColors()
    val cs = MaterialTheme.colorScheme
    val icon = when (detected.carrier) {
        PakCarrier.EMERGENCY -> Icons.Rounded.Emergency
        PakCarrier.USSD -> Icons.Rounded.Code
        PakCarrier.PTCL -> Icons.Rounded.Router
        PakCarrier.UNKNOWN -> Icons.Rounded.Public
        else -> Icons.Rounded.CellTower
    }

    Surface(
        modifier = modifier.border(
            width = 1.dp,
            color = colors.accent.copy(alpha = 0.38f),
            shape = RoundedCornerShape(50)
        ),
        color = colors.container,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 14.dp,
                vertical = if (compact) 4.dp else 7.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
            )
            Text(
                text = detected.title,
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
                color = colors.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!compact && detected.subtitle.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.6f))
                )
                Text(
                    text = detected.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurface.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun InitialsAvatar(
    name: String,
    accentColor: Color,
    containerColor: Color,
    size: Dp = 46.dp
) {
    val initials = remember(name) {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
        }
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, accentColor.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = (size.value * 0.34f).sp
            ),
            color = accentColor
        )
    }
}

@Composable
fun AddContactDialog(
    initialPhone: String = "",
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(initialPhone) }
    val detected = remember(phone) { PakOperatorDetector.detect(phone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerLow,
        titleContentColor = cs.onSurface,
        textContentColor = cs.onSurfaceVariant,
        icon = {
            Icon(
                imageVector = Icons.Rounded.PersonAdd,
                contentDescription = null,
                tint = cs.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.add_contact_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.add_contact_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = cs.outline,
                        focusedLabelColor = cs.primary,
                        unfocusedLabelColor = cs.onSurfaceVariant,
                        focusedTextColor = cs.onSurface,
                        unfocusedTextColor = cs.onSurface,
                        cursorColor = cs.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_contact_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(stringResource(R.string.add_contact_phone)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = cs.outline,
                        focusedLabelColor = cs.primary,
                        unfocusedLabelColor = cs.onSurfaceVariant,
                        focusedTextColor = cs.onSurface,
                        unfocusedTextColor = cs.onSurface,
                        cursorColor = cs.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_contact_phone_input")
                )

                if (detected != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    OperatorBadge(detected = detected, compact = false)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone) },
                enabled = name.isNotBlank() && PakOperatorDetector.stripFormatting(phone).isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary,
                    disabledContainerColor = cs.surfaceContainerHigh,
                    disabledContentColor = cs.onSurfaceVariant
                ),
                modifier = Modifier.testTag("dialog_save_contact_button")
            ) {
                Text(stringResource(R.string.add_contact_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = cs.onSurfaceVariant)
            }
        }
    )
}
