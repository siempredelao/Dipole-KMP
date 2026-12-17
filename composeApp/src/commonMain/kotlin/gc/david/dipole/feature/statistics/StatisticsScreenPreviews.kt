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

package gc.david.dipole.feature.statistics

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import gc.david.dipole.game.Difficulty
import gc.david.dipole.stats.GameStatistics
import gc.david.dipole.stats.LevelStatistics
import gc.david.dipole.ui.theme.DipoleTheme

/** Someone who has played a while but hasn't tried Expert yet. */
internal val SampleStatistics = GameStatistics(
    levels = mapOf(
        Difficulty.Easy to LevelStatistics(played = 6, won = 5, fewestMoves = 14),
        Difficulty.Medium to LevelStatistics(played = 12, won = 7, fewestMoves = 17),
        Difficulty.Hard to LevelStatistics(played = 4, won = 1),
    ),
    twoPlayerGames = 3,
    currentStreak = 2,
    bestStreak = 4,
    checkersCaptured = 118,
)

@Preview(widthDp = 420, heightDp = 1000)
@Composable
private fun StatisticsScreenPreview() {
    DipoleTheme {
        StatisticsScreen(SampleStatistics, onBack = {})
    }
}

@Preview(widthDp = 420, heightDp = 1000)
@Composable
private fun EmptyStatisticsScreenPreview() {
    DipoleTheme {
        StatisticsScreen(GameStatistics(), onBack = {})
    }
}
