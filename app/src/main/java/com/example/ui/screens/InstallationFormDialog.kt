package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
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
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.FatPort
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOdn
import com.example.data.InstallationKind
import com.example.data.PortStatus
import com.example.data.SupportTicket
import com.example.data.SupportType
import com.example.data.TicketStatus
import com.example.data.UiState
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaDanger
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaMagenta
import com.example.ui.theme.AbaNavy
import com.example.ui.theme.AbaSuccess
import com.example.ui.theme.AbaTextSecondary
import com.example.ui.theme.AbaWarning
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallationFormDialog(
    initial: SupportTicket,
    centrals: List<FiberCentral>,
    odns: List<FiberOdn>,
    fats: List<FatTerminal>,
    activeFatPortsState: UiState<List<FatPort>>,
    onObserveFatPorts: (String?) -> Unit,
    onDismiss: () -> Unit,
    onSave: (SupportTicket, SupportTicket?) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val isEditing = initial.id.isNotBlank()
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
    var status by remember { mutableStateOf(initial.status) }
    var showDatePicker by remember { mutableStateOf(false) }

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

    // Observe ports for currently selected FAT in real time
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

    // Filter available (LIBRE) ports for selected FAT; include initial port when editing same FAT
    val availablePorts = remember(activeFatPortsState, selectedFatId, initial.fatId, initial.portNumber) {
        val allPorts = (activeFatPortsState as? UiState.Success)?.data.orEmpty()
        allPorts.filter { port ->
            port.status == PortStatus.LIBRE.name ||
                (isEditing && selectedFatId == initial.fatId && port.portNumber == initial.portNumber)
        }.sortedBy { it.portNumber }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        modifier = Modifier.testTag("installation_form_sheet")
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
                        text = if (isEditing) "Editar Instalación" else "Nueva Instalación",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = AbaNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Text(
                        text = "Asigna red, cliente, puerto disponible y planilla",
                        style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("installation_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar formulario", tint = AbaNavy)
                }
            }

            HorizontalDivider(color = Color(0xFFE8EEF8))

            // Scrollable form body
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // SECTION 1: Network Cascade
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
                    testTag = "install_central_dropdown"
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
                    testTag = "install_odn_dropdown"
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
                            modifier = Modifier.testTag("install_kind_${kind.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFFEEF2F9))

                // SECTION 2: Client Details
                FormSectionHeader(
                    icon = Icons.Rounded.Person,
                    title = "2. Datos del cliente y visita"
                )

                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Nombre del cliente *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("install_client_name")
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
                        modifier = Modifier.weight(1f).testTag("install_client_id")
                    )
                    OutlinedTextField(
                        value = clientPhone,
                        onValueChange = { value ->
                            clientPhone = value.filter { it.isDigit() || it == '+' || it == '-' || it == ' ' }.take(20)
                        },
                        label = { Text("Teléfono") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("install_client_phone")
                    )
                }

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Dirección del domicilio") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("install_address")
                )

                GpsCaptureRow(
                    latText = lat,
                    lngText = lng,
                    onLatChange = { lat = it },
                    onLngChange = { lng = it },
                    onMessage = onMessage
                )

                // Visit Date Picker Field
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                        .testTag("install_visit_date")
                ) {
                    OutlinedTextField(
                        value = formatIsoToDisplay(visitDateIso),
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("Fecha de visita") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = "Seleccionar fecha de visita",
                                tint = AbaCobalt
                            )
                        },
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledTrailingIconColor = AbaCobalt
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(color = Color(0xFFEEF2F9))

                // SECTION 3: FAT & Port Assignment
                FormSectionHeader(
                    icon = Icons.Rounded.Router,
                    title = "3. FAT y puerto disponible"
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
                            selectedPortNumber = if (isEditing && fat.id == initial.fatId) initial.portNumber else 0L
                        }
                    },
                    testTag = "install_fat_dropdown"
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
                                    text = "Puertos disponibles",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = AbaNavy,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                when (activeFatPortsState) {
                                    is UiState.Success -> {
                                        Text(
                                            text = "${availablePorts.size} libres de ${selectedFat.totalPorts}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (availablePorts.isEmpty()) AbaDanger else AbaSuccess,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    else -> Unit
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
                                        Text("Consultando puertos libres...", style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary))
                                    }
                                }
                                is UiState.Error -> {
                                    Text(
                                        text = "No se pudieron cargar los puertos: ${activeFatPortsState.message}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = AbaDanger)
                                    )
                                }
                                is UiState.Success -> {
                                    if (availablePorts.isEmpty()) {
                                        Text(
                                            text = "Esta FAT no tiene puertos en estado LIBRE disponibles.",
                                            style = MaterialTheme.typography.bodySmall.copy(color = AbaWarning, fontWeight = FontWeight.Medium)
                                        )
                                    } else {
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            availablePorts.forEach { port ->
                                                val isSel = selectedPortNumber == port.portNumber
                                                FilterChip(
                                                    selected = isSel,
                                                    onClick = { selectedPortNumber = port.portNumber },
                                                    label = {
                                                        Text(
                                                            text = "P${port.portNumber}",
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
                                                    modifier = Modifier.testTag("install_port_chip_${port.portNumber}")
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
                                                text = if (selectedPortNumber > 0L) {
                                                    "El Puerto #$selectedPortNumber pasará automáticamente a estado OCUPADO al guardar."
                                                } else {
                                                    "Selecciona un puerto libre para asignarlo y marcarlo como OCUPADO."
                                                },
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

                // SECTION 4: Optical Levels & Drop Material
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
                        modifier = Modifier.weight(1f).testTag("install_fat_power")
                    )
                    OutlinedTextField(
                        value = rosetaPowerText,
                        onValueChange = { input -> rosetaPowerText = sanitizeNegativeDecimal(input) },
                        label = { Text("Pot. Roseta (dBm)") },
                        placeholder = { Text("-20.1") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("install_roseta_power")
                    )
                }

                Text(
                    text = "Los valores de potencia óptica se registran en negativo (ej. -18.5 dBm).",
                    style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary)
                )

                OutlinedTextField(
                    value = dropMetersText,
                    onValueChange = { input ->
                        dropMetersText = input.filter { it.isDigit() || it == '.' }.take(8)
                    },
                    label = { Text("Metros Drop (m)") },
                    placeholder = { Text("50") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("install_drop_meters")
                )

                HorizontalDivider(color = Color(0xFFEEF2F9))

                // SECTION 5: Crew & Sheet Photo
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
                    modifier = Modifier.fillMaxWidth().testTag("install_crew")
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
                                .height(180.dp)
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
                                modifier = Modifier.testTag("install_remove_photo")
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
                            .testTag("install_take_photo_button")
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
                            .testTag("install_attach_photo_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Galería", maxLines = 1)
                    }
                }

                HorizontalDivider(color = Color(0xFFEEF2F9))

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
                        if (trimmedName.length < 2) {
                            onMessage("Ingresa el nombre del cliente.")
                            return@Button
                        }
                        if (selectedCentral == null) {
                            onMessage("Selecciona una Central para el área elegida.")
                            return@Button
                        }
                        if (selectedOdn == null) {
                            onMessage("Selecciona una ODN perteneciente a la Central.")
                            return@Button
                        }
                        if (selectedFat == null) {
                            onMessage("Selecciona una FAT perteneciente a la ODN.")
                            return@Button
                        }
                        if (selectedPortNumber <= 0L) {
                            onMessage("Selecciona un puerto disponible de la FAT.")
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

                        val kindLabel = InstallationKind.fromRaw(installationType).label
                        val updated = initial.copy(
                            ticketCode = initial.ticketCode.trim().uppercase().ifBlank { "INS-${(100..999).random()}" },
                            type = SupportType.INSTALACION.name,
                            title = "$kindLabel · $trimmedName".take(120),
                            clientName = trimmedName,
                            contractNumber = clientIdNumber.ifBlank { initial.contractNumber },
                            centralId = selectedCentral.id,
                            centralCode = selectedCentral.code,
                            odnId = selectedOdn.id,
                            odnCode = selectedOdn.code,
                            fatId = selectedFat.id,
                            fatCode = selectedFat.code,
                            portNumber = selectedPortNumber,
                            installationType = installationType,
                            clientIdNumber = clientIdNumber.trim(),
                            clientPhone = clientPhone.trim(),
                            visitDate = visitDateIso,
                            fatPowerDbm = fatDbm,
                            rosetaPowerDbm = rosetaDbm,
                            dropMeters = dropM,
                            crew = crew.trim(),
                            sheetPhotoUri = sheetPhotoUri,
                            area = area,
                            priority = initial.priority.ifBlank { "MEDIA" },
                            status = status,
                            address = address.trim(),
                            latitude = lat.toDoubleOrNull() ?: 0.0,
                            longitude = lng.toDoubleOrNull() ?: 0.0,
                            notes = crew.trim().take(500)
                        )
                        onSave(updated, if (isEditing) initial else null)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("install_save_button")
                ) {
                    Text(if (isEditing) "Actualizar" else "Guardar instalación", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(visitDateIso) { isoToUtcMillis(visitDateIso) }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            visitDateIso = utcMillisToIso(millis)
                        }
                        showDatePicker = false
                    }
                ) { Text("Aceptar", color = AbaCobalt, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
internal fun FormSectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(AbaMagenta.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = AbaMagenta, modifier = Modifier.size(16.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                color = AbaNavy,
                fontWeight = FontWeight.ExtraBold
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> CascadeDropdownField(
    label: String,
    selectedLabel: String,
    placeholder: String,
    enabled: Boolean,
    items: List<T>,
    itemLabel: (T) -> String,
    onSelect: (T) -> Unit,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = !expanded },
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
            singleLine = true,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = enabled)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false }
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(itemLabel(item)) },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    }
                )
            }
        }
    }
}

