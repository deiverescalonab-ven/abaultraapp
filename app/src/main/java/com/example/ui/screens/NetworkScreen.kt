package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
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
import com.example.data.FatPort
import com.example.data.FatStatus
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOdn
import com.example.data.NetworkArea
import com.example.data.UiState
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
    selectedCentralId: String?,
    onSelectCentral: (String?) -> Unit,
    selectedOdnId: String?,
    onSelectOdn: (String?) -> Unit,
    centrals: List<FiberCentral>,
    odns: List<FiberOdn>,
    fats: List<FatTerminal>,
    activeFatPortsState: UiState<List<FatPort>>,
    onObserveFatPorts: (String?) -> Unit,
    onSaveCentral: (FiberCentral, () -> Unit) -> Unit,
    onSaveOdn: (FiberOdn, () -> Unit) -> Unit,
    onSaveFat: (FatTerminal, () -> Unit) -> Unit,
    onUpdateFatPort: (FatTerminal, FatPort, () -> Unit) -> Unit,
    onDeleteItem: (collection: String, id: String, label: String) -> Unit,
    onInfoMessage: (String) -> Unit
) {
    val tabs = listOf("Centrales", "ODNs", "FATs")
    val safeTab = selectedTab.coerceIn(0, 2)

    var showCentralDialog by remember { mutableStateOf<FiberCentral?>(null) }
    var showOdnDialog by remember { mutableStateOf<FiberOdn?>(null) }
    var showFatDialog by remember { mutableStateOf<FatTerminal?>(null) }
    var managingPortsFat by remember { mutableStateOf<FatTerminal?>(null) }
    var deleteConfirm by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val selectedCentral = remember(selectedCentralId, centrals) {
        centrals.firstOrNull { it.id == selectedCentralId }
    }
    val selectedOdn = remember(selectedOdnId, odns) {
        odns.firstOrNull { it.id == selectedOdnId }
    }

    val filteredCentrals = centrals.filter { selectedArea == null || it.area == selectedArea.name }
    val odnsPool = if (selectedCentral != null) {
        odns.filter { it.centralId == selectedCentral.id }
    } else {
        odns.filter { selectedArea == null || it.area == selectedArea.name }
    }
    val fatsPool = when {
        selectedOdn != null -> fats.filter { it.odnId == selectedOdn.id }
        selectedCentral != null -> fats.filter { it.centralId == selectedCentral.id }
        else -> fats.filter { selectedArea == null || it.area == selectedArea.name }
    }

    // Keep open FAT synced with latest counts
    val activeFatForSheet = managingPortsFat?.let { open ->
        fats.firstOrNull { it.id == open.id } ?: open
    }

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

            // Hierarchy selector strip depending on active tab
            when (safeTab) {
                0 -> AreaFilterStrip(
                    selectedArea = selectedArea,
                    onSelect = onSelectArea,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )

                1 -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (selectedCentral != null) {
                            "Central seleccionada: ${selectedCentral.code} · ${selectedCentral.areaEnum.shortLabel}"
                        } else {
                            "Selecciona una Central para ver o crear sus ODNs"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = AbaNavy,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    if (centrals.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedCentral == null,
                                onClick = { onSelectCentral(null) },
                                label = { Text("Todas (${odns.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AbaCobalt,
                                    selectedLabelColor = Color.White
                                )
                            )
                            centrals.forEach { c ->
                                val count = odns.count { it.centralId == c.id }
                                FilterChip(
                                    selected = selectedCentral?.id == c.id,
                                    onClick = { onSelectCentral(c.id) },
                                    label = { Text("${c.code} ($count)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = areaColor(c.area),
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }

                2 -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val odnOptions = if (selectedCentral != null) {
                        odns.filter { it.centralId == selectedCentral.id }
                    } else odns

                    Text(
                        text = buildString {
                            append(selectedCentral?.let { "${it.code} → " } ?: "Todas las Centrales → ")
                            append(selectedOdn?.let { "${it.code}" } ?: "Todas las ODNs")
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = AbaNavy,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    if (odnOptions.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedOdn == null,
                                onClick = { onSelectOdn(null) },
                                label = { Text("Todas") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AbaCobalt,
                                    selectedLabelColor = Color.White
                                )
                            )
                            odnOptions.forEach { o ->
                                val fCount = fats.count { it.odnId == o.id }
                                FilterChip(
                                    selected = selectedOdn?.id == o.id,
                                    onClick = {
                                        onSelectCentral(o.centralId)
                                        onSelectOdn(o.id)
                                    },
                                    label = { Text("${o.code} ($fCount)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AbaMagenta,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }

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
                                    message = "Toca el botón + para registrar tu primera Central y asignarla a una de las 4 áreas."
                                )
                            }
                        } else {
                            items(filteredCentrals, key = { it.id }) { c ->
                                val active = c.status == CentralStatus.ACTIVA.name
                                val odnCount = odns.count { it.centralId == c.id }
                                val fatCount = fats.count { it.centralId == c.id }
                                NetworkItemCard(
                                    code = c.code,
                                    title = c.name,
                                    area = c.areaEnum,
                                    statusLabel = c.statusEnum.label,
                                    statusColor = if (active) AbaSuccess else AbaWarning,
                                    statusBg = if (active) AbaSuccessContainer else AbaWarningContainer,
                                    detailLine = "${c.capacityPorts} pts · $odnCount ODNs · $fatCount FATs · ${c.address}",
                                    gpsLine = String.format(Locale.US, "%.5f, %.5f", c.latitude, c.longitude),
                                    actionLabel = "Gestionar ODNs ($odnCount)",
                                    onActionClick = {
                                        onSelectCentral(c.id)
                                        onTabChange(1)
                                    },
                                    onEdit = { showCentralDialog = c },
                                    onDelete = { deleteConfirm = Triple("centrals", c.id, c.code) }
                                )
                            }
                        }
                    }

                    1 -> {
                        if (odnsPool.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "Sin ODNs en esta selección",
                                    message = if (centrals.isEmpty()) {
                                        "Primero registra una Central en la pestaña Centrales."
                                    } else {
                                        "Toca el botón + para crear una ODN asociada a la Central seleccionada."
                                    },
                                    icon = Icons.Rounded.AccountTree
                                )
                            }
                        } else {
                            items(odnsPool, key = { it.id }) { o ->
                                val active = o.status == CentralStatus.ACTIVA.name
                                val fatCount = fats.count { it.odnId == o.id }
                                NetworkItemCard(
                                    code = o.code,
                                    title = o.name,
                                    area = o.areaEnum,
                                    statusLabel = o.statusEnum.label,
                                    statusColor = if (active) AbaSuccess else AbaWarning,
                                    statusBg = if (active) AbaSuccessContainer else AbaWarningContainer,
                                    extraBadge = o.splitterRatio,
                                    extraBadgeColor = AbaCobalt,
                                    detailLine = "Central: ${o.centralCode} · $fatCount / ${o.capacityFats} FATs",
                                    gpsLine = String.format(Locale.US, "%.5f, %.5f", o.latitude, o.longitude),
                                    actionLabel = "Gestionar FATs ($fatCount)",
                                    onActionClick = {
                                        onSelectCentral(o.centralId)
                                        onSelectOdn(o.id)
                                        onTabChange(2)
                                    },
                                    onEdit = { showOdnDialog = o },
                                    onDelete = { deleteConfirm = Triple("odns", o.id, o.code) }
                                )
                            }
                        }
                    }

                    2 -> {
                        if (fatsPool.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "Sin terminales FAT",
                                    message = if (odns.isEmpty()) {
                                        "Crea primero una ODN dentro de una Central para vincular tus FATs."
                                    } else {
                                        "Toca + para registrar una FAT. Todos sus puertos se crearán en estado LIBRE."
                                    }
                                )
                            }
                        } else {
                            items(fatsPool, key = { it.id }) { f ->
                                val powerOk = f.opticalPowerDbm >= -24.0
                                val fatColor = when (f.statusEnum) {
                                    FatStatus.ACTIVA -> AbaSuccess
                                    FatStatus.PARCIAL -> AbaCobalt
                                    FatStatus.SATURADA -> AbaDanger
                                    FatStatus.PENDIENTE -> AbaWarning
                                }
                                val parentOdn = if (f.odnCode.isNotBlank()) "ODN: ${f.odnCode}" else "Sin ODN"
                                NetworkItemCard(
                                    code = f.code,
                                    title = f.name,
                                    area = f.areaEnum,
                                    statusLabel = f.statusEnum.label,
                                    statusColor = fatColor,
                                    statusBg = fatColor.copy(alpha = 0.14f),
                                    extraBadge = "${f.freePorts} libres",
                                    extraBadgeColor = if (f.freePorts > 0) AbaSuccess else AbaDanger,
                                    detailLine = "$parentOdn · ${f.usedPorts}/${f.totalPorts} ocup. · ${f.opticalPowerDbm} dBm",
                                    gpsLine = String.format(Locale.US, "%.5f, %.5f", f.latitude, f.longitude),
                                    progress = f.occupancyRatio,
                                    progressColor = if (powerOk) fatColor else AbaDanger,
                                    actionLabel = "Ver puertos (${f.freePorts} LIBRE)",
                                    actionIcon = Icons.Rounded.GridView,
                                    onActionClick = {
                                        managingPortsFat = f
                                        onObserveFatPorts(f.id)
                                    },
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
                        val targetCentral = selectedCentral ?: centrals.firstOrNull()
                        if (targetCentral == null) {
                            onInfoMessage("Primero crea una Central para asociarle una ODN.")
                            onTabChange(0)
                        } else {
                            showOdnDialog = FiberOdn(
                                centralId = targetCentral.id,
                                centralCode = targetCentral.code,
                                area = targetCentral.area,
                                splitterRatio = "1:16",
                                capacityFats = 16L
                            )
                        }
                    }
                    2 -> {
                        val targetOdn = selectedOdn ?: odns.firstOrNull { selectedCentral == null || it.centralId == selectedCentral.id }
                        val targetCentral = selectedCentral ?: centrals.firstOrNull { it.id == targetOdn?.centralId } ?: centrals.firstOrNull()
                        showFatDialog = FatTerminal(
                            centralId = targetCentral?.id ?: "",
                            odnId = targetOdn?.id ?: "",
                            odnCode = targetOdn?.code ?: "",
                            nodeCode = targetOdn?.code ?: targetCentral?.code ?: "",
                            area = targetOdn?.area ?: targetCentral?.area ?: defaultArea,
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

    showOdnDialog?.let { editing ->
        OdnFormDialog(
            initial = editing,
            centrals = centrals,
            onDismiss = { showOdnDialog = null },
            onSave = { onSaveOdn(it) { showOdnDialog = null } },
            onMessage = onInfoMessage
        )
    }

    showFatDialog?.let { editing ->
        FatFormDialog(
            initial = editing,
            centrals = centrals,
            odns = odns,
            onDismiss = { showFatDialog = null },
            onSave = { onSaveFat(it) { showFatDialog = null } },
            onMessage = onInfoMessage
        )
    }

    activeFatForSheet?.let { fat ->
        FatPortsSheet(
            fat = fat,
            portsState = activeFatPortsState,
            onUpdatePort = onUpdateFatPort,
            onDismiss = {
                managingPortsFat = null
                onObserveFatPorts(null)
            }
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
    actionLabel: String? = null,
    actionIcon: ImageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
    onActionClick: (() -> Unit)? = null,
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

            Text(title, style = MaterialTheme.typography.titleMedium.copy(color = AbaNavy))
            Text(detailLine, style = MaterialTheme.typography.bodyMedium.copy(color = AbaTextSecondary))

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

            if (actionLabel != null && onActionClick != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AbaCobalt.copy(alpha = 0.08f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onActionClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = AbaCobalt,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Icon(
                            imageVector = actionIcon,
                            contentDescription = null,
                            tint = AbaCobalt,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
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
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = AbaCobalt, modifier = Modifier.size(16.dp))
                    Text(
                        text = gpsLine,
                        style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary),
                        maxLines = 1
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit_item), tint = AbaCobalt, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete_item), tint = AbaDanger, modifier = Modifier.size(20.dp))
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
                Text("Área asignada (1–4)", style = MaterialTheme.typography.labelMedium)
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
                            code = code.trim().uppercase(),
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
private fun OdnFormDialog(
    initial: FiberOdn,
    centrals: List<FiberCentral>,
    onDismiss: () -> Unit,
    onSave: (FiberOdn) -> Unit,
    onMessage: (String) -> Unit
) {
    var code by remember { mutableStateOf(initial.code) }
    var name by remember { mutableStateOf(initial.name) }
    var centralId by remember { mutableStateOf(initial.centralId) }
    var centralCode by remember { mutableStateOf(initial.centralCode) }
    var area by remember { mutableStateOf(initial.area) }
    var splitter by remember { mutableStateOf(initial.splitterRatio) }
    var capacityFats by remember { mutableStateOf(initial.capacityFats.toString()) }
    var status by remember { mutableStateOf(initial.status) }
    var lat by remember { mutableStateOf(if (initial.latitude == 0.0) "" else initial.latitude.toString()) }
    var lng by remember { mutableStateOf(if (initial.longitude == 0.0) "" else initial.longitude.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nueva ODN" else "Editar ODN") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Central perteneciente", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    centrals.forEach { c ->
                        FilterChip(
                            selected = centralId == c.id,
                            onClick = {
                                centralId = c.id
                                centralCode = c.code
                                area = c.area
                            },
                            label = { Text("${c.code} (${c.areaEnum.shortLabel})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = areaColor(c.area),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Código ODN (ej: ODN-01)") }, singleLine = true)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre / Sector") }, singleLine = true)
                Text("Divisor óptico (Splitter)", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("1:4", "1:8", "1:16", "1:32", "1:64").forEach { ratio ->
                        FilterChip(
                            selected = splitter == ratio,
                            onClick = { splitter = ratio },
                            label = { Text(ratio) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AbaCobalt,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                OutlinedTextField(value = capacityFats, onValueChange = { capacityFats = it }, label = { Text("Capacidad de FATs") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                Text("Estado", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CentralStatus.entries.forEach { st ->
                        FilterChip(selected = status == st.name, onClick = { status = st.name }, label = { Text(st.label, maxLines = 1) })
                    }
                }
                GpsCaptureRow(lat, lng, { lat = it }, { lng = it }, onMessage)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (centralId.isBlank()) {
                        onMessage("Selecciona una Central.")
                        return@Button
                    }
                    if (code.isBlank() || name.isBlank()) {
                        onMessage("Completa código y nombre de la ODN.")
                        return@Button
                    }
                    onSave(
                        initial.copy(
                            centralId = centralId,
                            centralCode = centralCode.ifBlank { "CEN" },
                            code = code.trim().uppercase(),
                            name = name.trim(),
                            area = area,
                            splitterRatio = splitter,
                            capacityFats = (capacityFats.toLongOrNull() ?: 16L).coerceIn(1L, 1000L),
                            status = status,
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

