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
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.EmergencyRedBg
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceDeep
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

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
    onSelectCarrier: (PakCarrier?) -> Unit,
    onCustomUssdChange: (String) -> Unit,
    onDialCustomUssd: () -> Unit,
    onDialNumber: (number: String, title: String) -> Unit,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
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
            .background(SurfaceDeep)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Screen Header
        item(key = "hub_header") {
            Text(
                text = stringResource(R.string.ussd_hub_title),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        }

        // Quick Emergency Hub Header
        item(key = "emergency_header") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, EmergencyRed.copy(alpha = 0.35f), RoundedCornerShape(22.dp)),
                color = EmergencyRedBg.copy(alpha = 0.55f),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Emergency,
                            contentDescription = null,
                            tint = EmergencyRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.emergency_section_title),
                            style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.emergency_section_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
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
            Text(
                text = stringResource(R.string.ussd_section_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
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
                            color = TextMuted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceContainer,
                        unfocusedContainerColor = SurfaceContainer,
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = OutlineSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = NeonGreen
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_ussd_input")
                )

                Button(
                    onClick = onDialCustomUssd,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonGreen,
                        contentColor = OnNeonGreen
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
                    val accent = carrier?.accentColor ?: NeonGreen
                    val bg = carrier?.containerColor ?: NeonGreenContainer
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
                            containerColor = SurfaceContainer,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = OutlineSubtle,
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
                onDial = { onDialNumber(shortcut.code, "${shortcut.carrier.shortName} ${shortcut.title}") },
                onCopy = { onCopyCode(shortcut.code) }
            )
        }
    }
}

@Composable
private fun EmergencyCard(
    service: EmergencyService,
    onDial: () -> Unit,
    modifier: Modifier = Modifier
) {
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
            .border(1.dp, EmergencyRed.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .testTag("emergency_card_${service.id}"),
        color = SurfaceContainer,
        shape = RoundedCornerShape(20.dp)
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
                        .background(EmergencyRedBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = EmergencyRed,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Surface(
                    color = EmergencyRed,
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
                            tint = TextPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = service.number,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextPrimary
                        )
                    }
                }
            }

            Column {
                Text(
                    text = service.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = service.category,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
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
    onDial: () -> Unit,
    onCopy: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onDial() }
            .border(1.dp, OutlineSubtle, RoundedCornerShape(20.dp))
            .testTag("ussd_card_${shortcut.id}"),
        color = SurfaceContainer,
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = shortcut.carrier.containerColor,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.border(
                    1.dp,
                    shortcut.carrier.accentColor.copy(alpha = 0.4f),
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
                        color = shortcut.carrier.accentColor
                    )
                    Text(
                        text = shortcut.code,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shortcut.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = shortcut.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onCopy,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy ${shortcut.code}",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Surface(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable { onDial() },
                color = NeonGreenContainer,
                shape = CircleShape
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Dial ${shortcut.code}",
                        tint = NeonGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
