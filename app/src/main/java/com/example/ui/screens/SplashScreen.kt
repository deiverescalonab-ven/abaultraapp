package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AbaCobalt
import com.example.ui.theme.AbaCyanGlow
import com.example.ui.theme.AbaNavy
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    // Frame-0 starts completely static so SurfaceSyncGroup commits instantly.
    val outerAngle = remember { Animatable(0f) }
    val innerAngle = remember { Animatable(360f) }
    val progress = remember { Animatable(0f) }
    val pulse = remember { Animatable(0.85f) }

    LaunchedEffect(Unit) {
        // Ensure at least two frames commit to WindowManager before starting animation.
        withFrameNanos { }
        withFrameNanos { }
        delay(160L)
        coroutineScope {
            launch {
                outerAngle.animateTo(
                    targetValue = 160f,
                    animationSpec = tween(durationMillis = 1450, easing = LinearEasing)
                )
            }
            launch {
                innerAngle.animateTo(
                    targetValue = 150f,
                    animationSpec = tween(durationMillis = 1450, easing = LinearEasing)
                )
            }
            launch {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1380, easing = FastOutSlowInEasing)
                )
            }
            launch {
                pulse.animateTo(
                    targetValue = 0.45f,
                    animationSpec = tween(durationMillis = 690, easing = FastOutSlowInEasing)
                )
                pulse.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 690, easing = FastOutSlowInEasing)
                )
            }
        }
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbaCobalt)
            .testTag("splash_screen")
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_splash_aba),
            contentDescription = stringResource(R.string.cd_aba_logo),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Single draw-phase-only Canvas (no per-frame recomposition or extra hardware layers).
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension * 0.423f
            val innerRadius = size.minDimension * 0.343f

            rotate(degrees = outerAngle.value, pivot = center) {
                drawArc(
                    color = AbaCyanGlow.copy(alpha = 0.85f),
                    startAngle = 200f,
                    sweepAngle = 78f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                    size = Size(outerRadius * 2f, outerRadius * 2f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.45f),
                    startAngle = 35f,
                    sweepAngle = 48f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                    size = Size(outerRadius * 2f, outerRadius * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            rotate(degrees = innerAngle.value, pivot = center) {
                drawArc(
                    color = AbaCyanGlow.copy(alpha = 0.72f),
                    startAngle = 20f,
                    sweepAngle = 92f,
                    useCenter = false,
                    topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                    size = Size(innerRadius * 2f, innerRadius * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 36.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = AbaNavy.copy(alpha = 0.68f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .graphicsLayer { alpha = pulse.value }
                            .clip(CircleShape)
                            .background(AbaCyanGlow)
                    )
                    Text(
                        text = stringResource(R.string.splash_status_sync),
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { progress.value },
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = AbaCyanGlow,
                trackColor = Color.White.copy(alpha = 0.25f)
            )
        }
    }
}
