package com.example.app11.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipPath

/**
 * In-app splash overlay matching the active theme background: renders the white
 * four-petal cross (same geometry as the launcher icon) and fills it smoothly
 * from center to edges in the theme primary accent (#82CFFF on Default).
 * No rotation, no tagline, no progress bar.
 */
@Composable
fun SplashScreen(
    modifier: Modifier = Modifier,
    onFillComplete: () -> Unit = {}
) {
    val fillProgress = remember { Animatable(0f) }
    val fillColor = MaterialTheme.colorScheme.primary

    LaunchedEffect(Unit) {
        fillProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing)
        )
        onFillComplete()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(BrandStarSizes.Splash)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val starPath = buildBrandStarPath(center, size.minDimension)
            // White base cross matching the launcher icon
            drawPath(starPath, Color.White)
            // Center-outward radial fill in theme primary (#82CFFF on Default)
            val maxR = size.minDimension * 0.55f
            val r = maxR * fillProgress.value
            if (r > 0f) {
                clipPath(starPath) {
                    drawCircle(
                        color = fillColor,
                        radius = r,
                        center = center
                    )
                }
            }
        }
    }
}
