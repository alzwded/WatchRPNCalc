/*
 * Copyright (c) 2026 Vlad Meșco
 *
 * RPNCalc — a standalone Wear OS RPN calculator.
 *
 * BSD 2-Clause License; see the LICENSE file for the full text.
 */

package alzwded.rpncalc.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import alzwded.rpncalc.presentation.components.HapticHelper
import alzwded.rpncalc.presentation.theme.RPNCalcTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RPNCalcTheme {
                val haptics = remember { HapticHelper(applicationContext) }
                RpnApp(haptics = haptics)
            }
        }
    }
}
