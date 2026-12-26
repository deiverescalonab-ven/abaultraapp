package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.NetworkArea
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.theme.AbaOutline
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaDanger
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaMagenta
import com.example.ui.theme.AbaNavy
import com.example.ui.theme.AbaSuccess
import com.example.ui.theme.AbaTextSecondary
import com.example.ui.theme.AbaWarning

private enum class UserFilter(val label: String) {
    ALL("Todos"),
    AUTHORIZED("Autorizados"),
    SUSPENDED("Suspendidos"),
    SUPERVISORS("Supervisores"),
    TECHNICIANS("Técnicos")
}

@Composable
fun UsersScreen(
    currentUserId: String,
    isSupervisor: Boolean,
    allUsersState: UiState<List<UserProfile>>,
    onLoadUsers: () -> Unit,
    onUpdateUser: (targetUid: String, newRole: UserRole, assignedArea: String, active: Boolean, feedbackMessage: String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(UserFilter.ALL) }
    var pendingSuspendUser by remember { mutableStateOf<UserProfile?>(null) }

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
                        text = "Solo los usuarios con rol Supervisor pueden gestionar usuarios, asignar roles y controlar el acceso a la aplicación.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = AbaTextSecondary),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    val allUsers = (allUsersState as? UiState.Success)?.data.orEmpty()
    val totalCount = allUsers.size
    val activeCount = allUsers.count { it.active }
    val suspendedCount = allUsers.count { !it.active }
    val supervisorCount = allUsers.count { it.roleEnum.isSupervisorOrAdmin }

    val filteredUsers = remember(allUsers, searchQuery, activeFilter) {
        val q = searchQuery.trim().lowercase()
        allUsers.filter { user ->
            val matchesFilter = when (activeFilter) {
                UserFilter.ALL -> true
                UserFilter.AUTHORIZED -> user.active
                UserFilter.SUSPENDED -> !user.active
                UserFilter.SUPERVISORS -> user.roleEnum.isSupervisorOrAdmin
                UserFilter.TECHNICIANS -> user.roleEnum == UserRole.TECNICO || user.roleEnum == UserRole.CONSULTA
            }
            val matchesQuery = q.isEmpty() ||
                user.displayName.lowercase().contains(q) ||
                user.email.lowercase().contains(q) ||
                user.phone.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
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
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Control de Acceso y Roles",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = AbaNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                "Autoriza, suspende o asigna rol Supervisor / Técnico a los usuarios registrados.",
                                style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AccessStatMini(
                            label = "Total",
                            value = totalCount.toString(),
                            color = AbaCobalt,
                            modifier = Modifier.weight(1f)
                        )
                        AccessStatMini(
                            label = "Activos",
                            value = activeCount.toString(),
                            color = AbaSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        AccessStatMini(
                            label = "Suspendidos",
                            value = suspendedCount.toString(),
                            color = AbaDanger,
                            modifier = Modifier.weight(1f)
                        )
                        AccessStatMini(
                            label = "Superv.",
                            value = supervisorCount.toString(),
                            color = AbaMagenta,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (allUsersState is UiState.Success && allUsers.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("users_search_input"),
                    placeholder = { Text("Buscar por nombre, correo o teléfono") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = "Buscar usuario", tint = AbaCobalt)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda", tint = AbaTextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = AbaCobalt,
                        unfocusedBorderColor = AbaOutline
                    )
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UserFilter.entries.forEach { filter ->
                        val chipColor = when (filter) {
                            UserFilter.ALL -> AbaCobalt
                            UserFilter.AUTHORIZED -> AbaSuccess
                            UserFilter.SUSPENDED -> AbaDanger
                            UserFilter.SUPERVISORS -> AbaMagenta
                            UserFilter.TECHNICIANS -> AbaCobalt
                        }
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = chipColor,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("users_filter_${filter.name.lowercase()}")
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
                if (allUsers.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Sin usuarios registrados",
                            message = "Los usuarios aparecerán aquí en cuanto inicien sesión con su cuenta de Google."
                        )
                    }
                } else if (filteredUsers.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Sin resultados",
                            message = "No hay usuarios que coincidan con el filtro o la búsqueda actual."
                        )
                    }
                } else {
                    items(filteredUsers, key = { it.uid.ifBlank { it.id } }) { user ->
                        val isSelf = user.uid == currentUserId
                        val isAdmin = user.roleEnum == UserRole.ADMIN
                        val userLabel = user.displayName.ifBlank { user.email.ifBlank { "usuario" } }
                        UserRoleCard(
                            user = user,
                            isSelf = isSelf,
                            isAdmin = isAdmin,
                            onChangeRole = { newRole ->
                                if (user.roleEnum != newRole) {
                                    onUpdateUser(
                                        user.uid,
                                        newRole,
                                        user.assignedArea,
                                        user.active,
                                        "Rol actualizado a ${newRole.label} para $userLabel."
                                    )
                                }
                            },
                            onChangeArea = { newArea ->
                                if (user.assignedArea != newArea) {
                                    val areaLabel = if (newArea == "TODAS") "Todas las áreas" else NetworkArea.fromRaw(newArea).shortLabel
                                    onUpdateUser(
                                        user.uid,
                                        user.roleEnum,
                                        newArea,
                                        user.active,
                                        "Área asignada ($areaLabel) a $userLabel."
                                    )
                                }
                            },
                            onRequestSuspend = {
                                pendingSuspendUser = user
                            },
                            onAuthorizeUser = {
                                onUpdateUser(
                                    user.uid,
                                    user.roleEnum,
                                    user.assignedArea,
                                    true,
                                    "Acceso autorizado para $userLabel."
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    pendingSuspendUser?.let { target ->
        val targetLabel = target.displayName.ifBlank { target.email.ifBlank { "este usuario" } }
        AlertDialog(
            onDismissRequest = { pendingSuspendUser = null },
            icon = {
                Icon(Icons.Rounded.Block, contentDescription = null, tint = AbaDanger)
            },
            title = {
                Text(
                    "Suspender acceso",
                    fontWeight = FontWeight.Bold,
                    color = AbaNavy
                )
            },
            text = {
                Text(
                    "¿Deseas denegar el uso y suspender la cuenta de $targetLabel (${target.email})?\n\nMientras esté suspendida no podrá acceder a los menús ni modificar registros en Firebase. Podrás volver a autorizarla cuando lo necesites.",
                    color = AbaTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingSuspendUser = null
                        onUpdateUser(
                            target.uid,
                            target.roleEnum,
                            target.assignedArea,
                            false,
                            "Acceso suspendido para $targetLabel."
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbaDanger),
                    modifier = Modifier.testTag("confirm_suspend_user_button")
                ) {
                    Text("Suspender")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingSuspendUser = null },
                    modifier = Modifier.testTag("cancel_suspend_user_button")
                ) {
                    Text("Cancelar", color = AbaTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AccessStatMini(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.09f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = color,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(color = AbaNavy),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
    onRequestSuspend: () -> Unit,
    onAuthorizeUser: () -> Unit
) {
    val canManage = !isSelf && !isAdmin
    val isSuspended = !user.active

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isSuspended) AbaDanger.copy(alpha = 0.03f) else Color.White,
        border = if (isSuspended) BorderStroke(1.dp, AbaDanger.copy(alpha = 0.38f)) else null,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("user_card_${user.uid.ifBlank { user.id }}")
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = user.displayName.ifBlank { "Usuario aba ultra" },
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = AbaNavy,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isSelf) {
                            StatusPill("Tú", AbaCobalt.copy(alpha = 0.14f), AbaCobalt)
                        }
                    }
                    Text(
                        user.email,
                        style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (user.phone.isNotBlank()) {
                        Text(
                            user.phone,
                            style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = user.roleEnum.label,
                    containerColor = if (user.roleEnum.isSupervisorOrAdmin) AbaMagenta.copy(alpha = 0.14f) else AbaCobalt.copy(alpha = 0.12f),
                    contentColor = if (user.roleEnum.isSupervisorOrAdmin) AbaMagenta else AbaCobalt
                )
                StatusPill(
                    text = if (user.active) "Autorizado" else "Suspendido / Sin acceso",
                    containerColor = if (user.active) AbaSuccess.copy(alpha = 0.14f) else AbaDanger.copy(alpha = 0.14f),
                    contentColor = if (user.active) AbaSuccess else AbaDanger
                )
            }

            if (canManage) {
                HorizontalDivider(color = AbaOutline.copy(alpha = 0.6f))

                Text("Rol de acceso", style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(UserRole.TECNICO, UserRole.SUPERVISOR).forEach { role ->
                        FilterChip(
                            selected = user.roleEnum == role,
                            onClick = { onChangeRole(role) },
                            label = { Text(role.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (role == UserRole.SUPERVISOR) AbaMagenta else AbaCobalt,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("user_role_${role.name.lowercase()}_${user.uid}")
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

                Spacer(modifier = Modifier.height(2.dp))

                if (user.active) {
                    OutlinedButton(
                        onClick = onRequestSuspend,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("suspend_user_button_${user.uid}"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AbaDanger.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AbaDanger)
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Suspender / Denegar acceso", fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Button(
                        onClick = onAuthorizeUser,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("authorize_user_button_${user.uid}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AbaSuccess)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Autorizar acceso a la app", fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isAdmin) {
                        "Administrador principal protegido contra suspensión o cambios."
                    } else {
                        "No puedes suspenderte ni cambiar tu propio rol; solicita apoyo a otro Supervisor."
                    },
                    style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary)
                )
            }
        }
    }
}

@Composable
fun CheckingAccessScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbaIceBg)
            .testTag("checking_access_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(color = AbaCobalt)
            Text(
                text = "Verificando permisos de acceso...",
                style = MaterialTheme.typography.bodyMedium.copy(color = AbaTextSecondary)
            )
        }
    }
}

@Composable
fun SuspendedAccessScreen(
    displayName: String,
    email: String,
    onRetryAccess: () -> Unit,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbaIceBg)
            .padding(24.dp)
            .testTag("suspended_access_screen"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.White,
            border = BorderStroke(1.dp, AbaDanger.copy(alpha = 0.25f)),
            shadowElevation = 5.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(AbaDanger.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = "Acceso suspendido",
                        tint = AbaDanger,
                        modifier = Modifier.size(38.dp)
                    )
                }

                StatusPill(
                    text = "Suspendido / No autorizado",
                    containerColor = AbaDanger.copy(alpha = 0.14f),
                    contentColor = AbaDanger
                )

                Text(
                    text = "Acceso denegado",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        color = AbaNavy,
                        fontWeight = FontWeight.Bold
                    ),
                    textAlign = TextAlign.Center
                )

                if (displayName.isNotBlank() || email.isNotBlank()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (displayName.isNotBlank()) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = AbaNavy,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                        if (email.isNotBlank()) {
                            Text(
                                text = email,
                                style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Text(
                    text = "Un Supervisor ha suspendido o no autorizado tu cuenta para usar aba ultra. Comunícate con tu supervisor para solicitar la activación.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = AbaTextSecondary),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onRetryAccess,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("retry_access_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Verificar autorización", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("suspended_sign_out_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AbaOutline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AbaNavy)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Cerrar sesión", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
