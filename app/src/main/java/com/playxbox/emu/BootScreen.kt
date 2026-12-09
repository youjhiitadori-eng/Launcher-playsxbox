package com.playxbox.emu

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.MotionEvent
import android.widget.VideoView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** true = boot screen only on the very first launch after install, false = every app start. */
const val BOOT_ONLY_FIRST_RUN = false

private val Green = Color(0xFF2FD05B)

@Composable
private fun BootFallback(onDone: () -> Unit) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.7f) }
    val progress = remember { Animatable(0f) }
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ring"
    )
    val done by rememberUpdatedState(onDone)

    LaunchedEffect(Unit) {
        launch { logoAlpha.animateTo(1f, tween(700)) }
        launch { logoScale.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
        progress.animateTo(1f, tween(2400, easing = LinearEasing))
        delay(250)
        done()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF070A10))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { done() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            Modifier.size(230.dp).graphicsLayer {
                scaleX = pulse; scaleY = pulse; alpha = logoAlpha.value * 0.8f
            }
        ) {
            drawCircle(color = Green.copy(alpha = 0.3f), style = Stroke(width = 4.dp.toPx()))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.ic_logo),
                contentDescription = "PlaysXbox",
                modifier = Modifier.size(150.dp).graphicsLayer {
                    scaleX = logoScale.value; scaleY = logoScale.value; alpha = logoAlpha.value
                }
            )
            Spacer(Modifier.height(8.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Color.White)) { append("Plays") }
                    withStyle(SpanStyle(color = Green)) { append("Xbox") }
                },
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.graphicsLayer { alpha = logoAlpha.value }
            )
            Text(
                "PS2  ·  PS3  ·  XBOX 360",
                fontSize = 13.sp,
                letterSpacing = 3.sp,
                color = Color(0xFF8FA0BA),
                modifier = Modifier.graphicsLayer { alpha = logoAlpha.value }
            )
            Spacer(Modifier.height(20.dp))
            LinearProgressIndicator(
                progress = { progress.value },
                modifier = Modifier.width(200.dp),
                color = Green,
                trackColor = Color.White.copy(alpha = 0.12f)
            )
        }
    }
}

/** Boot intro: plays res/raw/boot_intro.mp4 ("Welcome to PlaysXbox"). Tap to skip. */
@Composable
fun BootScreen(onDone: () -> Unit) {
    val ctx = LocalContext.current
    // The boot intro is landscape: lock to landscape while it plays, then restore.
    DisposableEffect(Unit) {
        val activity = ctx.findActivity()
        val previous = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose { activity?.requestedOrientation = previous }
    }
    var useFallback by remember { mutableStateOf(false) }
    if (useFallback) BootFallback(onDone) else BootVideo(onDone) { useFallback = true }
}

@Composable
private fun BootVideo(onDone: () -> Unit, onError: () -> Unit) {
    val ctx = LocalContext.current
    val done by rememberUpdatedState(onDone)
    val failed by rememberUpdatedState(onError)
    val finished = remember { booleanArrayOf(false) }
    val videoView = remember { VideoView(ctx) }

    DisposableEffect(Unit) { onDispose { videoView.stopPlayback() } }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF070A10))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                if (!finished[0]) { finished[0] = true; done() }
            },
        contentAlignment = Alignment.Center
    ) {
        AndroidView(factory = {
            videoView.apply {
                setVideoURI(Uri.parse("android.resource://${ctx.packageName}/${R.raw.boot_intro}"))
                setOnCompletionListener {
                    if (!finished[0]) { finished[0] = true; done() }
                }
                setOnErrorListener { _, _, _ ->
                    if (!finished[0]) { finished[0] = true; failed() }
                    true
                }
                setOnTouchListener { _, e ->
                    if (e.action == MotionEvent.ACTION_UP && !finished[0]) { finished[0] = true; done() }
                    true
                }
                start()
            }
        })
    }
}

private fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}
