package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MainActivity
import com.example.calc.CalcEvalResult
import com.example.calc.CalculatorEngine
import com.example.data.AppFolderEntity
import com.example.data.AppPlacementEntity
import com.example.data.CalcHistoryEntity
import com.example.data.CalculadoraDatabase
import com.example.data.IconShapeMode
import com.example.data.InstalledApp
import com.example.data.InstalledAppsRepository
import com.example.data.LauncherPreferencesRepository
import com.example.data.LauncherRepository
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.security.BiometricHelper
import com.example.security.PinSecurity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
    CALCULATOR,
    HOME,
    APP_DRAWER,
    PRIVATE_SPACE,
    HIDDEN_APPS,
    SETTINGS,
    MANAGE_APPS
}

enum class PinMode {
    UNLOCK_PRIVATE,
    UNLOCK_HIDDEN,
    SETUP_NEW,
    CHANGE_VERIFY_OLD,
    CHANGE_SET_NEW,
    VERIFY_RESET,
    VERIFY_HIDE_SETUP
}

data class PinGateState(
    val mode: PinMode,
    val title: String,
    val subtitle: String,
    val pendingHidePackages: Set<String> = emptySet(),
    val errorText: String? = null
)

data class CalcUiState(
    val expression: String = "",
    val previewResult: String = "",
    val errorText: String? = null,
    val showHistory: Boolean = false,
    val justEvaluated: Boolean = false
)

