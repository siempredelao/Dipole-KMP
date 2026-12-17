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

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.Density
import gc.david.dipole.sound.GameSound
import gc.david.dipole.sound.ToneSynth
import java.io.ByteArrayInputStream
import java.io.File
import java.io.OutputStream
import java.util.Locale
import javax.sound.sampled.AudioFileFormat
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo

/**
 * Records the gameplay video for the stores, frame by frame, from the real game played by
 * [playScript], with the game's own sounds. Run it with `./gradlew :composeApp:gameplayVideo`; it
 * needs `ffmpeg`. The videos land in `composeApp/build/gameplay-video/`, each with its first frame as
 * a picture, to use as its thumbnail.
 *
 * Arguments: the folder to write to, the app's icon and, to record only one language, its code in [videoTexts].
 */
fun main(args: Array<String>) {
    val outDir = File(args[0]).apply { mkdirs() }
    val icon = Image.makeFromEncoded(File(args[1]).readBytes()).toComposeImageBitmap()
    val languages = args.getOrNull(2)?.let { mapOf(it to videoTexts.getValue(it)) } ?: videoTexts

    for ((language, texts) in languages) {
        // Compose resources pick the strings for the default locale.
        Locale.setDefault(Locale.forLanguageTag(language))
        for (format in Format.entries) {
            makeVideo(outDir, "dipole-$language-${format.name.lowercase()}", format, Stage(format, icon), texts)
        }
    }
}

/** Writes the video and its thumbnail to [outDir], both called [name]. */
private fun makeVideo(outDir: File, name: String, format: Format, stage: Stage, texts: VideoTexts) {
    val video = outDir.resolve("$name.mp4")
    val silent = File.createTempFile("dipole", ".mp4")
    val audio = File.createTempFile("dipole", ".wav")
    val (sounds, seconds) = ffmpeg(
        "-f", "rawvideo", "-pixel_format", "bgra", "-video_size", "${format.width}x${format.height}",
        "-framerate", "$FPS", "-i", "-",
        "-c:v", "libx264", "-preset", "slow", "-crf", "16", "-pix_fmt", "yuv420p", silent.path,
    ) { record(format, stage, texts, thumbnail = outDir.resolve("$name.png"), it) }
    writeSounds(audio, sounds, seconds)
    ffmpeg(
        "-i", silent.path, "-i", audio.path,
        "-c:v", "copy", "-c:a", "aac", "-b:a", "192k", "-movflags", "+faststart", video.path,
    ) {}
    silent.delete()
    audio.delete()
    println("${video.absolutePath} (${"%.1f".format(seconds)} s)")
}

/**
 * Plays the script, sending each frame's pixels to [out] and saving the first one as [thumbnail].
 * Returns the sounds, with their times in milliseconds, and the length in seconds.
 *
 * The app runs on a simulated clock, which slows down during the moves. The captions around it don't.
 */
@OptIn(ExperimentalCoroutinesApi::class)
private fun record(
    format: Format,
    stage: Stage,
    texts: VideoTexts,
    thumbnail: File,
    out: OutputStream,
): Pair<List<Pair<Long, GameSound>>, Double> {
    val dispatcher = StandardTestDispatcher()
    val clock = dispatcher.scheduler
    // The ViewModels run on the main dispatcher.
    Dispatchers.setMain(dispatcher)
    val scope = CoroutineScope(dispatcher + SupervisorJob())
    // Drawn as big as the close-up needs it.
    val phone = Phone(
        (format.phoneWidth * format.closeUp).toInt(),
        (format.phoneHeight * format.closeUp).toInt(),
        dispatcher,
        scope,
    )
    val scene = ImageComposeScene(format.width, format.height, Density(1f), coroutineContext = dispatcher) { stage.Content() }
    val pixels = Bitmap().apply {
        allocPixels(ImageInfo(format.width, format.height, ColorType.BGRA_8888, ColorAlphaType.PREMUL))
    }
    try {
        val script = scope.async { playScript(phone, stage, texts) }
        var appNanos = 0L
        var frame = 0L
        // The app's time in each frame recorded, to know when its sounds are heard in the video.
        val recorded = mutableListOf<Long>()
        while (!script.isCompleted) {
            clock.advanceTimeBy(appNanos / 1_000_000 - clock.currentTime)
            clock.runCurrent()

            stage.screen = phone.render(appNanos)
            stage.tap = phone.lastTap?.let { tap ->
                val age = (clock.currentTime - tap.millis) / TAP_SHOWN_MILLIS
                if (age <= 1) tap.position to age else null
            }
            val image = scene.render(frame * FRAME_NANOS)
            if (stage.recording) {
                if (recorded.isEmpty()) thumbnail.writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
                image.readPixels(pixels)
                out.write(pixels.readPixels()!!)
                recorded += clock.currentTime
            }
            appNanos += (FRAME_NANOS * phone.speed).toLong()
            frame++
        }
        // Throws if something in the script went wrong.
        script.getCompleted()
        val sounds = phone.sounds.map { (millis, sound) -> recorded.indexOfFirst { it >= millis } * 1_000L / FPS to sound }
        return sounds to recorded.size.toDouble() / FPS
    } finally {
        scope.cancel()
        scene.close()
        phone.close()
        Dispatchers.resetMain()
    }
}

/** Writes a sound track of [seconds] to [file], with each of the [sounds] at its time in milliseconds. */
private fun writeSounds(file: File, sounds: List<Pair<Long, GameSound>>, seconds: Double) {
    val track = IntArray((seconds * ToneSynth.SAMPLE_RATE).toInt())
    for ((millis, sound) in sounds) {
        val start = (millis * ToneSynth.SAMPLE_RATE / 1_000).toInt()
        ToneSynth.samples(sound).forEachIndexed { i, sample -> if (start + i < track.size) track[start + i] += sample.toInt() }
    }
    val bytes = ByteArray(track.size * 2)
    track.forEachIndexed { i, sum ->
        val sample = sum.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
        bytes[i * 2] = sample.toByte()
        bytes[i * 2 + 1] = (sample shr 8).toByte()
    }
    val format = AudioFormat(ToneSynth.SAMPLE_RATE.toFloat(), 16, 1, true, false)
    AudioSystem.write(AudioInputStream(ByteArrayInputStream(bytes), format, track.size.toLong()), AudioFileFormat.Type.WAVE, file)
}

/** Runs `ffmpeg` with [arguments], overwriting its output, while [input] writes to it. */
private fun <T> ffmpeg(vararg arguments: String, input: (OutputStream) -> T): T {
    val process = ProcessBuilder("ffmpeg", "-y", "-loglevel", "error", *arguments)
        .redirectError(ProcessBuilder.Redirect.INHERIT)
        .redirectOutput(ProcessBuilder.Redirect.INHERIT)
        .start()
    val result = process.outputStream.buffered().use(input)
    check(process.waitFor() == 0) { "ffmpeg failed" }
    return result
}

private const val FPS = 60
private const val FRAME_NANOS = 1_000_000_000L / FPS
private const val TAP_SHOWN_MILLIS = 450f
