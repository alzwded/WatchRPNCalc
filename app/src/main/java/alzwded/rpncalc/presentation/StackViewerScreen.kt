/*
 * Copyright (c) 2026 Vlad Meșco
 *
 * RPNCalc — a standalone Wear OS RPN calculator.
 *
 * BSD 2-Clause License; see the LICENSE file for the full text.
 */

package alzwded.rpncalc.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.foundation.rotary.rotaryScrollable
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Dialog
import androidx.wear.compose.material3.Text

/**
 * Full-screen 64-register stack inspector, presented as a Wear dialog so the
 * hardware back button dismisses it instead of leaving the app. The rotary
 * crown scrolls the plain (transformation-free) list.
 */
@Composable
fun StackViewerScreen(
    registers: List<String>,
    onDismissRequest: () -> Unit,
) {
    Dialog(
        visible = true,
        onDismissRequest = onDismissRequest,
    ) {
        StackViewerContent(
            registers = registers,
            onDismissRequest = onDismissRequest,
        )
    }
}

/**
 * Dialog body, extracted so previews can render it directly — layoutlib does
 * not composite Wear Dialog windows into preview renders.
 */
@Composable
internal fun StackViewerContent(
    registers: List<String>,
    onDismissRequest: () -> Unit,
) {
    val scrollState = rememberScrollState()
    val focusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .rotaryScrollable(
                behavior = RotaryScrollableDefaults.behavior(scrollableState = scrollState),
                focusRequester = focusRequester,
            )
            .verticalScroll(scrollState)
            .padding(start = 32.dp, end = 32.dp, top = 36.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Stack  (R0 = X)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onDismissRequest,
                modifier = Modifier
                    .width(44.dp)
                    .padding(0.dp),
                contentPadding = PaddingValues(1.dp),
            ) {
                Text(
                    text = "Close",
                    fontSize = 8.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        registers.forEachIndexed { index, value ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "R$index",
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.55f),
                )
                Text(
                    text = value,
                    fontSize = 10.sp,
                    fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
                    color = Color.White,
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
}
