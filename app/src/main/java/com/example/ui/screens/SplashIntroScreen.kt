package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.KarobarBrandLockup
import com.example.ui.theme.BanknoteCrimson
import com.example.ui.theme.BanknoteDeepMaroon
import com.example.ui.theme.DevanagariFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Screen 1 — Nepali Rs. 1,000 Note Inspired Animated Splash Intro (~2.25 seconds total).
 * All motion, scaling, and opacity transitions execute strictly in the draw/graphicsLayer phase
 * with cached radial cloud brushes so every frame renders smoothly with zero layout thrash.
 */
@Composable
fun SplashIntroScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderAlpha = remember { Animatable(0f) }
    val borderOffsetY = remember { Animatable(-24f) }

    val brandAlpha = remember { Animatable(0f) }
    val brandScale = remember { Animatable(0.92f) }
    val dividerProgress = remember { Animatable(0f) }

    val mountainAlpha = remember { Animatable(0f) }
    val mountainOffsetY = remember { Animatable(85f) }
    val mountainScale = remember { Animatable(1.07f) }

    val cloudAlpha = remember { Animatable(0f) }
    val backCloudDriftX = remember { Animatable(-65f) }
    val frontCloudDriftX = remember { Animatable(55f) }

    val backgroundBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                BanknoteCrimson,
                BanknoteCrimson,
                BanknoteDeepMaroon.copy(alpha = 0.94f),
            ),
        )
    }

    LaunchedEffect(Unit) {
        // Phase 1 (0ms -> 1650ms): Reveal border, brand mark, rising Everest & drifting clouds
        launch {
            borderAlpha.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        }
        launch {
            borderOffsetY.animateTo(0f, tween(700, easing = FastOutSlowInEasing))
        }
        launch {
            delay(120)
            brandAlpha.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        }
        launch {
            delay(120)
            brandScale.animateTo(1f, tween(750, easing = FastOutSlowInEasing))
        }
        launch {
            delay(280)
            dividerProgress.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
        }
        launch {
            mountainAlpha.animateTo(1f, tween(750, easing = FastOutSlowInEasing))
        }
        launch {
            mountainOffsetY.animateTo(0f, tween(1500, easing = FastOutSlowInEasing))
        }
        launch {
            mountainScale.animateTo(1f, tween(1600, easing = FastOutSlowInEasing))
        }
        launch {
            cloudAlpha.animateTo(0.95f, tween(700, easing = FastOutSlowInEasing))
        }
        launch {
            backCloudDriftX.animateTo(95f, tween(2250, easing = LinearEasing))
        }
        launch {
            frontCloudDriftX.animateTo(-105f, tween(2250, easing = LinearEasing))
        }

        // Hold & let mountains and clouds breathe until ~1.65s
        delay(1650)

        // Phase 2: Mountains & Clouds dissolve out cleanly; root AnimatedContent handles the single screen crossfade
        val mountainFadeJob = launch {
            mountainAlpha.animateTo(0f, tween(520, easing = FastOutLinearInEasing))
        }
        val mountainDropJob = launch {
            mountainOffsetY.animateTo(36f, tween(520, easing = FastOutLinearInEasing))
        }
        val cloudFadeJob = launch {
            cloudAlpha.animateTo(0f, tween(480, easing = FastOutLinearInEasing))
        }

        mountainFadeJob.join()
        mountainDropJob.join()
        cloudFadeJob.join()

        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("splash_intro_screen")
            .background(brush = backgroundBrush),
    ) {
        // Top ornate Nepali banknote filigree border
        Image(
            painter = painterResource(id = R.drawable.img_splash_border),
            contentDescription = stringResource(R.string.cd_splash_border),
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    translationY = borderOffsetY.value
                    alpha = borderAlpha.value
                },
        )

        // Center Brand Mark: KAROबार + horizontal rule + आजको हिसाब, भोलिको बचत ।
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-42).dp)
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    val s = brandScale.value
                    scaleX = s
                    scaleY = s
                    alpha = brandAlpha.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KarobarBrandLockup(
                color = Color.White,
                karoSize = 56.sp,
                barSize = 24.sp,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .width(240.dp)
                    .height(1.6.dp)
                    .graphicsLayer {
                        scaleX = dividerProgress.value
                    }
                    .background(Color.White.copy(alpha = 0.9f)),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.splash_tagline_nepali),
                color = Color.White,
                fontFamily = DevanagariFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                textAlign = TextAlign.Center,
                letterSpacing = 0.3.sp,
            )
        }

        // Back-layer drifting Himalayan cloud banks with drawWithCache cached brushes
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .align(Alignment.BottomCenter)
                .graphicsLayer { alpha = cloudAlpha.value }
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val r1 = w * 0.28f
                    val r2 = w * 0.30f
                    val r3 = w * 0.34f
                    val b1 = createCloudBrush(r1, 0.48f)
                    val b2 = createCloudBrush(r2, 0.44f)
                    val b3 = createCloudBrush(r3, 0.25f)
                    onDrawBehind {
                        val drift = backCloudDriftX.value.dp.toPx()
                        translate(left = w * 0.18f + drift, top = h * 0.42f) {
                            drawCircle(brush = b1, radius = r1, center = Offset.Zero)
                        }
                        translate(left = w * 0.84f + drift * 0.8f, top = h * 0.38f) {
                            drawCircle(brush = b2, radius = r2, center = Offset.Zero)
                        }
                        translate(left = w * 0.52f + drift * 0.55f, top = h * 0.50f) {
                            drawCircle(brush = b3, radius = r3, center = Offset.Zero)
                        }
                    }
                },
        )

        // Engraved Mount Everest peak rising and fading out
        Image(
            painter = painterResource(id = R.drawable.img_splash_mountain),
            contentDescription = stringResource(R.string.cd_splash_mountain),
            contentScale = ContentScale.FillWidth,
            alignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .graphicsLayer {
                    translationY = mountainOffsetY.value
                    val s = mountainScale.value
                    scaleX = s
                    scaleY = s
                    alpha = mountainAlpha.value
                },
        )

        // Foreground drifting wispy mist hugging the mountain base with cached brushes
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .align(Alignment.BottomCenter)
                .graphicsLayer { alpha = cloudAlpha.value }
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val r1 = w * 0.34f
                    val r2 = w * 0.32f
                    val r3 = w * 0.40f
                    val b1 = createCloudBrush(r1, 0.58f)
                    val b2 = createCloudBrush(r2, 0.52f)
                    val b3 = createCloudBrush(r3, 0.40f)
                    onDrawBehind {
                        val drift = frontCloudDriftX.value.dp.toPx()
                        translate(left = w * 0.22f + drift, top = h * 0.78f) {
                            drawCircle(brush = b1, radius = r1, center = Offset.Zero)
                        }
                        translate(left = w * 0.76f + drift * 1.15f, top = h * 0.68f) {
                            drawCircle(brush = b2, radius = r2, center = Offset.Zero)
                        }
                        translate(left = w * 0.50f + drift * 0.7f, top = h * 0.92f) {
                            drawCircle(brush = b3, radius = r3, center = Offset.Zero)
                        }
                    }
                },
        )
    }
}

private fun createCloudBrush(radius: Float, alpha: Float): Brush {
    return Brush.radialGradient(
        colors = listOf(
            Color.White.copy(alpha = alpha),
            Color.White.copy(alpha = alpha * 0.45f),
            Color.Transparent,
        ),
        center = Offset.Zero,
        radius = radius.coerceAtLeast(1f),
    )
}
