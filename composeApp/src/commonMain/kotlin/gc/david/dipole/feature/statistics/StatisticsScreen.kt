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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gc.david.dipole.game.Difficulty
import gc.david.dipole.resources.Res
import gc.david.dipole.resources.back
import gc.david.dipole.resources.ic_arrow_back
import gc.david.dipole.resources.mode_two_players
import gc.david.dipole.resources.mode_vs_computer
import gc.david.dipole.resources.statistics
import gc.david.dipole.resources.statistics_best_streak
import gc.david.dipole.resources.statistics_captured
import gc.david.dipole.resources.statistics_current_streak
import gc.david.dipole.resources.statistics_fewest_moves
import gc.david.dipole.resources.statistics_finished
import gc.david.dipole.resources.statistics_played
import gc.david.dipole.resources.statistics_what_counts
import gc.david.dipole.resources.statistics_won
import gc.david.dipole.stats.GameStatistics
import gc.david.dipole.stats.LevelStatistics
import gc.david.dipole.ui.common.OnBack
import gc.david.dipole.ui.common.label
import gc.david.dipole.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** What the player has done so far: what counts, the totals, then each level of the computer. */
@Composable
fun StatisticsScreen(statistics: GameStatistics, onBack: () -> Unit) {
    OnBack(onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Row(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painterResource(Res.drawable.ic_arrow_back),
                    stringResource(Res.string.back),
                    tint = LocalAppColors.current.text,
                )
            }
            Text(
                stringResource(Res.string.statistics),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = LocalAppColors.current.text,
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        Text(
            stringResource(Res.string.statistics_what_counts),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = LocalAppColors.current.secondaryText,
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
        )

        Section(title = null) {
            Line(stringResource(Res.string.statistics_finished), "${statistics.gamesFinished}")
            Line(stringResource(Res.string.mode_two_players), "${statistics.twoPlayerGames}")
        }

        Section(stringResource(Res.string.mode_vs_computer)) {
            Line(stringResource(Res.string.statistics_current_streak), "${statistics.currentStreak}")
            Line(stringResource(Res.string.statistics_best_streak), "${statistics.bestStreak}")
            Line(stringResource(Res.string.statistics_captured), "${statistics.checkersCaptured}")
        }

        Difficulty.entries.forEach { difficulty ->
            val level = statistics.levels[difficulty] ?: LevelStatistics()
            Section(stringResource(difficulty.label)) {
                Line(stringResource(Res.string.statistics_played), "${level.played}")
                Line(stringResource(Res.string.statistics_won), wonText(level))
                Line(stringResource(Res.string.statistics_fewest_moves), level.fewestMoves?.toString() ?: NOTHING_YET)
            }
        }
    }
}

/** "7 (58%)", or just "0" before the first game. */
private fun wonText(level: LevelStatistics): String =
    if (level.played == 0) "${level.won}" else "${level.won} (${level.won * 100 / level.played}%)"

private const val NOTHING_YET = "–"

@Composable
private fun Section(title: String?, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = LocalAppColors.current.text)
        }
        HorizontalDivider(color = LocalAppColors.current.outline)
        content()
    }
}

/** A name and its value, read out together by a screen reader. */
@Composable
private fun Line(name: String, value: String) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Text(name, fontSize = 16.sp, color = LocalAppColors.current.secondaryText, modifier = Modifier.weight(1f))
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = LocalAppColors.current.text)
    }
}
