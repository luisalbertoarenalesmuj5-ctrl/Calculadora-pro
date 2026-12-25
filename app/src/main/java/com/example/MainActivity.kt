package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppFolderEntity
import com.example.data.InstalledApp
import com.example.security.BiometricHelper
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.PinMode
import com.example.ui.components.AppActionsSheet
import com.example.ui.components.FolderContentsDialog
import com.example.ui.components.FolderEditorDialog
import com.example.ui.components.RenameAppDialog
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.HiddenAppsScreen
import com.example.ui.screens.LauncherHomeScreen
import com.example.ui.screens.ManageAppsScreen
import com.example.ui.screens.PinGateOverlay
import com.example.ui.screens.PrivateSpaceScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CalculadoraTheme
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.handleIntent(intent, isNewIntent = false)

        setContent {
            val uiModel by viewModel.uiModel.collectAsStateWithLifecycle()
            CalculadoraTheme(themeMode = uiModel.prefs.themeMode) {
                CalculadoraRoot(
                    activity = this,
                    viewModel = viewModel,
                    onOpenLauncherHome = { openLauncherHome() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIntent(intent, isNewIntent = true)
    }

    private fun openLauncherHome() {
        val homeIntent = Intent(this, HomeActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(homeIntent)
    }

    companion object {
        const val EXTRA_START_SCREEN = "extra_start_screen"
    }
}

@Composable
private fun CalculadoraRoot(
    activity: ComponentActivity,
    viewModel: MainViewModel,
    onOpenLauncherHome: () -> Unit
) {
    val uiModel by viewModel.uiModel.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val calcState by viewModel.calcState.collectAsStateWithLifecycle()
    val pinGate by viewModel.pinGate.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isSelectionMode by viewModel.isSelectionMode.collectAsStateWithLifecycle()
    val selectedPackages by viewModel.selectedPackages.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    var actionApp by remember { mutableStateOf<InstalledApp?>(null) }
    var renameApp by remember { mutableStateOf<InstalledApp?>(null) }
    var showCreateFolder by remember { mutableStateOf(false) }
    var createFolderSeedPackage by remember { mutableStateOf<String?>(null) }
    var openFolder by remember { mutableStateOf<AppFolderEntity?>(null) }
    var editingFolder by remember { mutableStateOf<AppFolderEntity?>(null) }

    val homeRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshSystemState()
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshSystemState()
                    viewModel.refreshInstalledApps()
                }
                Lifecycle.Event.ON_STOP -> {
                    viewModel.onAppBackgrounded()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = currentScreen != AppScreen.CALCULATOR || pinGate != null || calcState.showHistory || isSelectionMode) {
        if (!viewModel.navigateBack()) {
            viewModel.handleStartScreen(AppScreen.CALCULATOR.name, isNewIntent = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                when {
                    targetState == AppScreen.APP_DRAWER ->
                        (slideInVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) { it / 2 } + fadeIn()) togetherWith
                            fadeOut()
                    initialState == AppScreen.APP_DRAWER ->
                        fadeIn() togetherWith
                            (slideOutVertically(spring(stiffness = 460f)) { it / 2 } + fadeOut())
                    else ->
                        (slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = 450f)) { it / 6 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 8 } + fadeOut())
                }
            },
            label = "screen_transition",
            modifier = Modifier.fillMaxSize()
        ) { screen ->
            when (screen) {
                AppScreen.CALCULATOR -> CalculatorScreen(
                    calcState = calcState,
                    history = uiModel.history,
                    onInput = viewModel::onCalcInput,
                    onEquals = viewModel::onCalcEquals,
                    onToggleHistory = viewModel::toggleCalcHistory,
                    onReuseHistory = viewModel::reuseHistoryValue,
                    onDeleteHistory = viewModel::deleteHistoryItem,
                    onClearHistory = viewModel::clearHistory,
                    onPaste = viewModel::pasteIntoCalculator,
                    onCopiedMessage = viewModel::emitMessage,
                    onOpenHome = onOpenLauncherHome,
                    onOpenPrivateSpace = { viewModel.navigateTo(AppScreen.PRIVATE_SPACE) },
                    onOpenSettings = { viewModel.navigateTo(AppScreen.SETTINGS) }
                )

                AppScreen.HOME -> LauncherHomeScreen(
                    model = uiModel,
                    onOpenCalculator = { viewModel.navigateTo(AppScreen.CALCULATOR) },
                    onOpenDrawer = { viewModel.navigateTo(AppScreen.APP_DRAWER) },
                    onOpenPrivateSpace = { viewModel.navigateTo(AppScreen.PRIVATE_SPACE) },
                    onOpenSettings = { viewModel.navigateTo(AppScreen.SETTINGS) },
                    onLaunchApp = { viewModel.launchApp(it.packageName) },
                    onAppLongPress = { actionApp = it },
                    onOpenFolder = { openFolder = it },
                    onCreateFolder = {
                        createFolderSeedPackage = null
                        showCreateFolder = true
                    },
                    onReconfigureDefaultLauncher = {
                        val roleIntent = viewModel.appsRepository.createHomeRoleRequestIntent()
                        if (roleIntent != null && !uiModel.isDefaultLauncher) {
                            runCatching { homeRoleLauncher.launch(roleIntent) }
                                .onFailure { viewModel.appsRepository.openHomeSettings() }
                        } else {
                            viewModel.appsRepository.openHomeSettings()
                        }
                    }
                )

                AppScreen.APP_DRAWER -> AppDrawerScreen(
                    model = uiModel,
                    searchQuery = searchQuery,
                    isSelectionMode = isSelectionMode,
                    selectedPackages = selectedPackages,
                    onSearchChange = viewModel::updateSearchQuery,
                    onToggleSelectionMode = { viewModel.toggleSelectionMode() },
                    onToggleAppSelection = viewModel::toggleAppSelection,
                    onHideSelected = viewModel::requestHideSelectedApps,
                    onCreateFolder = {
                        createFolderSeedPackage = null
                        showCreateFolder = true
                    },
                    onLaunchApp = { viewModel.launchApp(it.packageName) },
                    onAppLongPress = { actionApp = it },
                    onOpenHiddenApps = { viewModel.navigateTo(AppScreen.HIDDEN_APPS) },
                    onBack = { viewModel.navigateBack() }
                )

                AppScreen.PRIVATE_SPACE -> PrivateSpaceScreen(
                    model = uiModel,
                    onBack = { viewModel.navigateBack() },
                    onLaunchApp = { viewModel.launchApp(it.packageName) },
                    onAddPrivateApp = viewModel::addPrivateApp,
                    onRemovePrivateApp = viewModel::removePrivateApp,
                    onOpenHiddenApps = { viewModel.navigateTo(AppScreen.HIDDEN_APPS) },
                    onChangePin = { viewModel.requestPinAccess(PinMode.CHANGE_VERIFY_OLD) },
                    onToggleBiometric = viewModel::setBiometricEnabled
                )

                AppScreen.HIDDEN_APPS -> HiddenAppsScreen(
                    model = uiModel,
                    onBack = { viewModel.navigateBack() },
                    onLaunchApp = { viewModel.launchApp(it.packageName) },
                    onUnhideApp = viewModel::unhideApp,
                    onUnhideAll = {
                        viewModel.unhideApps(uiModel.hiddenApps.map { it.packageName })
                    },
                    onHideApp = viewModel::hideSingleApp
                )

                AppScreen.SETTINGS -> SettingsScreen(
                    model = uiModel,
                    onBack = { viewModel.navigateBack() },
                    onSetDefaultLauncher = {
                        val roleIntent = viewModel.appsRepository.createHomeRoleRequestIntent()
                        if (roleIntent != null && !uiModel.isDefaultLauncher) {
                            runCatching { homeRoleLauncher.launch(roleIntent) }
                                .onFailure { viewModel.appsRepository.openHomeSettings() }
                        } else {
                            viewModel.appsRepository.openHomeSettings()
                        }
                    },
                    onOpenSystemHomeSettings = {
                        viewModel.markUserReturnedToOriginalLauncher()
                        viewModel.appsRepository.openHomeSettings()
                    },
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetWallpaper = viewModel::setWallpaper,
                    onSetIconShape = viewModel::setIconShape,
                    onSetGridColumns = viewModel::setGridColumns,
                    onSetShowLabels = viewModel::setShowLabels,
                    onSetOpenHomeOnLaunch = viewModel::setOpenHomeOnAppLaunch,
                    onSetSecretPinInCalc = viewModel::setSecretPinInCalc,
                    onSetBiometricEnabled = viewModel::setBiometricEnabled,
                    onSetupOrChangePin = { viewModel.requestPinAccess(PinMode.CHANGE_VERIFY_OLD) },
                    onOpenPrivateSpace = { viewModel.navigateTo(AppScreen.PRIVATE_SPACE) },
                    onOpenHiddenApps = { viewModel.navigateTo(AppScreen.HIDDEN_APPS) },
                    onOpenManageApps = { viewModel.navigateTo(AppScreen.MANAGE_APPS) },
                    onRequestReset = viewModel::requestResetConfiguration
                )

                AppScreen.MANAGE_APPS -> ManageAppsScreen(
                    model = uiModel,
                    onBack = { viewModel.navigateBack() },
                    onAppActionClick = { actionApp = it },
                    onLaunchApp = { viewModel.launchApp(it.packageName) }
                )
            }
        }

        // Global PIN Security Overlay
        AnimatedVisibility(
            visible = pinGate != null,
            enter = fadeIn() + slideInVertically { it / 6 },
            exit = fadeOut() + slideOutVertically { it / 6 }
        ) {
            pinGate?.let { gate ->
                val canUseBio = uiModel.isBiometricAvailable &&
                    uiModel.prefs.biometricEnabled &&
                    uiModel.prefs.isPinConfigured
                PinGateOverlay(
                    state = gate,
                    showBiometricButton = canUseBio,
                    onSubmitPin = viewModel::submitPin,
                    onRequestBiometric = {
                        BiometricHelper.authenticate(
                            activity = activity,
                            title = "Verifica tu identidad",
                            subtitle = "Usa tu huella digital para entrar",
                            negativeText = "Usar PIN",
                            onSuccess = viewModel::onPinVerifiedByBiometric,
                            onError = viewModel::emitMessage
                        )
                    },
                    onDismiss = viewModel::dismissPinGate
                )
            }
        }

        // Snackbar Host
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp, start = 16.dp, end = 16.dp)
        )
    }

    // Long-press App Actions Sheet
    actionApp?.let { app ->
        val placement = uiModel.placements[app.packageName]
        val isPrivate = uiModel.privateApps.any { it.packageName == app.packageName }
        AppActionsSheet(
            app = app,
            isPinnedHome = placement?.isPinnedHome == true,
            isDock = placement?.isDock == true,
            isPrivate = isPrivate,
            folders = uiModel.folders,
            currentFolderId = placement?.folderId,
            onDismiss = { actionApp = null },
            onOpen = { viewModel.launchApp(app.packageName) },
            onTogglePinHome = { viewModel.togglePinHome(app.packageName) },
            onToggleDock = { viewModel.toggleDock(app.packageName) },
            onMoveToFolder = { folderId -> viewModel.moveAppToFolder(app.packageName, folderId) },
            onCreateFolderWithApp = {
                createFolderSeedPackage = app.packageName
                showCreateFolder = true
            },
            onRename = { renameApp = app },
            onTogglePrivate = {
                if (isPrivate) viewModel.removePrivateApp(app.packageName)
                else viewModel.addPrivateApp(app.packageName)
            },
            onHide = { viewModel.hideSingleApp(app.packageName) },
            onAppInfo = { viewModel.appsRepository.openAppInfo(app.packageName) },
            onUninstall = { viewModel.appsRepository.uninstallApp(app.packageName) }
        )
    }

    if (showCreateFolder) {
        FolderEditorDialog(
            onDismiss = {
                showCreateFolder = false
                createFolderSeedPackage = null
            },
            onConfirm = { name, color ->
                viewModel.createFolder(name, color, createFolderSeedPackage)
                showCreateFolder = false
                createFolderSeedPackage = null
            }
        )
    }

    editingFolder?.let { folder ->
        FolderEditorDialog(
            initialName = folder.name,
            initialColor = folder.colorHex,
            title = "Renombrar carpeta",
            onDismiss = { editingFolder = null },
            onConfirm = { newName, _ ->
                viewModel.renameFolder(folder, newName)
                editingFolder = null
            }
        )
    }

    openFolder?.let { folder ->
        val folderApps = uiModel.folderApps[folder.id].orEmpty()
        FolderContentsDialog(
            folder = folder,
            apps = folderApps,
            iconShapeMode = uiModel.prefs.iconShape,
            onDismiss = { openFolder = null },
            onOpenApp = { viewModel.launchApp(it.packageName) },
            onRemoveFromFolder = { viewModel.moveAppToFolder(it.packageName, null) },
            onRenameFolder = { editingFolder = folder },
            onDeleteFolder = { viewModel.deleteFolder(folder.id) }
        )
    }

    renameApp?.let { app ->
        RenameAppDialog(
            currentLabel = app.label,
            onDismiss = { renameApp = null },
            onConfirm = { newLabel ->
                viewModel.setCustomLabel(app.packageName, newLabel)
                renameApp = null
            }
        )
    }
}
