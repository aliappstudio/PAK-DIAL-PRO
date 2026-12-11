package com.example.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.KeypadScreen
import com.example.ui.screens.RecentsScreen
import com.example.ui.screens.UssdEmergencyScreen
import com.example.ui.theme.LocalPakDialExtras
import kotlinx.coroutines.launch

private data class NavTabMeta(
    val tab: DialerTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navTabs = listOf(
    NavTabMeta(
        tab = DialerTab.KEYPAD,
        labelRes = R.string.nav_keypad,
        selectedIcon = Icons.Rounded.Dialpad,
        unselectedIcon = Icons.Outlined.Dialpad,
        testTag = "nav_tab_keypad"
    ),
    NavTabMeta(
        tab = DialerTab.RECENTS,
        labelRes = R.string.nav_recents,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_tab_recents"
    ),
    NavTabMeta(
        tab = DialerTab.CONTACTS,
        labelRes = R.string.nav_contacts,
        selectedIcon = Icons.Rounded.Contacts,
        unselectedIcon = Icons.Outlined.Contacts,
        testTag = "nav_tab_contacts"
    ),
    NavTabMeta(
        tab = DialerTab.USSD_HELP,
        labelRes = R.string.nav_ussd,
        selectedIcon = Icons.Rounded.SupportAgent,
        unselectedIcon = Icons.Outlined.SupportAgent,
        testTag = "nav_tab_ussd"
    )
)

@Composable
fun PakDialApp(
    viewModel: DialerViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalPakDialExtras.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onContactsPermissionResult(granted)
    }

    val copyToClipboard: (String) -> Unit = { text ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("PakDial Pro", text))
        coroutineScope.launch {
            snackbarHostState.showSnackbar(context.getString(R.string.copied_to_clipboard))
        }
    }

    // Launch default phone dialer via tel: URI, SMS, or Contacts insert
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is DialerEvent.LaunchTelDial -> {
                    val dialIntent = Intent(Intent.ACTION_DIAL, event.uri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(dialIntent)
                    } catch (_: Exception) {
                        snackbarHostState.showSnackbar(context.getString(R.string.no_dialer_found))
                    }
                }
                is DialerEvent.LaunchSms -> {
                    val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${event.phoneNumber}")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(smsIntent)
                    } catch (_: Exception) {
                        snackbarHostState.showSnackbar("No SMS messaging app found")
                    }
                }
                is DialerEvent.LaunchSaveSystemContact -> {
                    val insertIntent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                        type = ContactsContract.RawContacts.CONTENT_TYPE
                        putExtra(ContactsContract.Intents.Insert.PHONE, event.phoneNumber)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(insertIntent)
                    } catch (_: Exception) {
                        snackbarHostState.showSnackbar("Could not open system Contacts app")
                    }
                }
                is DialerEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    BackHandler(enabled = state.selectedTab != DialerTab.KEYPAD) {
        viewModel.selectTab(DialerTab.KEYPAD)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        val isExpandedWidth = maxWidth >= 700.dp

        if (isExpandedWidth) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                NavigationRail(
                    containerColor = cs.surfaceContainerLow,
                    contentColor = cs.onSurface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    navTabs.forEach { item ->
                        val selected = state.selectedTab == item.tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(item.tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = stringResource(item.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(item.labelRes),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = if (state.isDarkTheme) cs.primary else cs.onPrimaryContainer,
                                selectedTextColor = if (state.isDarkTheme) cs.primary else cs.onPrimaryContainer,
                                indicatorColor = cs.primaryContainer,
                                unselectedIconColor = extras.textMuted,
                                unselectedTextColor = extras.textMuted
                            ),
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Scaffold(
                        containerColor = cs.background,
                        snackbarHost = {
                            SnackbarHost(hostState = snackbarHostState) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    containerColor = cs.surfaceContainerHigh,
                                    contentColor = cs.onSurface,
                                    actionColor = cs.primary
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 600.dp)
                    ) { innerPadding ->
                        TabContentHost(
                            state = state,
                            viewModel = viewModel,
                            onRequestContactsPermission = {
                                contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                            },
                            onCopyText = copyToClipboard,
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = cs.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = cs.surfaceContainerHigh,
                            contentColor = cs.onSurface,
                            actionColor = cs.primary
                        )
                    }
                },
                bottomBar = {
                    Column {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = cs.outlineVariant
                        )
                        NavigationBar(
                            containerColor = cs.surfaceContainerLow,
                            tonalElevation = if (state.isDarkTheme) 2.dp else 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navTabs.forEach { item ->
                                val selected = state.selectedTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(item.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = if (state.isDarkTheme) cs.primary else cs.onPrimaryContainer,
                                        selectedTextColor = if (state.isDarkTheme) cs.primary else cs.onPrimaryContainer,
                                        indicatorColor = cs.primaryContainer,
                                        unselectedIconColor = extras.textMuted,
                                        unselectedTextColor = extras.textMuted
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    TabContentHost(
                        state = state,
                        viewModel = viewModel,
                        onRequestContactsPermission = {
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        },
                        onCopyText = copyToClipboard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TabContentHost(
    state: DialerUiState,
    viewModel: DialerViewModel,
    onRequestContactsPermission: () -> Unit,
    onCopyText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Crossfade(
        targetState = state.selectedTab,
        modifier = modifier.fillMaxSize(),
        label = "tabSwitch"
    ) { tab ->
        when (tab) {
            DialerTab.KEYPAD -> KeypadScreen(
                state = state,
                onKeyPress = viewModel::onKeyPress,
                onZeroLongPress = viewModel::onZeroLongPress,
                onBackspace = viewModel::onBackspace,
                onClearAll = viewModel::onClearDigits,
                onTogglePlus92 = viewModel::togglePlus92Formatting,
                onToggleSound = viewModel::toggleDtmfSound,
                onToggleTheme = viewModel::toggleTheme,
                onDialCurrent = viewModel::dialCurrentNumber,
                onSelectContact = { contact ->
                    viewModel.setDialedNumber(contact.phoneNumber)
                },
                onDialContact = { contact ->
                    viewModel.dialNumber(contact.phoneNumber, contact.name)
                },
                onCopyNumber = onCopyText,
                onSaveToContacts = viewModel::openSystemSaveContact
            )
            DialerTab.RECENTS -> RecentsScreen(
                logs = state.callLogs,
                activeFilter = state.callLogFilter,
                isDarkTheme = state.isDarkTheme,
                onToggleTheme = viewModel::toggleTheme,
                onSelectFilter = viewModel::setCallLogFilter,
                onDialLog = { log ->
                    viewModel.dialNumber(log.phoneNumber, log.contactName)
                },
                onEditInKeypad = { number ->
                    viewModel.setDialedNumber(number)
                    viewModel.selectTab(DialerTab.KEYPAD)
                },
                onDeleteLog = viewModel::deleteCallLog,
                onClearAllLogs = viewModel::clearAllCallLogs,
                onGoToKeypad = { viewModel.selectTab(DialerTab.KEYPAD) }
            )
            DialerTab.CONTACTS -> ContactsScreen(
                contacts = state.contacts,
                searchQuery = state.contactSearchQuery,
                hasContactsPermission = state.hasContactsPermission,
                isDarkTheme = state.isDarkTheme,
                onToggleTheme = viewModel::toggleTheme,
                onSearchChange = viewModel::updateContactSearch,
                onRequestContactsPermission = onRequestContactsPermission,
                onAddContact = viewModel::addLocalContact,
                onDialContact = { contact ->
                    viewModel.dialNumber(contact.phoneNumber, contact.name)
                },
                onMessageContact = { contact ->
                    viewModel.sendSms(contact.phoneNumber)
                },
                onToggleFavorite = viewModel::toggleFavorite,
                onDeleteLocalContact = viewModel::deleteLocalContact
            )
            DialerTab.USSD_HELP -> UssdEmergencyScreen(
                selectedCarrier = state.selectedUssdCarrier,
                customUssdInput = state.customUssdInput,
                isDarkTheme = state.isDarkTheme,
                onToggleTheme = viewModel::toggleTheme,
                onSelectCarrier = viewModel::selectUssdCarrier,
                onCustomUssdChange = viewModel::updateCustomUssdInput,
                onDialCustomUssd = viewModel::dialCustomUssd,
                onDialNumber = { number, title ->
                    viewModel.dialNumber(number, title)
                },
                onCopyCode = onCopyText
            )
        }
    }
}
