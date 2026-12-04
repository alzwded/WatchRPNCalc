/*
 * Copyright (c) 2026 Vlad Meșco
 *
 * RPNCalc — a standalone Wear OS RPN calculator.
 *
 * BSD 2-Clause License; see the LICENSE file for the full text.
 */

package alzwded.rpncalc.engine

/** All calculator keys dispatchable to [RpnEngine]. */
enum class RpnKey {
    DIGIT_0, DIGIT_1, DIGIT_2, DIGIT_3, DIGIT_4,
    DIGIT_5, DIGIT_6, DIGIT_7, DIGIT_8, DIGIT_9,
    DOT,
    BACKSPACE,
    ENTER,
    DROP,
    CLEAR,
    SWAP_XY,
    ADD, SUBTRACT, MULTIPLY, DIVIDE,
    POWER, ROOT,
    SIN, COS, TAN, ASIN, ACOS, ATAN,
    EXP, LN,
    SQRT, SQUARE, INVERSE,
    NEGATE,
}
