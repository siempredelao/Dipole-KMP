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

package gc.david.dipole.feature.gamereview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gc.david.dipole.game.ComputerPlayer
import gc.david.dipole.game.GameReview
import gc.david.dipole.game.GameSession
import gc.david.dipole.game.GameSessions
import gc.david.dipole.game.MoveQuality
import gc.david.dipole.game.ReviewedMove
import gc.david.dipole.saves.SavedGameCodec
import gc.david.dipole.saves.SavedGameFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The review of [game], shown after its first [moveCount] moves. [reviews] fills up, by the moves'
 * index, while the computer works through [toJudge].
 */
data class GameReviewUiState(
    val game: GameSession,
    val moveCount: Int = 0,
    val toJudge: List<Int> = emptyList(),
    val reviews: Map<Int, ReviewedMove> = emptyMap(),
    /** Shows the better move on the board it could have been played on, instead of the move made. */
    val showingBest: Boolean = false,
) {

    /** The verdict on the move just shown, if it has one yet. */
    val current: ReviewedMove? get() = reviews[moveCount - 1]

    /** The moves judged a mistake or worse so far, in order. */
    val mistakes: List<ReviewedMove>
        get() = reviews.values.filter { it.quality >= MoveQuality.Mistake }.sortedBy { it.index }
}

sealed interface GameReviewAction {

    data object PreviousClicked : GameReviewAction

    data object NextClicked : GameReviewAction

    /** Jumps to the next mistake after the move shown, starting again from the first. */
    data object NextMistakeClicked : GameReviewAction

    data object BestMoveToggled : GameReviewAction
}

class GameReviewViewModel(
    /** The finished game, as [SavedGameCodec] text. */
    game: String,
    savedGames: SavedGameFactory,
    private val judge: ComputerPlayer,
    private val computeDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val session = requireNotNull(SavedGameCodec.decode(id = "review", game)?.let(savedGames::restore)) {
        "Not a game: $game"
    }

    private val _uiState = MutableStateFlow(GameReviewUiState(session, toJudge = GameReview.movesToJudge(session)))

    val uiState: StateFlow<GameReviewUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            for (index in _uiState.value.toJudge) {
                val review = withContext(computeDispatcher) { GameReview.review(session, index, judge) }
                _uiState.update { it.copy(reviews = it.reviews + (index to review)) }
                // The web has a single thread: this lets it draw and take taps between two moves.
                delay(PAUSE_MILLIS)
            }
        }
    }

    fun onAction(action: GameReviewAction) {
        when (action) {
            GameReviewAction.PreviousClicked -> show(_uiState.value.moveCount - 1)
            GameReviewAction.NextClicked -> show(_uiState.value.moveCount + 1)
            GameReviewAction.NextMistakeClicked -> {
                val mistakes = _uiState.value.mistakes
                val next = mistakes.firstOrNull { it.index >= _uiState.value.moveCount } ?: mistakes.firstOrNull() ?: return
                show(next.index + 1)
            }
            GameReviewAction.BestMoveToggled -> _uiState.update { it.copy(showingBest = !it.showingBest) }
        }
    }

    private fun show(moveCount: Int) {
        if (moveCount !in 0..session.moves.size) return
        _uiState.update { it.copy(moveCount = moveCount, showingBest = false) }
    }

    private companion object {

        const val PAUSE_MILLIS = 20L
    }
}
