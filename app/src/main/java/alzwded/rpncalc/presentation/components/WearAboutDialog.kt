package alzwded.rpncalc.presentation.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.foundation.rotary.rotaryScrollable
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Dialog
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text

/**
 * In-engine About dialog hosted entirely within MainActivity (no secondary
 * activity). Rotary crown scrolling is bound to the TransformingLazyColumn.
 */
@Composable
fun WearAboutDialog(
    showDialog: Boolean,
    onDismissRequest: () -> Unit,
) {
    Dialog(
        visible = showDialog,
        onDismissRequest = onDismissRequest,
    ) {
        AboutDialogContent(onDismissRequest = onDismissRequest)
    }
}

/**
 * Dialog body, extracted so previews can render it directly — layoutlib does
 * not composite Wear Dialog windows into preview renders.
 */
@Composable
internal fun AboutDialogContent(onDismissRequest: () -> Unit) {
    val listState = rememberTransformingLazyColumnState()
    val focusRequester = remember { FocusRequester() }

    TransformingLazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .rotaryScrollable(
                behavior = RotaryScrollableDefaults.behavior(scrollableState = listState),
                focusRequester = focusRequester,
            ),
    ) {
        item {
            ListHeader {
                Text(
                    text = "RPN Calc",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        item {
            Text(
                text = "v1.0.0 (Rev 5 Specification)",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Text(
                text = "Engine: 64-Level BigDecimal\nPrecision: 10 Decimals\nStandalone Wear OS",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
        }
        item {
            Button(
                onClick = onDismissRequest,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            ) {
                Text(text = "Close")
            }
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
}
