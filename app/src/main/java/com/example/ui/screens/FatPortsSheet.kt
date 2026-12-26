package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FatPort
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOdn
import com.example.data.PortStatus
import com.example.data.UiState
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaDanger
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaNavy
import com.example.ui.theme.AbaSuccess
import com.example.ui.theme.AbaTextSecondary
import com.example.ui.theme.AbaWarning

fun portStatusColor(status: PortStatus): Color = when (status) {
    PortStatus.LIBRE -> AbaSuccess
    PortStatus.OCUPADO -> AbaCobalt
    PortStatus.RESERVADO -> AbaWarning
    PortStatus.DANADO -> AbaDanger
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FatPortsSheet(
    fat: FatTerminal,
    portsState: UiState<List<FatPort>>,
    onUpdatePort: (FatTerminal, FatPort, () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var editingPort by remember { mutableStateOf<FatPort?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Puertos · ${fat.code}",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = AbaNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Text(
                        text = buildString {
                            append(fat.name)
                            if (fat.odnCode.isNotBlank()) append(" · ODN ${fat.odnCode}")
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary)
                    )
                }
                StatusPill(
                    text = "${fat.totalPorts} pts",
                    containerColor = AbaCobalt.copy(alpha = 0.14f),
                    contentColor = AbaCobalt
                )
            }

            when (portsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = AbaCobalt)
                    }
                }

                is UiState.Error -> {
                    Text(
                        text = portsState.message,
                        color = AbaDanger,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }

                is UiState.Success -> {
                    val ports = portsState.data
                    val freeCount = ports.count { it.statusEnum == PortStatus.LIBRE }
                    val usedCount = ports.count { it.statusEnum == PortStatus.OCUPADO }
                    val reservedCount = ports.count { it.statusEnum == PortStatus.RESERVADO }
                    val damagedCount = ports.count { it.statusEnum == PortStatus.DANADO }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AbaIceBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            PortCounterPill("Libres", freeCount, AbaSuccess)
                            PortCounterPill("Ocupados", usedCount, AbaCobalt)
                            PortCounterPill("Reserv.", reservedCount, AbaWarning)
                            PortCounterPill("Dañados", damagedCount, AbaDanger)
                        }
                    }

                    Text(
                        text = "Toca un puerto para asignarlo, reservarlo o cambiar su estado.",
                        style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary)
                    )

                    if (ports.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AbaIceBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Esta FAT aún no tiene puertos creados. Edita la FAT y guarda para inicializar sus ${fat.totalPorts} puertos en estado LIBRE.",
                                style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(310.dp)
                                .testTag("fat_ports_grid")
                        ) {
                            items(ports, key = { it.id.ifBlank { "p_${it.portNumber}" } }) { port ->
                                val stColor = portStatusColor(port.statusEnum)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = stColor.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.2.dp, stColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                        .clickable { editingPort = port }
                                        .testTag("fat_port_${port.portNumber}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "P${port.portNumber}",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                color = stColor,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        )
                                        Text(
                                            text = port.statusEnum.label.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = stColor,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingPort?.let { port ->
        PortEditDialog(
            fatCode = fat.code,
            initial = port,
            onDismiss = { editingPort = null },
            onSave = { updated ->
                onUpdatePort(fat, updated) { editingPort = null }
            }
        )
    }
}

@Composable
private fun PortCounterPill(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium.copy(
                color = color,
                fontWeight = FontWeight.ExtraBold
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary)
        )
    }
}

@Composable
private fun PortEditDialog(
    fatCode: String,
    initial: FatPort,
    onDismiss: () -> Unit,
    onSave: (FatPort) -> Unit
) {
    var status by remember { mutableStateOf(initial.status) }
    var clientName by remember { mutableStateOf(initial.clientName) }
    var onuSerial by remember { mutableStateOf(initial.onuSerial) }
    var notes by remember { mutableStateOf(initial.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Puerto #${initial.portNumber} · $fatCode") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Estado del puerto", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PortStatus.entries.forEach { st ->
                        val color = portStatusColor(st)
                        FilterChip(
                            selected = status == st.name,
                            onClick = {
                                status = st.name
                                if (st == PortStatus.LIBRE) {
                                    clientName = ""
                                }
                            },
                            label = { Text(st.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Cliente asignado (opcional)") },
                    enabled = status != PortStatus.LIBRE.name,
                    singleLine = true
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observaciones") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            status = status,
                            clientName = if (status == PortStatus.LIBRE.name) "" else clientName.trim(),
                            onuSerial = if (status == PortStatus.LIBRE.name) "" else onuSerial.trim().uppercase(),
                            notes = notes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt)
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
internal fun FatFormDialog(
    initial: FatTerminal,
    centrals: List<FiberCentral>,
    odns: List<FiberOdn>,
    onDismiss: () -> Unit,
    onSave: (FatTerminal) -> Unit,
    onMessage: (String) -> Unit
) {
    val isNew = initial.id.isBlank()
    var code by remember { mutableStateOf(initial.code) }
    var name by remember { mutableStateOf(initial.name) }
    var centralId by remember { mutableStateOf(initial.centralId) }
    var odnId by remember { mutableStateOf(initial.odnId) }
    var odnCode by remember { mutableStateOf(initial.odnCode) }
    var area by remember { mutableStateOf(initial.area) }
    var totalPorts by remember { mutableStateOf(initial.totalPorts.toString()) }
    var power by remember { mutableStateOf(initial.opticalPowerDbm.toString()) }
    var lat by remember { mutableStateOf(if (initial.latitude == 0.0) "" else initial.latitude.toString()) }
    var lng by remember { mutableStateOf(if (initial.longitude == 0.0) "" else initial.longitude.toString()) }

    val odnsForCentral = remember(centralId, odns) {
        if (centralId.isBlank()) odns else odns.filter { it.centralId == centralId }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Nueva Terminal FAT" else "Editar FAT") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Código (ej: FAT-101-A)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ubicación / Nombre") },
                    singleLine = true
                )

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
                                    area = c.area
                                    val firstOdn = odns.firstOrNull { it.centralId == c.id }
                                    odnId = firstOdn?.id ?: ""
                                    odnCode = firstOdn?.code ?: ""
                                },
                                label = { Text("${c.code} (${c.areaEnum.shortLabel})") }
                            )
                        }
                    }
                }

                if (odnsForCentral.isNotEmpty()) {
                    Text("ODN de la Central", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        odnsForCentral.forEach { o ->
                            FilterChip(
                                selected = odnId == o.id,
                                onClick = {
                                    odnId = o.id
                                    odnCode = o.code
                                    centralId = o.centralId
                                    area = o.area
                                },
                                label = { Text(o.code) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AbaCobalt,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                Text("Área", style = MaterialTheme.typography.labelMedium)
                AreaPickerRow(area) { area = it }

                Text("Cantidad de puertos", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(8, 16, 24, 32).forEach { preset ->
                        FilterChip(
                            selected = totalPorts == preset.toString(),
                            onClick = { totalPorts = preset.toString() },
                            label = { Text("$preset") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AbaSuccess,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = totalPorts,
                    onValueChange = { totalPorts = it },
                    label = { Text("Total puertos (1–128)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AbaSuccess.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = AbaSuccess,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isNew) {
                                "Cada puerto asignado se inicializará en estado LIBRE listo para instalaciones."
                            } else {
                                "Si aumentas los puertos o faltan registros, los nuevos iniciarán en estado LIBRE."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(color = AbaNavy)
                        )
                    }
                }

                OutlinedTextField(
                    value = power,
                    onValueChange = { power = it },
                    label = { Text("Potencia óptica (dBm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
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
                    onSave(
                        initial.copy(
                            code = code.trim().uppercase(),
                            name = name.trim(),
                            centralId = centralId,
                            odnId = odnId,
                            odnCode = odnCode.trim().uppercase(),
                            nodeCode = odnCode.ifBlank { centrals.firstOrNull { it.id == centralId }?.code ?: "SIN-ODN" },
                            area = area,
                            totalPorts = tot,
                            usedPorts = if (isNew) 0L else initial.usedPorts.coerceIn(0L, tot),
                            opticalPowerDbm = power.toDoubleOrNull() ?: -18.5,
                            latitude = lat.toDoubleOrNull() ?: 0.0,
                            longitude = lng.toDoubleOrNull() ?: 0.0
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt)
            ) { Text(if (isNew) "Crear FAT" else "Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
