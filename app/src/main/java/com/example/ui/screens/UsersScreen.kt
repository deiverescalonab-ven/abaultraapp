package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.NetworkArea
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaDanger
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaMagenta
import com.example.ui.theme.AbaNavy
import com.example.ui.theme.AbaSuccess
import com.example.ui.theme.AbaTextSecondary
import com.example.ui.theme.AbaWarning

@Composable
fun UsersScreen(
    currentUserId: String,
    isSupervisor: Boolean,
    allUsersState: UiState<List<UserProfile>>,
    onLoadUsers: () -> Unit,
    onUpdateUser: (targetUid: String, newRole: UserRole, assignedArea: String, active: Boolean) -> Unit
) {
    LaunchedEffect(isSupervisor) {
        if (isSupervisor) onLoadUsers()
    }

    if (!isSupervisor) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AbaIceBg)
                .padding(24.dp)
                .testTag("users_locked_screen"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(AbaWarning.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Acceso restringido",
                            tint = AbaWarning,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text(
                        text = "Acceso restringido",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = AbaNavy,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Solo los usuarios con rol Supervisor pueden gestionar usuarios, asignar roles y controlar permisos en la aplicación.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = AbaTextSecondary),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AbaIceBg)
            .testTag("users_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(AbaCobalt.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.SupervisorAccount, contentDescription = null, tint = AbaCobalt)
                    }
                    Column {
                        Text("Panel de Supervisión", style = MaterialTheme.typography.titleSmall.copy(color = AbaNavy, fontWeight = FontWeight.Bold))
                        Text(
                            "Asigna rol Supervisor o Técnico y el área operativa de cada usuario registrado.",
                            style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary)
                        )
                    }
                }
            }
        }

        when (allUsersState) {
            is UiState.Loading -> item {
                Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AbaCobalt)
                }
            }

            is UiState.Error -> item {
                EmptyStateCard(
                    title = "No se pudo cargar usuarios",
                    message = allUsersState.message
                )
            }

            is UiState.Success -> {
                val users = allUsersState.data
                if (users.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Sin usuarios registrados",
                            message = "Los usuarios aparecerán aquí en cuanto inicien sesión con su cuenta de Google."
                        )
                    }
                } else {
                    items(users, key = { it.uid.ifBlank { it.id } }) { user ->
                        val isSelf = user.uid == currentUserId
                        val isAdmin = user.roleEnum == UserRole.ADMIN
                        UserRoleCard(
                            user = user,
                            isSelf = isSelf,
                            isAdmin = isAdmin,
                            onChangeRole = { newRole ->
                                onUpdateUser(user.uid, newRole, user.assignedArea, user.active)
                            },
                            onChangeArea = { newArea ->
                                onUpdateUser(user.uid, user.roleEnum, newArea, user.active)
                            },
                            onToggleActive = { active ->
                                onUpdateUser(user.uid, user.roleEnum, user.assignedArea, active)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserRoleCard(
    user: UserProfile,
    isSelf: Boolean,
    isAdmin: Boolean,
    onChangeRole: (UserRole) -> Unit,
    onChangeArea: (String) -> Unit,
    onToggleActive: (Boolean) -> Unit
) {
    val canEditRole = !isSelf && !isAdmin

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AbaAvatar(
                    displayName = user.displayName,
                    photoUrl = user.photoUrl,
                    localAvatarUri = "",
                    avatarKey = user.avatarKey,
                    size = 48.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = user.displayName.ifBlank { "Usuario aba ultra" },
                            style = MaterialTheme.typography.titleSmall.copy(color = AbaNavy, fontWeight = FontWeight.Bold)
                        )
                        if (isSelf) {
                            StatusPill("Tú", AbaCobalt.copy(alpha = 0.14f), AbaCobalt)
                        }
                    }
                    Text(user.email, style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary))
                    if (user.phone.isNotBlank()) {
                        Text(user.phone, style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary))
                    }
                }
                StatusPill(
                    text = user.roleEnum.label,
                    containerColor = if (user.roleEnum.isSupervisorOrAdmin) AbaMagenta.copy(alpha = 0.14f) else AbaCobalt.copy(alpha = 0.12f),
                    contentColor = if (user.roleEnum.isSupervisorOrAdmin) AbaMagenta else AbaCobalt
                )
            }

            if (canEditRole) {
                Text("Rol de acceso", style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(UserRole.SUPERVISOR, UserRole.TECNICO).forEach { role ->
                        FilterChip(
                            selected = user.roleEnum == role,
                            onClick = { onChangeRole(role) },
                            label = { Text(role.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (role == UserRole.SUPERVISOR) AbaMagenta else AbaCobalt,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Text("Área asignada", style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = user.assignedArea == "TODAS",
                        onClick = { onChangeArea("TODAS") },
                        label = { Text("Todas") }
                    )
                    NetworkArea.entries.forEach { area ->
                        FilterChip(
                            selected = user.assignedArea == area.name,
                            onClick = { onChangeArea(area.name) },
                            label = { Text(area.shortLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = areaColor(area.name),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (user.active) "Cuenta activa" else "Cuenta suspendida",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (user.active) AbaSuccess else AbaDanger,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Switch(
                        checked = user.active,
                        onCheckedChange = onToggleActive,
                        colors = SwitchDefaults.colors(checkedTrackColor = AbaSuccess)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isAdmin) "Administrador principal protegido." else "Tu propio rol solo puede ser cambiado por otro Supervisor.",
                    style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary)
                )
            }
        }
    }
}
