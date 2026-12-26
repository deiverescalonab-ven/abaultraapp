package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOdn
import com.example.data.NetworkArea
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaCobaltBright
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaMagenta
import com.example.ui.theme.AbaNavy
import com.example.ui.theme.AbaRoyalDeep
import com.example.ui.theme.AbaSuccess
import com.example.ui.theme.AbaTextSecondary
import com.example.ui.theme.AbaWarning

private data class MenuCardSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val featured: Boolean = false,
    val badgeText: String? = null,
    val locked: Boolean = false,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    centrals: List<FiberCentral>,
    odns: List<FiberOdn>,
    fats: List<FatTerminal>,
    tickets: List<SupportTicket>,
    isSupervisor: Boolean,
    onOpenNetwork: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenUsers: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var page by remember { mutableIntStateOf(0) }
    val pendingTickets = tickets.count { it.status == TicketStatus.PENDIENTE.name || it.status == TicketStatus.EN_PROCESO.name }

    val menuCards = if (isSupervisor) {
        listOf(
            MenuCardSpec(
                title = "Red Fibra",
                subtitle = "${centrals.size} cent · ${odns.size} ODN · ${fats.size} FAT",
                icon = Icons.Rounded.Hub,
                featured = true,
                badgeText = "Activo",
                testTag = "card_red_fibra",
                onClick = onOpenNetwork
            ),
            MenuCardSpec(
                title = "Soporte",
                subtitle = "$pendingTickets órdenes activas",
                icon = Icons.Rounded.Build,
                testTag = "card_soporte",
                onClick = onOpenSupport
            ),
            MenuCardSpec(
                title = "Usuarios",
                subtitle = "Gestión y roles",
                icon = Icons.Rounded.Group,
                testTag = "card_usuarios",
                onClick = onOpenUsers
            ),
            MenuCardSpec(
                title = "Mapa GPS",
                subtitle = "Cobertura en vivo",
                icon = Icons.Rounded.Map,
                testTag = "card_mapa_gps",
                onClick = onOpenMap
            ),
            MenuCardSpec(
                title = "Reportes",
                subtitle = "PDF diario, sem, mes y Excel",
                icon = Icons.Rounded.Assessment,
                testTag = "card_reportes",
                onClick = onOpenReports
            ),
            MenuCardSpec(
                title = "Búsqueda",
                subtitle = "Red, clientes y órdenes",
                icon = Icons.Rounded.Search,
                testTag = "card_busqueda",
                onClick = onOpenSearch
            ),
            MenuCardSpec(
                title = "Configuración",
                subtitle = "Perfil, avatar y clave",
                icon = Icons.Rounded.Settings,
                testTag = "card_configuracion",
                onClick = onOpenSettings
            )
        )
    } else {
        listOf(
            MenuCardSpec(
                title = "Soporte",
                subtitle = "$pendingTickets órdenes activas",
                icon = Icons.Rounded.Build,
                featured = true,
                badgeText = "Activo",
                testTag = "card_soporte",
                onClick = onOpenSupport
            ),
            MenuCardSpec(
                title = "Mapa GPS",
                subtitle = "Cobertura en vivo",
                icon = Icons.Rounded.Map,
                testTag = "card_mapa_gps",
                onClick = onOpenMap
            ),
            MenuCardSpec(
                title = "Búsqueda",
                subtitle = "Red, clientes y órdenes",
                icon = Icons.Rounded.Search,
                testTag = "card_busqueda",
                onClick = onOpenSearch
            ),
            MenuCardSpec(
                title = "Configuración",
                subtitle = "Perfil, avatar y clave",
                icon = Icons.Rounded.Settings,
                testTag = "card_configuracion",
                onClick = onOpenSettings
            )
        )
    }

    val effectivePage = if (isSupervisor) page else 0

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AbaIceBg)
            .testTag("home_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val availableWidth = maxWidth.coerceAtMost(840.dp)
        val columns = if (availableWidth >= 600.dp) 3 else 2
        val horizontalPadding = if (availableWidth < 340.dp) 12.dp else 16.dp
        val gridSpacing = if (availableWidth < 340.dp) 9.dp else 11.dp
        val cardWidth = (availableWidth - horizontalPadding * 2 - gridSpacing * (columns - 1)) / columns
        // 1.0f represents 20% smaller than the original 150.dp / 24.dp / 44.dp / 16.sp cards.
        val scale = (cardWidth.value / 170f).coerceIn(0.84f, 1.12f)
        val cardHeight = (120f * scale).dp.coerceIn(102.dp, 134.dp)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = (13f * scale).dp,
                bottom = 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(gridSpacing)
        ) {
            // Live KPI strip
            item {
                Surface(
                    shape = RoundedCornerShape((16f * scale).dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = (13f * scale).dp, vertical = (10f * scale).dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniKpi("${centrals.size}", "Centrales", scale)
                        MiniDivider(scale)
                        MiniKpi("${odns.size}", "ODNs", scale)
                        MiniDivider(scale)
                        MiniKpi("${fats.size}", "FATs", scale)
                        MiniDivider(scale)
                        MiniKpi("$pendingTickets", "Soporte", scale)
                    }
                }
            }

            if (effectivePage == 0) {
                val rows = menuCards.chunked(columns)
                items(rows.size) { rowIndex ->
                    val rowCards = rows[rowIndex]
                    if (rowCards.size == 1) {
                        val single = rowCards.first()
                        ServiceWideCard(
                            title = single.title,
                            subtitle = single.subtitle,
                            icon = single.icon,
                            scale = scale,
                            onClick = single.onClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(single.testTag)
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gridSpacing)
                        ) {
                            rowCards.forEach { card ->
                                ServiceGridCard(
                                    title = card.title,
                                    subtitle = card.subtitle,
                                    icon = card.icon,
                                    featured = card.featured,
                                    badgeText = card.badgeText,
                                    locked = card.locked,
                                    cardHeight = cardHeight,
                                    scale = scale,
                                    onClick = card.onClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag(card.testTag)
                                )
                            }
                            repeat(columns - rowCards.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = "Avance por Área (1–4)",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = AbaNavy,
                            fontSize = (13.5f * scale).sp,
                            lineHeight = (18f * scale).sp
                        ),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                val areaRows = NetworkArea.entries.chunked(if (columns == 3) 2 else 1)
                items(areaRows.size) { rowIndex ->
                    val rowAreas = areaRows[rowIndex]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gridSpacing)
                    ) {
                        rowAreas.forEach { area ->
                            val accent = areaColor(area.name)
                            val areaCentrals = centrals.count { it.area == area.name }
                            val areaOdns = odns.count { it.area == area.name }
                            val areaFats = fats.filter { it.area == area.name }
                            val areaTickets = tickets.count { it.area == area.name }
                            val pTotal = areaFats.sumOf { it.totalPorts }
                            val pUsed = areaFats.sumOf { it.usedPorts }
                            val ratio = if (pTotal > 0) (pUsed.toFloat() / pTotal.toFloat()).coerceIn(0f, 1f) else 0f

                            Surface(
                                shape = RoundedCornerShape((16f * scale).dp),
                                color = Color.White,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenNetwork() }
                            ) {
                                Column(
                                    modifier = Modifier.padding((13f * scale).dp),
                                    verticalArrangement = Arrangement.spacedBy((6f * scale).dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy((6f * scale).dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size((10f * scale).dp)
                                                    .clip(CircleShape)
                                                    .background(accent)
                                            )
                                            Text(
                                                text = area.label,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    color = AbaNavy,
                                                    fontSize = (11.5f * scale).sp,
                                                    lineHeight = (15f * scale).sp
                                                )
                                            )
                                        }
                                        Text(
                                            text = "${(ratio * 100).toInt()}% puertos",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = accent,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = (9.5f * scale).sp
                                            )
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((5.5f * scale).dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = accent,
                                        trackColor = accent.copy(alpha = 0.14f)
                                    )
                                    Text(
                                        text = "$areaCentrals centrales · $areaOdns ODNs · ${areaFats.size} FATs · $areaTickets soporte",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = AbaTextSecondary,
                                            fontSize = (10f * scale).sp,
                                            lineHeight = (13f * scale).sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pagination controls (area overview & Red Fibra shortcut only for Supervisors)
            if (isSupervisor) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(AbaSuccess)
                            )
                            Text(
                                text = if (effectivePage == 0) "Menú principal · 1/2" else "Áreas 1–4 · 2/2",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = AbaTextSecondary,
                                    fontSize = (11f * scale).sp
                                )
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = if (effectivePage > 0) Color.White else Color.White.copy(alpha = 0.6f),
                                shadowElevation = if (effectivePage > 0) 4.dp else 1.dp
                            ) {
                                IconButton(
                                    onClick = { page = 0 },
                                    enabled = effectivePage > 0,
                                    modifier = Modifier.testTag("home_page_prev")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Anterior",
                                        tint = if (effectivePage > 0) AbaNavy else AbaTextSecondary.copy(alpha = 0.4f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = AbaRoyalDeep,
                                shadowElevation = 6.dp
                            ) {
                                IconButton(
                                    onClick = { page = if (effectivePage == 0) 1 else 0 },
                                    modifier = Modifier.testTag("home_page_next")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Siguiente vista",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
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

@Composable
private fun ServiceGridCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    featured: Boolean,
    cardHeight: Dp,
    scale: Float,
    badgeText: String? = null,
    locked: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape((19f * scale).dp)
    Surface(
        shape = shape,
        color = if (featured) AbaCobalt else Color.White,
        shadowElevation = if (featured) (8f * scale).dp else (3f * scale).dp,
        modifier = modifier
            .height(cardHeight)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (featured) {
                        Modifier.background(
                            Brush.linearGradient(listOf(AbaCobaltBright, AbaCobalt, AbaRoyalDeep))
                        )
                    } else Modifier
                )
                .padding((11f * scale).dp)
        ) {
            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AbaMagenta,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = "• $badgeText",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = (8.5f * scale).sp,
                            lineHeight = (10f * scale).sp
                        ),
                        modifier = Modifier.padding(
                            horizontal = (7f * scale).dp,
                            vertical = (2f * scale).dp
                        )
                    )
                }
            } else if (locked) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AbaWarning.copy(alpha = 0.16f),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = (6.5f * scale).dp,
                            vertical = (2f * scale).dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Acceso restringido",
                            tint = AbaWarning,
                            modifier = Modifier.size((9f * scale).dp)
                        )
                        Text(
                            text = "Sup.",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = AbaWarning,
                                fontWeight = FontWeight.Bold,
                                fontSize = (8.5f * scale).sp,
                                lineHeight = (10f * scale).sp
                            )
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(top = if (badgeText != null || locked) (6f * scale).dp else 0.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = when {
                        featured -> Color.White
                        locked -> AbaTextSecondary
                        else -> AbaCobalt
                    },
                    modifier = Modifier.size((35f * scale).dp)
                )
                Spacer(modifier = Modifier.height((8f * scale).dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = if (featured) Color.White else AbaNavy,
                        fontWeight = FontWeight.Bold,
                        fontSize = (13f * scale).sp,
                        lineHeight = (16f * scale).sp
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height((1.5f * scale).dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (featured) Color.White.copy(alpha = 0.86f) else AbaTextSecondary,
                        fontSize = (9.6f * scale).sp,
                        lineHeight = (12.5f * scale).sp
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MiniKpi(value: String, label: String, scale: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                color = AbaNavy,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (14.5f * scale).sp,
                lineHeight = (18f * scale).sp
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = AbaTextSecondary,
                fontSize = (9.5f * scale).sp,
                lineHeight = (12f * scale).sp
            )
        )
    }
}

@Composable
private fun ServiceWideCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape((19f * scale).dp)
    Surface(
        shape = shape,
        color = Color.White,
        shadowElevation = (3f * scale).dp,
        modifier = modifier
            .height((68f * scale).dp.coerceIn(60.dp, 76.dp))
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = (16f * scale).dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((12f * scale).dp)
        ) {
            Box(
                modifier = Modifier
                    .size((38f * scale).dp)
                    .clip(RoundedCornerShape((12f * scale).dp))
                    .background(AbaCobalt.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = AbaCobalt,
                    modifier = Modifier.size((22f * scale).dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = AbaNavy,
                        fontWeight = FontWeight.Bold,
                        fontSize = (13f * scale).sp,
                        lineHeight = (16f * scale).sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = AbaTextSecondary,
                        fontSize = (9.6f * scale).sp,
                        lineHeight = (12.5f * scale).sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = AbaTextSecondary.copy(alpha = 0.65f),
                modifier = Modifier.size((18f * scale).dp)
            )
        }
    }
}

@Composable
private fun MiniDivider(scale: Float) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height((22f * scale).dp)
            .background(Color(0xFFE2E8F4))
    )
}
