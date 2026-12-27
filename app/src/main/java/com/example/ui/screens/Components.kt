package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ActivityLog
import com.example.data.NetworkArea
import com.example.ui.theme.AbaArea1
import com.example.ui.theme.AbaArea2
import com.example.ui.theme.AbaArea3
import com.example.ui.theme.AbaArea4
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaCobaltBright
import com.example.ui.theme.AbaCyanGlow
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaMagenta
import com.example.ui.theme.AbaNavy
import com.example.ui.theme.AbaRoyalDeep
import com.example.ui.theme.AbaTextMuted
import com.example.ui.theme.AbaTextSecondary

enum class AppScreen {
    HOME, NETWORK, SUPPORT, USERS, MAP, REPORTS, SEARCH, SETTINGS
}

enum class MainTab(
    val screen: AppScreen,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME(AppScreen.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NETWORK(AppScreen.NETWORK, R.string.nav_network, Icons.Rounded.Hub, Icons.Outlined.Hub, "nav_network"),
    SUPPORT(AppScreen.SUPPORT, R.string.nav_support, Icons.Rounded.Build, Icons.Outlined.Build, "nav_support"),
    SETTINGS(AppScreen.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

data class AvatarPreset(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val color: Color
)

val abaAvatarPresets = listOf(
    AvatarPreset("bolt", "Rayo", Icons.Rounded.Bolt, AbaMagenta),
    AvatarPreset("router", "Fibra", Icons.Rounded.Router, AbaCobalt),
    AvatarPreset("hub", "Nodo", Icons.Rounded.Hub, AbaArea1),
    AvatarPreset("shield", "Seguridad", Icons.Rounded.Shield, AbaArea2),
    AvatarPreset("star", "Pro", Icons.Rounded.Star, AbaArea3)
)

fun areaColor(areaRaw: String): Color = when (areaRaw) {
    NetworkArea.AREA_1.name -> AbaArea1
    NetworkArea.AREA_2.name -> AbaArea2
    NetworkArea.AREA_3.name -> AbaArea3
    NetworkArea.AREA_4.name -> AbaArea4
    else -> AbaCobalt
}

@Composable
fun AbaAvatar(
    displayName: String,
    photoUrl: String,
    localAvatarUri: String,
    avatarKey: String,
    size: Dp = 44.dp,
    onDarkBackground: Boolean = false,
    modifier: Modifier = Modifier
) {
    val preset = abaAvatarPresets.firstOrNull { it.key == avatarKey }
    val initial = displayName.substringBefore(" ").take(1).uppercase().ifBlank { "A" }

    when {
        avatarKey == "custom" && localAvatarUri.isNotBlank() -> {
            AsyncImage(
                model = Uri.parse(localAvatarUri),
                contentDescription = stringResource(R.string.cd_user_avatar),
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(if (onDarkBackground) Color.White.copy(alpha = 0.2f) else AbaCobalt.copy(alpha = 0.14f))
            )
        }

        preset != null -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(
                        if (onDarkBackground) Color.White.copy(alpha = 0.22f)
                        else preset.color.copy(alpha = 0.16f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = preset.icon,
                    contentDescription = preset.label,
                    tint = if (onDarkBackground) Color.White else preset.color,
                    modifier = Modifier.size(size * 0.56f)
                )
            }
        }

        localAvatarUri.isNotBlank() -> {
            AsyncImage(
                model = Uri.parse(localAvatarUri),
                contentDescription = stringResource(R.string.cd_user_avatar),
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(if (onDarkBackground) Color.White.copy(alpha = 0.2f) else AbaCobalt.copy(alpha = 0.14f))
            )
        }

        photoUrl.isNotBlank() -> {
            AsyncImage(
                model = photoUrl,
                contentDescription = stringResource(R.string.cd_user_avatar),
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(if (onDarkBackground) Color.White.copy(alpha = 0.2f) else AbaCobalt.copy(alpha = 0.14f))
            )
        }

        else -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(
                        if (onDarkBackground) Color.White.copy(alpha = 0.22f)
                        else AbaCobalt.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = if (onDarkBackground) Color.White else AbaCobalt,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (size.value * 0.42f).sp
                    )
                )
            }
        }
    }
}

/**
 * Curved royal-blue header inspired directly by menu_ejemplo_cc012c34.jpeg.
 */
