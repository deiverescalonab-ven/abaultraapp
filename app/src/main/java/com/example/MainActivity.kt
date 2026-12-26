package com.example

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FiberRepository
import com.example.data.PreferencesManager
import com.example.data.UiState
import com.example.ui.FiberViewModel
import com.example.ui.auth.signOut
import com.example.ui.screens.AbaCurvedHeader
import com.example.ui.screens.AbaFloatingBottomBar
import com.example.ui.screens.AppScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CheckingAccessScreen
import com.example.ui.screens.CoverageMapScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NetworkScreen
import com.example.ui.screens.NotificationsSheet
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.screens.SuspendedAccessScreen
import com.example.ui.screens.UsersScreen
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaUltraTheme
import com.example.util.NotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AbaUltraTheme {
                AbaUltraApp()
            }
        }
    }
}

@Composable
private fun AbaUltraApp() {
    var showSplash by remember { mutableStateOf(true) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            NotificationHelper.ensureChannel(context.applicationContext)
        }
    }

    if (showSplash) {
        SplashScreen(onFinished = { showSplash = false })
        return
    }

    MainAppFlow()
}

@Composable
private fun MainAppFlow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { PreferencesManager(context.applicationContext) }
    val credentialManager = remember { CredentialManager.create(context) }

    var biometricUnlocked by remember { mutableStateOf(false) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    val biometricEnabled by prefs.biometricEnabled.collectAsStateWithLifecycle(initialValue = false)
    val notificationsEnabled by prefs.notificationsEnabled.collectAsStateWithLifecycle(initialValue = true)
    val lastUserName by prefs.lastUserName.collectAsStateWithLifecycle(initialValue = "")
    val lastUserEmail by prefs.lastUserEmail.collectAsStateWithLifecycle(initialValue = "")
    val localAvatarUri by prefs.localAvatarUri.collectAsStateWithLifecycle(initialValue = "")
    val hasAppPasscode by prefs.hasAppPasscode.collectAsStateWithLifecycle(initialValue = false)

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser == null) {
                biometricUnlocked = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(currentUser?.uid) {
        currentUser?.let { u ->
            prefs.saveLastSignedInUser(u.displayName ?: "", u.email ?: "")
        }
    }

    when {
        currentUser == null -> AuthScreen(
            isBiometricLockMode = false,
            lastUserName = lastUserName,
            lastUserEmail = lastUserEmail,
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
                biometricUnlocked = true
            },
            onBiometricUnlocked = {}
        )

        biometricEnabled && !biometricUnlocked -> AuthScreen(
            isBiometricLockMode = true,
            lastUserName = currentUser?.displayName ?: lastUserName,
            lastUserEmail = currentUser?.email ?: lastUserEmail,
            onAuthSuccess = { biometricUnlocked = true },
            onBiometricUnlocked = { biometricUnlocked = true },
            onSwitchAccount = {
                signOut(credentialManager, scope) {
                    currentUser = null
                    biometricUnlocked = false
                }
            }
        )

        else -> {
            val uid = currentUser!!.uid
            key(uid) {
                val vm: FiberViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            FiberViewModel(FiberRepository(db), uid)
                        }
                    }
                )
                AuthenticatedShell(
                    viewModel = vm,
                    userDisplayName = currentUser?.displayName ?: "Equipo",
                    userEmail = currentUser?.email ?: "",
                    userPhotoUrl = currentUser?.photoUrl?.toString() ?: "",
                    localAvatarUri = localAvatarUri,
                    hasAppPasscode = hasAppPasscode,
                    biometricEnabled = biometricEnabled,
                    notificationsEnabled = notificationsEnabled,
                    onSaveLocalAvatar = { uri -> scope.launch { prefs.saveLocalAvatarUri(uri) } },
                    onSetAppPasscode = { pass -> scope.launch { prefs.setAppPasscode(pass) } },
                    onClearAppPasscode = { scope.launch { prefs.clearAppPasscode() } },
                    onToggleBiometric = { enabled ->
                        scope.launch {
                            prefs.setBiometricEnabled(enabled)
                            val profile = (vm.profileState.value as? UiState.Success)?.data
                            vm.updateOwnProfile(
                                displayName = profile?.displayName ?: currentUser?.displayName ?: "",
                                phone = profile?.phone ?: "",
                                avatarKey = profile?.avatarKey ?: "default",
                                assignedArea = profile?.assignedArea ?: "AREA_1",
                                biometricEnabled = enabled,
                                notificationsEnabled = notificationsEnabled
                            )
                        }
                    },
                    onToggleNotifications = { enabled ->
                        scope.launch {
                            prefs.setNotificationsEnabled(enabled)
                            val profile = (vm.profileState.value as? UiState.Success)?.data
                            vm.updateOwnProfile(
                                displayName = profile?.displayName ?: currentUser?.displayName ?: "",
                                phone = profile?.phone ?: "",
                                avatarKey = profile?.avatarKey ?: "default",
                                assignedArea = profile?.assignedArea ?: "AREA_1",
                                biometricEnabled = biometricEnabled,
                                notificationsEnabled = enabled
                            )
                        }
                    },
                    onSignOut = {
                        signOut(credentialManager, scope) {
                            currentUser = null
                            biometricUnlocked = false
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedShell(
    viewModel: FiberViewModel,
    userDisplayName: String,
    userEmail: String,
    userPhotoUrl: String,
    localAvatarUri: String,
    hasAppPasscode: Boolean,
    biometricEnabled: Boolean,
    notificationsEnabled: Boolean,
    onSaveLocalAvatar: (String) -> Unit,
    onSetAppPasscode: (String) -> Unit,
    onClearAppPasscode: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var currentScreen by remember { mutableStateOf(AppScreen.HOME) }
    var networkSubTab by remember { mutableIntStateOf(0) }
    var showAlertsSheet by remember { mutableStateOf(false) }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val effectiveName = profile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName

    if (profileState is UiState.Loading) {
        CheckingAccessScreen()
        return
    }

    if (profile != null && !profile.active) {
        Scaffold(
            containerColor = AbaIceBg,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { _ ->
            LaunchedEffect(Unit) {
                viewModel.snackbarEvents.collect { msg ->
                    snackbarHostState.showSnackbar(msg)
                }
            }
            SuspendedAccessScreen(
                displayName = effectiveName,
                email = profile.email.ifBlank { userEmail },
                onRetryAccess = viewModel::verifyAccessStatus,
                onSignOut = onSignOut
            )
        }
        return
    }

    val centralsState by viewModel.centralsState.collectAsStateWithLifecycle()
    val odnsState by viewModel.odnsState.collectAsStateWithLifecycle()
    val fatsState by viewModel.fatsState.collectAsStateWithLifecycle()
    val ticketsState by viewModel.ticketsState.collectAsStateWithLifecycle()
    val reparacionesState by viewModel.reparacionesState.collectAsStateWithLifecycle()
    val logsState by viewModel.activityLogsState.collectAsStateWithLifecycle()
    val allUsersState by viewModel.allUsersState.collectAsStateWithLifecycle()
    val activeFatPortsState by viewModel.activeFatPortsState.collectAsStateWithLifecycle()
    val selectedArea by viewModel.selectedArea.collectAsStateWithLifecycle()
    val selectedCentralId by viewModel.selectedCentralId.collectAsStateWithLifecycle()
    val selectedOdnId by viewModel.selectedOdnId.collectAsStateWithLifecycle()

    val centrals = (centralsState as? UiState.Success)?.data.orEmpty()
    val odns = (odnsState as? UiState.Success)?.data.orEmpty()
    val fats = (fatsState as? UiState.Success)?.data.orEmpty()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()
    val repairs = (reparacionesState as? UiState.Success)?.data.orEmpty()
    val logs = (logsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = logs.count { !it.read }
    val isSupervisor = profile?.roleEnum?.isSupervisorOrAdmin == true
    val effectiveAvatarKey = profile?.avatarKey ?: "default"

    val isRestrictedForTechnician = !isSupervisor && (
        currentScreen == AppScreen.NETWORK ||
            currentScreen == AppScreen.USERS ||
            currentScreen == AppScreen.REPORTS
        )
    LaunchedEffect(isRestrictedForTechnician) {
        if (isRestrictedForTechnician) {
            currentScreen = AppScreen.HOME
        }
    }

    BackHandler(enabled = currentScreen != AppScreen.HOME) {
        currentScreen = AppScreen.HOME
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(notificationsEnabled) {
        viewModel.notificationEvents.collect { (title, message) ->
            if (notificationsEnabled) {
                NotificationHelper.showAlert(context, title, message)
            }
        }
    }

    val (headerTitle, headerSubtitle) = when (currentScreen) {
        AppScreen.HOME -> "Servicios" to "Control centralizado de fibra óptica"
        AppScreen.NETWORK -> "Red Fibra" to "Centrales, ODNs, FATs y puertos"
        AppScreen.SUPPORT -> "Soporte" to "Instalaciones y reparaciones en campo"
        AppScreen.USERS -> "Usuarios" to "Acceso, suspensiones y roles"
        AppScreen.MAP -> "Mapa GPS" to "Cobertura en vivo · Áreas 1–4"
        AppScreen.REPORTS -> "Reportes" to "PDF diario, semanal, mensual y Excel"
        AppScreen.SEARCH -> "Búsqueda" to "Encuentra clientes, FATs, ODNs y centrales"
        AppScreen.SETTINGS -> "Configuración" to "Perfil, avatar, clave y preferencias"
    }

    val isSecondaryScreen = currentScreen == AppScreen.USERS ||
        currentScreen == AppScreen.MAP ||
        currentScreen == AppScreen.REPORTS ||
        currentScreen == AppScreen.SEARCH

    Scaffold(
        containerColor = AbaIceBg,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 84.dp)
            )
        }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                AbaCurvedHeader(
                    userName = effectiveName,
                    photoUrl = userPhotoUrl,
                    localAvatarUri = localAvatarUri,
                    avatarKey = effectiveAvatarKey,
                    title = headerTitle,
                    subtitle = headerSubtitle,
                    unreadAlerts = unreadCount,
                    showBackButton = isSecondaryScreen,
                    onBackClick = { currentScreen = AppScreen.HOME },
                    onAlertsClick = { showAlertsSheet = true }
                )

                Box(modifier = Modifier.weight(1f)) {
                    when (currentScreen) {
                        AppScreen.HOME -> HomeScreen(
                            centrals = centrals,
                            odns = odns,
                            fats = fats,
                            tickets = tickets,
                            isSupervisor = isSupervisor,
                            onOpenNetwork = {
                                networkSubTab = 0
                                currentScreen = AppScreen.NETWORK
                            },
                            onOpenSupport = { currentScreen = AppScreen.SUPPORT },
                            onOpenUsers = { currentScreen = AppScreen.USERS },
                            onOpenMap = { currentScreen = AppScreen.MAP },
                            onOpenReports = { currentScreen = AppScreen.REPORTS },
                            onOpenSearch = { currentScreen = AppScreen.SEARCH },
                            onOpenSettings = { currentScreen = AppScreen.SETTINGS }
                        )

                        AppScreen.NETWORK -> if (isSupervisor) {
                            NetworkScreen(
                                selectedTab = networkSubTab,
                                onTabChange = { networkSubTab = it },
                                selectedArea = selectedArea,
                                onSelectArea = viewModel::selectArea,
                                selectedCentralId = selectedCentralId,
                                onSelectCentral = viewModel::selectCentral,
                                selectedOdnId = selectedOdnId,
                                onSelectOdn = viewModel::selectOdn,
                                centrals = centrals,
                                odns = odns,
                                fats = fats,
                                activeFatPortsState = activeFatPortsState,
                                onObserveFatPorts = viewModel::observePortsForFat,
                                onSaveCentral = viewModel::saveCentral,
                                onSaveOdn = viewModel::saveOdn,
                                onSaveFat = viewModel::saveFat,
                                onUpdateFatPort = viewModel::updateFatPort,
                                onDeleteItem = viewModel::deleteItem,
                                onInfoMessage = viewModel::emitMessage
                            )
                        }

                        AppScreen.SUPPORT -> SupportScreen(
                            selectedArea = selectedArea,
                            onSelectArea = viewModel::selectArea,
                            technicianDefaultName = effectiveName,
                            tickets = tickets,
                            repairs = repairs,
                            centrals = centrals,
                            odns = odns,
                            fats = fats,
                            activeFatPortsState = activeFatPortsState,
                            onObserveFatPorts = viewModel::observePortsForFat,
                            onSaveTicket = viewModel::saveSupportTicket,
                            onSaveReparacion = viewModel::saveReparacion,
                            onDeleteItem = viewModel::deleteItem,
                            onInfoMessage = viewModel::emitMessage
                        )

                        AppScreen.USERS -> if (isSupervisor) {
                            UsersScreen(
                                currentUserId = viewModel.currentUserId,
                                isSupervisor = isSupervisor,
                                allUsersState = allUsersState,
                                onLoadUsers = viewModel::startSupervisorUsersListener,
                                onUpdateUser = viewModel::updateUserBySupervisor
                            )
                        }

                        AppScreen.MAP -> CoverageMapScreen(
                            centrals = centrals,
                            odns = odns,
                            fats = fats,
                            tickets = tickets,
                            selectedArea = selectedArea,
                            onSelectArea = viewModel::selectArea,
                            canAddNetwork = isSupervisor,
                            onAddNetworkClick = {
                                if (isSupervisor) {
                                    networkSubTab = 0
                                    currentScreen = AppScreen.NETWORK
                                }
                            }
                        )

                        AppScreen.REPORTS -> if (isSupervisor) {
                            ReportsScreen(
                                ownerName = effectiveName,
                                centrals = centrals,
                                odns = odns,
                                fats = fats,
                                tickets = tickets,
                                repairs = repairs,
                                logs = logs,
                                onReportGenerated = viewModel::emitReportLog,
                                onInfoMessage = viewModel::emitMessage
                            )
                        }

                        AppScreen.SEARCH -> SearchScreen(
                            centrals = centrals,
                            odns = odns,
                            fats = fats,
                            tickets = tickets,
                            repairs = repairs,
                            canOpenNetwork = isSupervisor,
                            onOpenNetworkTab = { tab ->
                                if (isSupervisor) {
                                    networkSubTab = tab
                                    currentScreen = AppScreen.NETWORK
                                }
                            },
                            onOpenSupport = { currentScreen = AppScreen.SUPPORT }
                        )

                        AppScreen.SETTINGS -> SettingsScreen(
                            displayName = effectiveName,
                            email = userEmail,
                            photoUrl = userPhotoUrl,
                            localAvatarUri = localAvatarUri,
                            hasAppPasscode = hasAppPasscode,
                            profile = profile,
                            biometricEnabled = biometricEnabled,
                            notificationsEnabled = notificationsEnabled,
                            onSaveProfile = { name, phone, avatarKey, area ->
                                viewModel.updateOwnProfile(
                                    displayName = name,
                                    phone = phone,
                                    avatarKey = avatarKey,
                                    assignedArea = area,
                                    biometricEnabled = biometricEnabled,
                                    notificationsEnabled = notificationsEnabled
                                )
                            },
                            onSaveLocalAvatar = onSaveLocalAvatar,
                            onSetAppPasscode = onSetAppPasscode,
                            onClearAppPasscode = onClearAppPasscode,
                            onToggleBiometric = onToggleBiometric,
                            onToggleNotifications = onToggleNotifications,
                            onSendTestAlert = viewModel::sendTestAlert,
                            onSignOut = onSignOut,
                            onInfoMessage = viewModel::emitMessage
                        )
                    }
                }
            }

            AbaFloatingBottomBar(
                currentScreen = currentScreen,
                isSupervisor = isSupervisor,
                onSelectScreen = { target ->
                    val allowed = isSupervisor || (
                        target != AppScreen.NETWORK &&
                            target != AppScreen.USERS &&
                            target != AppScreen.REPORTS
                        )
                    if (allowed) currentScreen = target
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (showAlertsSheet) {
        NotificationsSheet(
            logs = logs,
            onMarkRead = viewModel::markLogRead,
            onDismiss = { showAlertsSheet = false }
        )
    }
}
