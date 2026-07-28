package com.arena.wacompanion.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.fragment.app.FragmentActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.arena.wacompanion.BuildConfig
import com.arena.wacompanion.data.AppSettings
import com.arena.wacompanion.data.MessagingMode
import com.arena.wacompanion.data.SessionState
import com.arena.wacompanion.data.local.DownloadEntity
import com.arena.wacompanion.data.local.DownloadStatus
import com.arena.wacompanion.ui.theme.ThemeMode
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Outlined.AutoAwesome),
    CHATS("Chats", Icons.Outlined.ChatBubbleOutline),
    MEDIA("Media", Icons.Outlined.Image),
    DOWNLOADS("Downloads", Icons.Outlined.Download),
    SETTINGS("Settings", Icons.Outlined.Settings)
}

@Composable
fun CompanionRoot(appViewModel: AppViewModel, activity: FragmentActivity) {
    val settings by appViewModel.settings.collectAsStateWithLifecycle()
    val session by appViewModel.session.collectAsStateWithLifecycle()
    val downloads by appViewModel.downloads.collectAsStateWithLifecycle()
    var locked by rememberSaveable { mutableStateOf(false) }

    // A lock is required on cold start and whenever it is enabled; returning from background also locks below.
    LaunchedEffect(settings.appLock) {
        if (settings.appLock) locked = true
    }
    val lockHandler = remember { Handler(Looper.getMainLooper()) }
    DisposableEffect(activity, settings.appLock, settings.autoLockMinutes) {
        val delayMs = settings.autoLockMinutes.coerceAtLeast(1) * 60_000L
        val lockRunnable = Runnable { locked = true }
        val observer = object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                if (settings.appLock) lockHandler.postDelayed(lockRunnable, delayMs)
            }
            override fun onStart(owner: LifecycleOwner) {
                // Returning before the selected timeout keeps the current session open.
                lockHandler.removeCallbacks(lockRunnable)
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose {
            lockHandler.removeCallbacks(lockRunnable)
            activity.lifecycle.removeObserver(observer)
        }
    }

    when {
        !settings.onboardingComplete -> WelcomeScreen(onContinue = appViewModel::finishOnboarding)
        locked -> LockScreen(activity = activity, onUnlocked = { locked = false })
        else -> CompanionShell(
            activity = activity, settings = settings, session = session, downloads = downloads,
            appViewModel = appViewModel
        )
    }
}

