/*
 * Copyright (c) 2026 Vlad Meșco
 *
 * RPNCalc — a standalone Wear OS RPN calculator.
 *
 * BSD 2-Clause License; see the LICENSE file for the full text.
 */

package alzwded.rpncalc.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import alzwded.rpncalc.engine.RpnKey
import alzwded.rpncalc.presentation.components.HapticHelper
import alzwded.rpncalc.presentation.components.WearAboutDialog
import alzwded.rpncalc.presentation.components.onBottomEdgeSwipeUp

/** A keypad button: an [RpnKey] dispatch, a UI-level action, or both. */
internal data class KeyDef(
    val label: String,
    val rpnKey: RpnKey? = null,
    val togglesShift: Boolean = false,
    val opensStackViewer: Boolean = false,
    val isBackspace: Boolean = false,
)

internal val UNSHIFTED_ROWS: List<List<KeyDef?>> = listOf(
    listOf(
        KeyDef("drop", RpnKey.DROP), KeyDef("shft", togglesShift = true),
        KeyDef("/", RpnKey.DIVIDE), KeyDef("-", RpnKey.SUBTRACT),
    ),
    listOf(
        KeyDef("7", RpnKey.DIGIT_7), KeyDef("8", RpnKey.DIGIT_8),
        KeyDef("9", RpnKey.DIGIT_9), KeyDef("x", RpnKey.MULTIPLY),
    ),
    listOf(
        KeyDef("4", RpnKey.DIGIT_4), KeyDef("5", RpnKey.DIGIT_5),
        KeyDef("6", RpnKey.DIGIT_6), KeyDef("+", RpnKey.ADD),
    ),
    listOf(
        KeyDef("1", RpnKey.DIGIT_1), KeyDef("2", RpnKey.DIGIT_2),
        KeyDef("3", RpnKey.DIGIT_3), KeyDef("entr", RpnKey.ENTER),
    ),
    listOf(KeyDef("0", RpnKey.DIGIT_0), KeyDef(".", RpnKey.DOT)),
)

internal val SHIFTED_ROWS: List<List<KeyDef?>> = listOf(
    listOf(
        KeyDef("clr", RpnKey.CLEAR), KeyDef("shft", togglesShift = true),
        KeyDef("X<>Y", RpnKey.SWAP_XY), KeyDef("y^x", RpnKey.POWER),
    ),
    listOf(
        KeyDef("tan", RpnKey.TAN), KeyDef("e^x", RpnKey.EXP),
        KeyDef("x√y", RpnKey.ROOT), KeyDef("x²", RpnKey.SQUARE),
    ),
    listOf(
        KeyDef("atan", RpnKey.ATAN), KeyDef("ln x", RpnKey.LN),
        KeyDef("sin", RpnKey.SIN), KeyDef("√", RpnKey.SQRT),
    ),
    listOf(
        KeyDef("acos", RpnKey.ACOS), KeyDef("cos", RpnKey.COS),
        KeyDef("asin", RpnKey.ASIN), KeyDef("entr", RpnKey.ENTER),
    ),
    listOf(KeyDef("1/x", RpnKey.INVERSE), KeyDef("+/-", RpnKey.NEGATE)),
)

/**
 * Root composable: hosts the calculator, the full-screen stack viewer
 * destination and the zero-footprint bottom-edge About dialog.
 */
@Composable
fun RpnApp(haptics: HapticHelper) {
    val viewModel: RpnViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()
    var showStackViewer by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onBottomEdgeSwipeUp {
                haptics.actionClick()
                showAbout = true
            },
    ) {
        if (showStackViewer) {
            StackViewerScreen(
                registers = uiState.registers,
                onDismissRequest = { showStackViewer = false },
            )
        } else {
            RpnCalculatorScreen(
                uiState = uiState,
                haptics = haptics,
                onKey = viewModel::onKey,
                onOpenStackViewer = { showStackViewer = true },
            )
        }
    }

    WearAboutDialog(
        showDialog = showAbout,
        onDismissRequest = { showAbout = false },
    )
}

