package com.example.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CallDirection
import com.example.data.local.CallLogEntity
import com.example.domain.PakCarrier
import com.example.domain.PakOperatorDetector
import com.example.ui.CallLogFilter
import com.example.ui.components.OperatorBadge
import com.example.ui.components.ThemeTogglePill
import com.example.ui.theme.LocalPakDialExtras

@Composable
fun RecentsScreen(
    logs: List<CallLogEntity>,
    activeFilter: CallLogFilter,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSelectFilter: (CallLogFilter) -> Unit,
    onDialLog: (CallLogEntity) -> Unit,
    onEditInKeypad: (String) -> Unit,
    onDeleteLog: (Long) -> Unit,
    onClearAllLogs: () -> Unit,
    onGoToKeypad: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalPakDialExtras.current
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .padding(horizontal = 16.dp)
    ) {
        // Header with Day/Dark Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.recents_title),
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (logs.isNotEmpty()) {
                    TextButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("clear_call_logs_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = extras.emergencyAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.recents_clear_all),
                            style = MaterialTheme.typography.labelLarge,
                            color = extras.emergencyAccent
                        )
                    }
                }

                ThemeTogglePill(
                    isDarkTheme = isDarkTheme,
                    onToggle = onToggleTheme
                )
            }
        }

        // Category Filter Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            items(CallLogFilter.entries) { filter ->
                val selected = filter == activeFilter
                FilterChip(
                    selected = selected,
                    onClick = { onSelectFilter(filter) },
                    label = {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = cs.primaryContainer,
                        selectedLabelColor = if (isDarkTheme) cs.primary else cs.onPrimaryContainer,
                        containerColor = cs.surfaceContainerLow,
                        labelColor = cs.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = cs.outlineVariant,
                        selectedBorderColor = cs.primary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.testTag("recents_filter_${filter.name.lowercase()}")
                )
            }
        }

        if (logs.isNotEmpty()) {
            val outgoingCount = remember(logs) { logs.count { it.callDirection == CallDirection.OUTGOING } }
            val missedCount = remember(logs) { logs.count { it.callDirection == CallDirection.MISSED } }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = cs.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = if (isDarkTheme) 0.dp else 1.dp,
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Shown", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        Text("${logs.size}", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                    }
                }
                Surface(
                    color = cs.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = if (isDarkTheme) 0.dp else 1.dp,
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, extras.outgoingCall.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Dialed", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        Text("$outgoingCount", style = MaterialTheme.typography.titleSmall, color = extras.outgoingCall)
                    }
                }
                Surface(
                    color = cs.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = if (isDarkTheme) 0.dp else 1.dp,
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, extras.missedCall.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Missed", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        Text("$missedCount", style = MaterialTheme.typography.titleSmall, color = extras.missedCall)
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(cs.primaryContainer)
                            .border(1.dp, cs.primary.copy(alpha = 0.25f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.recents_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.recents_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onGoToKeypad,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary
                        ),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                        modifier = Modifier.testTag("recents_open_keypad_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dialpad,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Open Dialer",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(logs, key = { it.id }) { entry ->
                    CallLogRow(
                        entry = entry,
                        isDarkTheme = isDarkTheme,
                        onDial = { onDialLog(entry) },
                        onEditInKeypad = { onEditInKeypad(entry.phoneNumber) },
                        onDelete = { onDeleteLog(entry.id) }
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = cs.surfaceContainerLow,
            titleContentColor = cs.onSurface,
            textContentColor = cs.onSurfaceVariant,
            title = { Text(stringResource(R.string.confirm_clear_history_title)) },
            text = { Text(stringResource(R.string.confirm_clear_history_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearAllLogs()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.error,
                        contentColor = cs.onError
                    )
                ) {
                    Text(stringResource(R.string.confirm_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.cancel), color = cs.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun CallLogRow(
    entry: CallLogEntity,
    isDarkTheme: Boolean,
    onDial: () -> Unit,
    onEditInKeypad: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalPakDialExtras.current
    val detected = remember(entry.phoneNumber) { PakOperatorDetector.detect(entry.phoneNumber) }
    val directionIcon = when (entry.callDirection) {
        CallDirection.MISSED -> Icons.AutoMirrored.Rounded.CallMissed
        CallDirection.INCOMING -> Icons.AutoMirrored.Rounded.CallReceived
        CallDirection.OUTGOING -> Icons.AutoMirrored.Rounded.CallMade
    }
    val directionColor = when (entry.callDirection) {
        CallDirection.MISSED -> extras.missedCall
        CallDirection.INCOMING -> extras.incomingCall
        CallDirection.OUTGOING -> extras.outgoingCall
    }
    val relativeTime = remember(entry.timestampMillis) {
        DateUtils.getRelativeTimeSpanString(
            entry.timestampMillis,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS
        ).toString()
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onDial() }
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("call_log_item_${entry.id}"),
        color = cs.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = if (isDarkTheme) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(directionColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = directionIcon,
                    contentDescription = entry.callDirection.name,
                    tint = directionColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.contactName ?: PakOperatorDetector.formatForDisplay(entry.phoneNumber),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = if (entry.callDirection == CallDirection.MISSED) extras.missedCall else cs.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (entry.contactName != null) {
                        Text(
                            text = PakOperatorDetector.formatForDisplay(entry.phoneNumber),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (detected != null && detected.carrier != PakCarrier.UNKNOWN) {
                        OperatorBadge(detected = detected, compact = true)
                    }
                    Text(
                        text = relativeTime,
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.textMuted,
                        maxLines = 1
                    )
                }
            }

            IconButton(
                onClick = onEditInKeypad,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Dialpad,
                    contentDescription = "Edit in Keypad",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete log",
                    tint = extras.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            Surface(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { onDial() },
                color = cs.primaryContainer,
                shape = CircleShape
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Dial ${entry.phoneNumber}",
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
