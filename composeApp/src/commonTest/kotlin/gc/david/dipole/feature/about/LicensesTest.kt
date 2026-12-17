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

package gc.david.dipole.feature.about

import com.mikepenz.aboutlibraries.Libs
import gc.david.dipole.resources.Res
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

/** Checks the generated list in composeResources/files/aboutlibraries.json. */
class LicensesTest {

    @Test
    fun everyLibraryHasALicense() = runTest {
        assertEquals(emptyList(), libraries().libraries.filter { it.licenses.isEmpty() }.map { it.uniqueId })
    }

    @Test
    fun theListIncludesWhatThePluginCannotSee() = runTest {
        val ids = libraries().libraries.map { it.uniqueId }

        assertContains(ids, "androidx.core:core-splashscreen")
        assertContains(ids, "com.google.fonts:noto-emoji")
        assertContains(ids, "com.google.fonts:material-icons")
    }

    @Test
    fun aProjectWithSeveralModulesIsListedOnce() = runTest {
        val all = libraries().libraries.count { it.name == "Koin" }
        val listed = libraries().oncePerProject().libraries.count { it.name == "Koin" }

        assertEquals(true, all > 1)
        assertEquals(1, listed)
    }

    private suspend fun libraries() =
        Libs.Builder().withJson(Res.readBytes("files/aboutlibraries.json").decodeToString()).build()
}
