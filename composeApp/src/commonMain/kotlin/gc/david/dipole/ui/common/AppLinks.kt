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
import gc.david.dipole.review.StoreApp

/** Dipole's IDs in the stores; add the App Store ID once the app is published there. */
internal val DIPOLE_IN_STORES = StoreApp(androidPackage = "gc.david.dipole")

internal const val GITHUB_PROFILE_URL = "https://github.com/siempredelao"
internal const val PRIVACY_POLICY_URL = "https://github.com/siempredelao/Dipole-KMP/blob/main/PRIVACY.md"
internal const val CONTACT_EMAIL = "davidaguiargonzalez+dipole@gmail.com"

/** Starts an email to the developer. Does nothing where no app can send one. */
internal fun UriHandler.writeEmail(address: String) {
    // Each platform throws its own exception when nothing opens mailto links.
    // Some mail apps read a plain "+" in a link as a space.
    runCatching { openUri("mailto:${address.replace("+", "%2B")}?subject=Dipole") }
}
