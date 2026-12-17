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

import androidx.compose.ui.platform.UriHandler
import kotlin.test.Test
import kotlin.test.assertEquals

class AppLinksTest {

    @Test
    fun anEmailOpensAMailtoLink() {
        val opened = mutableListOf<String>()
        handler { opened += it }.writeEmail("someone@example.com")

        assertEquals(listOf("mailto:someone@example.com?subject=Dipole"), opened)
    }

    @Test
    fun aPlusInTheAddressIsEncoded() {
        val opened = mutableListOf<String>()
        handler { opened += it }.writeEmail("someone+dipole@example.com")

        assertEquals(listOf("mailto:someone%2Bdipole@example.com?subject=Dipole"), opened)
    }

    @Test
    fun aDeviceWithoutAnEmailAppIsFine() {
        handler { throw IllegalArgumentException("Can't open $it") }.writeEmail("someone@example.com")
    }

    private fun handler(open: (String) -> Unit) = object : UriHandler {
        override fun openUri(uri: String) = open(uri)
    }
}
