package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityLog
import com.example.data.FatPort
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOdn
import com.example.data.FiberOnu
import com.example.data.FiberRepository
import com.example.data.LogCategory
import com.example.data.NetworkArea
import com.example.data.Reparacion
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.userFriendlyFirestoreError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FiberViewModel(
    private val repository: FiberRepository,
    val currentUserId: String
) : ViewModel() {

    private val _selectedArea = MutableStateFlow<NetworkArea?>(null)
    val selectedArea: StateFlow<NetworkArea?> = _selectedArea.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _notificationEvents = MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 8)
    val notificationEvents: SharedFlow<Pair<String, String>> = _notificationEvents.asSharedFlow()

    private fun <T> Flow<T>.toUiState(): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(UiState.Error(userFriendlyFirestoreError(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId).toUiState()

    private val isAccountActiveFlow: Flow<Boolean> = profileState
        .map { state ->
            when (state) {
                is UiState.Success -> state.data?.active ?: false
                else -> false
            }
        }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> Flow<List<T>>.whenAccountActive(): Flow<List<T>> =
        isAccountActiveFlow.flatMapLatest { active ->
            if (active) this else flowOf(emptyList())
        }

    val centralsState: StateFlow<UiState<List<FiberCentral>>> = repository.observeCentrals(currentUserId).whenAccountActive().toUiState()
    val odnsState: StateFlow<UiState<List<FiberOdn>>> = repository.observeOdns(currentUserId).whenAccountActive().toUiState()
    val onusState: StateFlow<UiState<List<FiberOnu>>> = repository.observeOnus(currentUserId).whenAccountActive().toUiState()
    val fatsState: StateFlow<UiState<List<FatTerminal>>> = repository.observeFats(currentUserId).whenAccountActive().toUiState()
    val ticketsState: StateFlow<UiState<List<SupportTicket>>> = repository.observeSupportTickets(currentUserId).whenAccountActive().toUiState()
    val reparacionesState: StateFlow<UiState<List<Reparacion>>> = repository.observeReparaciones(currentUserId).whenAccountActive().toUiState()
    val activityLogsState: StateFlow<UiState<List<ActivityLog>>> = repository.observeActivityLogs(currentUserId).whenAccountActive().toUiState()

    private val _selectedCentralId = MutableStateFlow<String?>(null)
    val selectedCentralId: StateFlow<String?> = _selectedCentralId.asStateFlow()

    private val _selectedOdnId = MutableStateFlow<String?>(null)
    val selectedOdnId: StateFlow<String?> = _selectedOdnId.asStateFlow()

    private val _activeFatPortsState = MutableStateFlow<UiState<List<FatPort>>>(UiState.Success(emptyList()))
    val activeFatPortsState: StateFlow<UiState<List<FatPort>>> = _activeFatPortsState.asStateFlow()
    private var portsListenerJob: Job? = null

    private val _allUsersState = MutableStateFlow<UiState<List<UserProfile>>>(UiState.Loading)
    val allUsersState: StateFlow<UiState<List<UserProfile>>> = _allUsersState.asStateFlow()
    private var usersListenerStarted = false

    init {
        viewModelScope.launch {
            repository.ensureUserProfile().onFailure { error ->
                _snackbarEvents.tryEmit(userFriendlyFirestoreError(error))
            }
        }
    }

    fun startSupervisorUsersListener() {
        if (usersListenerStarted) return
        usersListenerStarted = true
        viewModelScope.launch {
            repository.observeAllUsers(currentUserId)
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    emit(UiState.Error(userFriendlyFirestoreError(root)))
                }
                .collect { _allUsersState.value = it }
        }
    }

    fun selectArea(area: NetworkArea?) {
        _selectedArea.value = area
    }

    fun selectCentral(centralId: String?) {
        if (_selectedCentralId.value != centralId) {
            _selectedCentralId.value = centralId
            _selectedOdnId.value = null
        }
    }

    fun selectOdn(odnId: String?) {
        _selectedOdnId.value = odnId
    }

    fun observePortsForFat(fatId: String?) {
        portsListenerJob?.cancel()
        if (fatId.isNullOrBlank()) {
            _activeFatPortsState.value = UiState.Success(emptyList())
            return
        }
        _activeFatPortsState.value = UiState.Loading
        portsListenerJob = viewModelScope.launch {
            repository.observeFatPorts(currentUserId, fatId)
                .map<List<FatPort>, UiState<List<FatPort>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    emit(UiState.Error(userFriendlyFirestoreError(root)))
                }
                .collect { _activeFatPortsState.value = it }
        }
    }

    fun saveCentral(central: FiberCentral, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveCentral(central)
                .onSuccess {
                    val verb = if (central.id.isBlank()) "registrada" else "actualizada"
                    _snackbarEvents.tryEmit("Central ${central.code} $verb.")
                    _notificationEvents.tryEmit("Central $verb · ${central.code}" to "${central.name} (${central.areaEnum.shortLabel})")
                    onDone()
                }
                .onFailure { _snackbarEvents.tryEmit(userFriendlyFirestoreError(it)) }
        }
    }

    fun saveOdn(odn: FiberOdn, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveOdn(odn)
                .onSuccess {
                    val verb = if (odn.id.isBlank()) "registrada" else "actualizada"
                    _snackbarEvents.tryEmit("ODN ${odn.code.uppercase()} $verb en ${odn.centralCode}.")
                    _notificationEvents.tryEmit("ODN $verb · ${odn.code.uppercase()}" to "${odn.name} (${odn.splitterRatio})")
                    onDone()
                }
                .onFailure { _snackbarEvents.tryEmit(userFriendlyFirestoreError(it)) }
        }
    }

    fun saveOnu(onu: FiberOnu, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveOnu(onu)
                .onSuccess {
                    val verb = if (onu.id.isBlank()) "registrada" else "actualizada"
                    _snackbarEvents.tryEmit("ONU ${onu.serialNumber.uppercase()} $verb.")
                    _notificationEvents.tryEmit("ONU $verb" to "${onu.serialNumber.uppercase()} · ${onu.clientName}")
                    onDone()
                }
                .onFailure { _snackbarEvents.tryEmit(userFriendlyFirestoreError(it)) }
        }
    }

    fun saveFat(fat: FatTerminal, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val isNew = fat.id.isBlank()
            repository.saveFat(fat)
                .onSuccess {
                    if (isNew) {
                        _snackbarEvents.tryEmit("FAT ${fat.code.uppercase()} creada con ${fat.totalPorts} puertos en estado LIBRE.")
                        _notificationEvents.tryEmit("FAT creada · ${fat.code.uppercase()}" to "${fat.totalPorts} puertos disponibles (LIBRE)")
                    } else {
                        _snackbarEvents.tryEmit("FAT ${fat.code.uppercase()} actualizada.")
                    }
                    onDone()
                }
                .onFailure { _snackbarEvents.tryEmit(userFriendlyFirestoreError(it)) }
        }
    }

    fun updateFatPort(fat: FatTerminal, port: FatPort, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateFatPort(fat, port)
                .onSuccess {
                    _snackbarEvents.tryEmit("Puerto #${port.portNumber} actualizado a ${port.statusEnum.label}.")
                    onDone()
                }
                .onFailure { _snackbarEvents.tryEmit(userFriendlyFirestoreError(it)) }
        }
    }

    fun saveSupportTicket(
        ticket: SupportTicket,
        previousTicket: SupportTicket? = null,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveSupportTicket(ticket, previousTicket)
                .onSuccess {
                    val verb = if (ticket.id.isBlank()) "creada" else "actualizada"
                    val portMsg = if (ticket.portNumber > 0L && ticket.fatCode.isNotBlank()) {
                        " Puerto #${ticket.portNumber} (${ticket.fatCode}) en estado OCUPADO."
                    } else ""
                    _snackbarEvents.tryEmit("${ticket.typeEnum.label} ${ticket.ticketCode.uppercase()} $verb.$portMsg")
                    _notificationEvents.tryEmit(
                        "${ticket.typeEnum.label} $verb" to "${ticket.clientName} · ${ticket.statusEnum.label}"
                    )
                    onDone()
                }
                .onFailure { _snackbarEvents.tryEmit(userFriendlyFirestoreError(it)) }
        }
    }

    fun saveReparacion(
        repair: Reparacion,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val isNew = repair.id.isBlank()
            repository.saveReparacion(repair)
                .onSuccess {
                    val verb = if (isNew) "registrada" else "actualizada"
                    _snackbarEvents.tryEmit("Reparación #${repair.reportId.trim()} $verb en la tabla reparaciones.")
                    _notificationEvents.tryEmit(
                        "Reparación $verb · ID ${repair.reportId.trim()}" to "${repair.clientName} · ${repair.statusEnum.label}"
                    )
                    onDone()
                }
                .onFailure { _snackbarEvents.tryEmit(userFriendlyFirestoreError(it)) }
        }
    }

    fun deleteItem(collection: String, id: String, label: String) {
        viewModelScope.launch {
            val result = if (collection == "fats") {
                repository.deleteFatWithPorts(id)
            } else {
                repository.deleteDocument(collection, id)
            }
            result
                .onSuccess {
                    if (collection == "centrals" && _selectedCentralId.value == id) {
                        _selectedCentralId.value = null
                        _selectedOdnId.value = null
                    }
                    if (collection == "odns" && _selectedOdnId.value == id) {
                        _selectedOdnId.value = null
                    }
                    _snackbarEvents.tryEmit("$label eliminado.")
                }
                .onFailure { _snackbarEvents.tryEmit(userFriendlyFirestoreError(it)) }
        }
    }

    fun markLogRead(logId: String) {
        viewModelScope.launch { repository.markLogRead(logId) }
    }

    fun updateOwnProfile(
        displayName: String,
        phone: String,
        avatarKey: String,
        assignedArea: String,
        biometricEnabled: Boolean,
        notificationsEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updateOwnProfile(
                displayName = displayName,
                phone = phone,
                avatarKey = avatarKey,
                assignedArea = assignedArea,
                biometricEnabled = biometricEnabled,
                notificationsEnabled = notificationsEnabled
            )
                .onSuccess { _snackbarEvents.tryEmit("Perfil actualizado y sincronizado en Firebase.") }
                .onFailure { _snackbarEvents.tryEmit(userFriendlyFirestoreError(it)) }
        }
    }

    fun verifyAccessStatus() {
        viewModelScope.launch {
            repository.ensureUserProfile()
                .onSuccess {
                    val active = (profileState.value as? UiState.Success)?.data?.active ?: false
                    val msg = if (active) {
                        "Acceso autorizado."
                    } else {
                        "Tu cuenta sigue suspendida o sin autorización. Contacta a un Supervisor."
                    }
                    _snackbarEvents.tryEmit(msg)
                }
                .onFailure { _snackbarEvents.tryEmit(userFriendlyFirestoreError(it)) }
        }
    }

    fun updateUserBySupervisor(
        targetUid: String,
        newRole: UserRole,
        assignedArea: String,
        active: Boolean,
        feedbackMessage: String = "Permisos de usuario actualizados."
    ) {
        viewModelScope.launch {
            repository.updateUserBySupervisor(targetUid, newRole, assignedArea, active)
                .onSuccess { _snackbarEvents.tryEmit(feedbackMessage) }
                .onFailure { _snackbarEvents.tryEmit(userFriendlyFirestoreError(it)) }
        }
    }

    fun emitReportLog(type: String, detail: String) {
        viewModelScope.launch {
            repository.logActivity("Reporte $type", detail, LogCategory.REPORTE, "TODAS")
            _notificationEvents.tryEmit("Reporte $type listo" to detail)
        }
    }

    fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun sendTestAlert() {
        viewModelScope.launch {
            val title = "Alerta operativa aba ultra"
            val msg = "Sincronización en tiempo real verificada para las 4 áreas."
            repository.logActivity(title, msg, LogCategory.ALERTA, "TODAS")
            _notificationEvents.tryEmit(title to msg)
            _snackbarEvents.tryEmit("Notificación de prueba enviada.")
        }
    }
}
