package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.GlassWhiteMid
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PhoenixBrandRed
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Displays the exact uploaded PHOENIX mascot without altering its expression, colors, or proportions.
 */
@Composable
fun PhoenixMascotBadge(
    size: Dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = (size.value * 0.28f).dp,
    borderColor: Color = Color.White.copy(alpha = 0.26f),
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(PhoenixBrandRed)
            .border(width = 1.dp, color = borderColor, shape = shape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_phoenix_mascot),
            contentDescription = "PHOENIX mascot",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * Full-screen launch splash featuring the exact mascot centered on its original bright red background,
 * with bold white PHOENIX typography directly below.
 */
@Composable
fun PhoenixSplashScreen(
    modifier: Modifier = Modifier,
) {
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entrance.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PhoenixBrandRed)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("phoenix_splash_screen"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .alpha(entrance.value)
                .scale(0.92f + 0.08f * entrance.value),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_phoenix_mascot),
                contentDescription = "PHOENIX mascot",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(216.dp)
                    .clip(RoundedCornerShape(36.dp)),
            )
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "PHOENIX",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 40.sp,
                letterSpacing = 6.sp,
                color = Color.White,
            )
        }
    }
}

/**
 * Branded in-app loading card displayed while scanning the local MediaStore library on initial launch.
 */
@Composable
fun PhoenixLoadingCard(
    statusText: String = "Scanning your local music library…",
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("phoenix_loading_screen"),
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PhoenixMascotBadge(
                size = 96.dp,
                cornerRadius = 24.dp,
                borderColor = GlassWhiteMid,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "PHOENIX",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                letterSpacing = 3.sp,
                color = InkPrimary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
            )
            Spacer(modifier = Modifier.height(20.dp))
            LinearProgressIndicator(
                color = PhoenixBrandRed,
                trackColor = GlassWhiteMid,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(4.dp),
            )
        }
    }
}
