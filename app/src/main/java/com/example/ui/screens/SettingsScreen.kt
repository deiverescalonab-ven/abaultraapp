package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.NetworkArea
import com.example.data.UserProfile
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaDanger
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaMagenta
import com.example.ui.theme.AbaNavy
import com.example.ui.theme.AbaSuccess
import com.example.ui.theme.AbaTextSecondary
import com.example.util.BiometricHelper
import com.example.util.NotificationHelper

@Composable
fun SettingsScreen(
    displayName: String,
    email: String,
    photoUrl: String,
    localAvatarUri: String,
    hasAppPasscode: Boolean,
    profile: UserProfile?,
    biometricEnabled: Boolean,
    notificationsEnabled: Boolean,
    onSaveProfile: (name: String, phone: String, avatarKey: String, area: String) -> Unit,
    onSaveLocalAvatar: (String) -> Unit,
    onSetAppPasscode: (String) -> Unit,
    onClearAppPasscode: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSendTestAlert: () -> Unit,
    onSignOut: () -> Unit,
    onInfoMessage: (String) -> Unit
) {
    val context = LocalContext.current

    var editedName by remember(profile?.displayName, displayName) {
        mutableStateOf(profile?.displayName?.ifBlank { displayName } ?: displayName)
    }
    var editedPhone by remember(profile?.phone) { mutableStateOf(profile?.phone ?: "") }
    var editedArea by remember(profile?.assignedArea) { mutableStateOf(profile?.assignedArea ?: NetworkArea.AREA_1.name) }
    var selectedAvatarKey by remember(profile?.avatarKey) { mutableStateOf(profile?.avatarKey ?: "default") }
    var showPasscodeDialog by remember { mutableStateOf(false) }

    LaunchedEffect(profile?.avatarKey) {
        if (profile?.avatarKey != null) selectedAvatarKey = profile.avatarKey
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onSaveLocalAvatar(uri.toString())
            selectedAvatarKey = "custom"
            onInfoMessage("Foto de avatar actualizada.")
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleNotifications(true)
            NotificationHelper.showAlert(context, "Alertas activadas", "Recibirás notificaciones en tiempo real de aba ultra.")
        } else {
            onToggleNotifications(false)
            onInfoMessage("Permiso de notificaciones denegado.")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AbaIceBg)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Preview & Read-Only Role Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AbaAvatar(
                        displayName = editedName.ifBlank { displayName },
                        photoUrl = photoUrl,
                        localAvatarUri = localAvatarUri,
                        avatarKey = selectedAvatarKey,
                        size = 64.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(editedName.ifBlank { "Usuario aba ultra" }, style = MaterialTheme.typography.titleMedium.copy(color = AbaNavy, fontWeight = FontWeight.Bold))
                        Text(email, style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = AbaCobalt.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = AbaCobalt, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = profile?.roleEnum?.label ?: "Técnico",
                                        style = MaterialTheme.typography.labelSmall.copy(color = AbaCobalt, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                            StatusPill("Firebase Sync", AbaSuccess.copy(alpha = 0.14f), AbaSuccess)
                        }
                        Text(
                            "El rol no puede ser editado desde aquí; solo un Supervisor puede cambiarlo.",
                            style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary)
                        )
                    }
                }
            }
        }

        // Edit Profile & Avatar Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Editar perfil y avatar", style = MaterialTheme.typography.titleSmall.copy(color = AbaNavy, fontWeight = FontWeight.Bold))

                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        label = { Text("Nombre visible") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_name_input")
                    )

                    OutlinedTextField(
                        value = editedPhone,
                        onValueChange = { editedPhone = it },
                        label = { Text("Teléfono de contacto") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_phone_input")
                    )

                    Text("Elige un avatar", style = MaterialTheme.typography.labelMedium.copy(color = AbaNavy))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Default Google photo / initial option
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(if (selectedAvatarKey == "default") AbaCobalt.copy(alpha = 0.2f) else AbaIceBg)
                                    .clickable { selectedAvatarKey = "default" },
                                contentAlignment = Alignment.Center
                            ) {
                                AbaAvatar(editedName, photoUrl, "", "default", size = 40.dp)
                            }
                            Text("Google", style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary))
                        }

                        abaAvatarPresets.forEach { preset ->
                            val isSel = selectedAvatarKey == preset.key
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(if (isSel) preset.color.copy(alpha = 0.25f) else AbaIceBg)
                                        .clickable { selectedAvatarKey = preset.key },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(preset.icon, contentDescription = preset.label, tint = preset.color, modifier = Modifier.size(24.dp))
                                }
                                Text(preset.label, style = MaterialTheme.typography.labelSmall.copy(color = if (isSel) AbaNavy else AbaTextSecondary))
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("settings_pick_photo_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Subir foto desde galería")
                    }

                    Text("Área operativa preferida", style = MaterialTheme.typography.labelMedium.copy(color = AbaNavy))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = editedArea == "TODAS",
                            onClick = { editedArea = "TODAS" },
                            label = { Text("Todas") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AbaCobalt, selectedLabelColor = Color.White)
                        )
                        NetworkArea.entries.forEach { area ->
                            FilterChip(
                                selected = editedArea == area.name,
                                onClick = { editedArea = area.name },
                                label = { Text(area.shortLabel) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = areaColor(area.name), selectedLabelColor = Color.White)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (editedName.isBlank()) {
                                onInfoMessage("El nombre no puede estar vacío.")
                                return@Button
                            }
                            onSaveProfile(editedName.trim(), editedPhone.trim(), selectedAvatarKey, editedArea)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_save_profile_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Guardar cambios de perfil")
                    }
                }
            }
        }

        // Security & App Lock Passcode Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Seguridad y acceso", style = MaterialTheme.typography.titleSmall.copy(color = AbaNavy, fontWeight = FontWeight.Bold))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Password, contentDescription = null, tint = AbaCobalt, modifier = Modifier.size(26.dp))
                            Column {
                                Text("Clave rápida de la app", style = MaterialTheme.typography.titleSmall.copy(color = AbaNavy))
                                Text(
                                    if (hasAppPasscode) "Clave local configurada (cifrada SHA-256)"
                                    else "Crea una contraseña local de respaldo",
                                    style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary)
                                )
                            }
                        }
                        TextButton(onClick = { showPasscodeDialog = true }) {
                            Text(if (hasAppPasscode) "Cambiar" else "Crear")
                        }
                    }

                    Text(
                        "Tu inicio de sesión principal usa tu cuenta de Google. Para cambiar la contraseña de tu correo, hazlo desde los ajustes de tu Cuenta de Google.",
                        style = MaterialTheme.typography.labelSmall.copy(color = AbaTextSecondary)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = AbaCobalt, modifier = Modifier.size(26.dp))
                            Column {
                                Text("Bloqueo con huella / biometría", style = MaterialTheme.typography.titleSmall.copy(color = AbaNavy))
                                Text("Solicitar biometría al abrir la app", style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary))
                            }
                        }
                        Switch(
                            checked = biometricEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    if (!BiometricHelper.isBiometricAvailable(context)) {
                                        onInfoMessage("Configura una huella o bloqueo de pantalla en los ajustes de Android.")
                                    } else {
                                        BiometricHelper.authenticate(
                                            context = context,
                                            title = "Activar huella aba ultra",
                                            subtitle = "Confirma tu identidad biométrica",
                                            onSuccess = { onToggleBiometric(true) },
                                            onError = { onInfoMessage(it) }
                                        )
                                    }
                                } else {
                                    onToggleBiometric(false)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = AbaCobalt),
                            modifier = Modifier.testTag("switch_biometric")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = AbaMagenta, modifier = Modifier.size(26.dp))
                            Column {
                                Text("Notificaciones personalizadas", style = MaterialTheme.typography.titleSmall.copy(color = AbaNavy))
                                Text("Alertas locales en tiempo real de red y soporte", style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary))
                            }
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasNotificationPermission(context)) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onToggleNotifications(enable)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = AbaMagenta),
                            modifier = Modifier.testTag("switch_notifications")
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasNotificationPermission(context)) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSendTestAlert()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Enviar alerta de prueba")
                    }
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("sign_out_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AbaDanger)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cerrar sesión")
            }
        }
    }

    if (showPasscodeDialog) {
        var pass1 by remember { mutableStateOf("") }
        var pass2 by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasscodeDialog = false },
            title = { Text(if (hasAppPasscode) "Cambiar clave de acceso" else "Crear clave de acceso") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Establece una clave local de al menos 4 caracteres para reforzar el acceso en este dispositivo.",
                        style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary)
                    )
                    OutlinedTextField(
                        value = pass1,
                        onValueChange = { pass1 = it },
                        label = { Text("Nueva clave") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = pass2,
                        onValueChange = { pass2 = it },
                        label = { Text("Confirmar clave") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    if (hasAppPasscode) {
                        TextButton(
                            onClick = {
                                onClearAppPasscode()
                                showPasscodeDialog = false
                                onInfoMessage("Clave local eliminada.")
                            }
                        ) { Text("Eliminar clave actual", color = AbaDanger) }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            pass1.length < 4 -> onInfoMessage("La clave debe tener al menos 4 caracteres.")
                            pass1 != pass2 -> onInfoMessage("Las claves no coinciden.")
                            else -> {
                                onSetAppPasscode(pass1)
                                showPasscodeDialog = false
                                onInfoMessage("Clave de acceso guardada de forma segura.")
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt)
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showPasscodeDialog = false }) { Text("Cancelar") }
            }
        )
    }
}
