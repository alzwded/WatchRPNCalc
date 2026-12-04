/*
 * Copyright (c) 2026 Vlad Meșco
 *
 * RPNCalc — a standalone Wear OS RPN calculator.
 *
 * BSD 2-Clause License; see the LICENSE file for the full text.
 */

package alzwded.rpncalc.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import alzwded.rpncalc.presentation.components.AboutDialogContent
import alzwded.rpncalc.presentation.components.HapticHelper
import alzwded.rpncalc.presentation.components.WearAboutDialog
import alzwded.rpncalc.presentation.theme.RPNCalcTheme

/** Previews covering all relevant app states (Task 6). */

private fun previewState() = RpnUiState(
    xDisplay = "1.4426950409",
    yDisplay = "3.2360679775",
    zDisplay = "2.7182818285",
    registers = buildList {
        add("1.4426950409")
        add("3.2360679775")
        add("2.7182818285")
        repeat(61) { add("0.0000000000") }
    },
)

@Composable
private fun previewHaptics() = HapticHelper(LocalContext.current)

@WearPreviewDevices
@WearPreviewFontScales
@Composable
fun CalculatorDefaultPreview() {
    RPNCalcTheme {
        RpnCalculatorScreen(
            uiState = previewState(),
            haptics = previewHaptics(),
            onKey = {},
            onOpenStackViewer = {},
        )
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
fun CalculatorShiftedPreview() {
    RPNCalcTheme {
        CalculatorContent(
            uiState = previewState(),
            shifted = true,
            onShiftedChange = {},
            haptics = previewHaptics(),
            onKey = {},
            onOpenStackViewer = {},
        )
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
fun StackViewerPreview() {
    RPNCalcTheme {
        // Preview the dialog body directly: layoutlib does not composite
        // Wear Dialog windows into preview renders.
        StackViewerContent(registers = previewState().registers, onDismissRequest = {})
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
fun AboutDialogPreview() {
    RPNCalcTheme {
        AboutDialogContent(onDismissRequest = {})
    }
}