data class LauncherUiModel(
    val allApps: List<InstalledApp> = emptyList(),
    val visibleApps: List<InstalledApp> = emptyList(),
    val hiddenApps: List<InstalledApp> = emptyList(),
    val privateApps: List<InstalledApp> = emptyList(),
    val homePinnedApps: List<InstalledApp> = emptyList(),
    val dockApps: List<InstalledApp> = emptyList(),
    val folders: List<AppFolderEntity> = emptyList(),
    val folderApps: Map<Long, List<InstalledApp>> = emptyMap(),
    val placements: Map<String, AppPlacementEntity> = emptyMap(),
    val prefs: UserPreferences = UserPreferences(),
    val history: List<CalcHistoryEntity> = emptyList(),
    val isLoadingApps: Boolean = true,
    val isDefaultLauncher: Boolean = false,
    val currentDefaultLauncherLabel: String? = null,
    val availableLaunchers: List<String> = emptyList(),
    val isBiometricAvailable: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val database = CalculadoraDatabase.getInstance(application)
    private val repository = LauncherRepository(database.calcHistoryDao(), database.launcherDao())
    private val prefsRepo = LauncherPreferencesRepository(application)
    val appsRepository = InstalledAppsRepository(application)

    private val _currentScreen = MutableStateFlow(AppScreen.CALCULATOR)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _calcState = MutableStateFlow(CalcUiState())
    val calcState: StateFlow<CalcUiState> = _calcState.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val _isLoadingApps = MutableStateFlow(true)
    private val _isDefaultLauncher = MutableStateFlow(false)
    private val _currentDefaultLauncherLabel = MutableStateFlow<String?>(null)
    private val _availableLaunchers = MutableStateFlow<List<String>>(emptyList())
    private val _isBiometricAvailable = MutableStateFlow(false)

    private val _pinGate = MutableStateFlow<PinGateState?>(null)
    val pinGate: StateFlow<PinGateState?> = _pinGate.asStateFlow()

    private val _isPrivateUnlocked = MutableStateFlow(false)
    private val _isHiddenUnlocked = MutableStateFlow(false)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

    private val _selectedPackages = MutableStateFlow<Set<String>>(emptySet())
    val selectedPackages: StateFlow<Set<String>> = _selectedPackages.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private val _backStack = ArrayDeque<AppScreen>()
    private var initialIntentHandled = false

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    private val dbCombined = combine(
        repository.hiddenApps,
        repository.privateApps,
        repository.folders,
        repository.placements,
        repository.history
    ) { hidden, priv, folders, placements, history ->
        DbSnapshot(
            hiddenSet = hidden.map { it.packageName }.toSet(),
            privateSet = priv.map { it.packageName }.toSet(),
            folders = folders,
            placements = placements.associateBy { it.packageName },
            history = history
        )
    }

    val uiModel: StateFlow<LauncherUiModel> = combine(
        _installedApps,
        dbCombined,
        prefsRepo.preferencesFlow,
        _isLoadingApps,
        _isDefaultLauncher
    ) { installed, db, prefs, loading, isDefault ->
        val displayApps = installed.map { app ->
            val customLabel = db.placements[app.packageName]?.customLabel
            if (!customLabel.isNullOrBlank()) app.copy(label = customLabel) else app
        }.sortedBy { it.label.lowercase() }

        val visibleApps = displayApps.filter { it.packageName !in db.hiddenSet }
        val hiddenApps = displayApps.filter { it.packageName in db.hiddenSet }
        val privateApps = displayApps.filter { it.packageName in db.privateSet }

        val explicitPinned = visibleApps.filter {
            val p = db.placements[it.packageName]
            p?.isPinnedHome == true && p.folderId == null
        }
        val homePinned = explicitPinned.ifEmpty {
            visibleApps.filter { db.placements[it.packageName]?.folderId == null }.take(8)
        }

        val explicitDock = visibleApps.filter { db.placements[it.packageName]?.isDock == true }.take(4)
        val dockApps = explicitDock.ifEmpty {
            // Auto-pick common useful non-hidden apps for an authentic first-run dock
            val preferred = listOf("dialer", "phone", "telecom", "messaging", "mms", "camera", "chrome", "browser", "gallery")
            val picked = visibleApps.filter { app ->
                val lower = app.packageName.lowercase() + " " + app.label.lowercase()
                preferred.any { lower.contains(it) }
            }.take(3)
            picked.ifEmpty { visibleApps.take(3) }
        }

        val folderMap = db.folders.associate { folder ->
            folder.id to visibleApps.filter { db.placements[it.packageName]?.folderId == folder.id }
        }

        LauncherUiModel(
            allApps = displayApps,
            visibleApps = visibleApps,
            hiddenApps = hiddenApps,
            privateApps = privateApps,
            homePinnedApps = homePinned,
            dockApps = dockApps,
            folders = db.folders,
            folderApps = folderMap,
            placements = db.placements,
            prefs = prefs,
            history = db.history,
            isLoadingApps = loading,
            isDefaultLauncher = isDefault,
            currentDefaultLauncherLabel = _currentDefaultLauncherLabel.value,
            availableLaunchers = _availableLaunchers.value,
            isBiometricAvailable = _isBiometricAvailable.value
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LauncherUiModel())

    init {
        refreshSystemState()
        refreshInstalledApps()
    }

    fun resetToHome() {
        _backStack.clear()
        _pinGate.value = null
        _isSelectionMode.value = false
        _selectedPackages.value = emptySet()
        _searchQuery.value = ""
        _currentScreen.value = AppScreen.HOME
        initialIntentHandled = true
    }

    fun handleStartScreen(screenName: String?, isNewIntent: Boolean = false) {
        val target = screenName?.let { runCatching { AppScreen.valueOf(it) }.getOrNull() }
        if (target != null && target != AppScreen.HOME && target != AppScreen.APP_DRAWER) {
            initialIntentHandled = true
            when (target) {
                AppScreen.PRIVATE_SPACE -> navigateTo(AppScreen.PRIVATE_SPACE, pushBackStack = false)
                AppScreen.HIDDEN_APPS -> navigateTo(AppScreen.HIDDEN_APPS, pushBackStack = false)
                AppScreen.CALCULATOR -> {
                    _backStack.clear()
                    _currentScreen.value = AppScreen.CALCULATOR
                }
                else -> navigateTo(target, pushBackStack = _currentScreen.value != target)
            }
        } else if (!isNewIntent && !initialIntentHandled) {
            initialIntentHandled = true
            _currentScreen.value = AppScreen.CALCULATOR
        }
    }

    fun handleIntent(intent: Intent?, isNewIntent: Boolean = false) {
        val startScreenExtra = intent?.getStringExtra(MainActivity.EXTRA_START_SCREEN)
        if (startScreenExtra != null) {
            handleStartScreen(startScreenExtra, isNewIntent = isNewIntent)
            return
        }
        val isHomeIntent = intent?.hasCategory(Intent.CATEGORY_HOME) == true
        if (isHomeIntent) {
            resetToHome()
        } else if (!isNewIntent && !initialIntentHandled) {
            initialIntentHandled = true
            _currentScreen.value = AppScreen.CALCULATOR
        }
    }

    fun refreshSystemState() {
        val isDef = appsRepository.isDefaultLauncher()
        _isDefaultLauncher.value = isDef
        _currentDefaultLauncherLabel.value = appsRepository.getCurrentDefaultLauncherLabel()
        _availableLaunchers.value = appsRepository.getInstalledLauncherNames()
        _isBiometricAvailable.value = BiometricHelper.isBiometricAvailable(getApplication())
        if (isDef) {
            viewModelScope.launch { prefsRepo.setWasDefaultLauncher(true) }
        }
    }

    fun markUserReturnedToOriginalLauncher() {
        viewModelScope.launch { prefsRepo.setWasDefaultLauncher(false) }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            _installedApps.value = appsRepository.loadLaunchableApps()
            _isLoadingApps.value = false
        }
    }

    fun navigateTo(screen: AppScreen, pushBackStack: Boolean = true) {
        val current = _currentScreen.value
        if (current == screen) return

        // Guard restricted screens with PIN
        if (screen == AppScreen.PRIVATE_SPACE && !_isPrivateUnlocked.value) {
            requestPinAccess(PinMode.UNLOCK_PRIVATE)
            return
        }
        if (screen == AppScreen.HIDDEN_APPS && !_isHiddenUnlocked.value) {
            requestPinAccess(PinMode.UNLOCK_HIDDEN)
            return
        }

        if (pushBackStack) {
            _backStack.addLast(current)
        }
        _currentScreen.value = screen
        if (screen != AppScreen.APP_DRAWER) {
            _isSelectionMode.value = false
            _selectedPackages.value = emptySet()
        }
    }

    fun navigateBack(): Boolean {
        if (_pinGate.value != null) {
            _pinGate.value = null
            return true
        }
        if (_isSelectionMode.value && _currentScreen.value == AppScreen.APP_DRAWER) {
            _isSelectionMode.value = false
            _selectedPackages.value = emptySet()
            return true
        }
        if (_calcState.value.showHistory && _currentScreen.value == AppScreen.CALCULATOR) {
            _calcState.value = _calcState.value.copy(showHistory = false)
            return true
        }
        if (_backStack.isNotEmpty()) {
            _currentScreen.value = _backStack.removeLast()
            return true
        }
        return false
    }

    fun onAppBackgrounded() {
        _isPrivateUnlocked.value = false
        _isHiddenUnlocked.value = false
        _pinGate.value = null
    }

    // ---- Calculator Actions ----

    fun onCalcInput(token: String) {
        val cur = _calcState.value
        val ops = setOf("+", "−", "×", "÷")
        var expr = cur.expression

        when (token) {
            "C" -> {
                _calcState.value = CalcUiState()
                return
            }
            "⌫" -> {
                expr = if (cur.justEvaluated) "" else expr.dropLast(1)
            }
            "+/−" -> {
                expr = CalculatorEngine.toggleLastNumberSign(expr)
            }
            "." -> {
                val lastSegment = expr.takeLastWhile { it.isDigit() || it == '.' || it == ',' }
                if (lastSegment.contains('.') || lastSegment.contains(',')) return
                expr = if (lastSegment.isEmpty() || cur.justEvaluated) {
                    if (cur.justEvaluated) "0." else "${expr}0."
                } else {
                    "$expr."
                }
            }
            "%" -> {
                if (expr.isEmpty() || expr.last().toString() in ops || expr.endsWith("%")) return
                expr = "$expr%"
            }
            in ops -> {
                if (expr.isEmpty()) {
                    if (token == "−") expr = "−" else return
                } else if (expr.last().toString() in ops) {
                    expr = expr.dropLast(1) + token
                } else {
                    expr += token
                }
            }
            else -> {
                // Digit
                expr = if (cur.justEvaluated) token else expr + token
            }
        }

        val eval = CalculatorEngine.evaluate(expr)
        val preview = when (eval) {
            is CalcEvalResult.Success -> if (CalculatorEngine.hasOperators(expr)) eval.formatted else ""
            else -> ""
        }
        _calcState.value = cur.copy(
            expression = expr,
            previewResult = preview,
            errorText = null,
            justEvaluated = false
        )
    }

    fun onCalcEquals() {
        val cur = _calcState.value
        val expr = cur.expression.trim()
        if (expr.isEmpty()) return

        // Optional secret PIN unlock directly from Calculator
        val prefs = preferences.value
        if (prefs.secretPinInCalc && prefs.isPinConfigured && CalculatorEngine.isPureDigits(expr)) {
            if (PinSecurity.verifyPin(expr, prefs.pinHash, prefs.pinSalt)) {
                _calcState.value = CalcUiState()
                _isPrivateUnlocked.value = true
                _isHiddenUnlocked.value = true
                _backStack.addLast(AppScreen.CALCULATOR)
                _currentScreen.value = AppScreen.PRIVATE_SPACE
                emitMessage("Espacio privado desbloqueado")
                return
            }
        }

        when (val result = CalculatorEngine.evaluate(expr)) {
            is CalcEvalResult.Success -> {
                if (CalculatorEngine.hasOperators(expr)) {
                    viewModelScope.launch {
                        repository.recordCalculation(expr, result.formatted)
                    }
                }
                _calcState.value = cur.copy(
                    expression = result.formatted,
                    previewResult = "",
                    errorText = null,
                    justEvaluated = true
                )
            }
            is CalcEvalResult.Error -> {
                _calcState.value = cur.copy(
                    errorText = result.message,
                    previewResult = ""
                )
            }
            CalcEvalResult.Empty -> Unit
        }
    }

    fun toggleCalcHistory() {
        _calcState.value = _calcState.value.copy(showHistory = !_calcState.value.showHistory)
    }

    fun reuseHistoryValue(value: String) {
        _calcState.value = CalcUiState(expression = value, showHistory = false, justEvaluated = false)
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            emitMessage("Historial eliminado")
        }
    }

    fun pasteIntoCalculator(rawClipboard: String?) {
        val number = rawClipboard?.let { CalculatorEngine.formatClipboardNumber(it) }
        if (number == null) {
            emitMessage("No hay números para pegar")
            return
        }
        val cur = _calcState.value
        val newExpr = if (cur.justEvaluated || cur.expression.isEmpty()) number else cur.expression + number
        val preview = (CalculatorEngine.evaluate(newExpr) as? CalcEvalResult.Success)
            ?.formatted?.takeIf { CalculatorEngine.hasOperators(newExpr) } ?: ""
        _calcState.value = cur.copy(
            expression = newExpr,
            previewResult = preview,
            errorText = null,
            justEvaluated = false
        )
    }

    // ---- Search & Selection ----

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleSelectionMode(force: Boolean? = null) {
        val next = force ?: !_isSelectionMode.value
        _isSelectionMode.value = next
        if (!next) _selectedPackages.value = emptySet()
    }

    fun toggleAppSelection(packageName: String) {
        val current = _selectedPackages.value
        _selectedPackages.value = if (packageName in current) current - packageName else current + packageName
    }

    fun requestHideSelectedApps() {
        val selected = _selectedPackages.value
        if (selected.isEmpty()) {
            emitMessage("Selecciona al menos una aplicación")
            return
        }
        if (!preferences.value.isPinConfigured) {
            _pinGate.value = PinGateState(
                mode = PinMode.VERIFY_HIDE_SETUP,
                title = "Crea un PIN de protección",
                subtitle = "Este PIN protegerá tus aplicaciones ocultas y el espacio privado",
                pendingHidePackages = selected
            )
            return
        }
        viewModelScope.launch {
            repository.hideApps(selected)
            _isSelectionMode.value = false
            _selectedPackages.value = emptySet()
            emitMessage(if (selected.size == 1) "Aplicación ocultada" else "${selected.size} aplicaciones ocultadas")
        }
    }

    fun hideSingleApp(packageName: String) {
        if (!preferences.value.isPinConfigured) {
            _pinGate.value = PinGateState(
                mode = PinMode.VERIFY_HIDE_SETUP,
                title = "Crea un PIN de protección",
                subtitle = "Protege tus aplicaciones ocultas con un PIN de 4 dígitos",
                pendingHidePackages = setOf(packageName)
            )
            return
        }
        viewModelScope.launch {
            repository.hideApps(listOf(packageName))
            emitMessage("Aplicación ocultada del lanzador")
        }
    }

    fun unhideApp(packageName: String) {
        viewModelScope.launch {
            repository.unhideApp(packageName)
            emitMessage("Aplicación visible de nuevo")
        }
    }

    fun unhideApps(packageNames: Collection<String>) {
        viewModelScope.launch {
            repository.unhideApps(packageNames)
            emitMessage("Aplicaciones restauradas")
        }
    }

    // ---- Private Apps & Folders ----

    fun addPrivateApp(packageName: String) {
        viewModelScope.launch {
            repository.addPrivateApp(packageName)
            emitMessage("Agregada al espacio privado")
        }
    }

    fun removePrivateApp(packageName: String) {
        viewModelScope.launch {
            repository.removePrivateApp(packageName)
            emitMessage("Quitada del espacio privado")
        }
    }

    fun createFolder(name: String, colorHex: Long, initialPackage: String? = null) {
        viewModelScope.launch {
            val id = repository.createFolder(name, colorHex)
            if (initialPackage != null) {
                repository.moveAppToFolder(initialPackage, id)
            }
            emitMessage("Carpeta creada")
        }
    }

    fun renameFolder(folder: AppFolderEntity, newName: String) {
        viewModelScope.launch {
            repository.renameFolder(folder, newName)
            emitMessage("Carpeta actualizada")
        }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            repository.deleteFolder(folderId)
            emitMessage("Carpeta eliminada")
        }
    }

    fun moveAppToFolder(packageName: String, folderId: Long?) {
        viewModelScope.launch {
            repository.moveAppToFolder(packageName, folderId)
            emitMessage(if (folderId != null) "Movida a la carpeta" else "Quitada de la carpeta")
        }
    }

    fun togglePinHome(packageName: String) {
        viewModelScope.launch {
            repository.togglePinHome(packageName)
            emitMessage("Pantalla de inicio actualizada")
        }
    }

    fun toggleDock(packageName: String) {
        viewModelScope.launch {
            repository.toggleDock(packageName)
            emitMessage("Barra inferior actualizada")
        }
    }

    fun setCustomLabel(packageName: String, label: String?) {
        viewModelScope.launch {
            repository.setCustomLabel(packageName, label)
            emitMessage("Nombre actualizado")
        }
    }

    fun launchApp(packageName: String) {
        val ok = appsRepository.launchApp(packageName)
        if (!ok) emitMessage("No se pudo abrir la aplicación")
    }

    // ---- PIN & Biometric Security ----

    fun requestPinAccess(mode: PinMode) {
        val prefs = preferences.value
        val actualMode = if (!prefs.isPinConfigured && (mode == PinMode.UNLOCK_PRIVATE || mode == PinMode.UNLOCK_HIDDEN)) {
            PinMode.SETUP_NEW
        } else if (!prefs.isPinConfigured && mode == PinMode.CHANGE_VERIFY_OLD) {
            PinMode.SETUP_NEW
        } else {
            mode
        }
        val (title, subtitle) = when (actualMode) {
            PinMode.UNLOCK_PRIVATE -> "Espacio privado" to "Ingresa tu PIN de 4 dígitos"
            PinMode.UNLOCK_HIDDEN -> "Aplicaciones ocultas" to "Ingresa tu PIN para administrar"
            PinMode.SETUP_NEW -> "Crea tu PIN secreto" to "Elige 4 dígitos para proteger tu privacidad"
            PinMode.CHANGE_VERIFY_OLD -> "Verificar PIN actual" to "Ingresa tu PIN antes de cambiarlo"
            PinMode.CHANGE_SET_NEW -> "Nuevo PIN" to "Elige tu nuevo PIN de 4 dígitos"
            PinMode.VERIFY_RESET -> "Confirmar restauración" to "Ingresa tu PIN para restaurar todo"
            PinMode.VERIFY_HIDE_SETUP -> "Crea un PIN de protección" to "Protegerá tus aplicaciones ocultas y el espacio privado"
        }
        _pinGate.value = PinGateState(
            mode = actualMode,
            title = title,
            subtitle = subtitle,
            pendingHidePackages = if (actualMode == PinMode.UNLOCK_PRIVATE) emptySet() else emptySet()
        )
        // Store target destination inside unlock mode cleanly
        if (actualMode == PinMode.SETUP_NEW && mode == PinMode.UNLOCK_HIDDEN) {
            pendingAfterSetupScreen = AppScreen.HIDDEN_APPS
        } else if (actualMode == PinMode.SETUP_NEW && mode == PinMode.UNLOCK_PRIVATE) {
            pendingAfterSetupScreen = AppScreen.PRIVATE_SPACE
        } else {
            pendingAfterSetupScreen = null
        }
    }

    private var pendingAfterSetupScreen: AppScreen? = null

    fun dismissPinGate() {
        _pinGate.value = null
        pendingAfterSetupScreen = null
    }

    fun onPinVerifiedByBiometric() {
        val gate = _pinGate.value ?: return
        _pinGate.value = null
        when (gate.mode) {
            PinMode.UNLOCK_PRIVATE -> {
                _isPrivateUnlocked.value = true
                _isHiddenUnlocked.value = true
                _backStack.addLast(_currentScreen.value)
                _currentScreen.value = AppScreen.PRIVATE_SPACE
            }
            PinMode.UNLOCK_HIDDEN -> {
                _isHiddenUnlocked.value = true
                _backStack.addLast(_currentScreen.value)
                _currentScreen.value = AppScreen.HIDDEN_APPS
            }
            PinMode.VERIFY_RESET -> performFullReset()
            else -> Unit
        }
    }

    fun submitPin(pin: String) {
        val gate = _pinGate.value ?: return
        val prefs = preferences.value
        when (gate.mode) {
            PinMode.UNLOCK_PRIVATE, PinMode.UNLOCK_HIDDEN -> {
                viewModelScope.launch(Dispatchers.Default) {
                    val ok = PinSecurity.verifyPin(pin, prefs.pinHash, prefs.pinSalt)
                    if (ok) {
                        _pinGate.value = null
                        if (gate.mode == PinMode.UNLOCK_PRIVATE) {
                            _isPrivateUnlocked.value = true
                            _isHiddenUnlocked.value = true
                            _backStack.addLast(_currentScreen.value)
                            _currentScreen.value = AppScreen.PRIVATE_SPACE
                        } else {
                            _isHiddenUnlocked.value = true
                            _backStack.addLast(_currentScreen.value)
                            _currentScreen.value = AppScreen.HIDDEN_APPS
                        }
                    } else {
                        _pinGate.value = gate.copy(errorText = "PIN incorrecto. Intenta de nuevo.")
                    }
                }
            }
            PinMode.CHANGE_VERIFY_OLD -> {
                viewModelScope.launch(Dispatchers.Default) {
                    val ok = PinSecurity.verifyPin(pin, prefs.pinHash, prefs.pinSalt)
                    if (ok) {
                        _pinGate.value = PinGateState(
                            mode = PinMode.CHANGE_SET_NEW,
                            title = "Nuevo PIN",
                            subtitle = "Elige tu nuevo PIN de 4 dígitos"
                        )
                    } else {
                        _pinGate.value = gate.copy(errorText = "PIN actual incorrecto")
                    }
                }
            }
            PinMode.VERIFY_RESET -> {
                viewModelScope.launch(Dispatchers.Default) {
                    val ok = PinSecurity.verifyPin(pin, prefs.pinHash, prefs.pinSalt)
                    if (ok) {
                        _pinGate.value = null
                        performFullReset()
                    } else {
                        _pinGate.value = gate.copy(errorText = "PIN incorrecto")
                    }
                }
            }
            PinMode.SETUP_NEW, PinMode.CHANGE_SET_NEW, PinMode.VERIFY_HIDE_SETUP -> {
                viewModelScope.launch(Dispatchers.Default) {
                    val hashed = PinSecurity.createPinHash(pin)
                    prefsRepo.setPin(hashed.hashBase64, hashed.saltBase64)
                    val pendingHide = gate.pendingHidePackages
                    val target = pendingAfterSetupScreen
                    pendingAfterSetupScreen = null
                    _pinGate.value = null
                    if (pendingHide.isNotEmpty()) {
                        repository.hideApps(pendingHide)
                        _isSelectionMode.value = false
                        _selectedPackages.value = emptySet()
                        emitMessage("PIN guardado y aplicación ocultada")
                    } else if (target != null) {
                        _isPrivateUnlocked.value = true
                        _isHiddenUnlocked.value = true
                        _backStack.addLast(_currentScreen.value)
                        _currentScreen.value = target
                        emitMessage("PIN creado correctamente")
                    } else {
                        emitMessage("PIN actualizado correctamente")
                    }
                }
            }
        }
    }

    // ---- Preferences ----

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setWallpaper(id: String, customUri: String? = null) {
        viewModelScope.launch {
            prefsRepo.setWallpaper(id, customUri)
            emitMessage("Fondo actualizado")
        }
    }

    fun setIconShape(shape: IconShapeMode) {
        viewModelScope.launch { prefsRepo.setIconShape(shape) }
    }

    fun setGridColumns(columns: Int) {
        viewModelScope.launch { prefsRepo.setGridColumns(columns) }
    }

    fun setShowLabels(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowLabels(show) }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBiometricEnabled(enabled) }
    }

    fun setOpenHomeOnAppLaunch(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setOpenHomeOnAppLaunch(enabled) }
    }

    fun setSecretPinInCalc(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSecretPinInCalc(enabled) }
    }

    fun requestResetConfiguration() {
        if (preferences.value.isPinConfigured) {
            requestPinAccess(PinMode.VERIFY_RESET)
        } else {
            performFullReset()
        }
    }

    private fun performFullReset() {
        viewModelScope.launch {
            prefsRepo.resetAppearanceAndLauncherPrefs()
            repository.resetAllLauncherData()
            emitMessage("Configuración restaurada")
        }
    }

    fun emitMessage(msg: String) {
        _snackbarMessages.tryEmit(msg)
    }

    private data class DbSnapshot(
        val hiddenSet: Set<String>,
        val privateSet: Set<String>,
        val folders: List<AppFolderEntity>,
        val placements: Map<String, AppPlacementEntity>,
        val history: List<CalcHistoryEntity>
    )
}
