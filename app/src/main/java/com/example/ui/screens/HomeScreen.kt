package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FatTerminal
import com.example.data.FiberCentral
import com.example.data.FiberOnu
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

@Composable
fun HomeScreen(
    centrals: List<FiberCentral>,
    onus: List<FiberOnu>,
    fats: List<FatTerminal>,
    tickets: List<SupportTicket>,
    isSupervisor: Boolean,
    onOpenNetwork: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenUsers: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var page by remember { mutableIntStateOf(0) }
    val pendingTickets = tickets.count { it.status == TicketStatus.PENDIENTE.name || it.status == TicketStatus.EN_PROCESO.name }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AbaIceBg)
            .testTag("home_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live KPI strip
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniKpi("${centrals.size}", "Centrales")
                    MiniDivider()
                    MiniKpi("${onus.size}", "ONUs")
                    MiniDivider()
                    MiniKpi("${fats.size}", "FATs")
                    MiniDivider()
                    MiniKpi("$pendingTickets", "Soporte")
                }
            }
        }

        if (page == 0) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ServiceGridCard(
                        title = "Red Fibra",
                        subtitle = "${centrals.size} cent · ${onus.size} ONU · ${fats.size} FAT",
                        icon = Icons.Rounded.Hub,
                        featured = true,
                        badgeText = "Activo",
                        onClick = onOpenNetwork,
                        modifier = Modifier.weight(1f).testTag("card_red_fibra")
                    )
                    ServiceGridCard(
                        title = "Soporte",
                        subtitle = "$pendingTickets órdenes activas",
                        icon = Icons.Rounded.Build,
                        featured = false,
                        onClick = onOpenSupport,
                        modifier = Modifier.weight(1f).testTag("card_soporte")
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ServiceGridCard(
                        title = "Usuarios",
                        subtitle = if (isSupervisor) "Gestión y roles" else "Solo Supervisores",
                        icon = Icons.Rounded.Group,
                        featured = false,
                        locked = !isSupervisor,
                        onClick = onOpenUsers,
                        modifier = Modifier.weight(1f).testTag("card_usuarios")
                    )
                    ServiceGridCard(
                        title = "Mapa GPS",
                        subtitle = "Cobertura en vivo",
                        icon = Icons.Rounded.Map,
                        featured = false,
                        onClick = onOpenMap,
                        modifier = Modifier.weight(1f).testTag("card_mapa_gps")
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ServiceGridCard(
                        title = "Reportes",
                        subtitle = "PDF diario, sem, mes y Excel",
                        icon = Icons.Rounded.Assessment,
                        featured = false,
                        onClick = onOpenReports,
                        modifier = Modifier.weight(1f).testTag("card_reportes")
                    )
                    ServiceGridCard(
                        title = "Configuración",
                        subtitle = "Perfil, avatar y clave",
                        icon = Icons.Rounded.Settings,
                        featured = false,
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f).testTag("card_configuracion")
                    )
                }
            }
        } else {
            item {
                Text(
                    text = "Avance por Área (1–4)",
                    style = MaterialTheme.typography.titleMedium.copy(color = AbaNavy),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(NetworkArea.entries.size) { index ->
                val area = NetworkArea.entries[index]
                val accent = areaColor(area.name)
                val areaCentrals = centrals.count { it.area == area.name }
                val areaOnus = onus.count { it.area == area.name }
                val areaFats = fats.filter { it.area == area.name }
                val areaTickets = tickets.count { it.area == area.name }
                val pTotal = areaFats.sumOf { it.totalPorts }
                val pUsed = areaFats.sumOf { it.usedPorts }
                val ratio = if (pTotal > 0) (pUsed.toFloat() / pTotal.toFloat()).coerceIn(0f, 1f) else 0f

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenNetwork() }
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Text(
                                    text = area.label,
                                    style = MaterialTheme.typography.titleSmall.copy(color = AbaNavy)
                                )
                            }
                            Text(
                                text = "${(ratio * 100).toInt()}% puertos",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = accent,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = accent,
                            trackColor = accent.copy(alpha = 0.14f)
                        )
                        Text(
                            text = "$areaCentrals centrales · $areaOnus ONUs · ${areaFats.size} FATs · $areaTickets soporte",
                            style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary)
                        )
                    }
                }
            }
        }

        // Pagination controls matching reference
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
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(AbaSuccess)
                    )
                    Text(
                        text = if (page == 0) "Menú principal · 1/2" else "Áreas 1–4 · 2/2",
                        style = MaterialTheme.typography.labelMedium.copy(color = AbaTextSecondary)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (page > 0) Color.White else Color.White.copy(alpha = 0.6f),
                        shadowElevation = if (page > 0) 4.dp else 1.dp
                    ) {
                        IconButton(
                            onClick = { page = 0 },
                            enabled = page > 0,
                            modifier = Modifier.testTag("home_page_prev")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Anterior",
                                tint = if (page > 0) AbaNavy else AbaTextSecondary.copy(alpha = 0.4f)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = AbaRoyalDeep,
                        shadowElevation = 6.dp
                    ) {
                        IconButton(
                            onClick = { page = if (page == 0) 1 else 0 },
                            modifier = Modifier.testTag("home_page_next")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Siguiente vista",
                                tint = Color.White
                            )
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
    badgeText: String? = null,
    locked: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        shape = shape,
        color = if (featured) AbaCobalt else Color.White,
        shadowElevation = if (featured) 10.dp else 4.dp,
        modifier = modifier
            .height(150.dp)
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
                .padding(14.dp)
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
                            fontSize = 10.sp
                        ),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            } else if (locked) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AbaWarning.copy(alpha = 0.16f),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Acceso restringido",
                            tint = AbaWarning,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "Sup.",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = AbaWarning,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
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
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = if (featured) Color.White else AbaNavy,
                        fontWeight = FontWeight.Bold
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (featured) Color.White.copy(alpha = 0.86f) else AbaTextSecondary
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MiniKpi(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                color = AbaNavy,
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
private fun MiniDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(Color(0xFFE2E8F4))
    )
}