@Composable
private fun WelcomeScreen(onContinue: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Surface(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surface))
            ).padding(28.dp)
        ) {
            Column(Modifier.align(Alignment.Center).widthIn(max = 520.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    modifier = Modifier.size(96.dp).shadow(18.dp, CircleShape),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary
                ) { Icon(Icons.Outlined.ChatBubbleOutline, null, Modifier.padding(22.dp), tint = MaterialTheme.colorScheme.onPrimary) }
                Spacer(Modifier.height(30.dp))
                Text("WhatsApp Web,\nmade companionable.", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(14.dp))
                Text("A private, native shell for the official WhatsApp Web experience. Your conversations remain protected by WhatsApp’s own login and encryption.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(32.dp))
                WelcomePoint(Icons.Outlined.PhoneAndroid, "Link your phone securely", "On the official page, either scan its QR code or choose Link with phone number.")
                WelcomePoint(Icons.Outlined.Security, "Built around your privacy", "No account credentials are collected or sent to us.")
                WelcomePoint(Icons.Outlined.Download, "Stay organised", "Keep local downloads and companion settings in one place.")
                Spacer(Modifier.height(32.dp))
                Button(onClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onContinue() }, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(18.dp)) {
                    Text("Continue", fontSize = 16.sp)
                }
                Spacer(Modifier.height(12.dp))
                Text("Not affiliated with, endorsed by, or sponsored by WhatsApp or Meta.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable private fun WelcomePoint(icon: ImageVector, title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) { Icon(icon, null, Modifier.padding(12.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer) }
        Spacer(Modifier.width(14.dp)); Column { Text(title, fontWeight = FontWeight.SemiBold); Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

private fun requestBiometric(activity: FragmentActivity, onSuccess: () -> Unit) {
    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
    val canAuthenticate = BiometricManager.from(activity).canAuthenticate(authenticators)
    if (canAuthenticate != BiometricManager.BIOMETRIC_SUCCESS) return
    BiometricPrompt(activity, activity.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
    }).authenticate(BiometricPrompt.PromptInfo.Builder().setTitle("Unlock Companion").setSubtitle("Use biometrics or your device PIN, pattern, or password").setAllowedAuthenticators(authenticators).build())
}

@Composable private fun LockScreen(activity: FragmentActivity, onUnlocked: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { requestBiometric(activity, onUnlocked) }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) { Icon(Icons.Outlined.Lock, null, Modifier.padding(24.dp).size(34.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer) }
            Spacer(Modifier.height(22.dp)); Text("Companion is locked", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp)); Text("Use your enrolled biometric or device PIN to continue.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(26.dp)); Button(onClick = { requestBiometric(activity, onUnlocked) }) { Icon(Icons.Outlined.Lock, null); Spacer(Modifier.width(8.dp)); Text("Unlock") }
            TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }) { Text("Security settings") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompanionShell(activity: FragmentActivity, settings: AppSettings, session: SessionState, downloads: List<DownloadEntity>, appViewModel: AppViewModel) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(androidx.compose.material3.DrawerValue.Closed)
    val snackbars = remember { SnackbarHostState() }
    var tab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var quickActions by rememberSaveable { mutableStateOf(false) }
    var reloadNonce by rememberSaveable { mutableIntStateOf(0) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = { CompanionDrawer(
            selectedTab = tab,
            onNavigate = { tab = it; scope.launch { drawerState.close() } },
            onOpenDownloads = { tab = AppTab.DOWNLOADS; scope.launch { drawerState.close() } },
            onAppearance = { tab = AppTab.SETTINGS; scope.launch { drawerState.close() } },
            onPrivacy = { tab = AppTab.SETTINGS; scope.launch { drawerState.close() } }
        ) }
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = { AppTopBar(tab, settings.messagingMode, onMenu = { scope.launch { drawerState.open() } }, onSearch = { showSearch = true }) },
            bottomBar = { CompanionBottomBar(tab) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); tab = it } },
            floatingActionButton = { if (tab != AppTab.SETTINGS) ExtendedFloatingActionButton(onClick = { quickActions = true }, icon = { Icon(Icons.Outlined.Add, null) }, text = { Text("Quick actions") }) },
            snackbarHost = { SnackbarHost(snackbars) }
        ) { padding ->
            AnimatedContent(targetState = tab, modifier = Modifier.padding(padding), label = "tab") { selected ->
                when (selected) {
                    AppTab.HOME -> HomeScreen(session, downloads, settings, onOpenChats = { tab = AppTab.CHATS }, onOpenDownloads = { tab = AppTab.DOWNLOADS })
                    AppTab.CHATS -> if (settings.messagingMode == MessagingMode.PERSONAL_WEB) {
                        WebWorkspace(reloadNonce, onWebVisited = appViewModel::markWebVisited, onSynced = appViewModel::markSynced)
                    } else {
                        BusinessInboxScreen(onUsePersonalCompanion = { appViewModel.setMessagingMode(MessagingMode.PERSONAL_WEB) })
                    }
                    AppTab.MEDIA -> MediaGalleryScreen(settings.blurMedia, downloads)
                    AppTab.DOWNLOADS -> DownloadsScreen(downloads, appViewModel::cancelDownload, appViewModel::deleteDownload, appViewModel::refreshDownload)
                    AppTab.SETTINGS -> SettingsScreen(settings, appViewModel, onLogout = { showLogoutConfirm = true })
                }
            }
        }
    }
    if (quickActions) {
        ModalBottomSheet(onDismissRequest = { quickActions = false }, sheetState = rememberModalBottomSheetState()) {
            QuickActions(
                onAction = { action ->
                    quickActions = false
                    when (action) {
                        "Refresh" -> { tab = AppTab.CHATS; reloadNonce++ }
                        "Search" -> showSearch = true
                        "Downloads" -> tab = AppTab.DOWNLOADS
                        "New window", "Open in browser" -> context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://web.whatsapp.com/")))
                        "Share" -> context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "Open WhatsApp Web: https://web.whatsapp.com/") }, "Share"))
                    }
                }
            )
        }
    }
    if (showSearch) GlobalSearchDialog(downloads, onDismiss = { showSearch = false }, onDownloads = { showSearch = false; tab = AppTab.DOWNLOADS })
    if (showLogoutConfirm) AlertDialog(
        onDismissRequest = { showLogoutConfirm = false },
        icon = { Icon(Icons.Outlined.Security, null) },
        title = { Text("Log out of WhatsApp Web?") },
        text = { Text("This removes WhatsApp Web cookies held by this companion. It does not affect WhatsApp on your phone.") },
        confirmButton = { TextButton(onClick = { clearOfficialWebSession(context) { appViewModel.clearSession(); showLogoutConfirm = false; tab = AppTab.CHATS; reloadNonce++ } }) { Text("Log out") } },
        dismissButton = { TextButton(onClick = { showLogoutConfirm = false }) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun AppTopBar(tab: AppTab, messagingMode: MessagingMode, onMenu: () -> Unit, onSearch: () -> Unit) {
    CenterAlignedTopAppBar(
        title = { Text(if (tab == AppTab.CHATS) if (messagingMode == MessagingMode.PERSONAL_WEB) "WhatsApp Web" else "Business Inbox" else tab.label, fontWeight = FontWeight.SemiBold) },
        navigationIcon = { IconButton(onClick = onMenu) { Icon(Icons.Outlined.Menu, "Open navigation") } },
        actions = { IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, "Search") } },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
    )
}

