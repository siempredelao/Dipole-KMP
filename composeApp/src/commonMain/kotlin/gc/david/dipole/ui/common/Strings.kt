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

package gc.david.dipole.ui.common

import gc.david.dipole.game.Difficulty
import gc.david.dipole.game.Player
import gc.david.dipole.resources.Res
import gc.david.dipole.resources.difficulty_easy
import gc.david.dipole.resources.difficulty_easy_description
import gc.david.dipole.resources.difficulty_expert
import gc.david.dipole.resources.difficulty_expert_description
import gc.david.dipole.resources.difficulty_hard
import gc.david.dipole.resources.difficulty_hard_description
import gc.david.dipole.resources.difficulty_medium
import gc.david.dipole.resources.difficulty_medium_description
import gc.david.dipole.resources.player_black
import gc.david.dipole.resources.player_white
import org.jetbrains.compose.resources.StringResource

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

val Player.label: StringResource
    get() = if (this == Player.White) Res.string.player_white else Res.string.player_black
