package com.example.ui

import android.Manifest
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.TelecomManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import com.example.ui.screens.InCallScreen
import com.example.ui.screens.KeypadScreen
import com.example.ui.screens.RecentsScreen
import com.example.ui.screens.UssdEmergencyScreen
import com.example.ui.screens.UssdResponseDialog
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerLow
import com.example.ui.theme.SurfaceDeep
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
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
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onContactsPermissionResult(granted)
    }

    val callPhonePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onCallPhonePermissionResult(granted)
    }

    val defaultDialerRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshDefaultDialerStatus()
    }

    val copyToClipboard: (String) -> Unit = { text ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("PakDial Pro", text))
        coroutineScope.launch {
            snackbarHostState.showSnackbar(context.getString(R.string.copied_to_clipboard))
        }
    }

    // Handle one-off Android Intents & permission requests cleanly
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
                is DialerEvent.LaunchDirectCall -> {
                    val callIntent = Intent(Intent.ACTION_CALL, event.uri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(callIntent)
                    } catch (_: SecurityException) {
                        val fallback = Intent(Intent.ACTION_DIAL, event.uri).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        try {
                            context.startActivity(fallback)
                        } catch (_: Exception) {
                            snackbarHostState.showSnackbar(context.getString(R.string.no_dialer_found))
                        }
                    } catch (_: Exception) {
                        snackbarHostState.showSnackbar(context.getString(R.string.no_dialer_found))
                    }
                }
                DialerEvent.RequestCallPhonePermission -> {
                    callPhonePermissionLauncher.launch(Manifest.permission.CALL_PHONE)
                }
                DialerEvent.RequestDefaultDialerRole -> {
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
                            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                                defaultDialerRoleLauncher.launch(
                                    roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
                                )
                            } else {
                                snackbarHostState.showSnackbar("Default Dialer role unavailable on this device")
                            }
                        } else {
                            @Suppress("DEPRECATION")
                            val intent = Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                                putExtra(
                                    TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME,
                                    context.packageName
                                )
                            }
                            defaultDialerRoleLauncher.launch(intent)
                        }
                    } catch (_: Exception) {
                        snackbarHostState.showSnackbar("Could not open Default Phone selector")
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

    // Back press handles active call or secondary tabs
    BackHandler(enabled = state.activeCall != null) {
        viewModel.endActiveCall()
    }
    BackHandler(enabled = state.activeCall == null && state.selectedTab != DialerTab.KEYPAD) {
        viewModel.selectTab(DialerTab.KEYPAD)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceDeep)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(SurfaceDeep)
        ) {
            val isExpandedWidth = maxWidth >= 700.dp

            if (isExpandedWidth) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    NavigationRail(
                        containerColor = SurfaceContainerLow,
                        contentColor = TextPrimary,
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
                                    selectedIconColor = NeonGreen,
                                    selectedTextColor = NeonGreen,
                                    indicatorColor = NeonGreenContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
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
                            containerColor = SurfaceDeep,
                            snackbarHost = {
                                SnackbarHost(hostState = snackbarHostState) { data ->
                                    Snackbar(
                                        snackbarData = data,
                                        containerColor = SurfaceContainer,
                                        contentColor = TextPrimary,
                                        actionColor = NeonGreen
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
                    containerColor = SurfaceDeep,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = SurfaceContainer,
                                contentColor = TextPrimary,
                                actionColor = NeonGreen
                            )
                        }
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = SurfaceContainerLow,
                            tonalElevation = 4.dp,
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
                                        selectedIconColor = NeonGreen,
                                        selectedTextColor = NeonGreen,
                                        indicatorColor = NeonGreenContainer,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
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

        // Full-Screen In-App Calling UI driven by real Android Telecom InCallService
        AnimatedVisibility(
            visible = state.activeCall != null,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 }
        ) {
            state.activeCall?.let { callState ->
                InCallScreen(
                    callState = callState,
                    resolvedContactName = state.activeCallContactName,
                    onAnswer = viewModel::answerIncomingCall,
                    onReject = viewModel::rejectIncomingCall,
                    onToggleMute = viewModel::toggleInCallMute,
                    onToggleSpeaker = viewModel::toggleInCallSpeaker,
                    onToggleHold = viewModel::toggleInCallHold,
                    onToggleKeypad = viewModel::toggleInCallKeypad,
                    onDtmfPress = viewModel::pressInCallDtmf,
                    onEndCall = viewModel::endActiveCall
                )
            }
        }

        // In-App USSD Response Modal
        state.ussdModal?.let { modalState ->
            UssdResponseDialog(
                modalState = modalState,
                onDismiss = viewModel::dismissUssdModal,
                onOpenSystemDialer = viewModel::dialUssdViaSim
            )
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
                onRequestDefaultDialer = viewModel::requestDefaultDialerRole,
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
