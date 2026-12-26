package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CentralStatus
import com.example.data.FatStatus
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOnu
import com.example.data.NetworkArea
import com.example.data.OnuStatus
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaDanger
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaMagenta
import com.example.ui.theme.AbaNavy
import com.example.ui.theme.AbaSuccess
import com.example.ui.theme.AbaSuccessContainer
import com.example.ui.theme.AbaTextSecondary
import com.example.ui.theme.AbaWarning
import com.example.ui.theme.AbaWarningContainer
import com.example.util.LocationHelper
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun NetworkScreen(
    selectedTab: Int,
    onTabChange: (Int) -> Unit,
    selectedArea: NetworkArea?,
    onSelectArea: (NetworkArea?) -> Unit,
    centrals: List<FiberCentral>,
    onus: List<FiberOnu>,
    fats: List<FatTerminal>,
    onSaveCentral: (FiberCentral, () -> Unit) -> Unit,
    onSaveOnu: (FiberOnu, () -> Unit) -> Unit,
    onSaveFat: (FatTerminal, () -> Unit) -> Unit,
    onDeleteItem: (collection: String, id: String, label: String) -> Unit,
    onInfoMessage: (String) -> Unit
) {
    val tabs = listOf("Centrales", "ONUs", "FATs")
    val safeTab = selectedTab.coerceIn(0, 2)
    var showCentralDialog by remember { mutableStateOf<FiberCentral?>(null) }
    var showOnuDialog by remember { mutableStateOf<FiberOnu?>(null) }
    var showFatDialog by remember { mutableStateOf<FatTerminal?>(null) }
    var deleteConfirm by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val filteredCentrals = centrals.filter { selectedArea == null || it.area == selectedArea.name }
    val filteredOnus = onus.filter { selectedArea == null || it.area == selectedArea.name }
    val filteredFats = fats.filter { selectedArea == null || it.area == selectedArea.name }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbaIceBg)
            .testTag("network_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PrimaryTabRow(
                selectedTabIndex = safeTab,
                containerColor = Color.White,
                contentColor = AbaCobalt
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = safeTab == idx,
                        onClick = { onTabChange(idx) },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (safeTab == idx) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("network_tab_$idx")
                    )
                }
            }

            AreaFilterStrip(
                selectedArea = selectedArea,
                onSelect = onSelectArea,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 128.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (safeTab) {
                    0 -> {
                        if (filteredCentrals.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "Sin centrales registradas",
                                    message = "Toca el botón + para registrar tu primera central por área (1–4) y coordenadas GPS."
                                )
                            }
                        } else {
                            items(filteredCentrals, key = { it.id }) { c ->
                                val active = c.status == CentralStatus.ACTIVA.name
                                NetworkItemCard(
                                    code = c.code,
                                    title = c.name,
                                    area = c.areaEnum,
                                    statusLabel = c.statusEnum.label,
                                    statusColor = if (active) AbaSuccess else AbaWarning,
                                    statusBg = if (active) AbaSuccessContainer else AbaWarningContainer,
                                    detailLine = "${c.capacityPorts} puertos · ${c.address}",
                                    gpsLine = String.format(Locale.US, "%.5f, %.5f", c.latitude, c.longitude),
                                    onEdit = { showCentralDialog = c },
                                    onDelete = { deleteConfirm = Triple("centrals", c.id, c.code) }
                                )
                            }
                        }
                    }

                    1 -> {
                        if (filteredOnus.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "Sin ONUs registradas",
                                    message = "Registra los equipos ONU instalados con su serial, potencia óptica (dBm) y FAT vinculada."
                                )
                            }
                        } else {
                            items(filteredOnus, key = { it.id }) { o ->
                                val onuColor = when (o.statusEnum) {
                                    OnuStatus.ACTIVA -> AbaSuccess
                                    OnuStatus.PENDIENTE -> AbaWarning
                                    OnuStatus.SIN_SENAL -> AbaDanger
                                    OnuStatus.RETIRADA -> AbaTextSecondary
                                }
                                NetworkItemCard(
                                    code = o.serialNumber,
                                    title = o.clientName.ifBlank { "ONU sin cliente" },
                                    area = o.areaEnum,
                                    statusLabel = o.statusEnum.label,
                                    statusColor = onuColor,
                                    statusBg = onuColor.copy(alpha = 0.14f),
                                    detailLine = "Modelo: ${o.model.ifBlank { "Estándar" }} · FAT: ${o.fatCode.ifBlank { "—" }} · ${o.opticalPowerDbm} dBm",
                                    gpsLine = String.format(Locale.US, "%.5f, %.5f", o.latitude, o.longitude),
                                    onEdit = { showOnuDialog = o },
                                    onDelete = { deleteConfirm = Triple("onus", o.id, o.serialNumber) }
                                )
                            }
                        }
                    }

                    2 -> {
                        if (filteredFats.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "Sin terminales FAT",
                                    message = "Agrega cajas FAT con capacidad de puertos, potencia óptica (dBm) y GPS."
                                )
                            }
                        } else {
                            items(filteredFats, key = { it.id }) { f ->
                                val powerOk = f.opticalPowerDbm >= -24.0
                                val fatColor = when (f.statusEnum) {
                                    FatStatus.ACTIVA -> AbaSuccess
                                    FatStatus.PARCIAL -> AbaCobalt
                                    FatStatus.SATURADA -> AbaDanger
                                    FatStatus.PENDIENTE -> AbaWarning
                                }
                                NetworkItemCard(
                                    code = f.code,
                                    title = f.name,
                                    area = f.areaEnum,
                                    statusLabel = f.statusEnum.label,
                                    statusColor = fatColor,
                                    statusBg = fatColor.copy(alpha = 0.14f),
                                    detailLine = "Puertos: ${f.usedPorts}/${f.totalPorts} · ${f.opticalPowerDbm} dBm",
                                    gpsLine = String.format(Locale.US, "%.5f, %.5f", f.latitude, f.longitude),
                                    progress = f.occupancyRatio,
                                    progressColor = if (powerOk) fatColor else AbaDanger,
                                    onEdit = { showFatDialog = f },
                                    onDelete = { deleteConfirm = Triple("fats", f.id, f.code) }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                val defaultArea = selectedArea?.name ?: NetworkArea.AREA_1.name
                when (safeTab) {
                    0 -> showCentralDialog = FiberCentral(area = defaultArea, capacityPorts = 1024L)
                    1 -> {
                        val firstF = fats.firstOrNull()
                        showOnuDialog = FiberOnu(
                            fatId = firstF?.id ?: "",
                            fatCode = firstF?.code ?: "",
                            centralId = firstF?.centralId ?: "",
                            area = firstF?.area ?: defaultArea,
                            model = "Huawei HG8145V5",
                            opticalPowerDbm = -18.5
                        )
                    }
                    2 -> {
                        val firstC = centrals.firstOrNull()
                        showFatDialog = FatTerminal(
                            centralId = firstC?.id ?: "",
                            nodeCode = firstC?.code ?: "",
                            area = firstC?.area ?: defaultArea,
                            totalPorts = 16L,
                            usedPorts = 0L,
                            opticalPowerDbm = -18.5
                        )
                    }
                }
            },
            containerColor = AbaMagenta,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 104.dp)
                .testTag("network_add_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_item))
        }
    }

    showCentralDialog?.let { editing ->
        CentralFormDialog(
            initial = editing,
            onDismiss = { showCentralDialog = null },
            onSave = { onSaveCentral(it) { showCentralDialog = null } },
            onMessage = onInfoMessage
        )
    }

    showOnuDialog?.let { editing ->
        OnuFormDialog(
            initial = editing,
            centrals = centrals,
            fats = fats,
            onDismiss = { showOnuDialog = null },
            onSave = { onSaveOnu(it) { showOnuDialog = null } },
            onMessage = onInfoMessage
        )
    }

    showFatDialog?.let { editing ->
        FatFormDialog(
            initial = editing,
            centrals = centrals,
            onDismiss = { showFatDialog = null },
            onSave = { onSaveFat(it) { showFatDialog = null } },
            onMessage = onInfoMessage
        )
    }

    deleteConfirm?.let { (collection, id, label) ->
        AlertDialog(
            onDismissRequest = { deleteConfirm = null },
            title = { Text("Eliminar $label") },
            text = { Text("Esta acción eliminará el registro de Firebase de forma permanente.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteItem(collection, id, label)
                        deleteConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbaDanger)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirm = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
internal fun NetworkItemCard(
    code: String,
    title: String,
    area: NetworkArea,
    statusLabel: String,
    statusColor: Color,
    statusBg: Color,
    detailLine: String,
    gpsLine: String,
    progress: Float? = null,
    progressColor: Color = AbaCobalt,
    extraBadge: String? = null,
    extraBadgeColor: Color = AbaMagenta,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = areaColor(area.name).copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = code,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = areaColor(area.name),
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = area.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary)
                    )
                    if (extraBadge != null) {
                        StatusPill(extraBadge, extraBadgeColor.copy(alpha = 0.14f), extraBadgeColor)
                    }
                }
                StatusPill(statusLabel, statusBg, statusColor)
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(color = AbaNavy)
            )
            Text(
                text = detailLine,
                style = MaterialTheme.typography.bodyMedium.copy(color = AbaTextSecondary)
            )

            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = progressColor,
                    trackColor = progressColor.copy(alpha = 0.15f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = AbaCobalt,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = gpsLine,
                        style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary),
                        maxLines = 1
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.cd_edit_item),
                            tint = AbaCobalt,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.cd_delete_item),
                            tint = AbaDanger,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun EmptyStateCard(
    title: String,
    message: String,
    icon: ImageVector = Icons.Rounded.Router
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(AbaCobalt.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = AbaCobalt, modifier = Modifier.size(28.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium.copy(color = AbaNavy), textAlign = TextAlign.Center)
            Text(message, style = MaterialTheme.typography.bodyMedium.copy(color = AbaTextSecondary), textAlign = TextAlign.Center)
        }
    }
}