@Composable private fun CompanionBottomBar(current: AppTab, onSelect: (AppTab) -> Unit) {
    NavigationBar { AppTab.entries.forEach { tab ->
        NavigationBarItem(selected = current == tab, onClick = { onSelect(tab) }, icon = {
            if (tab == AppTab.DOWNLOADS) BadgedBox(badge = { Badge { Text(" ") } }) { Icon(tab.icon, tab.label) } else Icon(tab.icon, tab.label)
        }, label = { Text(tab.label) })
    } }
}

@Composable private fun CompanionDrawer(selectedTab: AppTab, onNavigate: (AppTab) -> Unit, onOpenDownloads: () -> Unit, onAppearance: () -> Unit, onPrivacy: () -> Unit) {
    ModalDrawerSheet(Modifier.width(320.dp)) {
        Spacer(Modifier.height(18.dp))
        ListItem(headlineContent = { Text("Companion", fontWeight = FontWeight.Bold) }, supportingContent = { Text("Official WhatsApp Web shell") }, leadingContent = { Icon(Icons.Outlined.AccountCircle, null, Modifier.size(42.dp)) })
        HorizontalDivider(Modifier.padding(vertical = 10.dp))
        NavigationDrawerItem(label = { Text("Profile") }, selected = false, onClick = { onNavigate(AppTab.SETTINGS) }, icon = { Icon(Icons.Outlined.AccountCircle, null) }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))
        NavigationDrawerItem(label = { Text("Devices") }, selected = false, onClick = { onNavigate(AppTab.CHATS) }, icon = { Icon(Icons.Outlined.PhoneAndroid, null) }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))
        NavigationDrawerItem(label = { Text("Downloads") }, selected = selectedTab == AppTab.DOWNLOADS, onClick = onOpenDownloads, icon = { Icon(Icons.Outlined.Download, null) }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))
        NavigationDrawerItem(label = { Text("Starred") }, selected = false, onClick = { onNavigate(AppTab.CHATS) }, icon = { Icon(Icons.Outlined.Archive, null) }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))
        NavigationDrawerItem(label = { Text("History") }, selected = false, onClick = { onNavigate(AppTab.HOME) }, icon = { Icon(Icons.Outlined.History, null) }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        NavigationDrawerItem(label = { Text("Appearance") }, selected = false, onClick = onAppearance, icon = { Icon(Icons.Outlined.Palette, null) }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))
        NavigationDrawerItem(label = { Text("Privacy") }, selected = false, onClick = onPrivacy, icon = { Icon(Icons.Outlined.PrivacyTip, null) }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))
        NavigationDrawerItem(label = { Text("Storage") }, selected = false, onClick = onOpenDownloads, icon = { Icon(Icons.Outlined.Storage, null) }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))
        NavigationDrawerItem(label = { Text("About") }, selected = false, onClick = { onNavigate(AppTab.SETTINGS) }, icon = { Icon(Icons.Outlined.Info, null) }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))
    }
}

