package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsInputComponent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOdn
import com.example.data.Reparacion
import com.example.data.SupportTicket
import com.example.data.SupportType
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaMagenta
import com.example.ui.theme.AbaNavy
import com.example.ui.theme.AbaSuccess
import com.example.ui.theme.AbaTextSecondary
import com.example.ui.theme.AbaWarning
import java.util.Locale

private enum class SearchCategory(val label: String) {
    ALL("Todo"),
    CENTRAL("Centrales"),
    ODN("ODNs"),
    FAT("FATs"),
    INSTALACION("Instalaciones"),
    REPARACION("Reparaciones")
}

private data class SearchResultItem(
    val key: String,
    val category: SearchCategory,
    val badge: String,
    val title: String,
    val subtitle: String,
    val meta: String,
    val areaRaw: String,
    val accent: Color,
    val icon: ImageVector,
    val details: List<Pair<String, String>>,
    val photoUri: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    centrals: List<FiberCentral>,
    odns: List<FiberOdn>,
    fats: List<FatTerminal>,
    tickets: List<SupportTicket>,
    repairs: List<Reparacion> = emptyList(),
    canOpenNetwork: Boolean = true,
    onOpenNetworkTab: (Int) -> Unit,
    onOpenSupport: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(SearchCategory.ALL) }
    var selectedResult by remember { mutableStateOf<SearchResultItem?>(null) }

    val allItems = remember(centrals, odns, fats, tickets, repairs) {
        buildList {
            centrals.forEach { c ->
                add(
                    SearchResultItem(
                        key = "cen_${c.id}",
                        category = SearchCategory.CENTRAL,
                        badge = c.code,
                        title = c.name,
                        subtitle = "${c.areaEnum.label} · ${c.statusEnum.label}",
                        meta = c.address,
                        areaRaw = c.area,
                        accent = AbaCobalt,
                        icon = Icons.Rounded.Hub,
                        details = listOf(
                            "Código" to c.code,
                            "Área" to c.areaEnum.label,
                            "Capacidad" to "${c.capacityPorts} puertos",
                            "Estado" to c.statusEnum.label,
                            "Dirección" to c.address.ifBlank { "Sin dirección" },
                            "GPS" to formatCoords(c.latitude, c.longitude),
                            "Notas" to c.notes
                        ).filter { it.second.isNotBlank() }
                    )
                )
            }
            odns.forEach { o ->
                add(
                    SearchResultItem(
                        key = "odn_${o.id}",
                        category = SearchCategory.ODN,
                        badge = o.code,
                        title = o.name,
                        subtitle = "Central ${o.centralCode} · Splitter ${o.splitterRatio}",
                        meta = "${o.areaEnum.shortLabel} · ${o.statusEnum.label}",
                        areaRaw = o.area,
                        accent = AbaMagenta,
                        icon = Icons.Rounded.SettingsInputComponent,
                        details = listOf(
                            "Código ODN" to o.code,
                            "Central" to o.centralCode,
                            "Área" to o.areaEnum.label,
                            "Splitter" to o.splitterRatio,
                            "Capacidad FATs" to "${o.capacityFats}",
                            "Estado" to o.statusEnum.label,
                            "GPS" to formatCoords(o.latitude, o.longitude),
                            "Notas" to o.notes
                        ).filter { it.second.isNotBlank() }
                    )
                )
            }
            fats.forEach { f ->
                add(
                    SearchResultItem(
                        key = "fat_${f.id}",
                        category = SearchCategory.FAT,
                        badge = f.code,
                        title = f.name,
                        subtitle = buildString {
                            if (f.odnCode.isNotBlank()) append("ODN ${f.odnCode} · ")
                            append("${f.freePorts} libres de ${f.totalPorts} puertos")
                        },
                        meta = "${f.areaEnum.shortLabel} · ${f.statusEnum.label}",
                        areaRaw = f.area,
                        accent = AbaSuccess,
                        icon = Icons.Rounded.Router,
                        details = listOf(
                            "Código FAT" to f.code,
                            "ODN" to f.odnCode.ifBlank { "No asignada" },
                            "Área" to f.areaEnum.label,
                            "Puertos" to "${f.usedPorts} ocupados / ${f.freePorts} libres (${f.totalPorts} total)",
                            "Potencia" to String.format(Locale.US, "%.1f dBm", f.opticalPowerDbm),
                            "Estado" to f.statusEnum.label,
                            "GPS" to formatCoords(f.latitude, f.longitude),
                            "Notas" to f.notes
                        ).filter { it.second.isNotBlank() }
                    )
                )
            }
            tickets.forEach { t ->
                val isInstall = t.type == SupportType.INSTALACION.name
                add(
                    SearchResultItem(
                        key = "tk_${t.id}",
                        category = if (isInstall) SearchCategory.INSTALACION else SearchCategory.REPARACION,
                        badge = if (isInstall) t.installationKindEnum.label else t.ticketCode.ifBlank { "REP" },
                        title = t.clientName.ifBlank { t.title },
                        subtitle = buildString {
                            if (t.centralCode.isNotBlank()) append("${t.centralCode} · ")
                            if (t.odnCode.isNotBlank()) append("${t.odnCode} · ")
                            if (t.fatCode.isNotBlank()) append("FAT ${t.fatCode}")
                            if (t.portNumber > 0L) append(" P#${t.portNumber}")
                            if (isEmpty()) append(t.title)
                        },
                        meta = buildString {
                            if (t.clientIdNumber.isNotBlank()) append("CI ${t.clientIdNumber} · ")
                            if (t.clientPhone.isNotBlank()) append("${t.clientPhone} · ")
                            append(t.statusEnum.label)
                        },
                        areaRaw = t.area,
                        accent = if (isInstall) AbaCobalt else AbaWarning,
                        icon = Icons.Rounded.Build,
                        details = buildList {
                            add("Tipo" to if (isInstall) t.installationKindEnum.label else "Reparación")
                            add("Cliente" to t.clientName)
                            if (t.clientIdNumber.isNotBlank()) add("Cédula" to t.clientIdNumber)
                            if (t.clientPhone.isNotBlank()) add("Teléfono" to t.clientPhone)
                            add("Área" to t.areaEnum.label)
                            if (t.centralCode.isNotBlank()) add("Central" to t.centralCode)
                            if (t.odnCode.isNotBlank()) add("ODN" to t.odnCode)
                            if (t.fatCode.isNotBlank()) add("FAT" to t.fatCode)
                            if (t.portNumber > 0L) add("Puerto" to "#${t.portNumber} (OCUPADO)")
                            if (t.visitDate.isNotBlank()) add("Fecha visita" to t.visitDate)
                            if (t.fatPowerDbm != 0.0) add("Potencia FAT" to String.format(Locale.US, "%.1f dBm", t.fatPowerDbm))
                            if (t.rosetaPowerDbm != 0.0) add("Potencia Roseta" to String.format(Locale.US, "%.1f dBm", t.rosetaPowerDbm))
                            if (t.dropMeters > 0.0) add("Metros Drop" to String.format(Locale.US, "%.1f m", t.dropMeters))
                            if (t.crew.isNotBlank()) add("Cuadrilla" to t.crew)
                            if (t.address.isNotBlank()) add("Dirección" to t.address)
                            add("GPS" to formatCoords(t.latitude, t.longitude))
                            add("Estado" to t.statusEnum.label)
                        }.filter { it.second.isNotBlank() },
                        photoUri = t.sheetPhotoUri
                    )
                )
            }
            repairs.forEach { r ->
                add(
                    SearchResultItem(
                        key = "rep_${r.id}",
                        category = SearchCategory.REPARACION,
                        badge = r.reportId.ifBlank { "REP" },
                        title = r.clientName.ifBlank { "Reparación" },
                        subtitle = buildString {
                            if (r.centralCode.isNotBlank()) append("${r.centralCode} · ")
                            if (r.odnCode.isNotBlank()) append("${r.odnCode} · ")
                            if (r.fatCode.isNotBlank()) append("FAT ${r.fatCode}")
                            if (r.portNumber > 0L) append(" P#${r.portNumber}")
                            if (isEmpty() && r.repairComments.isNotBlank()) append(r.repairComments)
                        },
                        meta = buildString {
                            if (r.clientIdNumber.isNotBlank()) append("CI ${r.clientIdNumber} · ")
                            if (r.repairDate.isNotBlank()) append("${r.repairDate} · ")
                            append(r.statusEnum.label)
                        },
                        areaRaw = r.area,
                        accent = AbaWarning,
                        icon = Icons.Rounded.Build,
                        details = buildList {
                            add("ID de reporte" to r.reportId)
                            add("Cliente" to r.clientName)
                            if (r.clientIdNumber.isNotBlank()) add("Cédula" to r.clientIdNumber)
                            if (r.clientPhone.isNotBlank()) add("Teléfono" to r.clientPhone)
                            add("Área" to r.areaEnum.label)
                            if (r.centralCode.isNotBlank()) add("Central" to r.centralCode)
                            if (r.odnCode.isNotBlank()) add("ODN" to r.odnCode)
                            if (r.fatCode.isNotBlank()) add("FAT" to r.fatCode)
                            if (r.portNumber > 0L) add("Puerto" to "#${r.portNumber}")
                            if (r.fatPowerDbm != 0.0) add("Potencia FAT" to String.format(Locale.US, "%.1f dBm", r.fatPowerDbm))
                            if (r.rosetaPowerDbm != 0.0) add("Potencia Roseta" to String.format(Locale.US, "%.1f dBm", r.rosetaPowerDbm))
                            if (r.dropMeters > 0.0) add("Metros Drop" to String.format(Locale.US, "%.1f m", r.dropMeters))
                            if (r.crew.isNotBlank()) add("Cuadrilla" to r.crew)
                            if (r.repairDate.isNotBlank()) add("Fecha reparación" to r.repairDate)
                            if (r.repairComments.isNotBlank()) add("Comentarios" to r.repairComments)
                            if (r.address.isNotBlank()) add("Dirección" to r.address)
                            add("GPS" to formatCoords(r.latitude, r.longitude))
                            add("Estado" to r.statusEnum.label)
                        }.filter { it.second.isNotBlank() },
                        photoUri = r.sheetPhotoUri
                    )
                )
            }
        }
    }

    val filtered = remember(allItems, query, selectedCategory) {
        val needle = query.trim().lowercase()
        allItems.filter { item ->
            val catOk = selectedCategory == SearchCategory.ALL || item.category == selectedCategory
            if (!catOk) return@filter false
            if (needle.isEmpty()) return@filter true
            item.badge.lowercase().contains(needle) ||
                item.title.lowercase().contains(needle) ||
                item.subtitle.lowercase().contains(needle) ||
                item.meta.lowercase().contains(needle) ||
                item.details.any { it.second.lowercase().contains(needle) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AbaIceBg)
            .testTag("search_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar cliente, cédula, FAT, ODN, central...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AbaCobalt) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.testTag("search_clear_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda", tint = AbaTextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AbaCobalt,
                    unfocusedBorderColor = Color(0xFFD5E1F5),
                    focusedContainerColor = AbaIceBg.copy(alpha = 0.5f),
                    unfocusedContainerColor = AbaIceBg.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_query_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SearchCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AbaCobalt,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("search_filter_${cat.name.lowercase()}")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = if (query.isBlank()) {
                        "${filtered.size} registros sincronizados"
                    } else {
                        "${filtered.size} resultado(s) para \"$query\""
                    },
                    style = MaterialTheme.typography.labelMedium.copy(color = AbaTextSecondary)
                )
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = if (query.isBlank()) "Sin registros todavía" else "Sin coincidencias",
                        message = if (query.isBlank()) {
                            "Registra centrales, ODNs, FATs o instalaciones para encontrarlas aquí al instante."
                        } else {
                            "Prueba buscando por otro nombre, código, cédula, teléfono, dirección o área."
                        },
                        icon = Icons.Rounded.Search
                    )
                }
            } else {
                items(filtered, key = { it.key }) { item ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { selectedResult = item }
                            .testTag("search_result_${item.key}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(item.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(item.icon, contentDescription = null, tint = item.accent, modifier = Modifier.size(22.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = item.accent.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = item.badge,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = item.accent,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = item.category.label,
                                        style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary),
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = AbaNavy,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.subtitle.isNotBlank()) {
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (item.meta.isNotBlank()) {
                                    Text(
                                        text = item.meta,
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

    selectedResult?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { selectedResult = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(item.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(item.icon, contentDescription = null, tint = item.accent, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = AbaNavy,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        Text(
                            text = "${item.category.label} · ${item.badge}",
                            style = MaterialTheme.typography.labelMedium.copy(color = item.accent)
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFFE8EEF8))

                item.details.forEach { (label, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(color = AbaTextSecondary),
                            modifier = Modifier.weight(0.38f)
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = AbaNavy,
                                fontWeight = FontWeight.Medium
                            ),
                            modifier = Modifier.weight(0.62f)
                        )
                    }
                }

                if (item.photoUri.isNotBlank()) {
                    Text("Foto planilla", style = MaterialTheme.typography.labelMedium.copy(color = AbaNavy))
                    AsyncImage(
                        model = Uri.parse(item.photoUri),
                        contentDescription = "Foto de planilla adjunta",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, AbaCobalt.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                val isNetworkItem = item.category == SearchCategory.CENTRAL ||
                    item.category == SearchCategory.ODN ||
                    item.category == SearchCategory.FAT ||
                    item.category == SearchCategory.ALL
                if (!isNetworkItem || canOpenNetwork) {
                    Button(
                        onClick = {
                            selectedResult = null
                            when (item.category) {
                                SearchCategory.CENTRAL -> onOpenNetworkTab(0)
                                SearchCategory.ODN -> onOpenNetworkTab(1)
                                SearchCategory.FAT -> onOpenNetworkTab(2)
                                SearchCategory.INSTALACION, SearchCategory.REPARACION -> onOpenSupport()
                                SearchCategory.ALL -> onOpenNetworkTab(0)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isNetworkItem) "Abrir en Red Fibra" else "Abrir en Soporte")
                    }
                }
            }
        }
    }
}

private fun formatCoords(lat: Double, lng: Double): String {
    return if (lat == 0.0 && lng == 0.0) "" else String.format(Locale.US, "%.5f, %.5f", lat, lng)
}
