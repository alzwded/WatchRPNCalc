/*
 * Copyright (c) 2026 Vlad Meșco
 *
 * RPNCalc — a standalone Wear OS RPN calculator.
 *
 * BSD 2-Clause License; see the LICENSE file for the full text.
 */

package alzwded.rpncalc.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme

/** Pitch-black instrument theme: pure black canvas, white content. */
private fun blackScheme(base: ColorScheme): ColorScheme = base.copy(
    background = Color.Black,
    surfaceContainer = Color.Black,
    surfaceContainerLow = Color.Black,
    surfaceContainerHigh = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White,
)

@Composable
fun RPNCalcTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = blackScheme(MaterialTheme.colorScheme),
        content = content
    )
}