@Composable private fun QuickActions(onAction: (String) -> Unit) {
    val actions = listOf("Refresh" to Icons.Outlined.Refresh, "Search" to Icons.Outlined.Search, "Downloads" to Icons.Outlined.Download, "New window" to Icons.Outlined.OpenInBrowser, "Share" to Icons.Outlined.Share, "Open in browser" to Icons.Outlined.Language)
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 34.dp)) {
        Text("Quick actions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(12.dp))
        actions.forEach { (name, icon) -> ListItem(modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { onAction(name) }, headlineContent = { Text(name) }, leadingContent = { Icon(icon, null) }) }
    }
}

@Composable private fun HomeScreen(session: SessionState, downloads: List<DownloadEntity>, settings: AppSettings, onOpenChats: () -> Unit, onOpenDownloads: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Good to see you", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold); Text("Your workspace at a glance", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { ConnectionHero(session, settings.messagingMode, onOpenChats) }
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) { StatCard("Unread", "Open web", Icons.Outlined.ChatBubbleOutline, Modifier.weight(1f)); StatCard("Storage", "${downloads.size} files", Icons.Outlined.Storage, Modifier.weight(1f)) } }
        item { SectionTitle("Quick shortcuts") }
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { Shortcut("Open chats", Icons.Outlined.ChatBubbleOutline, onOpenChats, Modifier.weight(1f)); Shortcut("Downloads", Icons.Outlined.Download, onOpenDownloads, Modifier.weight(1f)); Shortcut("Refresh", Icons.Outlined.Refresh, onOpenChats, Modifier.weight(1f)) } }
        item { SectionTitle("Recent downloads") }
        if (downloads.isEmpty()) item { EmptyCard("Nothing downloaded yet", "Files you choose in WhatsApp Web will appear here.", Icons.Outlined.Download) }
        else items(downloads.take(3), key = { it.id }) { DownloadRow(it, {}, {}) }
        item { SectionTitle("Device care") }
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) { StatusCard("Connection", if (session.hasVisitedWeb) "Web workspace ready" else "Open WhatsApp Web", Icons.Outlined.Language, Modifier.weight(1f)); StatusCard("Battery", "Optimised", Icons.Outlined.Bolt, Modifier.weight(1f)) } }
        item { if (settings.appLock) AssistChip(onClick = {}, label = { Text("App lock enabled") }, leadingIcon = { Icon(Icons.Outlined.Lock, null) }) }
    }
}

@Composable private fun ConnectionHero(session: SessionState, mode: MessagingMode, onOpen: () -> Unit) = Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), shape = RoundedCornerShape(24.dp)) {
    Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) { Icon(if (mode == MessagingMode.PERSONAL_WEB) Icons.Outlined.Language else Icons.Outlined.AccountCircle, null, Modifier.padding(13.dp), tint = MaterialTheme.colorScheme.onPrimary) }
        Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) {
            val title = if (mode == MessagingMode.PERSONAL_WEB) if (session.hasVisitedWeb) "Web workspace ready" else "Link your phone" else "Business Inbox setup"
            val detail = if (mode == MessagingMode.PERSONAL_WEB) if (session.lastSync != null) "Last activity ${formatTime(session.lastSync)}" else "Open WhatsApp Web to scan QR or link with phone number" else "Configure the separate secure Business Cloud API backend to activate this native mode"
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(detail, style = MaterialTheme.typography.bodySmall)
        }
        FilledTonalButton(onClick = onOpen) { Text("Open") }
    }
}
@Composable private fun StatCard(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) = Card(modifier, shape = RoundedCornerShape(20.dp)) { Column(Modifier.padding(16.dp)) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.height(18.dp)); Text(value, fontWeight = FontWeight.SemiBold); Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
@Composable private fun StatusCard(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) = Card(modifier, shape = RoundedCornerShape(20.dp)) { Column(Modifier.padding(16.dp)) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.height(12.dp)); Text(title, fontWeight = FontWeight.SemiBold); Text(value, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
@Composable private fun Shortcut(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier) = FilledTonalButton(onClick = onClick, modifier = modifier.height(82.dp), shape = RoundedCornerShape(18.dp)) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(icon, null); Spacer(Modifier.height(5.dp)); Text(label, fontSize = 11.sp, maxLines = 1) } }
@Composable private fun SectionTitle(text: String) { Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp)) }
@Composable private fun EmptyCard(title: String, description: String, icon: ImageVector) = Card(shape = RoundedCornerShape(20.dp)) { Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(14.dp)); Column { Text(title, fontWeight = FontWeight.SemiBold); Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } } }

