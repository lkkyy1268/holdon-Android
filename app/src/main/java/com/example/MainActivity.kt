package com.example

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.core.content.IntentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptSilentGoogleSignIn
import com.example.auth.performGoogleSignOut
import com.example.data.local.LocalImageStorage
import com.example.data.model.AuthSession
import com.example.data.reminder.ReminderNotificationHelper
import com.example.data.util.YearlyRecapCalculator
import com.example.ui.HoldOnViewModel
import com.example.ui.components.AdvancedFilterSheet
import com.example.ui.components.BatchBottomActionBar
import com.example.ui.components.BatchDeleteConfirmDialog
import com.example.ui.components.BatchMoveCollectionDialog
import com.example.ui.components.BatchTagsDialog
import com.example.ui.components.DuplicateUrlDialog
import com.example.ui.components.FullscreenPhotoViewer
import com.example.ui.components.ReminderPickerSheet
import com.example.ui.components.copyItemContent
import com.example.ui.components.openExternalLink
import com.example.ui.components.shareItemToFriends
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.EditItemSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ItemDetailSheet
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.PaletteScreen
import com.example.ui.screens.QuickSaveSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.YearlyRecapScreen
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CustomPaletteConfig
import com.example.ui.theme.HoldOnTheme
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnCobaltPrimary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HoldOnTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder, "nav_home_tab"),
    COLLECTIONS("collections", R.string.nav_collections, Icons.Rounded.Folder, Icons.Outlined.Folder, "nav_collections_tab"),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings_tab"),
}

private data class SharedImagePayload(
    val uris: List<Uri>,
    val text: String? = null,
)

class MainActivity : ComponentActivity() {
    private val pendingSharedText = MutableStateFlow<String?>(null)
    private val pendingSharedImages = MutableStateFlow<SharedImagePayload?>(null)
    private val pendingOpenItemId = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleShareIntent(intent)

        val container = (application as HoldOnApplication).container
        setContent {
            val customPalette by container.sessionPreferences.customPaletteFlow
                .collectAsStateWithLifecycle(initialValue = CustomPaletteConfig.DEFAULT)
            HoldOnTheme(palette = customPalette) {
                HoldOnAppRoot(
                    container = container,
                    pendingSharedText = pendingSharedText,
                    pendingSharedImages = pendingSharedImages,
                    pendingOpenItemId = pendingOpenItemId,
                    onConsumeSharedText = { pendingSharedText.value = null },
                    onConsumeSharedImages = { pendingSharedImages.value = null },
                    onConsumeOpenItemId = { pendingOpenItemId.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        intent ?: return
        val deepLinkItemId = intent.getStringExtra(ReminderNotificationHelper.EXTRA_OPEN_ITEM_ID)
        if (!deepLinkItemId.isNullOrBlank()) {
            pendingOpenItemId.value = deepLinkItemId
            intent.removeExtra(ReminderNotificationHelper.EXTRA_OPEN_ITEM_ID)
            return
        }

        val action = intent.action ?: return
        val type = intent.type ?: return
        when {
            action == Intent.ACTION_SEND && type.startsWith("text/") -> {
                val shared = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
                if (!shared.isNullOrEmpty()) {
                    pendingSharedText.value = shared
                }
                // Clear action so configuration changes don't re-trigger the dialog
                intent.action = Intent.ACTION_MAIN
            }

            action == Intent.ACTION_SEND && type.startsWith("image/") -> {
                val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
                if (uri != null) {
                    pendingSharedImages.value = SharedImagePayload(
                        uris = listOf(uri),
                        text = sharedText?.takeIf { it.isNotEmpty() },
                    )
                }
                intent.action = Intent.ACTION_MAIN
            }

            action == Intent.ACTION_SEND_MULTIPLE && type.startsWith("image/") -> {
                val uris = IntentCompat.getParcelableArrayListExtra(
                    intent,
                    Intent.EXTRA_STREAM,
                    Uri::class.java,
                )?.filterNotNull().orEmpty()
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
                if (uris.isNotEmpty()) {
                    pendingSharedImages.value = SharedImagePayload(
                        uris = uris,
                        text = sharedText?.takeIf { it.isNotEmpty() },
                    )
                }
                intent.action = Intent.ACTION_MAIN
            }
        }
    }
}

@Composable
private fun HoldOnAppRoot(
    container: AppContainer,
    pendingSharedText: MutableStateFlow<String?>,
    pendingSharedImages: MutableStateFlow<SharedImagePayload?>,
    pendingOpenItemId: MutableStateFlow<String?>,
    onConsumeSharedText: () -> Unit,
    onConsumeSharedImages: () -> Unit,
    onConsumeOpenItemId: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: HoldOnViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                HoldOnViewModel(
                    repository = container.repository,
                    sessionPreferences = container.sessionPreferences,
                    cloudBackupRepository = container.cloudBackupRepository,
                    textRecognizerEngine = container.textRecognizerEngine,
                )
            }
        },
    )

