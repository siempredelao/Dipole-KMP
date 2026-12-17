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

package gc.david.dipole.ui

import androidx.compose.runtime.Composable
import gc.david.dipole.achievements.Look
import gc.david.dipole.game.Difficulty
import gc.david.dipole.game.GameMode
import gc.david.dipole.game.Player
import gc.david.dipole.resources.Res
import gc.david.dipole.resources.date_format
import gc.david.dipole.resources.difficulty_easy
import gc.david.dipole.resources.difficulty_easy_description
import gc.david.dipole.resources.difficulty_expert
import gc.david.dipole.resources.difficulty_expert_description
import gc.david.dipole.resources.difficulty_hard
import gc.david.dipole.resources.difficulty_hard_description
import gc.david.dipole.resources.difficulty_medium
import gc.david.dipole.resources.difficulty_medium_description
import gc.david.dipole.resources.message_boards_unlocked
import gc.david.dipole.resources.message_checkers_unlocked
import gc.david.dipole.resources.message_game_loaded
import gc.david.dipole.resources.message_game_saved
import gc.david.dipole.resources.message_save_unreadable
import gc.david.dipole.resources.message_statistics_locked
import gc.david.dipole.resources.mode_two_players
import gc.david.dipole.resources.mode_vs_computer
import gc.david.dipole.resources.months_short
import gc.david.dipole.resources.player_black
import gc.david.dipole.resources.player_white
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

// Translated texts for game values. The strings live in composeResources/values*/strings.xml.

val Difficulty.label: StringResource
    get() = when (this) {
        Difficulty.Easy -> Res.string.difficulty_easy
        Difficulty.Medium -> Res.string.difficulty_medium
        Difficulty.Hard -> Res.string.difficulty_hard
        Difficulty.Expert -> Res.string.difficulty_expert
    }

val Difficulty.description: StringResource
    get() = when (this) {
        Difficulty.Easy -> Res.string.difficulty_easy_description
        Difficulty.Medium -> Res.string.difficulty_medium_description
        Difficulty.Hard -> Res.string.difficulty_hard_description
        Difficulty.Expert -> Res.string.difficulty_expert_description
    }

/** The computer opponent's name on this level, from the world of magnets. The same in every language. */
val Difficulty.opponentName: String
    get() = when (this) {
        Difficulty.Easy -> "Spark"
        Difficulty.Medium -> "Compass"
        Difficulty.Hard -> "Magnet"
        Difficulty.Expert -> "Polaris"
    }

/** "Easy · Spark". */
@Composable
fun levelName(difficulty: Difficulty): String = "${stringResource(difficulty.label)} · ${difficulty.opponentName}"

val Player.label: StringResource
    get() = if (this == Player.White) Res.string.player_white else Res.string.player_black

@Composable
fun messageText(message: GameMessage): String = when (message) {
    GameMessage.GameSaved -> stringResource(Res.string.message_game_saved)
    GameMessage.GameLoaded -> stringResource(Res.string.message_game_loaded)
    GameMessage.SaveUnreadable -> stringResource(Res.string.message_save_unreadable)
    is GameMessage.StatisticsLocked ->
        pluralStringResource(Res.plurals.message_statistics_locked, message.gamesLeft, message.gamesLeft)
    is GameMessage.LooksUnlocked -> unlockedText(message.looks)
}

/** "Unlocked boards: Midnight, Forest", with the checkers on a line of their own. */
@Composable
private fun unlockedText(looks: List<Look>): String {
    val boards = looks.filterIsInstance<Look.Board>().map { stringResource(it.label) }
    val checkers = looks.filterIsInstance<Look.Checkers>().map { stringResource(it.label) }
    return listOfNotNull(
        if (boards.isEmpty()) null else pluralStringResource(Res.plurals.message_boards_unlocked, boards.size, boards.joinToString()),
        if (checkers.isEmpty()) null else pluralStringResource(Res.plurals.message_checkers_unlocked, checkers.size, checkers.joinToString()),
    ).joinToString("\n")
}

/** "vs Computer · Easy · Spark" or "2 Players". */
@Composable
fun modeLabel(mode: GameMode, difficulty: Difficulty): String =
    if (mode == GameMode.VsComputer) {
        "${stringResource(Res.string.mode_vs_computer)} · ${levelName(difficulty)}"
    } else {
        stringResource(Res.string.mode_two_players)
    }

/** A date and time like "30 Sep 2026 21:42", in the user's language and time zone. */
@Composable
fun formatDate(instant: Instant, timeZone: TimeZone = TimeZone.currentSystemDefault()): String {
    val t = instant.toLocalDateTime(timeZone)
    val month = stringArrayResource(Res.array.months_short)[t.month.ordinal]
    val time = "${t.hour.toString().padStart(2, '0')}:${t.minute.toString().padStart(2, '0')}"
    return stringResource(Res.string.date_format, t.day, month, t.year, time)
}
