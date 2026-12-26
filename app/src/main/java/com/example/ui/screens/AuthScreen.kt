package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaCobaltBright
import com.example.ui.theme.AbaCyanGlow
import com.example.ui.theme.AbaIceBg
import com.example.ui.theme.AbaMagenta
import com.example.ui.theme.AbaNavy
import com.example.ui.theme.AbaNavyButton
import com.example.ui.theme.AbaRoyalDeep
import com.example.ui.theme.AbaTextSecondary
import com.example.util.BiometricHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    isBiometricLockMode: Boolean,
    lastUserName: String,
    lastUserEmail: String,
    onAuthSuccess: () -> Unit,
    onBiometricUnlocked: () -> Unit,
    onSwitchAccount: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showHelpSheet by remember { mutableStateOf(false) }

    // Silent Google auto-sign-in only when completely signed out (not when locked by biometrics)
    LaunchedEffect(isBiometricLockMode) {
        if (!isBiometricLockMode) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    fun triggerBiometric() {
        errorMessage = null
        infoMessage = null
        if (!isBiometricLockMode) {
            infoMessage = "Primero inicia sesión con Google para vincular tu huella biométrica a tu cuenta."
            return
        }
        if (!BiometricHelper.isBiometricAvailable(context)) {
            errorMessage = "Este dispositivo no tiene huella digital o bloqueo biométrico configurado."
            return
        }
        BiometricHelper.authenticate(
            context = context,
            title = "Desbloquear aba ultra",
            subtitle = if (lastUserEmail.isNotBlank()) "Sesión: $lastUserEmail" else "Usa tu huella o biometría",
            onSuccess = onBiometricUnlocked,
            onError = { err -> errorMessage = err }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFF6F9FF), AbaIceBg, Color(0xFFEAF1FD))
                )
            )
            .testTag("auth_screen")
    ) {
        // Subtle atmospheric corner bubbles matching reference login layout
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color(0xFFE4EEFC),
                radius = size.minDimension * 0.32f,
                center = Offset(size.width * 0.04f, size.height * 0.06f)
            )
            drawCircle(
                color = Color(0xFFE2ECFC),
                radius = size.minDimension * 0.28f,
                center = Offset(size.width * 1.06f, size.height * 0.30f)
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Form Section
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(22.dp))

                // Glowing circular aba ultra 100% fibra emblem
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        AbaCobaltBright.copy(alpha = 0.45f),
                                        AbaCyanGlow.copy(alpha = 0.14f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Image(
                        painter = painterResource(id = R.drawable.aba_emblem_badge),
                        contentDescription = stringResource(R.string.cd_aba_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(100.dp)
                            .shadow(16.dp, CircleShape, ambientColor = AbaCobalt, spotColor = AbaCobalt)
                            .clip(CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = if (isBiometricLockMode && lastUserName.isNotBlank()) {
                        "¡Hola, ${lastUserName.substringBefore(" ")}!"
                    } else {
                        stringResource(R.string.login_title)
                    },
                    style = MaterialTheme.typography.headlineLarge.copy(
                        color = AbaNavy,
                        fontSize = 30.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (isBiometricLockMode) {
                        "Sesión protegida por biometría.\nUsa tu huella para acceder al control de fibra."
                    } else {
                        stringResource(R.string.login_subtitle)
                    },
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = AbaTextSecondary,
                        lineHeight = 22.sp
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 360.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Clean security/role info strip matching input-card visual weight
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.92f),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFEAF1FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isBiometricLockMode) Icons.Rounded.VerifiedUser else Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = AbaCobalt,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBiometricLockMode) {
                                    lastUserEmail.ifBlank { "Cuenta verificada" }
                                } else {
                                    "Firebase Sync + Roles"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(color = AbaNavy)
                            )
                            Text(
                                text = if (isBiometricLockMode) {
                                    "Autenticación biométrica activa"
                                } else {
                                    "Acceso seguro con Google y huella digital"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(color = AbaTextSecondary)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = AbaMagenta.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "4 Áreas",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = AbaMagenta,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFEE2E2),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFB91C1C)),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (infoMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFE0F2FE),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)
                    ) {
                        Text(
                            text = infoMessage!!,
                            style = MaterialTheme.typography.bodySmall.copy(color = AbaRoyalDeep),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Primary Deep Navy Pill Button (exact style from inicio_sesion001_esp reference!)
                Button(
                    onClick = {
                        if (isBiometricLockMode) {
                            triggerBiometric()
                        } else {
                            errorMessage = null
                            infoMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        }
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AbaNavyButton,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 310.dp)
                        .height(56.dp)
                        .testTag("google_signin_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        if (!isBiometricLockMode) {
                            GoogleBadgeIcon()
                            Spacer(modifier = Modifier.width(10.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isBiometricLockMode) "Desbloquear con huella" else stringResource(R.string.login_google_cta),
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { showHelpSheet = true },
                        modifier = Modifier.testTag("login_help_button")
                    ) {
                        Text(
                            text = stringResource(R.string.login_need_help),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = AbaNavy,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                    if (isBiometricLockMode) {
                        Text("·", color = AbaTextSecondary)
                        TextButton(
                            onClick = onSwitchAccount,
                            modifier = Modifier.testTag("switch_account_button")
                        ) {
                            Text(
                                text = "Cambiar cuenta",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = AbaCobalt,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            // Bottom Curved Royal Blue Wave Panel with Robot Mascot & Fingerprint Action
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(258.dp)
            ) {
                val panelW = maxWidth
                val panelH = maxHeight

                // Layered Bezier wave matching inicio_sesion001_esp reference!
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Soft upper translucent accent wave
                    val accentWave = Path().apply {
                        moveTo(0f, h * 0.14f)
                        cubicTo(w * 0.24f, h * 0.02f, w * 0.38f, h * 0.44f, w * 0.62f, h * 0.28f)
                        cubicTo(w * 0.80f, h * 0.16f, w * 0.92f, h * 0.28f, w, h * 0.40f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(
                        path = accentWave,
                        color = Color(0xFF4783F8).copy(alpha = 0.55f)
                    )

                    // Main deep cobalt wave
                    val mainWave = Path().apply {
                        moveTo(0f, h * 0.18f)
                        cubicTo(w * 0.22f, h * 0.10f, w * 0.38f, h * 0.52f, w * 0.63f, h * 0.34f)
                        cubicTo(w * 0.80f, h * 0.22f, w * 0.93f, h * 0.34f, w, h * 0.46f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(
                        path = mainWave,
                        brush = Brush.verticalGradient(
                            colors = listOf(AbaCobaltBright, AbaCobalt, AbaRoyalDeep),
                            startY = h * 0.15f,
                            endY = h
                        )
                    )

                    // Subtle bottom right glow circle
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = w * 0.28f,
                        center = Offset(w * 0.88f, h * 0.92f)
                    )
                }

                // Friendly aba tv GO> robot mascot rising from left side of wave
                Image(
                    painter = painterResource(id = R.drawable.aba_mascot),
                    contentDescription = stringResource(R.string.cd_robot_mascot),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomStart,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .height(panelH * 1.12f)
                        .offset(x = (-6).dp, y = 4.dp)
                )

                // Interactive Fingerprint Action on right side of wave
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .fillMaxHeight(0.68f)
                        .width(panelW * 0.54f)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(end = 20.dp, bottom = 14.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = Color.White.copy(alpha = 0.35f)),
                            onClick = { triggerBiometric() }
                        )
                        .testTag("biometric_login_button"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = stringResource(R.string.cd_biometric_button),
                            tint = Color.White,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.login_biometric_cta),
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    if (showHelpSheet) {
        ModalBottomSheet(
            onDismissRequest = { showHelpSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Acceso y seguridad aba ultra",
                    style = MaterialTheme.typography.headlineMedium.copy(color = AbaNavy)
                )
                HelpRow(
                    icon = Icons.Rounded.Security,
                    title = "Inicio con Google",
                    desc = "Autenticación segura administrada por Firebase Auth y Google Play Services."
                )
                HelpRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = "Huella digital y biometría",
                    desc = "Una vez dentro, activa el bloqueo biométrico desde tu Perfil para ingresar con huella o rostro."
                )
                HelpRow(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "Roles y 4 Áreas operativas",
                    desc = "Cada técnico visualiza sus centrales, nodos, FATs y clientes sincronizados en tiempo real."
                )
                Button(
                    onClick = { showHelpSheet = false },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AbaCobalt)
                ) {
                    Text("Entendido")
                }
            }
        }
    }
}

@Composable
private fun GoogleBadgeIcon() {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "G",
            style = MaterialTheme.typography.labelLarge.copy(
                color = AbaCobalt,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            )
        )
    }
}

@Composable
private fun HelpRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFEAF1FF)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = AbaCobalt, modifier = Modifier.size(22.dp))
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(color = AbaNavy))
            Text(desc, style = MaterialTheme.typography.bodyMedium.copy(color = AbaTextSecondary))
        }
    }
}
