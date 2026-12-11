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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ContactItem
import com.example.domain.PakCarrier
import com.example.domain.PakOperatorDetector
import com.example.ui.components.AddContactDialog
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.OperatorBadge
import com.example.ui.components.ThemeTogglePill
import com.example.ui.theme.LocalPakDialExtras
import com.example.ui.theme.themedColors

@Composable
fun ContactsScreen(
    contacts: List<ContactItem>,
    searchQuery: String,
    hasContactsPermission: Boolean,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSearchChange: (String) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onAddContact: (name: String, phone: String) -> Unit,
    onDialContact: (ContactItem) -> Unit,
    onMessageContact: (ContactItem) -> Unit,
    onToggleFavorite: (ContactItem) -> Unit,
    onDeleteLocalContact: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalPakDialExtras.current
    var showAddDialog by remember { mutableStateOf(false) }

    val favorites = remember(contacts) { contacts.filter { it.isFavorite } }
    val grouped = remember(contacts) {
        contacts.groupBy { contact ->
            val first = contact.name.trim().firstOrNull()?.uppercaseChar() ?: '#'
            if (first.isLetter()) first.toString() else "#"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .padding(horizontal = 16.dp)
    ) {
        // Header with Day/Dark Toggle + Add Contact Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.contacts_title),
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeTogglePill(
                    isDarkTheme = isDarkTheme,
                    onToggle = onToggleTheme
                )

                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary
                    ),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("add_contact_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.contacts_add_button),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // Real-time Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.contacts_search_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = extras.textMuted
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = cs.primary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = cs.onSurfaceVariant
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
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
                .fillMaxWidth()
                .testTag("contacts_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Device Contacts Sync Banner if permission not yet granted
        if (!hasContactsPermission) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .border(1.dp, cs.primary.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
                color = cs.surfaceContainerLow,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = if (isDarkTheme) 0.dp else 1.5.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(cs.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.contacts_sync_banner_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface
                        )
                        Text(
                            text = stringResource(R.string.contacts_sync_banner_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onRequestContactsPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primaryContainer,
                            contentColor = if (isDarkTheme) cs.primary else cs.onPrimaryContainer
                        ),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("sync_device_contacts_button")
                    ) {
                        Text(
                            text = stringResource(R.string.contacts_sync_button),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }

        if (contacts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            imageVector = Icons.Rounded.Contacts,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.contacts_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.contacts_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (favorites.isNotEmpty() && searchQuery.isBlank()) {
                    item(key = "favorites_header") {
                        Text(
                            text = "Favorites",
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.primary,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 8.dp)
                        ) {
                            items(favorites, key = { "fav_${it.id}" }) { fav ->
                                val carrierColors = (fav.detectedOperator?.carrier ?: PakCarrier.UNKNOWN).themedColors()
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onDialContact(fav) }
                                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(18.dp)),
                                    color = cs.surfaceContainerLow,
                                    shape = RoundedCornerShape(18.dp),
                                    shadowElevation = if (isDarkTheme) 0.dp else 1.dp
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .width(96.dp)
                                            .padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        InitialsAvatar(
                                            name = fav.name,
                                            accentColor = carrierColors.accent,
                                            containerColor = carrierColors.container,
                                            size = 44.dp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = fav.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                grouped.forEach { (letter, sectionItems) ->
                    item(key = "header_$letter") {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = cs.primary
                            ),
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
                        )
                    }

                    items(sectionItems, key = { it.id }) { contact ->
                        ContactRow(
                            contact = contact,
                            isDarkTheme = isDarkTheme,
                            onDial = { onDialContact(contact) },
                            onMessage = { onMessageContact(contact) },
                            onToggleFavorite = { onToggleFavorite(contact) },
                            onDeleteLocal = {
                                contact.localDbId?.let { onDeleteLocalContact(it) }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddContactDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, phone ->
                onAddContact(name, phone)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun ContactRow(
    contact: ContactItem,
    isDarkTheme: Boolean,
    onDial: () -> Unit,
    onMessage: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDeleteLocal: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalPakDialExtras.current
    val carrierColors = (contact.detectedOperator?.carrier ?: PakCarrier.UNKNOWN).themedColors()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onDial() }
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("contact_row_${contact.id}"),
        color = cs.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = if (isDarkTheme) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialsAvatar(
                name = contact.name,
                accentColor = carrierColors.accent,
                containerColor = carrierColors.container,
                size = 46.dp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = PakOperatorDetector.formatForDisplay(contact.phoneNumber),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    contact.detectedOperator?.let { op ->
                        if (op.carrier != PakCarrier.UNKNOWN) {
                            OperatorBadge(detected = op, compact = true)
                        }
                    }
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (contact.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = "Favorite",
                    tint = if (contact.isFavorite) extras.favoriteStar else extras.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onMessage,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Message,
                    contentDescription = "Message ${contact.name}",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (contact.localDbId != null && !contact.isFromDevice) {
                IconButton(
                    onClick = onDeleteLocal,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete contact",
                        tint = extras.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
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
                        contentDescription = "Call ${contact.name}",
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
