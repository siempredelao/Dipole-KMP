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

import gc.david.dipole.appearance.BoardTheme
import gc.david.dipole.appearance.CheckerStyle
import gc.david.dipole.feature.settings.SettingsAction
import gc.david.dipole.game.Difficulty
import gc.david.dipole.game.GameMode
import gc.david.dipole.game.GameSession
import gc.david.dipole.game.GameSessions
import gc.david.dipole.game.GameState
import gc.david.dipole.game.Player
import gc.david.dipole.game.Square
import gc.david.dipole.game.Stack
import gc.david.dipole.resources.Res
import gc.david.dipole.resources.appearance
import gc.david.dipole.resources.board_midnight
import gc.david.dipole.resources.checkers_ringed
import gc.david.dipole.resources.done
import gc.david.dipole.resources.hint
import gc.david.dipole.screenshots.StoreScreenshotStates
import kotlinx.coroutines.delay

/** The words of the video. To make it in another language, add its translation to [videoTexts]. */
internal data class VideoTexts(
    val tagline: String,
    val move: String,
    val capture: String,
    val hint: String,
    val win: String,
    val looks: String,
    val ending: String,
)

/** The languages of the video, by their Play Console codes. */
internal val videoTexts = mapOf(
    "en-US" to VideoTexts(
        tagline = "A strategy game\nby Mark Steere",
        move = "Move 3 checkers,\ngo 3 squares",
        capture = "Jump over anything.\nCapture stacks\nup to your size",
        hint = "Stuck?\nAsk for a hint",
        win = "Take them all\nto win",
        looks = "Unlock new boards\nand checkers",
        ending = "Free · Offline · No ads",
    ),
    "es-ES" to VideoTexts(
        tagline = "Un juego de estrategia\nde Mark Steere",
        move = "Mueve 3 fichas,\navanza 3 casillas",
        capture = "Salta cualquier pila.\nCaptura las que no\nsuperen la tuya",
        hint = "¿Te atascas?\nPide una pista",
        win = "Captúralas todas\npara ganar",
        looks = "Desbloquea tableros\ny fichas",
        ending = "Gratis · Sin anuncios\nFunciona sin conexión",
    ),
)

/**
 * What happens in the video. The moves are played for real, so a script that no longer fits the game
 * stops the recording.
 */
internal suspend fun playScript(phone: Phone, stage: Stage, texts: VideoTexts) {
    // The first frame is what previews show, so everything is in place before recording.
    phone.open(poster)
    stage.caption = Caption(texts.tagline, withName = true)
    stage.closeUp = true
    delay(1_000)
    phone.tap(Square(2, 2)) // c3
    delay(1_000)
    stage.recording = true
    delay(2_200)

    phone.open(GameSessions.new(GameMode.VsComputer))
    stage.closeUp = false
    stage.caption = Caption(texts.move)
    delay(1_100)
    phone.tap(Square(0, 4)) // e1
    delay(1_300)
    phone.tap(Square(3, 1)) // b4
    delay(1_500)

    phone.open(bigCapture)
    stage.caption = Caption(texts.capture)
    delay(1_400)
    phone.tap(Square(1, 1)) // b2
    delay(1_300)
    phone.tap(Square(6, 6)) // g7
    delay(1_600)

    phone.open(StoreScreenshotStates.midGame)
    stage.caption = Caption(texts.hint)
    delay(1_000)
    phone.tap(Res.string.hint)
    delay(700)
    phone.tap(Square(2, 2)) // c3
    delay(1_900)
    phone.tap(Square(4, 4)) // e5
    delay(1_300)

    phone.open(lastCapture)
    stage.caption = Caption(texts.win)
    delay(1_000)
    phone.tap(Square(2, 4)) // e3
    delay(1_100)
    phone.tap(Square(4, 4)) // e5
    delay(2_600)

    stage.caption = Caption(texts.looks)
    delay(400)
    phone.tap(Res.string.appearance)
    delay(1_100)
    phone.tap(Res.string.board_midnight)
    delay(600)
    phone.tap(Res.string.checkers_ringed)
    delay(600)
    phone.tap(Res.string.done)
    delay(1_200)
    phone.onSettings(SettingsAction.BoardThemeChosen(BoardTheme.Forest))
    phone.onSettings(SettingsAction.CheckerStyleChosen(CheckerStyle.Wooden))
    delay(1_100)
    phone.onSettings(SettingsAction.BoardThemeChosen(BoardTheme.Gold))
    phone.onSettings(SettingsAction.CheckerStyleChosen(CheckerStyle.Magnet))
    delay(1_200)

    stage.ending = texts.ending
    delay(2_200)
}

/** A lively position for the first frame: the stack on c3 can take e5 or f6, or go many other ways. */
private val poster: GameSession = gameFrom(
    Square(2, 2) to Stack(Player.White, 4), // c3
    Square(2, 0) to Stack(Player.White, 3), // a3
    Square(2, 6) to Stack(Player.White, 3), // g3
    Square(0, 4) to Stack(Player.White, 2), // e1
    Square(4, 4) to Stack(Player.Black, 2), // e5
    Square(5, 5) to Stack(Player.Black, 3), // f6
    Square(5, 1) to Stack(Player.Black, 1), // b6
    Square(7, 3) to Stack(Player.Black, 5), // d8
)

/** White can take five checkers with the stack on b2, jumping over the one on d4. */
private val bigCapture: GameSession = gameFrom(
    Square(1, 1) to Stack(Player.White, 6), // b2
    Square(0, 4) to Stack(Player.White, 3), // e1
    Square(3, 3) to Stack(Player.Black, 3), // d4
    Square(6, 6) to Stack(Player.Black, 5), // g7
    Square(7, 3) to Stack(Player.Black, 2), // d8
)

/** White wins by taking Black's last stack, on e5. On Hard, as that unlocks the three boards. */
private val lastCapture: GameSession = gameFrom(
    Square(1, 1) to Stack(Player.White, 2), // b2
    Square(2, 4) to Stack(Player.White, 3), // e3
    Square(5, 3) to Stack(Player.White, 2), // d6
    Square(4, 4) to Stack(Player.Black, 2), // e5
    difficulty = Difficulty.Hard,
)

private fun gameFrom(vararg board: Pair<Square, Stack>, difficulty: Difficulty = Difficulty.Medium): GameSession =
    GameSessions.new(GameMode.VsComputer, difficulty, initial = GameState(mapOf(*board), Player.White))
