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

package gc.david.dipole.feature.game

import gc.david.dipole.achievements.Achievement
import gc.david.dipole.achievements.Look
import gc.david.dipole.game.Difficulty
import gc.david.dipole.game.GameMode
import gc.david.dipole.game.GameSession
import gc.david.dipole.game.GameState
import gc.david.dipole.game.Hint
import gc.david.dipole.game.Move
import gc.david.dipole.game.Player
import gc.david.dipole.game.Square
import gc.david.dipole.saves.SavedGame
import kotlin.time.Instant

/**
 * Everything [GameScreen] shows. The fields below [menuOpen] are worked out from the session and the
 * selection by [GameUiStateMapper], so the screen only reads them.
 */
data class GameUiState(
    val session: GameSession,
    val selected: Square? = null,
    val dialog: GameDialog? = null,
    /** A short confirmation such as "Game saved", cleared once shown. */
    val message: GameMessage? = null,
    val hasSavedGames: Boolean = false,
    /** Finished games still missing to open the statistics; 0 once they are open. */
    val gamesToStatistics: Int = 0,
    /** True once the player tapped Hint this turn; switched off when the turn passes. */
    val hintsOn: Boolean = false,
    /** The recommended move from the selected stack, once worked out. */
    val hint: Hint? = null,
    /** Goes up by one each time a human wins, telling one celebration from the next. */
    val celebration: Int = 0,
    /** True from a human win until the screen starts its confetti, so it is thrown only once. */
    val celebrating: Boolean = false,
    /** True once the confetti for a win against the computer has finished: a good moment to ask for a review. */
    val askForReview: Boolean = false,
    /** True while the settings menu (New game, Save, Load) is open. */
    val menuOpen: Boolean = false,
    /** Squares holding a stack the player can move now. */
    val movable: Set<Square> = emptySet(),
    /** Moves from the selected stack that stay on the board, by destination square. */
    val targets: Map<Square, Move> = emptyMap(),
    /** The [targets] that capture an enemy stack. */
    val captureTargets: Set<Square> = emptySet(),
    /** Moves from the selected stack that leave the board. */
    val bearOffs: List<Move> = emptyList(),
    val canUndo: Boolean = false,
    /** Hints are offered whenever a human is to move. */
    val canHint: Boolean = false,
    val status: GameStatus = GameStatus(),
    /** Each player's checkers still on the board. */
    val checkersOnBoard: Map<Player, Int> = emptyMap(),
    /** Each player's checkers taken out of play, captured or moved off the board. */
    val removedCheckers: Map<Player, Int> = emptyMap(),
) {

    val state: GameState get() = session.state
}

/** What the status line reports, besides whose turn it is. */
data class GameStatus(
    val winner: Player? = null,
    val computerThinking: Boolean = false,
    /** The player who had no legal move and was skipped by the last move, if any. */
    val satOut: Player? = null,
)

sealed interface GameDialog {

    data object NewGame : GameDialog

    /**
     * Second step of New game against the computer: the human picks a [side] (initially the one
     * picked last time) and a difficulty, with [suggested] picked last time.
     */
    data class ChooseDifficulty(val suggested: Difficulty, val side: Player) : GameDialog

    /** Asks for a save name; the default name comes from [savedAt], formatted for the user's language. */
    data class Save(val savedAt: Instant) : GameDialog

    data class Load(val savedGames: List<SavedGame>) : GameDialog

    /** [earned] decides which looks are still locked. */
    data class Appearance(val earned: Set<Achievement>) : GameDialog
}

sealed interface GameMessage {

    data object GameSaved : GameMessage

    data object GameLoaded : GameMessage

    data object SaveUnreadable : GameMessage

    /** The player tapped Statistics too early: [gamesLeft] more finished games open them. */
    data class StatisticsLocked(val gamesLeft: Int) : GameMessage

    /** The game that just ended unlocked these [looks]. */
    data class LooksUnlocked(val looks: List<Look>) : GameMessage
}

sealed interface GameAction {

    data class SquareTapped(val square: Square) : GameAction

    data class BearOffChosen(val move: Move) : GameAction

    data object NewGameClicked : GameAction

    data class ModeChosen(val mode: GameMode) : GameAction

    data class SideChosen(val side: Player) : GameAction

    data class DifficultyChosen(val difficulty: Difficulty) : GameAction

    data object BackToModeClicked : GameAction

    data object UndoClicked : GameAction

    data object HintClicked : GameAction

    data object MenuClicked : GameAction

    data object MenuDismissed : GameAction

    data object AppearanceClicked : GameAction

    /** Statistics was tapped in the menu while [GameUiState.gamesToStatistics] isn't 0 yet. */
    data object LockedStatisticsClicked : GameAction

    data object SaveClicked : GameAction

    data class SaveConfirmed(val name: String) : GameAction

    data object LoadClicked : GameAction

    data class SavedGameChosen(val game: SavedGame) : GameAction

    data class SavedGameDeleted(val game: SavedGame) : GameAction

    data object DialogDismissed : GameAction

    data object MessageShown : GameAction

    data object CelebrationShown : GameAction

    /** The confetti has fallen. */
    data object CelebrationFinished : GameAction

    /** The review moment has been handed on. */
    data object ReviewAsked : GameAction
}
