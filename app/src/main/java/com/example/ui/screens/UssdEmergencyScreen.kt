package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.EmergencyService
import com.example.domain.PakCarrier
import com.example.domain.PakServiceCatalog
import com.example.domain.UssdShortcut
import com.example.ui.components.ThemeTogglePill
import com.example.ui.theme.LocalPakDialExtras
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.themedColors

private val ussdFilterCarriers = listOf(
    null,
    PakCarrier.JAZZ,
    PakCarrier.TELENOR,
    PakCarrier.ZONG,
    PakCarrier.UFONE,
    PakCarrier.SCOM,
    PakCarrier.PTCL
)

@Composable
fun UssdEmergencyScreen(
    selectedCarrier: PakCarrier?,
    customUssdInput: String,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSelectCarrier: (PakCarrier?) -> Unit,
    onCustomUssdChange: (String) -> Unit,
    onDialCustomUssd: () -> Unit,
    onDialNumber: (number: String, title: String) -> Unit,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalPakDialExtras.current
    val filteredUssd = remember(selectedCarrier) {
        if (selectedCarrier == null) {
            PakServiceCatalog.ussdShortcuts
        } else {
            PakServiceCatalog.ussdShortcuts.filter { it.carrier == selectedCarrier }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Screen Header with Day/Dark Toggle
        item(key = "hub_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.ussd_hub_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                ThemeTogglePill(
                    isDarkTheme = isDarkTheme,
                    onToggle = onToggleTheme
                )
            }
        }

        // Quick Emergency Hub Header
        item(key = "emergency_header") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, extras.emergencyAccent.copy(alpha = 0.35f), RoundedCornerShape(22.dp)),
                color = extras.emergencyContainer,
                shape = RoundedCornerShape(22.dp),
                shadowElevation = if (isDarkTheme) 0.dp else 1.dp
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Emergency,
                            contentDescription = null,
                            tint = extras.emergencyAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.emergency_section_title),
                            style = MaterialTheme.typography.titleMedium.copy(color = cs.onSurface)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.emergency_section_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }

        // Emergency Grid Rows (2 per row)
        val emergencyPairs = PakServiceCatalog.emergencyServices.chunked(2)
        items(emergencyPairs, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { service ->
                    EmergencyCard(
                        service = service,
                        isDarkTheme = isDarkTheme,
                        onDial = { onDialNumber(service.number, service.title) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // USSD Section Header & Custom Runner
        item(key = "ussd_header") {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.ussd_section_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onSurface
                )
                Surface(
                    color = cs.primaryContainer,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.dp, cs.primary.copy(alpha = 0.35f), RoundedCornerShape(50))
                ) {
                    Text(
                        text = "tel: %23",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isDarkTheme) cs.primary else cs.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            // Custom USSD Runner Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customUssdInput,
                    onValueChange = onCustomUssdChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.ussd_custom_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = extras.textMuted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = cs.surfaceContainerLow,
                        unfocusedContainerColor = cs.surfaceContainerLow,
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = cs.outlineVariant,
                        focusedTextColor = cs.onSurface,
                        unfocusedTextColor = cs.onSurface,
                        cursorColor = cs.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_ussd_input")
                )

                Button(
                    onClick = onDialCustomUssd,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("custom_ussd_dial_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.ussd_run_button),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // Operator Filter Chips
        item(key = "ussd_chips") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ussdFilterCarriers) { carrier ->
                    val selected = carrier == selectedCarrier
                    val carrierColors = carrier?.themedColors()
                    val accent = carrierColors?.accent ?: if (isDarkTheme) cs.primary else cs.onPrimaryContainer
                    val bg = carrierColors?.container ?: cs.primaryContainer
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCarrier(carrier) },
                        label = {
                            Text(
                                text = carrier?.shortName ?: "All Networks",
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = bg,
                            selectedLabelColor = accent,
                            containerColor = cs.surfaceContainerLow,
                            labelColor = cs.onSurfaceVariant
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = cs.outlineVariant,
                            selectedBorderColor = accent.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.testTag("ussd_filter_${carrier?.name?.lowercase() ?: "all"}")
                    )
                }
            }
        }

        // USSD Shortcut Cards
        items(filteredUssd, key = { it.id }) { shortcut ->
            UssdShortcutCard(
                shortcut = shortcut,
                isDarkTheme = isDarkTheme,
                onDial = { onDialNumber(shortcut.code, "${shortcut.carrier.shortName} ${shortcut.title}") },
                onCopy = { onCopyCode(shortcut.code) }
            )
        }
    }
}

@Composable
private fun EmergencyCard(
    service: EmergencyService,
    isDarkTheme: Boolean,
    onDial: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalPakDialExtras.current
    val icon = when (service.id) {
        "police" -> Icons.Rounded.LocalPolice
        "rescue1122", "edhi" -> Icons.Rounded.LocalHospital
        "motorway" -> Icons.Rounded.Traffic
        "fire" -> Icons.Rounded.LocalFireDepartment
        "cyber" -> Icons.Rounded.Security
        else -> Icons.Rounded.Shield
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onDial() }
            .border(1.dp, extras.emergencyAccent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .testTag("emergency_card_${service.id}"),
        color = cs.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = if (isDarkTheme) 0.dp else 1.5.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(extras.emergencyContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = extras.emergencyAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Surface(
                    color = extras.emergencyAccent,
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = null,
                            tint = cs.onError,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = service.number,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = cs.onError
                        )
                    }
                }
            }

            Column {
                Text(
                    text = service.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = service.category,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun UssdShortcutCard(
    shortcut: UssdShortcut,
    isDarkTheme: Boolean,
    onDial: () -> Unit,
    onCopy: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val carrierColors = shortcut.carrier.themedColors()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onDial() }
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("ussd_card_${shortcut.id}"),
        color = cs.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = if (isDarkTheme) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = carrierColors.container,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.border(
                    1.dp,
                    carrierColors.accent.copy(alpha = 0.4f),
                    RoundedCornerShape(14.dp)
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = shortcut.carrier.shortName,
                        style = MaterialTheme.typography.labelSmall,
                        color = carrierColors.accent
                    )
                    Text(
                        text = shortcut.code,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = cs.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shortcut.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = shortcut.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onCopy,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy ${shortcut.code}",
                    tint = cs.onSurfaceVariant,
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
                        contentDescription = "Dial ${shortcut.code}",
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
