package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FatTerminal
import com.example.data.FiberOnu
import com.example.data.NetworkArea
import com.example.data.SupportTicket
import com.example.data.SupportType
import com.example.data.TicketPriority
import com.example.data.TicketStatus
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaDanger
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaMagenta
import com.example.ui.theme.AbaSuccess
import com.example.ui.theme.AbaWarning
import java.util.Locale

@Composable
fun SupportScreen(
    selectedArea: NetworkArea?,
    onSelectArea: (NetworkArea?) -> Unit,
    technicianDefaultName: String,
    tickets: List<SupportTicket>,
    fats: List<FatTerminal>,
    onus: List<FiberOnu>,
    onSaveTicket: (SupportTicket, () -> Unit) -> Unit,
    onDeleteItem: (collection: String, id: String, label: String) -> Unit,
    onInfoMessage: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Instalaciones", "Reparaciones")
    val activeType = if (selectedTab == 0) SupportType.INSTALACION else SupportType.REPARACION

    var editingTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var deleteConfirm by remember { mutableStateOf<Pair<String, String>?>(null) }

    val filtered = tickets.filter {
        it.type == activeType.name && (selectedArea == null || it.area == selectedArea.name)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbaIceBg)
            .testTag("support_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.White,
                contentColor = AbaCobalt
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("support_tab_$idx")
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
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = if (selectedTab == 0) "Sin instalaciones" else "Sin reparaciones",
                            message = "Toca el botón + para crear una nueva orden de ${activeType.label.lowercase()} con área, prioridad y GPS.",
                            icon = Icons.Rounded.Build
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { t ->
                        val statusColor = when (t.statusEnum) {
                            TicketStatus.COMPLETADA -> AbaSuccess
                            TicketStatus.EN_PROCESO -> AbaCobalt
                            TicketStatus.PENDIENTE -> AbaWarning
                            TicketStatus.CANCELADA -> AbaDanger
                        }
                        val prioColor = when (t.priorityEnum) {
                            TicketPriority.ALTA -> AbaDanger
                            TicketPriority.MEDIA -> AbaWarning
                            TicketPriority.BAJA -> AbaCobalt
                        }
                        NetworkItemCard(
                            code = t.ticketCode.ifBlank { if (selectedTab == 0) "INST" else "REP" },
                            title = "${t.title.ifBlank { activeType.label }} · ${t.clientName}",
                            area = t.areaEnum,
                            statusLabel = t.statusEnum.label,
                            statusColor = statusColor,
                            statusBg = statusColor.copy(alpha = 0.14f),
                            extraBadge = t.priorityEnum.label,
                            extraBadgeColor = prioColor,
                            detailLine = buildString {
                                if (t.fatCode.isNotBlank()) append("FAT: ${t.fatCode} · ")
                                if (t.onuSerial.isNotBlank()) append("ONU: ${t.onuSerial} · ")
                                append("Téc: ${t.technicianName.ifBlank { "Sin asignar" }}")
                            },
                            gpsLine = if (t.latitude != 0.0 || t.longitude != 0.0) {
                                String.format(Locale.US, "%.5f, %.5f", t.latitude, t.longitude)
                            } else {
                                t.address.ifBlank { "Sin dirección registrada" }
                            },
                            onEdit = { editingTicket = t },
                            onDelete = { deleteConfirm = t.id to t.ticketCode.ifBlank { t.clientName } }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                val defaultArea = selectedArea?.name ?: NetworkArea.AREA_1.name
                val prefix = if (activeType == SupportType.INSTALACION) "INS" else "REP"
                val code = "$prefix-${(100..999).random()}"
                editingTicket = SupportTicket(
                    ticketCode = code,
                    type = activeType.name,
                    title = if (activeType == SupportType.INSTALACION) "Nueva instalación FTTH" else "Reparación de fibra",
                    area = defaultArea,
                    technicianName = technicianDefaultName,
                    fatCode = fats.firstOrNull()?.code ?: "",
                    onuSerial = onus.firstOrNull()?.serialNumber ?: ""
                )
            },
            containerColor = AbaMagenta,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 104.dp)
                .testTag("support_add_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_item))
        }
    }

    editingTicket?.let { ticket ->
        SupportTicketDialog(
            initial = ticket,
            fats = fats,
            onDismiss = { editingTicket = null },
            onSave = { onSaveTicket(it) { editingTicket = null } },
            onMessage = onInfoMessage
        )
    }

    deleteConfirm?.let { (id, label) ->
        AlertDialog(
            onDismissRequest = { deleteConfirm = null },
            title = { Text("Eliminar orden $label") },
            text = { Text("Esta acción eliminará la orden de soporte de Firebase.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteItem("support_tickets", id, label)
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
private fun SupportTicketDialog(
    initial: SupportTicket,
    fats: List<FatTerminal>,
    onDismiss: () -> Unit,
    onSave: (SupportTicket) -> Unit,
    onMessage: (String) -> Unit
) {
    var code by remember { mutableStateOf(initial.ticketCode) }
    var title by remember { mutableStateOf(initial.title) }
    var clientName by remember { mutableStateOf(initial.clientName) }
    var contract by remember { mutableStateOf(initial.contractNumber) }
    var fatCode by remember { mutableStateOf(initial.fatCode) }
    var onuSerial by remember { mutableStateOf(initial.onuSerial) }
    var area by remember { mutableStateOf(initial.area) }
    var priority by remember { mutableStateOf(initial.priority) }
    var status by remember { mutableStateOf(initial.status) }
    var technician by remember { mutableStateOf(initial.technicianName) }
    var address by remember { mutableStateOf(initial.address) }
    var notes by remember { mutableStateOf(initial.notes) }
    var lat by remember { mutableStateOf(if (initial.latitude == 0.0) "" else initial.latitude.toString()) }
    var lng by remember { mutableStateOf(if (initial.longitude == 0.0) "" else initial.longitude.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial.id.isBlank()) "Nueva ${initial.typeEnum.label}"
                else "Editar ${initial.typeEnum.label}"
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Código orden") }, singleLine = true)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título / Motivo") }, singleLine = true)
                OutlinedTextField(value = clientName, onValueChange = { clientName = it }, label = { Text("Cliente") }, singleLine = true)
                OutlinedTextField(value = contract, onValueChange = { contract = it }, label = { Text("N° Contrato") }, singleLine = true)
                if (fats.isNotEmpty()) {
                    Text("FAT vinculada", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fats.forEach { f ->
                            FilterChip(
                                selected = fatCode == f.code,
                                onClick = {
                                    fatCode = f.code
                                    area = f.area
                                },
                                label = { Text(f.code) }
                            )
                        }
                    }
                }
                OutlinedTextField(value = onuSerial, onValueChange = { onuSerial = it }, label = { Text("Serial ONU (opcional)") }, singleLine = true)
                Text("Área", style = MaterialTheme.typography.labelMedium)
                AreaPickerRow(area) { area = it }
                Text("Prioridad", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TicketPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p.name, onClick = { priority = p.name }, label = { Text(p.label, maxLines = 1) })
                    }
                }
                Text("Estado", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TicketStatus.entries.forEach { s ->
                        FilterChip(selected = status == s.name, onClick = { status = s.name }, label = { Text(s.label, maxLines = 1) })
                    }
                }
                OutlinedTextField(value = technician, onValueChange = { technician = it }, label = { Text("Técnico asignado") }, singleLine = true)
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Dirección") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notas") })
                GpsCaptureRow(lat, lng, { lat = it }, { lng = it }, onMessage)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (clientName.isBlank()) {
                        onMessage("Ingresa el nombre del cliente.")
                        return@Button
                    }
                    onSave(
                        initial.copy(
                            ticketCode = code.trim().uppercase(),
                            title = title.trim(),
                            clientName = clientName.trim(),
                            contractNumber = contract.trim(),
                            fatCode = fatCode.trim(),
                            onuSerial = onuSerial.trim().uppercase(),
                            area = area,
                            priority = priority,
                            status = status,
                            technicianName = technician.trim(),
                            address = address.trim(),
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
