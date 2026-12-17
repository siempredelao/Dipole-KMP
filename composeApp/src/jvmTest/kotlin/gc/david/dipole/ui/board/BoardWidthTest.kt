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

package gc.david.dipole.ui.board

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import gc.david.dipole.appearance.AppearanceMode
import gc.david.dipole.feature.game.GameScreen
import gc.david.dipole.feature.game.GameUiStateMapper
import gc.david.dipole.feature.gamereview.GameReviewScreen
import gc.david.dipole.feature.settings.SettingsUiState
import gc.david.dipole.screenshots.StoreScreenshotStates
import gc.david.dipole.ui.theme.DipoleTheme
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Checks that the board and the buttons below it fit in the window, in every language. One dp is one pixel. */
class BoardWidthTest {

    private val defaultLocale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    @Test
    fun aGameFitsInALaptopsBrowser() = inEveryLanguage { language ->
        val bottom = lowestButton(width = 1280, height = 720) { Game() }
        assertTrue(bottom <= 720, "In $language the buttons end at $bottom")
    }

    @Test
    fun aReviewFitsInALaptopsBrowser() = inEveryLanguage { language ->
        val bottom = lowestButton(width = 1280, height = 720) { Review() }
        assertTrue(bottom <= 720, "In $language the buttons end at $bottom")
    }

    private fun inEveryLanguage(check: (String) -> Unit) {
        for (language in listOf("en", "es", "fr", "it", "pt", "de", "pl", "tr", "da", "nb", "sv")) {
            Locale.setDefault(Locale.forLanguageTag(language))
            check(language)
        }
    }

    @Composable
    private fun Game() = GameScreen(
        GameUiStateMapper.map(StoreScreenshotStates.game.copy(selected = null)),
        SettingsUiState(),
        onAction = {},
        onSettingsAction = {},
        onRulesClick = {},
        onAboutClick = {},
        onStatisticsClick = {},
        onReviewClick = {},
    )

    @Composable
    private fun Review() = GameReviewScreen(StoreScreenshotStates.review, onAction = {}, onBack = {})

    /** Where the lowest button ends. */
    @OptIn(ExperimentalComposeUiApi::class)
    private fun lowestButton(width: Int, height: Int, content: @Composable () -> Unit): Float {
        val scene = ImageComposeScene(width, height) { DipoleTheme(AppearanceMode.Light, content = content) }
        try {
            // The texts arrive after the first frame.
            for (frame in 0..5L) scene.render(frame * 100_000_000)
            return scene.semanticsOwners.flatMap { it.rootSemanticsNode.withChildren() }
                .filter { it.config.getOrNull(SemanticsActions.OnClick) != null && it.config.getOrNull(SemanticsProperties.Role) != null }
                .maxOf { it.positionInRoot.y + it.size.height }
        } finally {
            scene.close()
        }
    }

    private fun SemanticsNode.withChildren(): List<SemanticsNode> = listOf(this) + children.flatMap { it.withChildren() }
}