internal fun sanitizeNegativeDecimal(input: String): String {
    val cleaned = input.replace(',', '.').filter { it.isDigit() || it == '.' || it == '-' }
    if (cleaned.isEmpty()) return ""
    val unsigned = cleaned.replace("-", "")
    if (unsigned.isEmpty()) return "-"
    return "-${unsigned.take(6)}"
}

internal fun parseNegativeDbm(raw: String): Double? {
    val trimmed = raw.trim().replace(',', '.')
    if (trimmed.isEmpty()) return 0.0
    val parsed = trimmed.toDoubleOrNull() ?: return null
    val normalized = if (parsed > 0.0) -abs(parsed) else parsed
    return if (normalized in -60.0..0.0) normalized else null
}

internal fun todayIso(): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(Date())
}

internal fun formatIsoToDisplay(iso: String): String {
    if (iso.isBlank()) return ""
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        parser.parse(iso)?.let { formatter.format(it) } ?: iso
    }.getOrDefault(iso)
}

internal fun isoToUtcMillis(iso: String): Long {
    return runCatching {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        fmt.parse(iso)?.time ?: System.currentTimeMillis()
    }.getOrDefault(System.currentTimeMillis())
}

internal fun utcMillisToIso(millis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(Date(millis))
}

internal fun copyPlanillaToInternalStorage(context: Context, uri: Uri): String? {
    return runCatching {
        val dir = File(context.filesDir, "planillas").apply { mkdirs() }
        val dest = File(dir, "planilla_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output ->
                input.copyTo(output)
            }
        } ?: return null
        Uri.fromFile(dest).toString()
    }.getOrNull()
}

internal fun createCameraCaptureFileAndUri(context: Context): Pair<File, Uri>? {
    return runCatching {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        file to uri
    }.getOrNull()
}