@Composable private fun DownloadsScreen(downloads: List<DownloadEntity>, onCancel: (DownloadEntity) -> Unit, onDelete: (DownloadEntity) -> Unit, onRefresh: (DownloadEntity) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = downloads.filter { it.fileName.contains(query, true) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Downloads", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(8.dp)); androidx.compose.material3.OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("Search downloads") }, leadingIcon = { Icon(Icons.Outlined.Search, null) }, singleLine = true, shape = RoundedCornerShape(16.dp)) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { AssistChip({}, { Text("All") }); AssistChip({}, { Text("Images") }); AssistChip({}, { Text("Videos") }); AssistChip({}, { Text("Documents") }) } }
        if (filtered.isEmpty()) item { EmptyCard("Your downloads are tidy", "Downloads from the web workspace are saved privately here.", Icons.Outlined.FolderOpen) }
        else items(filtered, key = { it.id }) { DownloadRow(it, onCancel, onDelete, onRefresh) }
    }
}

@Composable private fun DownloadRow(item: DownloadEntity, onCancel: (DownloadEntity) -> Unit, onDelete: (DownloadEntity) -> Unit, onRefresh: (DownloadEntity) -> Unit = {}) = Card(shape = RoundedCornerShape(18.dp)) {
    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) { Icon(Icons.Outlined.UploadFile, null, Modifier.padding(10.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer) }
        Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(item.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium); Text("${item.status.name.lowercase().replaceFirstChar { it.uppercase() }} · ${formatBytes(item.bytesDownloaded)}${if (item.totalBytes > 0) " / ${formatBytes(item.totalBytes)}" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        when (item.status) { DownloadStatus.RUNNING, DownloadStatus.QUEUED, DownloadStatus.PAUSED -> IconButton(onClick = { onCancel(item) }) { Icon(Icons.Outlined.Close, "Cancel download") }; DownloadStatus.COMPLETE -> IconButton(onClick = { onDelete(item) }) { Icon(Icons.Outlined.DeleteOutline, "Delete local record") }; else -> IconButton(onClick = { onRefresh(item) }) { Icon(Icons.Outlined.Refresh, "Retry status") } }
    }
}

@Composable private fun MediaGalleryScreen(blurred: Boolean, downloads: List<DownloadEntity>) {
    val media = downloads.filter { it.mimeType?.startsWith("image/") == true || it.mimeType?.startsWith("video/") == true }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Media", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold); Text(if (blurred) "Thumbnails are hidden by Privacy Mode." else "Local image and video downloads.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (media.isEmpty()) item { EmptyCard("No local media", "Images and videos you download can be browsed here.", Icons.Outlined.Image) }
        else items(media, key = { it.id }) { item -> Card(shape = RoundedCornerShape(18.dp)) { Row(Modifier.fillMaxWidth().padding(18.dp)) { Icon(Icons.Outlined.Image, null, Modifier.alpha(if (blurred) .25f else 1f)); Spacer(Modifier.width(12.dp)); Text(if (blurred) "Hidden media" else item.fileName) } } }
    }
}