    var firebaseUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val isGuestMode by viewModel.isGuestMode.collectAsStateWithLifecycle()
    val incomingShare by pendingSharedText.collectAsStateWithLifecycle()
    val incomingImageShare by pendingSharedImages.collectAsStateWithLifecycle()
    val incomingOpenItemId by pendingOpenItemId.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            firebaseUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Attempt silent Google Sign-In once on cold launch if not in guest mode
    LaunchedEffect(Unit) {
        if (firebaseUser == null && !isGuestMode && incomingShare == null && incomingImageShare == null) {
            attemptSilentGoogleSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { firebaseUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
            )
        }
    }

    // Incoming ACTION_SEND text/plain Share Intent opens QuickSaveSheet immediately
    LaunchedEffect(incomingShare) {
        val text = incomingShare
        if (!text.isNullOrBlank()) {
            if (firebaseUser == null && !isGuestMode) {
                viewModel.setGuestMode(true)
            }
            viewModel.openShareQuickSave(text)
            onConsumeSharedText()
        }
    }

    // Incoming ACTION_SEND / ACTION_SEND_MULTIPLE image/* Share Intent copies URIs to internal storage immediately
    LaunchedEffect(incomingImageShare) {
        val payload = incomingImageShare
        if (payload != null && payload.uris.isNotEmpty()) {
            if (firebaseUser == null && !isGuestMode) {
                viewModel.setGuestMode(true)
            }
            val copiedPaths = LocalImageStorage.copyUrisToInternal(context, payload.uris)
            if (copiedPaths.isNotEmpty()) {
                viewModel.openImageShareQuickSave(copiedPaths, payload.text)
            } else {
                viewModel.emitMessage("無法讀取分享的圖片，請再試一次")
            }
            onConsumeSharedImages()
        }
    }

    // Reminder notification deep-link opens target item detail directly
    LaunchedEffect(incomingOpenItemId, firebaseUser, isGuestMode) {
        val targetId = incomingOpenItemId
        if (!targetId.isNullOrBlank() && (firebaseUser != null || isGuestMode)) {
            viewModel.openItemDetail(targetId)
            onConsumeOpenItemId()
        }
    }

    val session = remember(firebaseUser, isGuestMode) {
        AuthSession(
            uid = firebaseUser?.uid,
            displayName = firebaseUser?.displayName,
            email = firebaseUser?.email,
            photoUrl = firebaseUser?.photoUrl?.toString(),
            isGuestMode = isGuestMode && firebaseUser == null,
        )
    }

    if (!session.hasEnteredApp) {
        LoginScreen(
            onGoogleAuthSuccess = {
                firebaseUser = Firebase.auth.currentUser
                viewModel.setGuestMode(false)
            },
            onContinueAsGuest = {
                viewModel.setGuestMode(true)
            },
        )
    } else {
        HoldOnMainShell(
            session = session,
            viewModel = viewModel,
            onGoogleAuthSuccess = {
                firebaseUser = Firebase.auth.currentUser
                viewModel.setGuestMode(false)
                viewModel.emitMessage("已連結 Google 帳號，可使用雲端同步")
            },
            onSignOut = {
                if (session.isSignedInGoogle) {
                    performGoogleSignOut(credentialManager, scope) {
                        firebaseUser = null
                        viewModel.setGuestMode(false)
                    }
                } else {
                    viewModel.setGuestMode(false)
                }
            },
        )
    }
}

