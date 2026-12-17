/*
 * Copyright (c) 2026 David Aguiar Gonzalez
 *
 * Dipole, the game and its rules, was designed by Mark Steere
 * (Copyright (c) May 2007 by Mark Steere, https://www.marksteeregames.com).
 * This code, an implementation of the game, was developed by David Aguiar Gonzalez.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package gc.david.dipole.video

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** What the video says next to the phone; [withName] puts the icon and the game's name above it. */
internal data class Caption(val text: String, val withName: Boolean = false)

/** The shapes of the video: wide for Google Play and YouTube, tall for social media. */
internal enum class Format(
    val width: Int,
    val height: Int,
    val phoneWidth: Int,
    val phoneHeight: Int,
    /** How much bigger the phone is in a close-up, and the point of it that stays in place. */
    val closeUp: Float,
    val closeUpFrom: TransformOrigin,
) {
    Landscape(1920, 1080, phoneWidth = 578, phoneHeight = 1028, closeUp = 1.5f, closeUpFrom = TransformOrigin(0.6f, 0.55f)),
    Portrait(1080, 1920, phoneWidth = 862, phoneHeight = 1534, closeUp = 1.2f, closeUpFrom = TransformOrigin(0.5f, 0f)),
}

/** Everything around the phone: the background, the captions, the taps and the closing card. One dp is one pixel. */
internal class Stage(private val format: Format, private val icon: ImageBitmap) {

    var caption by mutableStateOf(Caption(""))

    /** The closing line. Once set, it covers the rest. */
    var ending by mutableStateOf<String?>(null)

    /** Brings the phone closer, filling the height of the video with the board. */
    var closeUp by mutableStateOf(false)

    /** Nothing is recorded until this is true. */
    var recording = false

    var screen by mutableStateOf<ImageBitmap?>(null)

    /** The tap to draw on the screen, if any, as fractions of it, and how far it has faded from 0 to 1. */
    var tap by mutableStateOf<Pair<Offset, Float>?>(null)

    @Composable
    fun Content() {
        Box(Modifier.fillMaxSize().background(Background)) {
            Checkerboard()
            when (format) {
                Format.Landscape -> Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).padding(start = 60.dp), contentAlignment = Alignment.Center) { Captions() }
                    Box(Modifier.padding(end = 150.dp)) { Screen() }
                }
                Format.Portrait -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Captions() }
                    Box(Modifier.padding(bottom = 40.dp)) { Screen() }
                }
            }
            AnimatedVisibility(ending != null, enter = fadeIn(tween(400))) { Ending() }
        }
    }

    @Composable
    private fun Captions() {
        AnimatedContent(
            caption,
            transitionSpec = { fadeIn(tween(300, delayMillis = 150)) togetherWith fadeOut(tween(150)) },
            contentAlignment = Alignment.Center,
        ) { shown ->
            if (format == Format.Landscape) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(28.dp)) {
                    if (shown.withName) {
                        Icon(220)
                        Words("Dipole", 130, FontWeight.Bold)
                    }
                    Words(shown.text, if (shown.withName) 56 else 84)
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(36.dp)) {
                    if (shown.withName) Icon(200)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (shown.withName) Words("Dipole", 100, FontWeight.Bold)
                        Words(shown.text, if (shown.withName) 44 else 68)
                    }
                }
            }
        }
    }

    @Composable
    private fun Screen() {
        val shape = RoundedCornerShape(36.dp)
        val scale by animateFloatAsState(if (closeUp) format.closeUp else 1f, tween(900, easing = FastOutSlowInEasing))
        Box(
            Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = format.closeUpFrom
                }
                .size(format.phoneWidth.dp, format.phoneHeight.dp)
                .clip(shape)
                .border(4.dp, Frame, shape),
        ) {
            screen?.let { Image(it, contentDescription = null, Modifier.fillMaxSize().clip(shape), filterQuality = FilterQuality.Medium) }
            tap?.let { (position, age) ->
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset(position.x * size.width, position.y * size.height)
                    val radius = size.width * (0.035f + 0.03f * age)
                    drawCircle(Color.Black, radius * 1.12f, center, alpha = 0.35f * (1 - age))
                    drawCircle(Color.White, radius, center, alpha = 0.75f * (1 - age))
                }
            }
        }
    }

    @Composable
    private fun Ending() {
        Box(Modifier.fillMaxSize().background(Background), contentAlignment = Alignment.Center) {
            Checkerboard()
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(32.dp)) {
                Icon(340)
                Words("Dipole", 150, FontWeight.Bold)
                Words(ending.orEmpty(), 60)
            }
        }
    }

    @Composable
    private fun Icon(size: Int) = Image(icon, contentDescription = null, Modifier.size(size.dp).clip(RoundedCornerShape((size / 5).dp)))

    @Composable
    private fun Words(text: String, size: Int, weight: FontWeight = FontWeight.Medium) = Text(
        text,
        color = Ink,
        fontSize = size.sp,
        lineHeight = (size * 1.2f).sp,
        fontWeight = weight,
        textAlign = TextAlign.Center,
    )

    /** A faint board behind everything. */
    @Composable
    private fun Checkerboard() = Canvas(Modifier.fillMaxSize()) {
        val cell = 120f
        for (row in 0..(size.height / cell).toInt()) {
            for (col in 0..(size.width / cell).toInt()) {
                if ((row + col) % 2 == 0) drawRect(Color.White, Offset(col * cell, row * cell), Size(cell, cell), alpha = 0.025f)
            }
        }
    }

    private companion object {

        val Background = Color(0xFF3A2618)
        val Frame = Color(0xFF1E130B)
        val Ink = Color(0xFFF6F1E7)
    }
}