@Composable
fun AbaCurvedHeader(
    userName: String,
    photoUrl: String,
    localAvatarUri: String,
    avatarKey: String,
    title: String,
    subtitle: String,
    unreadAlerts: Int,
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {},
    onAlertsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val firstName = userName.substringBefore(" ").ifBlank { "Equipo" }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(AbaCobaltBright, AbaCobalt, AbaRoyalDeep)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.92f, size.height * 0.16f)
            )
            drawCircle(
                color = AbaCyanGlow.copy(alpha = 0.10f),
                radius = size.minDimension * 0.42f,
                center = Offset(size.width * 0.06f, size.height * 0.08f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.minDimension * 0.45f,
                center = Offset(size.width * 0.88f, size.height * 0.92f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (showBackButton) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("header_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Volver al inicio",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        AbaAvatar(
                            displayName = userName,
                            photoUrl = photoUrl,
                            localAvatarUri = localAvatarUri,
                            avatarKey = avatarKey,
                            size = 44.dp,
                            onDarkBackground = true
                        )
                        Column {
                            Text(
                                text = "Hola,",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.86f))
                            )
                            Text(
                                text = "$firstName 👋",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.aba_emblem_badge),
                    contentDescription = stringResource(R.string.cd_aba_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .shadow(12.dp, CircleShape, ambientColor = AbaCyanGlow, spotColor = AbaCyanGlow)
                        .clip(CircleShape)
                )

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    IconButton(
                        onClick = onAlertsClick,
                        modifier = Modifier.testTag("header_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadAlerts > 0) {
                                    Badge(containerColor = AbaMagenta, contentColor = Color.White) {
                                        Text(
                                            text = if (unreadAlerts > 9) "9+" else unreadAlerts.toString(),
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = stringResource(R.string.cd_notifications),
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.horizontalGradient(listOf(AbaCyanGlow, Color.White.copy(alpha = 0.2f)))
                    )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(color = Color.White.copy(alpha = 0.88f))
            )
        }
    }
}

/**
 * Floating rounded bottom navigation bar matching menu_ejemplo_cc012c34.jpeg.
 */
@Composable
fun AbaFloatingBottomBar(
    currentScreen: AppScreen,
    isSupervisor: Boolean = true,
    onSelectScreen: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleTabs = if (isSupervisor) {
        MainTab.entries
    } else {
        MainTab.entries.filter { it != MainTab.NETWORK }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                visibleTabs.forEach { tab ->
                    val selected = tab.screen == currentScreen
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectScreen(tab.screen) }
                            .padding(vertical = 3.dp)
                            .testTag(tab.tag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) AbaCobalt.copy(alpha = 0.12f) else Color.Transparent)
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = stringResource(tab.labelRes),
                                tint = if (selected) AbaNavy else AbaTextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (selected) AbaNavy else AbaTextMuted,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.sp,
                                lineHeight = 12.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AreaFilterStrip(
    selectedArea: NetworkArea?,
    onSelect: (NetworkArea?) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedArea == null,
            onClick = { onSelect(null) },
            label = { Text("Todas", maxLines = 1) },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = AbaCobalt,
                selectedLabelColor = Color.White
            ),
            modifier = Modifier.testTag("filter_area_all")
        )
        NetworkArea.entries.forEach { area ->
            val accent = areaColor(area.name)
            FilterChip(
                selected = selectedArea == area,
                onClick = { onSelect(area) },
                label = { Text(area.shortLabel, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accent,
                    selectedLabelColor = Color.White
                ),
                modifier = Modifier.testTag("filter_${area.name.lowercase()}")
            )
        }
    }
}

@Composable
fun StatusPill(text: String, containerColor: Color, contentColor: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                color = contentColor,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    logs: List<ActivityLog>,
    onMarkRead: (String) -> Unit,
    onDismiss: () -> Unit
) {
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Bitácora y alertas en vivo", style = MaterialTheme.typography.headlineMedium.copy(color = AbaNavy))
            if (logs.isEmpty()) {
                Text(
                    "Aún no hay eventos registrados.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = AbaTextSecondary),
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(logs, key = { it.id }) { log ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (log.read) AbaIceBg else AbaCobalt.copy(alpha = 0.08f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (!log.read) onMarkRead(log.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (log.read) AbaTextSecondary else AbaMagenta,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        log.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = AbaNavy,
                                            fontWeight = if (log.read) FontWeight.Medium else FontWeight.Bold
                                        )
                                    )
                                    Text(log.message, style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