@Composable
private fun HoldOnMainShell(
    session: AuthSession,
    viewModel: HoldOnViewModel,
    onGoogleAuthSuccess: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedAppIcon by viewModel.selectedAppIcon.collectAsStateWithLifecycle()
    val customPalette by viewModel.customPalette.collectAsStateWithLifecycle()
    val quickSaveVisible by viewModel.quickSaveVisible.collectAsStateWithLifecycle()
    val quickSaveDraft by viewModel.quickSaveDraft.collectAsStateWithLifecycle()
    val selectedDetailItemId by viewModel.selectedDetailItemId.collectAsStateWithLifecycle()
    val randomPickItemId by viewModel.randomPickItemId.collectAsStateWithLifecycle()
    val duplicateWarningItem by viewModel.duplicateWarningItem.collectAsStateWithLifecycle()
    val reminderTargetItemId by viewModel.reminderTargetItemId.collectAsStateWithLifecycle()
    val ocrInProgressIds by viewModel.ocrInProgressItemIds.collectAsStateWithLifecycle()
    val isSelectionMode by viewModel.isSelectionMode.collectAsStateWithLifecycle()
    val selectedItemIds by viewModel.selectedItemIds.collectAsStateWithLifecycle()
    val detectedClipboardUrl by viewModel.detectedClipboardUrl.collectAsStateWithLifecycle()
    val editItemDraft by viewModel.editItemDraft.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(HoldOnTab.HOME) }
    var showAppearanceScreen by rememberSaveable { mutableStateOf(false) }
    var showPaletteScreen by rememberSaveable { mutableStateOf(false) }
    var showYearlyRecap by rememberSaveable { mutableStateOf(false) }
    var showAdvancedFilterSheet by remember { mutableStateOf(false) }
    var viewerImages by remember { mutableStateOf<List<String>>(emptyList()) }
    var viewerInitialIndex by remember { mutableIntStateOf(0) }
    var showBatchMoveDialog by remember { mutableStateOf(false) }
    var showBatchTagsDialog by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var showQuickSaveReminderPicker by remember { mutableStateOf(false) }

    LaunchedEffect(quickSaveVisible) {
        if (!quickSaveVisible) showQuickSaveReminderPicker = false
    }

    // Foreground clipboard detection on ON_RESUME (delayed slightly so window gains focus on Android 10+)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    delay(220L)
                    val clipText = runCatching {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.primaryClip?.takeIf { it.itemCount > 0 }
                            ?.getItemAt(0)
                            ?.coerceToText(context)
                            ?.toString()
                    }.getOrNull()
                    viewModel.onClipboardCandidateDetected(clipText)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // SAF JSON Export Launcher (zero broad storage permissions)
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.buildExportJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("無法開啟輸出檔案")
                    }
                }.onSuccess {
                    viewModel.emitMessage("JSON 備份檔匯出成功")
                }.onFailure { err ->
                    viewModel.emitMessage("匯出失敗：${err.localizedMessage ?: "未知錯誤"}")
                }
            }
        }
    }

    // SAF JSON Import Launcher
    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            stream.bufferedReader(Charsets.UTF_8).readText()
                        } ?: error("無法讀取備份檔案")
                    }
                }.onSuccess { content ->
                    viewModel.importBackupJson(content)
                }.onFailure { err ->
                    viewModel.emitMessage("讀取檔案失敗：${err.localizedMessage ?: "未知錯誤"}")
                }
            }
        }
    }

    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = CobaltPrimary,
        selectedTextColor = CobaltPrimary,
        indicatorColor = CobaltPrimary.copy(alpha = 0.16f),
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    val railItemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = CobaltPrimary,
        selectedTextColor = CobaltPrimary,
        indicatorColor = CobaltPrimary.copy(alpha = 0.16f),
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (currentTab != HoldOnTab.SETTINGS && !isSelectionMode) {
                    FloatingActionButton(
                        onClick = { viewModel.openManualQuickSave() },
                        containerColor = CobaltPrimary,
                        contentColor = OnCobaltPrimary,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.testTag("add_item_fab"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_item),
                        )
                    }
                }
            },
            bottomBar = {
                if (isSelectionMode && currentTab == HoldOnTab.HOME) {
                    BatchBottomActionBar(
                        selectedCount = selectedItemIds.size,
                        onMoveCollection = { showBatchMoveDialog = true },
                        onArchive = { viewModel.batchArchive(true) },
                        onManageTags = { showBatchTagsDialog = true },
                        onDelete = { showBatchDeleteConfirm = true },
                        modifier = Modifier.navigationBarsPadding(),
                    )
                } else if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        HoldOnTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    if (tab != HoldOnTab.SETTINGS) {
                                        showAppearanceScreen = false
                                        showPaletteScreen = false
                                    }
                                    if (tab != HoldOnTab.HOME && isSelectionMode) viewModel.exitSelectionMode()
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = null,
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = navItemColors,
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        HoldOnTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    if (tab != HoldOnTab.SETTINGS) {
                                        showAppearanceScreen = false
                                        showPaletteScreen = false
                                    }
                                    if (tab != HoldOnTab.HOME && isSelectionMode) viewModel.exitSelectionMode()
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = null,
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = railItemColors,
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        HoldOnTab.HOME -> HomeScreen(
                            uiState = uiState,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onSortOrderChange = viewModel::updateSortOrder,
                            onStatusFilterChange = viewModel::updateStatusFilter,
                            onToggleTagFilter = viewModel::toggleTagFilter,
                            onOpenAdvancedFilter = { showAdvancedFilterSheet = true },
                            onClearPlatformFilter = viewModel::clearPlatformFilter,
                            onClearCollectionFilter = viewModel::clearCollectionFilter,
                            onRemoveTagFilter = viewModel::removeTagFilter,
                            onClearAllAdvancedFilters = viewModel::clearAdvancedFilters,
                            onRandomPick = viewModel::drawRandomItem,
                            onAddClick = viewModel::openManualQuickSave,
                            onItemClick = { viewModel.openItemDetail(it.id) },
                            onOpenLink = { openExternalLink(context, it.url, viewModel::emitMessage) },
                            onCopy = { copyItemContent(context, it, viewModel::emitMessage) },
                            onShare = { shareItemToFriends(context, it) },
                            onToggleArchive = viewModel::toggleItemArchived,
                            onDelete = { viewModel.deleteItem(context, it.id) },
                            onPhotoClick = { paths, idx ->
                                viewerImages = paths
                                viewerInitialIndex = idx
                            },
                            onReminderClick = { viewModel.openReminderPicker(it.id) },
                            onEditItem = { viewModel.openEditItem(it) },
                            detectedClipboardUrl = detectedClipboardUrl,
                            onAcceptClipboardUrl = viewModel::acceptClipboardUrl,
                            onDismissClipboardUrl = viewModel::dismissClipboardUrl,
                            selectionMode = isSelectionMode,
                            selectedItemIds = selectedItemIds,
                            onEnterSelectionMode = { viewModel.enterSelectionMode(it.id) },
                            onToggleSelectItem = { viewModel.toggleItemSelection(it.id) },
                            onToggleSelectAll = viewModel::toggleSelectAllFiltered,
                            onExitSelectionMode = viewModel::exitSelectionMode,
                        )

                        HoldOnTab.COLLECTIONS -> CollectionsScreen(
                            uiState = uiState,
                            onOpenCollection = viewModel::openCollectionDetail,
                            onCreateCollection = viewModel::createCollection,
                            onUpdateCollection = viewModel::updateCollection,
                            onDeleteCollection = viewModel::deleteCollection,
                            onItemClick = { viewModel.openItemDetail(it.id) },
                            onOpenLink = { openExternalLink(context, it.url, viewModel::emitMessage) },
                            onCopy = { copyItemContent(context, it, viewModel::emitMessage) },
                            onShare = { shareItemToFriends(context, it) },
                            onToggleArchive = viewModel::toggleItemArchived,
                            onDeleteItem = { viewModel.deleteItem(context, it.id) },
                            onPhotoClick = { paths, idx ->
                                viewerImages = paths
                                viewerInitialIndex = idx
                            },
                            onReminderClick = { viewModel.openReminderPicker(it.id) },
                            onEditItem = { viewModel.openEditItem(it) },
                        )

                        HoldOnTab.SETTINGS -> when {
                            showPaletteScreen -> PaletteScreen(
                                palette = customPalette,
                                onPaletteChange = viewModel::updateCustomPalette,
                                onResetDefault = viewModel::resetCustomPalette,
                                onBack = { showPaletteScreen = false },
                            )
                            showAppearanceScreen -> AppearanceScreen(
                                selectedIcon = selectedAppIcon,
                                onSelectIcon = { option ->
                                    viewModel.selectAppIcon(context, option)
                                },
                                onBack = { showAppearanceScreen = false },
                            )
                            else -> SettingsScreen(
                                session = session,
                                uiState = uiState,
                                selectedIcon = selectedAppIcon,
                                customPalette = customPalette,
                                onOpenPalette = { showPaletteScreen = true },
                                onOpenRecap = { showYearlyRecap = true },
                                onOpenAppearance = { showAppearanceScreen = true },
                                onGoogleAuthSuccess = onGoogleAuthSuccess,
                                onSignOut = onSignOut,
                                onExportJson = {
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                                    exportJsonLauncher.launch("holdon_backup_$stamp.json")
                                },
                                onImportJson = {
                                    importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onCloudBackup = viewModel::backupToCloud,
                                onCloudRestore = viewModel::restoreFromCloud,
                                onShowMessage = viewModel::emitMessage,
                            )
                        }
                    }
                }
            }
        }
    }

    // Quick Save Sheet (Manual '+' or external ACTION_SEND / ACTION_SEND_MULTIPLE Share Intent)
    if (quickSaveVisible) {
        QuickSaveSheet(
            draft = quickSaveDraft,
            collections = uiState.collections,
            tags = uiState.tags,
            onRawInputChange = viewModel::updateQuickSaveRawInput,
            onTitleChange = viewModel::updateQuickSaveTitle,
            onNoteChange = viewModel::updateQuickSaveNote,
            onRefreshPreview = viewModel::refreshQuickSavePreview,
            onSelectCollection = viewModel::selectQuickSaveCollection,
            onToggleTag = viewModel::toggleQuickSaveTag,
            onAddTag = viewModel::addTagAndSelectInQuickSave,
            onAddImages = viewModel::addQuickSaveImages,
            onRemoveImage = { path -> viewModel.removeQuickSaveImage(context, path) },
            onPreviewImage = { paths, idx ->
                viewerImages = paths
                viewerInitialIndex = idx
            },
            onOpenReminder = { showQuickSaveReminderPicker = true },
            onShowMessage = viewModel::emitMessage,
            onSave = { viewModel.commitQuickSave(context) },
            onDismiss = { viewModel.dismissQuickSave(context) },
        )
    }

    // Detail Sheet for tapped card
    val detailItem = remember(selectedDetailItemId, uiState.allItems) {
        uiState.allItems.firstOrNull { it.id == selectedDetailItemId }
    }
    if (detailItem != null) {
        ItemDetailSheet(
            item = detailItem,
            collections = uiState.collections,
            allTags = uiState.tags,
            isRandomPickHighlight = false,
            onSaveNote = { viewModel.updateItemNote(detailItem.id, it) },
            onMoveToCollection = { viewModel.moveItemToCollection(detailItem.id, it) },
            onToggleTag = { viewModel.toggleItemTag(detailItem, it) },
            onCreateTagForItem = { viewModel.createTagForItem(detailItem, it) },
            onOpenLink = { openExternalLink(context, detailItem.url, viewModel::emitMessage) },
            onCopy = { copyItemContent(context, detailItem, viewModel::emitMessage) },
            onShare = { shareItemToFriends(context, detailItem) },
            onToggleArchive = { viewModel.toggleItemArchived(detailItem) },
            onDelete = { viewModel.deleteItem(context, detailItem.id) },
            onAddImages = { paths -> viewModel.addImagesToItem(detailItem.id, paths) },
            onRemoveImage = { path -> viewModel.removeImageFromItem(context, detailItem.id, path) },
            onPreviewImage = { paths, idx ->
                viewerImages = paths
                viewerInitialIndex = idx
            },
            onShowMessage = viewModel::emitMessage,
            isOcrRunning = detailItem.id in ocrInProgressIds,
            onEdit = { viewModel.openEditItem(detailItem) },
            onOpenReminder = { viewModel.openReminderPicker(detailItem.id) },
            onRunOcr = { viewModel.runOcrForItem(detailItem.id, detailItem.localImagePaths) },
            onDismiss = viewModel::closeItemDetail,
        )
    }

    // Random Unread Pick Sheet
    val randomItem = remember(randomPickItemId, uiState.allItems) {
        uiState.allItems.firstOrNull { it.id == randomPickItemId }
    }
    if (randomItem != null) {
        ItemDetailSheet(
            item = randomItem,
            collections = uiState.collections,
            allTags = uiState.tags,
            isRandomPickHighlight = true,
            onSaveNote = { viewModel.updateItemNote(randomItem.id, it) },
            onMoveToCollection = { viewModel.moveItemToCollection(randomItem.id, it) },
            onToggleTag = { viewModel.toggleItemTag(randomItem, it) },
            onCreateTagForItem = { viewModel.createTagForItem(randomItem, it) },
            onOpenLink = { openExternalLink(context, randomItem.url, viewModel::emitMessage) },
            onCopy = { copyItemContent(context, randomItem, viewModel::emitMessage) },
            onShare = { shareItemToFriends(context, randomItem) },
            onToggleArchive = { viewModel.toggleItemArchived(randomItem) },
            onDelete = { viewModel.deleteItem(context, randomItem.id) },
            onAddImages = { paths -> viewModel.addImagesToItem(randomItem.id, paths) },
            onRemoveImage = { path -> viewModel.removeImageFromItem(context, randomItem.id, path) },
            onPreviewImage = { paths, idx ->
                viewerImages = paths
                viewerInitialIndex = idx
            },
            onShowMessage = viewModel::emitMessage,
            isOcrRunning = randomItem.id in ocrInProgressIds,
            onEdit = { viewModel.openEditItem(randomItem) },
            onOpenReminder = { viewModel.openReminderPicker(randomItem.id) },
            onRunOcr = { viewModel.runOcrForItem(randomItem.id, randomItem.localImagePaths) },
            onDrawAnother = { viewModel.drawRandomItem() },
            onDismiss = viewModel::dismissRandomPick,
        )
    }

    // Full Item Editor Sheet
    editItemDraft?.let { draft ->
        EditItemSheet(
            draft = draft,
            collections = uiState.collections,
            tags = uiState.tags,
            onTitleChange = viewModel::updateEditTitle,
            onUrlChange = viewModel::updateEditUrl,
            onRefreshPreview = viewModel::refreshEditPreview,
            onDescriptionChange = viewModel::updateEditDescription,
            onNoteChange = viewModel::updateEditNote,
            onOcrTextChange = viewModel::updateEditOcrText,
            onSelectCollection = viewModel::selectEditCollection,
            onToggleTag = viewModel::toggleEditTag,
            onAddTag = viewModel::addTagAndSelectInEdit,
            onAddImages = viewModel::addEditImages,
            onRemoveImage = { path -> viewModel.removeEditImage(context, path) },
            onPreviewImage = { paths, idx ->
                viewerImages = paths
                viewerInitialIndex = idx
            },
            onShowMessage = viewModel::emitMessage,
            onSave = { viewModel.commitEditItem(context) },
            onDismiss = { viewModel.dismissEditItem(context) },
        )
    }

    // Quick Save Draft Reminder Picker Sheet
    if (showQuickSaveReminderPicker && quickSaveVisible) {
        ReminderPickerSheet(
            itemTitle = quickSaveDraft.title.ifBlank { "新收藏" },
            currentReminderAt = quickSaveDraft.reminderAt,
            onSelectReminder = { triggerAt ->
                viewModel.updateQuickSaveReminder(triggerAt)
                showQuickSaveReminderPicker = false
            },
            onCancelReminder = {
                viewModel.updateQuickSaveReminder(null)
                showQuickSaveReminderPicker = false
            },
            onDismiss = { showQuickSaveReminderPicker = false },
            onShowMessage = viewModel::emitMessage,
        )
    }

    // Reminder Picker Sheet
    val reminderTarget = remember(reminderTargetItemId, uiState.allItems) {
        uiState.allItems.firstOrNull { it.id == reminderTargetItemId }
    }
    if (reminderTarget != null) {
        ReminderPickerSheet(
            itemTitle = reminderTarget.title,
            currentReminderAt = reminderTarget.reminderAt,
            onSelectReminder = { triggerAt ->
                viewModel.setItemReminder(context, reminderTarget.id, triggerAt)
            },
            onCancelReminder = {
                viewModel.clearItemReminder(context, reminderTarget.id)
            },
            onDismiss = viewModel::closeReminderPicker,
            onShowMessage = viewModel::emitMessage,
        )
    }

    // Duplicate URL Warning Dialog
    duplicateWarningItem?.let { existing ->
        val existingCol = uiState.collections.firstOrNull { it.id == existing.collectionId }
        DuplicateUrlDialog(
            existingItem = existing,
            collection = existingCol,
            onViewExisting = { viewModel.viewExistingDuplicate(context) },
            onSaveAnyway = { viewModel.confirmSaveDuplicate(context) },
            onCancel = { viewModel.cancelDuplicatePrompt(context) },
        )
    }

    // Batch Organization Dialogs
    if (showBatchMoveDialog) {
        BatchMoveCollectionDialog(
            selectedCount = selectedItemIds.size,
            collections = uiState.collections,
            onSelectCollection = { colId ->
                showBatchMoveDialog = false
                viewModel.batchMoveToCollection(colId)
            },
            onDismiss = { showBatchMoveDialog = false },
        )
    }
    if (showBatchTagsDialog) {
        BatchTagsDialog(
            selectedCount = selectedItemIds.size,
            allTags = uiState.tags,
            onAddTags = { tagIds ->
                showBatchTagsDialog = false
                viewModel.batchAddTags(tagIds)
            },
            onRemoveTags = { tagIds ->
                showBatchTagsDialog = false
                viewModel.batchRemoveTags(tagIds)
            },
            onDismiss = { showBatchTagsDialog = false },
        )
    }
    if (showBatchDeleteConfirm) {
        BatchDeleteConfirmDialog(
            selectedCount = selectedItemIds.size,
            onConfirm = {
                showBatchDeleteConfirm = false
                viewModel.batchDeleteItems(context)
            },
            onDismiss = { showBatchDeleteConfirm = false },
        )
    }

    // Multi-Condition Advanced Filter Sheet
    if (showAdvancedFilterSheet) {
        AdvancedFilterSheet(
            currentPlatform = uiState.filterPlatform,
            currentCollectionId = uiState.filterCollectionId,
            currentTagIds = uiState.filterTagIds,
            collections = uiState.collections,
            tags = uiState.tags,
            computePreviewCount = viewModel::previewAdvancedFilterCount,
            onApply = { platform, colId, tagIds ->
                viewModel.applyAdvancedFilters(platform, colId, tagIds)
                showAdvancedFilterSheet = false
            },
            onClearAll = {
                viewModel.clearAdvancedFilters()
                showAdvancedFilterSheet = false
            },
            onDismiss = { showAdvancedFilterSheet = false },
        )
    }

    // Fullscreen Yearly Recap Overlay (Spotify Wrapped Style)
    if (showYearlyRecap) {
        val recapStats = remember(uiState.allItems) {
            YearlyRecapCalculator.compute(uiState.allItems)
        }
        YearlyRecapScreen(
            stats = recapStats,
            onAddFirstItem = {
                showYearlyRecap = false
                currentTab = HoldOnTab.HOME
                viewModel.openManualQuickSave()
            },
            onClose = { showYearlyRecap = false },
        )
    }

    // Fullscreen swipeable photo viewer overlay
    if (viewerImages.isNotEmpty()) {
        FullscreenPhotoViewer(
            imagePaths = viewerImages,
            initialIndex = viewerInitialIndex,
            onDismiss = { viewerImages = emptyList() },
        )
    }
}