@Composable
internal fun GpsCaptureRow(
    latText: String,
    lngText: String,
    onLatChange: (String) -> Unit,
    onLngChange: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun fetchGps() {
        scope.launch {
            LocationHelper.getCurrentLocation(context)
                .onSuccess { coord ->
                    onLatChange(String.format(Locale.US, "%.6f", coord.latitude))
                    onLngChange(String.format(Locale.US, "%.6f", coord.longitude))
                    onMessage("Coordenadas GPS capturadas.")
                }
                .onFailure { onMessage(it.localizedMessage ?: "No se pudo obtener GPS.") }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) fetchGps()
        else onMessage("Permiso de ubicación denegado. Puedes escribir latitud y longitud manualmente.")
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = latText,
                onValueChange = onLatChange,
                label = { Text("Latitud") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = lngText,
                onValueChange = onLngChange,
                label = { Text("Longitud") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedButton(
            onClick = {
                if (LocationHelper.hasLocationPermission(context)) fetchGps()
                else permLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.MyLocation, contentDescription = stringResource(R.string.cd_capture_gps), modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Capturar GPS actual")
        }
    }
}

@Composable
internal fun AreaPickerRow(selected: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        NetworkArea.entries.forEach { area ->
            FilterChip(
                selected = selected == area.name,
                onClick = { onSelect(area.name) },
                label = { Text(area.shortLabel, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = areaColor(area.name),
                    selectedLabelColor = Color.White
                )
            )
        }
    }
}

@Composable
private fun CentralFormDialog(
    initial: FiberCentral,
    onDismiss: () -> Unit,
    onSave: (FiberCentral) -> Unit,
    onMessage: (String) -> Unit
) {
    var code by remember { mutableStateOf(initial.code) }
    var name by remember { mutableStateOf(initial.name) }
    var area by remember { mutableStateOf(initial.area) }
    var address by remember { mutableStateOf(initial.address) }
    var capacity by remember { mutableStateOf(initial.capacityPorts.toString()) }
    var status by remember { mutableStateOf(initial.status) }
    var lat by remember { mutableStateOf(if (initial.latitude == 0.0) "" else initial.latitude.toString()) }
    var lng by remember { mutableStateOf(if (initial.longitude == 0.0) "" else initial.longitude.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nueva Central" else "Editar Central") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Código (ej: CEN-01)") }, singleLine = true)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, singleLine = true)
                Text("Área", style = MaterialTheme.typography.labelMedium)
                AreaPickerRow(area) { area = it }
                Text("Estado", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CentralStatus.entries.forEach { st ->
                        FilterChip(selected = status == st.name, onClick = { status = st.name }, label = { Text(st.label, maxLines = 1) })
                    }
                }
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Dirección") }, singleLine = true)
                OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text("Capacidad (puertos)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                GpsCaptureRow(lat, lng, { lat = it }, { lng = it }, onMessage)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (code.isBlank() || name.isBlank()) {
                        onMessage("Completa código y nombre de la central.")
                        return@Button
                    }
                    onSave(
                        initial.copy(
                            code = code.trim(),
                            name = name.trim(),
                            area = area,
                            status = status,
                            address = address.trim(),
                            capacityPorts = capacity.toLongOrNull() ?: 256L,
                            latitude = lat.toDoubleOrNull() ?: 0.0,
                            longitude = lng.toDoubleOrNull() ?: 0.0
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt)
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun OnuFormDialog(
    initial: FiberOnu,
    centrals: List<FiberCentral>,
    fats: List<FatTerminal>,
    onDismiss: () -> Unit,
    onSave: (FiberOnu) -> Unit,
    onMessage: (String) -> Unit
) {
    var serial by remember { mutableStateOf(initial.serialNumber) }
    var model by remember { mutableStateOf(initial.model) }
    var clientName by remember { mutableStateOf(initial.clientName) }
    var fatId by remember { mutableStateOf(initial.fatId) }
    var fatCode by remember { mutableStateOf(initial.fatCode) }
    var centralId by remember { mutableStateOf(initial.centralId) }
    var area by remember { mutableStateOf(initial.area) }
    var power by remember { mutableStateOf(initial.opticalPowerDbm.toString()) }
    var status by remember { mutableStateOf(initial.status) }
    var notes by remember { mutableStateOf(initial.notes) }
    var lat by remember { mutableStateOf(if (initial.latitude == 0.0) "" else initial.latitude.toString()) }
    var lng by remember { mutableStateOf(if (initial.longitude == 0.0) "" else initial.longitude.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nueva ONU" else "Editar ONU") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = serial, onValueChange = { serial = it }, label = { Text("Serial ONU (ej: HWTC1A2B)") }, singleLine = true)
                OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Modelo") }, singleLine = true)
                OutlinedTextField(value = clientName, onValueChange = { clientName = it }, label = { Text("Cliente asignado") }, singleLine = true)
                if (fats.isNotEmpty()) {
                    Text("Terminal FAT asociada", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fats.forEach { f ->
                            FilterChip(
                                selected = fatId == f.id,
                                onClick = {
                                    fatId = f.id
                                    fatCode = f.code
                                    centralId = f.centralId
                                    area = f.area
                                },
                                label = { Text(f.code) }
                            )
                        }
                    }
                } else if (centrals.isNotEmpty()) {
                    Text("Central", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        centrals.forEach { c ->
                            FilterChip(
                                selected = centralId == c.id,
                                onClick = {
                                    centralId = c.id
                                    area = c.area
                                },
                                label = { Text(c.code) }
                            )
                        }
                    }
                }
                Text("Área", style = MaterialTheme.typography.labelMedium)
                AreaPickerRow(area) { area = it }
                Text("Estado ONU", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OnuStatus.entries.forEach { st ->
                        FilterChip(selected = status == st.name, onClick = { status = st.name }, label = { Text(st.label, maxLines = 1) })
                    }
                }
                OutlinedTextField(value = power, onValueChange = { power = it }, label = { Text("Potencia óptica (dBm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Observaciones") })
                GpsCaptureRow(lat, lng, { lat = it }, { lng = it }, onMessage)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (serial.isBlank()) {
                        onMessage("Ingresa el número serial de la ONU.")
                        return@Button
                    }
                    onSave(
                        initial.copy(
                            serialNumber = serial.trim().uppercase(),
                            model = model.trim(),
                            clientName = clientName.trim(),
                            fatId = fatId,
                            fatCode = fatCode.trim(),
                            centralId = centralId,
                            area = area,
                            opticalPowerDbm = power.toDoubleOrNull() ?: -18.5,
                            status = status,
                            notes = notes.trim(),
                            latitude = lat.toDoubleOrNull() ?: 0.0,
                            longitude = lng.toDoubleOrNull() ?: 0.0
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt)
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun FatFormDialog(
    initial: FatTerminal,
    centrals: List<FiberCentral>,
    onDismiss: () -> Unit,
    onSave: (FatTerminal) -> Unit,
    onMessage: (String) -> Unit
) {
    var code by remember { mutableStateOf(initial.code) }
    var name by remember { mutableStateOf(initial.name) }
    var centralId by remember { mutableStateOf(initial.centralId) }
    var nodeCode by remember { mutableStateOf(initial.nodeCode) }
    var area by remember { mutableStateOf(initial.area) }
    var totalPorts by remember { mutableStateOf(initial.totalPorts.toString()) }
    var usedPorts by remember { mutableStateOf(initial.usedPorts.toString()) }
    var power by remember { mutableStateOf(initial.opticalPowerDbm.toString()) }
    var lat by remember { mutableStateOf(if (initial.latitude == 0.0) "" else initial.latitude.toString()) }
    var lng by remember { mutableStateOf(if (initial.longitude == 0.0) "" else initial.longitude.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nueva Terminal FAT" else "Editar FAT") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Código (ej: FAT-101-A)") }, singleLine = true)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Ubicación / Nombre") }, singleLine = true)
                if (centrals.isNotEmpty()) {
                    Text("Central asociada", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        centrals.forEach { c ->
                            FilterChip(
                                selected = centralId == c.id,
                                onClick = {
                                    centralId = c.id
                                    nodeCode = c.code
                                    area = c.area
                                },
                                label = { Text(c.code) }
                            )
                        }
                    }
                }
                Text("Área", style = MaterialTheme.typography.labelMedium)
                AreaPickerRow(area) { area = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = totalPorts, onValueChange = { totalPorts = it }, label = { Text("Total pts") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = usedPorts, onValueChange = { usedPorts = it }, label = { Text("Usados") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = power, onValueChange = { power = it }, label = { Text("Potencia óptica (dBm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                GpsCaptureRow(lat, lng, { lat = it }, { lng = it }, onMessage)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (code.isBlank() || name.isBlank()) {
                        onMessage("Completa código y nombre de la FAT.")
                        return@Button
                    }
                    val tot = (totalPorts.toLongOrNull() ?: 16L).coerceIn(1L, 128L)
                    val usd = (usedPorts.toLongOrNull() ?: 0L).coerceIn(0L, tot)
                    val autoStatus = when {
                        usd >= tot -> FatStatus.SATURADA.name
                        usd > 0 -> FatStatus.PARCIAL.name
                        else -> FatStatus.ACTIVA.name
                    }
                    onSave(
                        initial.copy(
                            code = code.trim(),
                            name = name.trim(),
                            centralId = centralId,
                            nodeCode = nodeCode.ifBlank { "SIN-CEN" },
                            area = area,
                            totalPorts = tot,
                            usedPorts = usd,
                            opticalPowerDbm = power.toDoubleOrNull() ?: -18.5,
                            status = autoStatus,
                            latitude = lat.toDoubleOrNull() ?: 0.0,
                            longitude = lng.toDoubleOrNull() ?: 0.0
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt)
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
