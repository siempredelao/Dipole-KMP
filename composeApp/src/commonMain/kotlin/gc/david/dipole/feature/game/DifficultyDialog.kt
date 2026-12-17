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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import gc.david.dipole.game.Difficulty
import gc.david.dipole.game.Player
import gc.david.dipole.resources.Res
import gc.david.dipole.resources.back
import gc.david.dipole.resources.cancel
import gc.david.dipole.resources.mode_vs_computer
import gc.david.dipole.resources.side_title
import gc.david.dipole.resources.side_white_first
import gc.david.dipole.ui.common.PopUpMaxWidth
import gc.david.dipole.ui.common.description
import gc.david.dipole.ui.common.label
import org.jetbrains.compose.resources.stringResource

/**
 * Second step of New game against the computer: pick a [side], then a difficulty, which starts the
 * game. [suggested] (last time's pick) is highlighted.
 */
@Composable
fun DifficultyDialog(
    suggested: Difficulty,
    side: Player,
    onSideChosen: (Player) -> Unit,
    onDifficultyChosen: (Difficulty) -> Unit,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = PopUpMaxWidth),
        title = { Text(stringResource(Res.string.mode_vs_computer)) },
        text = {
            // Scrolls on small screens, where the four levels don't fit.
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.side_title), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Player.entries.forEach { player ->
                        FilterChip(
                            selected = player == side,
                            onClick = { onSideChosen(player) },
                            label = { Text(stringResource(player.label)) },
                        )
                    }
                }
                Text(stringResource(Res.string.side_white_first), style = MaterialTheme.typography.bodySmall)

                HorizontalDivider(Modifier.padding(vertical = 4.dp))

                Difficulty.entries.forEach { difficulty ->
                    val onClick = { onDifficultyChosen(difficulty) }
                    if (difficulty == suggested) {
                        Button(onClick, Modifier.fillMaxWidth()) { LevelLabel(difficulty) }
                    } else {
                        OutlinedButton(onClick, Modifier.fillMaxWidth()) { LevelLabel(difficulty) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
        },
        dismissButton = {
            TextButton(onClick = onBack) { Text(stringResource(Res.string.back)) }
        },
    )
}

/** The level, with how it plays underneath. */
@Composable
private fun LevelLabel(difficulty: Difficulty) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(difficulty.label))
        Text(stringResource(difficulty.description), style = MaterialTheme.typography.bodySmall)
    }
}