@Composable private fun SettingsScreen(settings: AppSettings, vm: AppViewModel, onLogout: () -> Unit) {
    var themeDialog by rememberSaveable { mutableStateOf(false) }
    var modeDialog by rememberSaveable { mutableStateOf(false) }
    var privacyReportDialog by rememberSaveable { mutableStateOf(false) }
    val privacyReport by vm.privacyReport.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.setNotifications(granted)
    }
    val setDownloadNotifications: (Boolean) -> Unit = { enabled ->
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !granted) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.setNotifications(enabled)
        }
    }
    val appLockAvailable = BiometricManager.from(context).canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
    ) == BiometricManager.BIOMETRIC_SUCCESS
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item { Text("Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold); Text("Fine-tune your companion", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { SettingHeader("Messaging") }
        item { PreferenceRow("Messaging mode", if (settings.messagingMode == MessagingMode.PERSONAL_WEB) "Personal Web Companion" else "Business Inbox", Icons.Outlined.Language, onClick = { modeDialog = true }) }
        item { SettingHeader("Appearance") }
        item { PreferenceRow("Theme", settings.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }, Icons.Outlined.Palette, onClick = { themeDialog = true }) }
        item { SwitchRow("Material You", "Use colours from your wallpaper", Icons.Outlined.AutoAwesome, settings.dynamicColor, vm::setDynamicColor) }
        item { SwitchRow("Compact mode", "Denser controls for smaller screens", Icons.Outlined.Tune, settings.compactMode, vm::setCompactMode) }
        item { SwitchRow("Reduce motion", "Minimise non-essential motion", Icons.Outlined.Bolt, settings.reduceMotion, vm::setReduceMotion) }
        item { SettingHeader("Privacy") }
        if (appLockAvailable) {
            item { SwitchRow("App lock", "Biometric or device PIN when returning", Icons.Outlined.Lock, settings.appLock, vm::setAppLock) }
            item { PreferenceRow("Auto lock", "After ${settings.autoLockMinutes} minutes", Icons.Outlined.Lock, onClick = { vm.setAutoLock(if (settings.autoLockMinutes == 5) 1 else 5) }) }
        } else {
            item { PreferenceRow("App lock unavailable", "Set a device PIN, pattern, password, or strong biometric first", Icons.Outlined.Lock, onClick = { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }) }
        }
        item { SwitchRow("Blur in Recents", "Protects preview while switching apps", Icons.Outlined.PrivacyTip, settings.hideRecents, vm::setHideRecents) }
        item { SwitchRow("Blur media thumbnails", "Hide local media previews", Icons.Outlined.Image, settings.blurMedia, vm::setBlurMedia) }
        item { SwitchRow("Hide downloads from gallery", "Store in companion-only folder", Icons.Outlined.FolderOpen, settings.hideDownloadsFromGallery, vm::setHideGallery) }
        item { SwitchRow("Block screenshots", "Uses Android secure screen protection", Icons.Outlined.Security, settings.blockScreenshots, vm::setBlockScreenshots) }
        item { SettingHeader("Downloads & notifications") }
        item { SwitchRow("Download notifications", "Uses a Companion notification channel and branded icon", Icons.Outlined.Download, settings.notifications, setDownloadNotifications) }
        item { PreferenceRow("Privacy & storage report", "Encrypted records, local files, cache and gallery visibility", Icons.Outlined.Storage, { vm.refreshPrivacyReport(); privacyReportDialog = true }) }
        item { SettingHeader("Session") }
        item { PreferenceRow("Clear cache & cookies", "Log out from this companion", Icons.Outlined.DeleteOutline, onLogout, destructive = true) }
        item { SettingHeader("About") }
        item { PreferenceRow("Companion for WhatsApp Web", "Version ${BuildConfig.VERSION_NAME} · Open-source notices", Icons.Outlined.Info, {}) }
        item { Spacer(Modifier.height(30.dp)) }
    }
    if (themeDialog) AlertDialog(onDismissRequest = { themeDialog = false }, title = { Text("Theme") }, text = { Column { ThemeMode.entries.forEach { mode -> ListItem(modifier = Modifier.clickable { vm.setTheme(mode); themeDialog = false }, headlineContent = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }, trailingContent = { if (settings.themeMode == mode) Icon(Icons.Outlined.ChevronRight, null) }) } } }, confirmButton = { TextButton(onClick = { themeDialog = false }) { Text("Close") } })
    if (modeDialog) AlertDialog(
        onDismissRequest = { modeDialog = false },
        title = { Text("Messaging mode") },
        text = {
            Column {
                ListItem(
                    modifier = Modifier.clickable { vm.setMessagingMode(MessagingMode.PERSONAL_WEB); modeDialog = false },
                    headlineContent = { Text("Personal Web Companion") },
                    supportingContent = { Text("Official QR or phone-number linking. Chats remain on the official WhatsApp Web surface.") },
                    trailingContent = { if (settings.messagingMode == MessagingMode.PERSONAL_WEB) Icon(Icons.Outlined.ChevronRight, null) }
                )
                ListItem(
                    modifier = Modifier.clickable { vm.setMessagingMode(MessagingMode.BUSINESS_INBOX); modeDialog = false },
                    headlineContent = { Text("Business Inbox") },
                    supportingContent = { Text("Native inbox for a separately configured WhatsApp Business Cloud API backend. It cannot access personal linked chats.") },
                    trailingContent = { if (settings.messagingMode == MessagingMode.BUSINESS_INBOX) Icon(Icons.Outlined.ChevronRight, null) }
                )
            }
        },
        confirmButton = { TextButton(onClick = { modeDialog = false }) { Text("Close") } }
    )
    if (privacyReportDialog) AlertDialog(
        onDismissRequest = { privacyReportDialog = false },
        title = { Text("Privacy & storage report") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val report = privacyReport
                if (report == null) Text("Calculating local storage…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                else {
                    ReportLine("Download records", "${report.downloadRecords} · encrypted at rest")
                    ReportLine("Native cache", formatBytes(report.cacheBytes))
                    ReportLine("Private app files", formatBytes(report.privateFilesBytes))
                    ReportLine("Private downloads", formatBytes(report.downloadBytes))
                    ReportLine("Gallery exposure", if (report.galleryHidden) "Blocked with .nomedia" else "Allowed by your setting")
                    Text("WhatsApp Web cookies remain in Android WebView’s private profile. Log out to clear cookies, WebStorage, cache, history and form data.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { TextButton(onClick = { privacyReportDialog = false }) { Text("Close") } }
    )
}

@Composable private fun ReportLine(label: String, value: String) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodyMedium)
    Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
}

