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

package gc.david.dipole.appearance

/** Light or dark colours for the app; [System] follows the device setting. */
enum class AppearanceMode { System, Light, Dark }

/** The board's look. [HighContrast] is designed for colour-blind and low-vision players. */
enum class BoardTheme { Wood, Tournament, Slate, Marble, HighContrast, Midnight, Forest, Gold }

/** The checkers' look. */
enum class CheckerStyle { Classic, Ringed, Wooden, Magnet }
