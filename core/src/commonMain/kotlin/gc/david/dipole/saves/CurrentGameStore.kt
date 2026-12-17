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

package gc.david.dipole.saves

import com.russhwolf.settings.Settings
import gc.david.dipole.game.GameSession

/** A game being played. */
data class CurrentGame(
    val session: GameSession,
    val tracking: GameTracking = GameTracking(),
)

/** How a game is being played, for the achievements and the statistics. */
data class GameTracking(
    val usedHint: Boolean = false,
    val usedUndo: Boolean = false,
    /** Which human moves were the hinted ones, by their position in the game. */
    val hintedMoves: Set<Int> = emptySet(),
    /** True for a game loaded from a save. */
    val loaded: Boolean = false,
)

/**
 * Keeps the unfinished game, so that it's still there when the app opens again. The player doesn't
 * see it among the saved games.
 */
class CurrentGameStore(
    private val settings: Settings,
    private val savedGames: SavedGameFactory,
) {

    /** The game left unfinished, or null if there is none or it can't be read. */
    fun load(): CurrentGame? {
        val text = settings.getStringOrNull(GAME_KEY) ?: return null
        val session = SavedGameCodec.decode(NAME, text)?.let { savedGames.restore(it) } ?: return null

        return CurrentGame(
            session,
            GameTracking(
                usedHint = settings.getBoolean(USED_HINT_KEY, false),
                usedUndo = settings.getBoolean(USED_UNDO_KEY, false),
                hintedMoves = settings.getString(HINTED_MOVES_KEY, "").split(",").mapNotNull { it.toIntOrNull() }.toSet(),
                loaded = settings.getBoolean(LOADED_KEY, false),
            ),
        )
    }

    fun save(game: CurrentGame) {
        settings.putString(GAME_KEY, SavedGameCodec.encode(savedGames.create(game.session, NAME)))
        settings.putBoolean(USED_HINT_KEY, game.tracking.usedHint)
        settings.putBoolean(USED_UNDO_KEY, game.tracking.usedUndo)
        settings.putString(HINTED_MOVES_KEY, game.tracking.hintedMoves.joinToString(","))
        settings.putBoolean(LOADED_KEY, game.tracking.loaded)
    }

    /** Forgets the game, once it has ended. */
    fun clear() = settings.remove(GAME_KEY)

    private companion object {

        const val NAME = "current"
        const val GAME_KEY = "current_game"
        const val USED_HINT_KEY = "current_game_used_hint"
        const val USED_UNDO_KEY = "current_game_used_undo"
        const val HINTED_MOVES_KEY = "current_game_hinted_moves"
        const val LOADED_KEY = "current_game_loaded"
    }
}
