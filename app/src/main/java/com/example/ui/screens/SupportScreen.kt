package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import com.example.data.FatPort
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOdn
import com.example.data.InstallationKind
import com.example.data.NetworkArea
import com.example.data.Reparacion
import com.example.data.SupportTicket
import com.example.data.SupportType
import com.example.data.TicketStatus
import com.example.data.UiState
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
    repairs: List<Reparacion>,
    centrals: List<FiberCentral>,
    odns: List<FiberOdn>,
    fats: List<FatTerminal>,
    activeFatPortsState: UiState<List<FatPort>>,
    onObserveFatPorts: (String?) -> Unit,
    onSaveTicket: (SupportTicket, SupportTicket?, () -> Unit) -> Unit,
    onSaveReparacion: (Reparacion, () -> Unit) -> Unit,
    onDeleteItem: (collection: String, id: String, label: String) -> Unit,
    onInfoMessage: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Instalaciones", "Reparaciones")

    var editingTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var editingRepair by remember { mutableStateOf<Reparacion?>(null) }
    var deleteConfirm by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val installations = remember(tickets) {
        tickets.filter { it.type == SupportType.INSTALACION.name }
    }
    val filteredInstalls = installations.filter {
        selectedArea == null || it.area == selectedArea.name
    }
    val filteredRepairs = repairs.filter {
        selectedArea == null || it.area == selectedArea.name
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
                if (selectedTab == 0) {
                    if (filteredInstalls.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Sin instalaciones",
                                message = "Toca el botón + para registrar una instalación con Central, ODN, FAT, puerto libre, potencias dBm, cuadrilla y foto de planilla.",
                                icon = Icons.Rounded.Build
                            )
                        }
                    } else {
                        items(filteredInstalls, key = { it.id }) { t ->
                            val statusColor = when (t.statusEnum) {
                                TicketStatus.COMPLETADA -> AbaSuccess
                                TicketStatus.EN_PROCESO -> AbaCobalt
                                TicketStatus.PENDIENTE -> AbaWarning
                                TicketStatus.CANCELADA -> AbaDanger
                            }
                            NetworkItemCard(
                                code = t.ticketCode.ifBlank { "INST" },
                                title = t.clientName.ifBlank { t.title },
                                area = t.areaEnum,
                                statusLabel = t.statusEnum.label,
                                statusColor = statusColor,
                                statusBg = statusColor.copy(alpha = 0.14f),
                                extraBadge = t.installationKindEnum.label,
                                extraBadgeColor = AbaCobalt,
                                detailLine = buildString {
                                    if (t.centralCode.isNotBlank()) append("${t.centralCode} · ")
                                    if (t.odnCode.isNotBlank()) append("${t.odnCode} · ")
                                    if (t.fatCode.isNotBlank()) append("FAT ${t.fatCode}")
                                    if (t.portNumber > 0L) append(" P#${t.portNumber}")
                                    if (t.fatPowerDbm != 0.0 || t.rosetaPowerDbm != 0.0) {
                                        if (isNotEmpty()) append(" · ")
                                        append(
                                            String.format(
                                                Locale.US,
                                                "FAT %.1f / Ros %.1f dBm",
                                                t.fatPowerDbm,
                                                t.rosetaPowerDbm
                                            )
                                        )
                                    }
                                    if (t.dropMeters > 0.0) {
                                        append(String.format(Locale.US, " · %.0fm drop", t.dropMeters))
                                    }
                                    if (t.sheetPhotoUri.isNotBlank()) {
                                        append(" · Planilla adj.")
                                    }
                                    if (isEmpty()) append("Téc: ${t.technicianName.ifBlank { "Sin asignar" }}")
                                },
                                gpsLine = buildString {
                                    if (t.visitDate.isNotBlank()) {
                                        append("Visita: ${t.visitDate}")
                                        if (t.address.isNotBlank() || t.latitude != 0.0 || t.longitude != 0.0) append(" · ")
                                    }
                                    if (t.latitude != 0.0 || t.longitude != 0.0) {
                                        append(String.format(Locale.US, "%.5f, %.5f", t.latitude, t.longitude))
                                    } else if (t.address.isNotBlank()) {
                                        append(t.address)
                                    } else if (isEmpty()) {
                                        append("Sin dirección registrada")
                                    }
                                },
                                onEdit = { editingTicket = t },
                                onDelete = {
                                    deleteConfirm = Triple("support_tickets", t.id, t.clientName.ifBlank { t.ticketCode })
                                }
                            )
                        }
                    }
                } else {
                    if (filteredRepairs.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Sin reparaciones",
                                message = "Toca el botón + para buscar una instalación previa, editar los datos necesarios y registrar la reparación con su número ID de reporte.",
                                icon = Icons.Rounded.Build
                            )
                        }
                    } else {
                        items(filteredRepairs, key = { it.id }) { r ->
                            val statusColor = when (r.statusEnum) {
                                TicketStatus.COMPLETADA -> AbaSuccess
                                TicketStatus.EN_PROCESO -> AbaCobalt
                                TicketStatus.PENDIENTE -> AbaWarning
                                TicketStatus.CANCELADA -> AbaDanger
                            }
                            NetworkItemCard(
                                code = r.reportId.ifBlank { "REP" },
                                title = r.clientName.ifBlank { "Cliente sin nombre" },
                                area = r.areaEnum,
                                statusLabel = r.statusEnum.label,
                                statusColor = statusColor,
                                statusBg = statusColor.copy(alpha = 0.14f),
                                extraBadge = if (r.sourceInstallationId.isNotBlank()) "Desde instalación" else "Manual",
                                extraBadgeColor = if (r.sourceInstallationId.isNotBlank()) AbaMagenta else AbaCobalt,
                                detailLine = buildString {
                                    if (r.centralCode.isNotBlank()) append("${r.centralCode} · ")
                                    if (r.odnCode.isNotBlank()) append("${r.odnCode} · ")
                                    if (r.fatCode.isNotBlank()) append("FAT ${r.fatCode}")
                                    if (r.portNumber > 0L) append(" P#${r.portNumber}")
                                    if (r.fatPowerDbm != 0.0 || r.rosetaPowerDbm != 0.0) {
                                        if (isNotEmpty()) append(" · ")
                                        append(
                                            String.format(
                                                Locale.US,
                                                "FAT %.1f / Ros %.1f dBm",
                                                r.fatPowerDbm,
                                                r.rosetaPowerDbm
                                            )
                                        )
                                    }
                                    if (r.dropMeters > 0.0) {
                                        append(String.format(Locale.US, " · %.0fm drop", r.dropMeters))
                                    }
                                    if (isEmpty()) append("Téc: ${r.technicianName.ifBlank { "Sin asignar" }}")
                                },
                                gpsLine = buildString {
                                    if (r.repairDate.isNotBlank()) {
                                        append("Reparación: ${formatIsoToDisplay(r.repairDate)}")
                                    }
                                    if (r.repairComments.isNotBlank()) {
                                        if (isNotEmpty()) append(" · ")
                                        append(r.repairComments)
                                    } else if (r.address.isNotBlank()) {
                                        if (isNotEmpty()) append(" · ")
                                        append(r.address)
                                    }
                                    if (isEmpty()) append("Sin comentarios adicionales")
                                },
                                onEdit = { editingRepair = r },
                                onDelete = {
                                    deleteConfirm = Triple("reparaciones", r.id, "Reporte ${r.reportId}")
                                }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                val defaultArea = selectedArea?.name ?: NetworkArea.AREA_1.name
                if (selectedTab == 0) {
                    editingTicket = SupportTicket(
                        ticketCode = "INS-${(100..999).random()}",
                        type = SupportType.INSTALACION.name,
                        title = "Instalación Nueva",
                        installationType = InstallationKind.INSTALACION_NUEVA.name,
                        area = defaultArea,
                        technicianName = technicianDefaultName
                    )
                } else {
                    editingRepair = Reparacion(
                        area = defaultArea,
                        technicianName = technicianDefaultName,
                        repairDate = todayIso()
                    )
                }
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
        InstallationFormDialog(
            initial = ticket,
            centrals = centrals,
            odns = odns,
            fats = fats,
            activeFatPortsState = activeFatPortsState,
            onObserveFatPorts = onObserveFatPorts,
            onDismiss = {
                onObserveFatPorts(null)
                editingTicket = null
            },
            onSave = { updated, previous ->
                onSaveTicket(updated, previous) {
                    onObserveFatPorts(null)
                    editingTicket = null
                }
            },
            onMessage = onInfoMessage
        )
    }

    editingRepair?.let { repair ->
        RepairFormDialog(
            initial = repair,
            installations = installations,
            centrals = centrals,
            odns = odns,
            fats = fats,
            activeFatPortsState = activeFatPortsState,
            onObserveFatPorts = onObserveFatPorts,
            onDismiss = {
                onObserveFatPorts(null)
                editingRepair = null
            },
            onSave = { updated ->
                onSaveReparacion(updated) {
                    onObserveFatPorts(null)
                    editingRepair = null
                }
            },
            onMessage = onInfoMessage
        )
    }

    deleteConfirm?.let { (collection, id, label) ->
        AlertDialog(
            onDismissRequest = { deleteConfirm = null },
            title = { Text("Eliminar $label") },
            text = {
                Text(
                    if (collection == "reparaciones") {
                        "Esta acción eliminará el registro de la tabla reparaciones sin afectar la instalación original."
                    } else {
                        "Esta acción eliminará la instalación de Firebase."
                    }
                )
            },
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

