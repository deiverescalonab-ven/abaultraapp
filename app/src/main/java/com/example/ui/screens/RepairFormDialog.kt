package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import java.io.File
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.FatPort
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOdn
import com.example.data.InstallationKind
import com.example.data.PortStatus
import com.example.data.Reparacion
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.data.UiState
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaDanger
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaNavy
import com.example.ui.theme.AbaSuccess
import com.example.ui.theme.AbaTextSecondary
import com.example.ui.theme.AbaWarning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepairFormDialog(
    initial: Reparacion,
    installations: List<SupportTicket>,
    centrals: List<FiberCentral>,
    odns: List<FiberOdn>,
    fats: List<FatTerminal>,
    activeFatPortsState: UiState<List<FatPort>>,
    onObserveFatPorts: (String?) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Reparacion) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initial.id.isNotBlank()

    // Search & preload state from previous installations
    var searchQuery by remember { mutableStateOf("") }
    var sourceInstallationId by remember { mutableStateOf(initial.sourceInstallationId) }
    var preloadedLabel by remember {
        mutableStateOf(
            if (initial.sourceInstallationId.isNotBlank() && initial.clientName.isNotBlank()) {
                initial.clientName
            } else ""
        )
    }
    var showSearchBox by remember { mutableStateOf(!isEditing) }
    var baselineFatId by remember { mutableStateOf(initial.fatId) }
    var baselinePortNumber by remember { mutableLongStateOf(initial.portNumber) }

    // Installation-mirrored editable fields
    var area by remember { mutableStateOf(initial.area) }
    var selectedCentralId by remember {
        mutableStateOf(
            initial.centralId.takeIf { id -> centrals.any { it.id == id && it.area == initial.area } }
                ?: ""
        )
    }
    var selectedOdnId by remember {
        mutableStateOf(
            initial.odnId.takeIf { id -> odns.any { it.id == id } } ?: ""
        )
    }
    var selectedFatId by remember {
        mutableStateOf(
            initial.fatId.takeIf { id -> fats.any { it.id == id } }
                ?: fats.firstOrNull { it.code == initial.fatCode && initial.fatCode.isNotBlank() }?.id
                ?: ""
        )
    }
    var selectedPortNumber by remember { mutableLongStateOf(initial.portNumber) }
    var installationType by remember {
        mutableStateOf(InstallationKind.fromRaw(initial.installationType).name)
    }
    var clientName by remember { mutableStateOf(initial.clientName) }
    var clientIdNumber by remember { mutableStateOf(initial.clientIdNumber) }
    var clientPhone by remember { mutableStateOf(initial.clientPhone) }
    var address by remember { mutableStateOf(initial.address) }
    var lat by remember { mutableStateOf(if (initial.latitude == 0.0) "" else initial.latitude.toString()) }
    var lng by remember { mutableStateOf(if (initial.longitude == 0.0) "" else initial.longitude.toString()) }
    var visitDateIso by remember { mutableStateOf(initial.visitDate.ifBlank { todayIso() }) }
    var fatPowerText by remember {
        mutableStateOf(if (initial.fatPowerDbm == 0.0) "" else initial.fatPowerDbm.toString())
    }
    var rosetaPowerText by remember {
        mutableStateOf(if (initial.rosetaPowerDbm == 0.0) "" else initial.rosetaPowerDbm.toString())
    }
    var dropMetersText by remember {
        mutableStateOf(if (initial.dropMeters == 0.0) "" else initial.dropMeters.toString())
    }
    var crew by remember { mutableStateOf(initial.crew) }
    var sheetPhotoUri by remember { mutableStateOf(initial.sheetPhotoUri) }

    // Repair-specific fields (at the bottom of the form)
    var reportId by remember { mutableStateOf(initial.reportId) }
    var repairDateIso by remember { mutableStateOf(initial.repairDate.ifBlank { todayIso() }) }
    var repairComments by remember { mutableStateOf(initial.repairComments) }
    var status by remember { mutableStateOf(initial.status) }

    var showVisitDatePicker by remember { mutableStateOf(false) }
    var showRepairDatePicker by remember { mutableStateOf(false) }

    fun preloadFromInstallation(inst: SupportTicket) {
        sourceInstallationId = inst.id
        preloadedLabel = buildString {
            append(inst.clientName.ifBlank { inst.title })
            if (inst.clientIdNumber.isNotBlank()) append(" · CI ${inst.clientIdNumber}")
        }
        area = inst.area
        selectedCentralId = inst.centralId.takeIf { id -> centrals.any { it.id == id } }
            ?: centrals.firstOrNull { it.code == inst.centralCode && inst.centralCode.isNotBlank() }?.id
            ?: ""
        selectedOdnId = inst.odnId.takeIf { id -> odns.any { it.id == id } }
            ?: odns.firstOrNull { it.code == inst.odnCode && inst.odnCode.isNotBlank() }?.id
            ?: ""
        val resolvedFatId = inst.fatId.takeIf { id -> fats.any { it.id == id } }
            ?: fats.firstOrNull { it.code == inst.fatCode && inst.fatCode.isNotBlank() }?.id
            ?: ""
        selectedFatId = resolvedFatId
        baselineFatId = resolvedFatId
        selectedPortNumber = inst.portNumber
        baselinePortNumber = inst.portNumber
        installationType = InstallationKind.fromRaw(inst.installationType).name
        clientName = inst.clientName
        clientIdNumber = inst.clientIdNumber
        clientPhone = inst.clientPhone
        address = inst.address
        lat = if (inst.latitude == 0.0) "" else inst.latitude.toString()
        lng = if (inst.longitude == 0.0) "" else inst.longitude.toString()
        visitDateIso = inst.visitDate.ifBlank { todayIso() }
        fatPowerText = if (inst.fatPowerDbm == 0.0) "" else inst.fatPowerDbm.toString()
        rosetaPowerText = if (inst.rosetaPowerDbm == 0.0) "" else inst.rosetaPowerDbm.toString()
        dropMetersText = if (inst.dropMeters == 0.0) "" else inst.dropMeters.toString()
        crew = inst.crew
        sheetPhotoUri = inst.sheetPhotoUri
        searchQuery = ""
        showSearchBox = false
        onMessage("Datos precargados desde la instalación de ${inst.clientName}.")
    }

    val matchingInstallations = remember(installations, searchQuery) {
        val needle = searchQuery.trim().lowercase()
        val list = if (needle.isEmpty()) {
            installations
        } else {
            installations.filter { inst ->
                inst.clientName.lowercase().contains(needle) ||
                    inst.clientIdNumber.lowercase().contains(needle) ||
                    inst.clientPhone.lowercase().contains(needle) ||
                    inst.address.lowercase().contains(needle) ||
                    inst.centralCode.lowercase().contains(needle) ||
                    inst.odnCode.lowercase().contains(needle) ||
                    inst.fatCode.lowercase().contains(needle) ||
                    inst.crew.lowercase().contains(needle) ||
                    inst.areaEnum.label.lowercase().contains(needle) ||
                    inst.visitDate.lowercase().contains(needle) ||
                    inst.ticketCode.lowercase().contains(needle) ||
                    (inst.portNumber > 0L && "p${inst.portNumber}".contains(needle)) ||
                    (inst.portNumber > 0L && inst.portNumber.toString() == needle)
            }
        }
        list.take(8)
    }

    // Cascading filtered lists
    val areaCentrals = remember(centrals, area) {
        centrals.filter { it.area == area }
    }
    val centralOdns = remember(odns, selectedCentralId) {
        if (selectedCentralId.isBlank()) emptyList()
        else odns.filter { it.centralId == selectedCentralId }
    }
    val odnFats = remember(fats, selectedOdnId) {
        if (selectedOdnId.isBlank()) emptyList()
        else fats.filter { it.odnId == selectedOdnId }
    }

    val selectedCentral = areaCentrals.firstOrNull { it.id == selectedCentralId }
    val selectedOdn = centralOdns.firstOrNull { it.id == selectedOdnId }
    val selectedFat = odnFats.firstOrNull { it.id == selectedFatId }

    LaunchedEffect(selectedFatId) {
        onObserveFatPorts(selectedFatId.ifBlank { null })
    }

    var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingCameraPath
        pendingCameraPath = null
        if (success && path != null) {
            val tempFile = File(path)
            if (tempFile.exists()) {
                val savedUri = copyPlanillaToInternalStorage(context, Uri.fromFile(tempFile))
                tempFile.delete()
                if (savedUri != null) {
                    sheetPhotoUri = savedUri
                    onMessage("Fotografía tomada y adjuntada correctamente.")
                } else {
                    onMessage("No se pudo guardar la fotografía.")
                }
            }
        } else if (path != null) {
            runCatching { File(path).delete() }
        }
    }

    fun launchCameraCapture() {
        val pair = createCameraCaptureFileAndUri(context)
        if (pair == null) {
            onMessage("No se pudo preparar la cámara.")
            return
        }
        val (file, uri) = pair
        pendingCameraPath = file.absolutePath
        runCatching {
            cameraLauncher.launch(uri)
        }.onFailure {
            pendingCameraPath = null
            file.delete()
            onMessage("No se encontró una app de cámara disponible.")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            onMessage("Permiso de cámara denegado. Puedes seleccionar una foto desde la galería.")
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedUri = copyPlanillaToInternalStorage(context, uri)
            if (savedUri != null) {
                sheetPhotoUri = savedUri
                onMessage("Foto de planilla adjuntada correctamente.")
            } else {
                sheetPhotoUri = uri.toString()
                onMessage("Foto de planilla seleccionada.")
            }
        }
    }

    // Available ports: keep the preloaded/current port selectable + show all LIBRE ports on the selected FAT
    val selectablePorts = remember(activeFatPortsState, selectedFatId, baselineFatId, baselinePortNumber) {
        val allPorts = (activeFatPortsState as? UiState.Success)?.data.orEmpty()
        allPorts.filter { port ->
            port.status == PortStatus.LIBRE.name ||
                (selectedFatId == baselineFatId && baselinePortNumber > 0L && port.portNumber == baselinePortNumber)
        }.sortedBy { it.portNumber }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        modifier = Modifier.testTag("repair_form_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Sticky Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEditing) "Editar Reparación" else "Nueva Reparación",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = AbaNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Text(
                        text = "Busca una instalación y registra el reporte sin alterar el original",
                        style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("repair_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar formulario", tint = AbaNavy)
                }
            }

            HorizontalDivider(color = Color(0xFFE8EEF8))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // SECTION 0: Search bar to preload from previous Installations
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AbaCobalt.copy(alpha = 0.06f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AbaCobalt.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (preloadedLabel.isNotBlank() && !showSearchBox) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Rounded.Search
                                    },
                                    contentDescription = null,
                                    tint = if (preloadedLabel.isNotBlank() && !showSearchBox) AbaSuccess else AbaCobalt,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (preloadedLabel.isNotBlank() && !showSearchBox) {
                                        "Instalación cargada"
                                    } else {
                                        "Buscar instalación previa"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = AbaNavy,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                            }
                            if (preloadedLabel.isNotBlank() && !showSearchBox) {
                                TextButton(
                                    onClick = { showSearchBox = true },
                                    modifier = Modifier.testTag("repair_change_source_button")
                                ) {
                                    Text("Cambiar", color = AbaCobalt, fontWeight = FontWeight.Bold)
                                }
                            } else if (isEditing && showSearchBox) {
                                TextButton(onClick = { showSearchBox = false }) {
                                    Text("Ocultar", color = AbaTextSecondary)
                                }
                            }
                        }

                        if (preloadedLabel.isNotBlank() && !showSearchBox) {
                            Text(
                                text = "$preloadedLabel. Puedes editar cualquier campo; los datos originales de la instalación no se modificarán.",
                                style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary)
                            )
                        } else {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Cliente, cédula, teléfono, FAT, ODN, dirección...") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = AbaCobalt)
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { searchQuery = "" },
                                            modifier = Modifier.testTag("repair_search_clear")
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda", tint = AbaTextSecondary)
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedBorderColor = AbaCobalt,
                                    unfocusedBorderColor = AbaCobalt.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("repair_installation_search_input")
                            )

                            if (installations.isEmpty()) {
                                Text(
                                    text = "Aún no hay instalaciones registradas. Puedes completar los campos manualmente.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary)
                                )
                            } else if (matchingInstallations.isEmpty()) {
                                Text(
                                    text = "No se encontraron instalaciones para \"$searchQuery\".",
                                    style = MaterialTheme.typography.bodySmall.copy(color = AbaWarning, fontWeight = FontWeight.Medium)
                                )
                            } else {
                                Text(
                                    text = if (searchQuery.isBlank()) {
                                        "Instalaciones recientes (toca una para rellenar):"
                                    } else {
                                        "${matchingInstallations.size} coincidencia(s) (toca una para rellenar):"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary)
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 220.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    matchingInstallations.forEach { inst ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color.White,
                                            shadowElevation = 1.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { preloadFromInstallation(inst) }
                                                .testTag("repair_pick_inst_${inst.id}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = inst.clientName.ifBlank { inst.title },
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            color = AbaNavy,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = inst.areaEnum.shortLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = AbaCobalt,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    )
                                                }
                                                Text(
                                                    text = buildString {
                                                        if (inst.clientIdNumber.isNotBlank()) append("CI ${inst.clientIdNumber} · ")
                                                        if (inst.centralCode.isNotBlank()) append("${inst.centralCode} · ")
                                                        if (inst.odnCode.isNotBlank()) append("${inst.odnCode} · ")
                                                        if (inst.fatCode.isNotBlank()) append("FAT ${inst.fatCode}")
                                                        if (inst.portNumber > 0L) append(" P#${inst.portNumber}")
                                                    }.ifBlank { inst.address },
                                                    style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // SECTION 1: Network Cascade (editable)
                FormSectionHeader(
                    icon = Icons.Rounded.Hub,
                    title = "1. Red y tipo de instalación"
                )

                Text("Área", style = MaterialTheme.typography.labelMedium.copy(color = AbaNavy))
                AreaPickerRow(area) { newArea ->
                    if (newArea != area) {
                        area = newArea
                        selectedCentralId = ""
                        selectedOdnId = ""
                        selectedFatId = ""
                        selectedPortNumber = 0L
                    }
                }

                CascadeDropdownField(
                    label = "Central (según área)",
                    selectedLabel = selectedCentral?.let { "${it.code} · ${it.name}" } ?: "",
                    placeholder = if (areaCentrals.isEmpty()) "No hay centrales en esta área" else "Selecciona una Central",
                    enabled = areaCentrals.isNotEmpty(),
                    items = areaCentrals,
                    itemLabel = { "${it.code} · ${it.name}" },
                    onSelect = { central ->
                        if (central.id != selectedCentralId) {
                            selectedCentralId = central.id
                            selectedOdnId = ""
                            selectedFatId = ""
                            selectedPortNumber = 0L
                        }
                    },
                    testTag = "repair_central_dropdown"
                )

                CascadeDropdownField(
                    label = "ODN (según central)",
                    selectedLabel = selectedOdn?.let { "${it.code} · ${it.name} (${it.splitterRatio})" } ?: "",
                    placeholder = when {
                        selectedCentralId.isBlank() -> "Primero selecciona una Central"
                        centralOdns.isEmpty() -> "No hay ODNs para esta central"
                        else -> "Selecciona una ODN"
                    },
                    enabled = centralOdns.isNotEmpty(),
                    items = centralOdns,
                    itemLabel = { "${it.code} · ${it.name} (${it.splitterRatio})" },
                    onSelect = { odn ->
                        if (odn.id != selectedOdnId) {
                            selectedOdnId = odn.id
                            selectedFatId = ""
                            selectedPortNumber = 0L
                        }
                    },
                    testTag = "repair_odn_dropdown"
                )

                Text("Tipo de instalación", style = MaterialTheme.typography.labelMedium.copy(color = AbaNavy))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InstallationKind.entries.forEach { kind ->
                        FilterChip(
                            selected = installationType == kind.name,
                            onClick = { installationType = kind.name },
                            label = { Text(kind.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AbaCobalt,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("repair_kind_${kind.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFFEEF2F9))

                // SECTION 2: Client Details (editable)
                FormSectionHeader(
                    icon = Icons.Rounded.Person,
                    title = "2. Datos del cliente y visita original"
                )

                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Nombre del cliente *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("repair_client_name")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = clientIdNumber,
                        onValueChange = { value ->
                            clientIdNumber = value.filter { it.isDigit() }.take(15)
                        },
                        label = { Text("Cédula") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("repair_client_id")
                    )
                    OutlinedTextField(
                        value = clientPhone,
                        onValueChange = { value ->
                            clientPhone = value.filter { it.isDigit() || it == '+' || it == '-' || it == ' ' }.take(20)
                        },
                        label = { Text("Teléfono") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("repair_client_phone")
                    )
                }

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Dirección del domicilio") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("repair_address")
                )

                GpsCaptureRow(
                    latText = lat,
                    lngText = lng,
                    onLatChange = { lat = it },
                    onLngChange = { lng = it },
                    onMessage = onMessage
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showVisitDatePicker = true }
                        .testTag("repair_visit_date")
                ) {
                    OutlinedTextField(
                        value = formatIsoToDisplay(visitDateIso),
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("Fecha de visita original") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = "Seleccionar fecha de visita",
                                tint = AbaCobalt
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledTrailingIconColor = AbaCobalt
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(color = Color(0xFFEEF2F9))

                // SECTION 3: FAT & Port (editable)
                FormSectionHeader(
                    icon = Icons.Rounded.Router,
                    title = "3. FAT y puerto (editable)"
                )

                CascadeDropdownField(
                    label = "FAT (según ODN seleccionada)",
                    selectedLabel = selectedFat?.let { "${it.code} · ${it.name} (${it.freePorts}/${it.totalPorts} libres)" } ?: "",
                    placeholder = when {
                        selectedOdnId.isBlank() -> "Primero selecciona una ODN"
                        odnFats.isEmpty() -> "No hay FATs para esta ODN"
                        else -> "Selecciona una FAT"
                    },
                    enabled = odnFats.isNotEmpty(),
                    items = odnFats,
                    itemLabel = { "${it.code} · ${it.name} (${it.freePorts}/${it.totalPorts} libres)" },
                    onSelect = { fat ->
                        if (fat.id != selectedFatId) {
                            selectedFatId = fat.id
                            selectedPortNumber = if (fat.id == baselineFatId) baselinePortNumber else 0L
                        }
                    },
                    testTag = "repair_fat_dropdown"
                )

                if (selectedFat != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AbaIceBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Puerto asignado / cambio de puerto",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = AbaNavy,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                if (selectedPortNumber > 0L) {
                                    Text(
                                        text = "P#$selectedPortNumber",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = AbaCobalt,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }

                            when (activeFatPortsState) {
                                is UiState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = AbaCobalt)
                                        Text("Consultando puertos...", style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary))
                                    }
                                }
                                is UiState.Error -> {
                                    Text(
                                        text = "No se pudieron cargar los puertos: ${activeFatPortsState.message}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = AbaDanger)
                                    )
                                }
                                is UiState.Success -> {
                                    if (selectablePorts.isEmpty()) {
                                        Text(
                                            text = "No hay puertos libres adicionales en esta FAT.",
                                            style = MaterialTheme.typography.bodySmall.copy(color = AbaWarning)
                                        )
                                    } else {
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            selectablePorts.forEach { port ->
                                                val isSel = selectedPortNumber == port.portNumber
                                                val isOriginal = selectedFatId == baselineFatId && port.portNumber == baselinePortNumber
                                                FilterChip(
                                                    selected = isSel,
                                                    onClick = { selectedPortNumber = port.portNumber },
                                                    label = {
                                                        Text(
                                                            text = if (isOriginal) "P${port.portNumber} (actual)" else "P${port.portNumber}",
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1
                                                        )
                                                    },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = AbaCobalt,
                                                        selectedLabelColor = Color.White,
                                                        containerColor = AbaSuccess.copy(alpha = 0.14f),
                                                        labelColor = AbaSuccess
                                                    ),
                                                    modifier = Modifier.testTag("repair_port_chip_${port.portNumber}")
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Info,
                                                contentDescription = null,
                                                tint = AbaCobalt,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Los cambios de puerto se guardan solo en la tabla reparaciones; la instalación original permanece intacta.",
                                                style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFFEEF2F9))

                // SECTION 4: Optical Levels & Drop Material (editable)
                FormSectionHeader(
                    icon = Icons.Rounded.Speed,
                    title = "4. Potencia óptica y cable drop"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = fatPowerText,
                        onValueChange = { input -> fatPowerText = sanitizeNegativeDecimal(input) },
                        label = { Text("Pot. FAT (dBm)") },
                        placeholder = { Text("-18.5") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("repair_fat_power")
                    )
                    OutlinedTextField(
                        value = rosetaPowerText,
                        onValueChange = { input -> rosetaPowerText = sanitizeNegativeDecimal(input) },
                        label = { Text("Pot. Roseta (dBm)") },
                        placeholder = { Text("-20.1") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("repair_roseta_power")
                    )
                }

                OutlinedTextField(
                    value = dropMetersText,
                    onValueChange = { input ->
                        dropMetersText = input.filter { it.isDigit() || it == '.' }.take(8)
                    },
                    label = { Text("Metros Drop (m)") },
                    placeholder = { Text("50") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("repair_drop_meters")
                )

                HorizontalDivider(color = Color(0xFFEEF2F9))

                // SECTION 5: Crew & Sheet Photo (editable)
                FormSectionHeader(
                    icon = Icons.Rounded.Groups,
                    title = "5. Cuadrilla y foto planilla"
                )

                OutlinedTextField(
                    value = crew,
                    onValueChange = { crew = it.take(500) },
                    label = { Text("Cuadrilla (integrantes / vehículo / observaciones)") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("repair_crew")
                )

                Text("Foto planilla", style = MaterialTheme.typography.labelMedium.copy(color = AbaNavy))
                if (sheetPhotoUri.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, AbaCobalt.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                    ) {
                        AsyncImage(
                            model = Uri.parse(sheetPhotoUri),
                            contentDescription = "Vista previa de la foto de planilla",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .background(AbaIceBg)
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.58f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                        ) {
                            IconButton(
                                onClick = { sheetPhotoUri = "" },
                                modifier = Modifier.testTag("repair_remove_photo")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Quitar foto de planilla",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val hasCam = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCam) {
                                launchCameraCapture()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("repair_take_photo_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tomar foto", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("repair_attach_photo_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Galería", maxLines = 1)
                    }
                }

                HorizontalDivider(color = Color(0xFFEEF2F9))

                // SECTION 6: Repair Report Fields (explicitly requested at the end)
                FormSectionHeader(
                    icon = Icons.Rounded.Assignment,
                    title = "6. Datos del reporte de reparación"
                )

                OutlinedTextField(
                    value = reportId,
                    onValueChange = { value -> reportId = value.take(60) },
                    label = { Text("Número ID de reporte *") },
                    placeholder = { Text("Ej. 10482 o REP-10482") },
                    singleLine = true,
                    supportingText = {
                        Text("Se registrará con este ID en la tabla reparaciones sin modificar la instalación original.")
                    },
                    modifier = Modifier.fillMaxWidth().testTag("repair_report_id_input")
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showRepairDatePicker = true }
                        .testTag("repair_date_input")
                ) {
                    OutlinedTextField(
                        value = formatIsoToDisplay(repairDateIso),
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("Fecha de reparación *") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = "Seleccionar fecha de reparación",
                                tint = AbaCobalt
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledTrailingIconColor = AbaCobalt
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = repairComments,
                    onValueChange = { repairComments = it.take(1000) },
                    label = { Text("Comentarios de la reparación") },
                    placeholder = { Text("Describe la falla encontrada, acciones realizadas, cambio de puerto, conectores o drop...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("repair_comments_input")
                )

                Text("Estado", style = MaterialTheme.typography.labelMedium.copy(color = AbaNavy))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TicketStatus.entries.forEach { s ->
                        FilterChip(
                            selected = status == s.name,
                            onClick = { status = s.name },
                            label = { Text(s.label, maxLines = 1) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            HorizontalDivider(color = Color(0xFFE8EEF8))

            // Sticky Action Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        val trimmedName = clientName.trim()
                        val trimmedReportId = reportId.trim()
                        if (trimmedName.length < 2) {
                            onMessage("Selecciona una instalación o ingresa el nombre del cliente.")
                            return@Button
                        }
                        if (trimmedReportId.isEmpty()) {
                            onMessage("Ingresa el número ID de reporte para registrar la reparación.")
                            return@Button
                        }
                        val fatDbm = parseNegativeDbm(fatPowerText)
                        if (fatDbm == null) {
                            onMessage("Potencia FAT inválida (debe ser un número negativo entre -60 y -0.1).")
                            return@Button
                        }
                        val rosetaDbm = parseNegativeDbm(rosetaPowerText)
                        if (rosetaDbm == null) {
                            onMessage("Potencia Roseta inválida (debe ser un número negativo entre -60 y -0.1).")
                            return@Button
                        }
                        val dropM = dropMetersText.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
                        if (dropM < 0.0 || dropM > 10000.0) {
                            onMessage("Metros Drop debe estar entre 0 y 10000.")
                            return@Button
                        }

                        val repair = initial.copy(
                            reportId = trimmedReportId,
                            sourceInstallationId = sourceInstallationId,
                            clientName = trimmedName,
                            clientIdNumber = clientIdNumber.trim(),
                            clientPhone = clientPhone.trim(),
                            centralId = selectedCentral?.id ?: initial.centralId,
                            centralCode = selectedCentral?.code ?: initial.centralCode,
                            odnId = selectedOdn?.id ?: initial.odnId,
                            odnCode = selectedOdn?.code ?: initial.odnCode,
                            fatId = selectedFat?.id ?: initial.fatId,
                            fatCode = selectedFat?.code ?: initial.fatCode,
                            portNumber = selectedPortNumber,
                            installationType = installationType,
                            visitDate = visitDateIso,
                            fatPowerDbm = fatDbm,
                            rosetaPowerDbm = rosetaDbm,
                            dropMeters = dropM,
                            crew = crew.trim(),
                            sheetPhotoUri = sheetPhotoUri,
                            area = area,
                            status = status,
                            address = address.trim(),
                            latitude = lat.toDoubleOrNull() ?: 0.0,
                            longitude = lng.toDoubleOrNull() ?: 0.0,
                            repairDate = repairDateIso.ifBlank { todayIso() },
                            repairComments = repairComments.trim()
                        )
                        onSave(repair)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("repair_save_button")
                ) {
                    Text(if (isEditing) "Actualizar" else "Registrar reparación", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showVisitDatePicker) {
        val initialMillis = remember(visitDateIso) { isoToUtcMillis(visitDateIso) }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showVisitDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            visitDateIso = utcMillisToIso(millis)
                        }
                        showVisitDatePicker = false
                    }
                ) { Text("Aceptar", color = AbaCobalt, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showVisitDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showRepairDatePicker) {
        val initialMillis = remember(repairDateIso) { isoToUtcMillis(repairDateIso) }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showRepairDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            repairDateIso = utcMillisToIso(millis)
                        }
                        showRepairDatePicker = false
                    }
                ) { Text("Aceptar", color = AbaCobalt, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showRepairDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