@Composable private fun SettingHeader(name: String) { Text(name, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 24.dp, bottom = 6.dp)) }
@Composable private fun PreferenceRow(title: String, summary: String, icon: ImageVector, onClick: () -> Unit, destructive: Boolean = false) = ListItem(modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick), leadingContent = { Icon(icon, null, tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) }, headlineContent = { Text(title, color = if (destructive) MaterialTheme.colorScheme.error else Color.Unspecified) }, supportingContent = { Text(summary) }, trailingContent = { Icon(Icons.Outlined.ChevronRight, null) })
@Composable private fun SwitchRow(title: String, summary: String, icon: ImageVector, checked: Boolean, onChecked: (Boolean) -> Unit) = ListItem(modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { onChecked(!checked) }, leadingContent = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) }, headlineContent = { Text(title) }, supportingContent = { Text(summary) }, trailingContent = { Switch(checked, onChecked) })

@Composable private fun GlobalSearchDialog(downloads: List<DownloadEntity>, onDismiss: () -> Unit, onDownloads: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val result = downloads.filter { it.fileName.contains(query, true) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Search companion") }, text = { Column { androidx.compose.material3.OutlinedTextField(query, { query = it }, placeholder = { Text("Downloads, history, settings") }, leadingIcon = { Icon(Icons.Outlined.Search, null) }, singleLine = true); Spacer(Modifier.height(8.dp)); if (query.isBlank()) Text("Try “privacy”, “downloads”, or a file name.", color = MaterialTheme.colorScheme.onSurfaceVariant) else { if ("privacy".contains(query, true)) Text("Settings · Privacy"); result.take(3).forEach { Text(it.fileName, modifier = Modifier.padding(vertical = 4.dp)) } } } }, confirmButton = { TextButton(onClick = { onDownloads() }) { Text("Downloads") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } })
}

private fun formatTime(value: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(value))
private fun formatBytes(value: Long): String = when { value < 1024 -> "$value B"; value < 1024 * 1024 -> "${value / 1024} KB"; else -> "${value / (1024 * 1024)} MB" }