/** Interactive calculator screen with latched shift state. */
@Composable
fun RpnCalculatorScreen(
    uiState: RpnUiState,
    haptics: HapticHelper,
    onKey: (RpnKey) -> Unit,
    onOpenStackViewer: () -> Unit,
) {
    var shifted by rememberSaveable { mutableStateOf(false) }
    CalculatorContent(
        uiState = uiState,
        shifted = shifted,
        onShiftedChange = { shifted = it },
        haptics = haptics,
        onKey = onKey,
        onOpenStackViewer = onOpenStackViewer,
    )
}

/**
 * Dual-layer 5-row key matrix with the Z/Y/X readout and header actions.
 * [shifted] is hoisted so previews can render the secondary layer.
 * Sized for a ~226 dp round viewport (450 px @ ~2x density).
 */
@Composable
internal fun CalculatorContent(
    uiState: RpnUiState,
    shifted: Boolean,
    onShiftedChange: (Boolean) -> Unit,
    haptics: HapticHelper,
    onKey: (RpnKey) -> Unit,
    onOpenStackViewer: () -> Unit,
) {
    val rows = if (shifted) SHIFTED_ROWS else UNSHIFTED_ROWS

    fun dispatch(def: KeyDef?) {
        if (def == null) return
        when {
            def.togglesShift -> {
                haptics.heavyClick()
                onShiftedChange(!shifted)
            }
            def.opensStackViewer -> {
                haptics.actionClick()
                onOpenStackViewer()
            }
            def.isBackspace -> {
                haptics.keyPress()
                onKey(RpnKey.BACKSPACE)
            }
            def.rpnKey != null -> {
                when (def.rpnKey) {
                    RpnKey.ENTER, RpnKey.DROP, RpnKey.CLEAR, RpnKey.SWAP_XY, RpnKey.NEGATE ->
                        haptics.actionClick()
                    else -> haptics.keyPress()
                }
                onKey(def.rpnKey)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header: stack inspector (L), Z/Y/X readout, backspace.
        // Pulled inward: the circle is narrow at this height.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SmallKey(label = "L", onClick = { dispatch(KeyDef("L", opensStackViewer = true)) })
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RegisterText(text = "Z ${uiState.zDisplay}", fontSize = 7.sp, bold = false)
                RegisterText(text = "Y ${uiState.yDisplay}", fontSize = 7.sp, bold = false)
                RegisterText(text = uiState.xDisplay, fontSize = 15.sp, bold = true)
            }
            SmallKey(
                label = "<x]",
                onClick = { dispatch(KeyDef("<x]", isBackspace = true)) },
            )
        }

        rows.forEachIndexed { rowIndex, row ->
            // Radial insets per row: keep every key inside the circle at its height.
            val horizontalInset = when (rowIndex) {
                0 -> 10.dp
                1 -> 6.dp
                3 -> 14.dp
                4 -> 46.dp
                else -> 6.dp
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalInset),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                row.forEach { def ->
                    KeypadButton(
                        def = def,
                        shifted = shifted,
                        onClick = { dispatch(def) },
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp),
                    )
                }
            }
        }

        // Bottom-edge gesture hint: a literal little line to pull up on.
        Box(
            Modifier
                .padding(top = 4.dp)
                .width(48.dp)
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.4f)),
        )
    }
}

@Composable
private fun RegisterText(text: String, fontSize: TextUnit, bold: Boolean) {
    Text(
        text = text,
        fontSize = fontSize,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun SmallKey(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .width(34.dp)
            .height(22.dp),
        contentPadding = PaddingValues(1.dp),
    ) {
        Text(
            text = label,
            fontSize = 8.sp,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun KeypadButton(
    def: KeyDef?,
    shifted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (def == null) {
        androidx.compose.foundation.layout.Spacer(modifier)
        return
    }
    val isShiftKey = def.togglesShift
    val colors = if (isShiftKey && shifted) {
        // Latched shift key: inverted background/foreground.
        ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = Color.Black,
        )
    } else {
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = colors,
        contentPadding = PaddingValues(1.dp),
    ) {
        Text(
            text = def.label,
            fontSize = 10.sp,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
