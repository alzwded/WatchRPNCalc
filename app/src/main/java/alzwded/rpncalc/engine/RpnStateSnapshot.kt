/*
 * Copyright (c) 2026 Vlad Meșco
 *
 * RPNCalc — a standalone Wear OS RPN calculator.
 *
 * BSD 2-Clause License; see the LICENSE file for the full text.
 */

package alzwded.rpncalc.engine

/**
 * Type-safe engine state snapshot, persisted via SavedStateHandle.
 * Stack values are kept as plain decimal strings.
 */
data class RpnStateSnapshot(
    val stack: List<String>,
    val activeBuffer: String?,
    val isReplaceMode: Boolean,
    val liftEnabled: Boolean,
)
