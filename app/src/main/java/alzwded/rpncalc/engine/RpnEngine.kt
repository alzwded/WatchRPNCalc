/*
 * Copyright (c) 2026 Vlad Meșco
 *
 * RPNCalc — a standalone Wear OS RPN calculator.
 *
 * BSD 2-Clause License; see the LICENSE file for the full text.
 */

package alzwded.rpncalc.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Pure JVM RPN calculation engine. Zero android.* dependencies.
 *
 * Owns a 64-level register stack, the input buffer state machine, and all
 * arithmetic with the fixed-point boundary rules of the Rev 5 specification.
 */
class RpnEngine {

    companion object {
        const val STACK_SIZE = 64
        val COMPUTATION_CTX = MathContext(12, RoundingMode.HALF_UP)
        val DISPLAY_SCALE = 10
        val ZERO = BigDecimal("0.0000000000")
        val CLAMP_MAX = BigDecimal("9999999999.0000000000")
        private val CLAMP_LIMIT = CLAMP_MAX
    }

    /** Register stack, index 0 = X, capped at [STACK_SIZE]. All values quantized. */
    var stack: List<BigDecimal> = List(STACK_SIZE) { ZERO }
        private set

    /** Visual input buffer while entering a number (may hold "0." or "-"); null in replace mode. */
    var activeBuffer: String? = null
        private set

    /** True when the engine is not in active digit entry. */
    var isReplaceMode: Boolean = true
        private set

    /** True when the next digit entry must lift the stack (X -> Y). */
    var liftEnabled: Boolean = false
        private set

    // region Key dispatch

    fun press(key: RpnKey) {
        when (key) {
            RpnKey.DIGIT_0 -> inputDigit('0')
            RpnKey.DIGIT_1 -> inputDigit('1')
            RpnKey.DIGIT_2 -> inputDigit('2')
            RpnKey.DIGIT_3 -> inputDigit('3')
            RpnKey.DIGIT_4 -> inputDigit('4')
            RpnKey.DIGIT_5 -> inputDigit('5')
            RpnKey.DIGIT_6 -> inputDigit('6')
            RpnKey.DIGIT_7 -> inputDigit('7')
            RpnKey.DIGIT_8 -> inputDigit('8')
            RpnKey.DIGIT_9 -> inputDigit('9')
            RpnKey.DOT -> inputDot()
            RpnKey.BACKSPACE -> backspace()
            RpnKey.ENTER -> enter()
            RpnKey.DROP -> drop()
            RpnKey.CLEAR -> clear()
            RpnKey.SWAP_XY -> swapXY()
            RpnKey.ADD -> add()
            RpnKey.SUBTRACT -> subtract()
            RpnKey.MULTIPLY -> multiply()
            RpnKey.DIVIDE -> divide()
            RpnKey.POWER -> power()
            RpnKey.ROOT -> root()
            RpnKey.SIN -> sin()
            RpnKey.COS -> cos()
            RpnKey.TAN -> tan()
            RpnKey.ASIN -> asin()
            RpnKey.ACOS -> acos()
            RpnKey.ATAN -> atan()
            RpnKey.EXP -> exp()
            RpnKey.LN -> ln()
            RpnKey.SQRT -> sqrt()
            RpnKey.SQUARE -> square()
            RpnKey.INVERSE -> inverse()
            RpnKey.NEGATE -> negate()
        }
    }

    // endregion

    // region Snapshot (for SavedStateHandle persistence)

    fun toSnapshot(): RpnStateSnapshot = RpnStateSnapshot(
        stack = stack.map { it.toPlainString() },
        activeBuffer = activeBuffer,
        isReplaceMode = isReplaceMode,
        liftEnabled = liftEnabled,
    )

    fun restoreFromSnapshot(snapshot: RpnStateSnapshot) {
        stack = List(STACK_SIZE) { i ->
            snapshot.stack.getOrNull(i)?.let { quantize(BigDecimal(it)) } ?: ZERO
        }
        activeBuffer = snapshot.activeBuffer
        isReplaceMode = snapshot.isReplaceMode
        liftEnabled = snapshot.liftEnabled
    }

    // endregion

    // region Input buffer state machine

    fun inputDigit(digit: Char) {
        require(digit in '0'..'9')
        if (isReplaceMode) {
            if (liftEnabled) {
                lift()
            }
            activeBuffer = digit.toString()
            isReplaceMode = false
        } else {
            val buf = activeBuffer ?: ""
            activeBuffer = when {
                buf == "0" -> digit.toString()
                buf == "-0" -> "-$digit"
                else -> buf + digit
            }
        }
        syncBufferToX()
    }

    fun inputDot() {
        if (isReplaceMode) {
            if (liftEnabled) {
                lift()
            }
            activeBuffer = "0."
            isReplaceMode = false
        } else {
            val buf = activeBuffer ?: ""
            // Strict single decimal point rule: successive taps ignored.
            if (!buf.contains('.')) {
                activeBuffer = if (buf.isEmpty()) "0." else "$buf."
            }
        }
        syncBufferToX()
    }

    fun backspace() {
        if (isReplaceMode) {
            // Zero the active accumulator without popping or shifting indices 1..63.
            activeBuffer = null
            store(0, ZERO)
            liftEnabled = false
        } else {
            val buf = activeBuffer ?: return
            val stripped = buf.dropLast(1)
            if (stripped.isEmpty() || stripped == "-") {
                activeBuffer = null
                store(0, ZERO)
                isReplaceMode = true
            } else {
                activeBuffer = stripped
                syncBufferToX()
            }
        }
    }

    fun negate() {
        if (isReplaceMode) {
            store(0, stack[0].negate())
            liftEnabled = true
        } else {
            val buf = activeBuffer ?: ""
            activeBuffer = if (buf.startsWith("-")) buf.drop(1) else "-$buf"
            syncBufferToX()
        }
    }

    private fun syncBufferToX() {
        val buf = activeBuffer ?: return
        val value = parseBuffer(buf)
        store(0, value)
    }

    private fun parseBuffer(buf: String): BigDecimal {
        if (buf == "-" || buf.isEmpty()) return ZERO
        val parsed = buf.toBigDecimalOrNull() ?: return ZERO
        return quantize(parsed)
    }

    // endregion

    // region Stack operations

    /** entr: duplicate X into Y, shift registers upward, drop R63. */
    fun enter() {
        commitBuffer()
        stack = listOf(stack[0]) + stack.dropLast(1)
        isReplaceMode = true
        liftEnabled = false
    }

    /** drop: discard X, shift stack downward, pad bottom with zero. */
    fun drop() {
        commitBuffer()
        stack = stack.drop(1) + ZERO
        isReplaceMode = true
        liftEnabled = false
    }

    /** clr: reset all 64 registers to zero. */
    fun clear() {
        stack = List(STACK_SIZE) { ZERO }
        activeBuffer = null
        isReplaceMode = true
        liftEnabled = false
    }

    /** X<>Y: swap registers X and Y; indices 2..63 unchanged. */
    fun swapXY() {
        commitBuffer()
        val s = stack.toMutableList()
        val tmp = s[0]
        s[0] = s[1]
        s[1] = tmp
        stack = s
    }

    // endregion

    // region Binary operations: R = f(Y, X), result in X, stack collapses

    fun add() = binary { y, x -> y.add(x, COMPUTATION_CTX) }

    fun subtract() = binary { y, x -> y.subtract(x, COMPUTATION_CTX) }

    fun multiply() = binary { y, x -> y.multiply(x, COMPUTATION_CTX) }

    fun divide() = binary { y, x ->
        if (x.signum() == 0) {
            // Division by zero: clamp to +/-MAX by numerator sign, 0/0 coerces to 0.
            when (y.signum()) {
                0 -> ZERO
                else -> if (y.signum() > 0) CLAMP_MAX else CLAMP_MAX.negate()
            }
        } else {
            y.divide(x, COMPUTATION_CTX)
        }
    }

    /** y^x via Double bridge. */
    fun power() = binary { y, x ->
        fromDoubleBridge(Math.pow(y.toDouble(), x.toDouble()))
    }

    /** x-th root of y via Double bridge. */
    fun root() = binary { y, x ->
        if (x.signum() == 0) {
            ZERO
        } else {
            fromDoubleBridge(Math.pow(y.toDouble(), 1.0 / x.toDouble()))
        }
    }

    private fun binary(op: (BigDecimal, BigDecimal) -> BigDecimal) {
        commitBuffer()
        val x = stack[0]
        val y = stack[1]
        val result = clamp(op(y, x).setScale(DISPLAY_SCALE, RoundingMode.HALF_UP))
        // Result into X; stack collapses (Z -> Y), bottom pulls zero.
        stack = listOf(result) + stack.drop(2) + ZERO
        isReplaceMode = true
        liftEnabled = true
    }

    // endregion

    // region Unary operations: X <- f(X), indices 1..63 unchanged

    fun sin() = unaryDouble { Math.sin(it) }
    fun cos() = unaryDouble { Math.cos(it) }
    fun tan() = unaryDouble { Math.tan(it) }

    fun asin() = unaryDouble { Math.asin(it.coerceIn(-1.0, 1.0)) }
    fun acos() = unaryDouble { Math.acos(it.coerceIn(-1.0, 1.0)) }
    fun atan() = unaryDouble { Math.atan(it) }

    fun exp() = unaryDouble { Math.exp(it) }
    fun ln() = unaryDouble { Math.log(it) }

    fun sqrt() {
        commitBuffer()
        val x = stack[0]
        // Imaginary result evaluated as real equivalent: sqrt(-x) => sqrt(|x|).
        val magnitude = x.abs()
        val result = if (magnitude.signum() == 0) {
            ZERO
        } else {
            magnitude.sqrt(COMPUTATION_CTX)
        }
        store(0, clamp(result))
        isReplaceMode = true
        liftEnabled = true
    }

    fun square() {
        commitBuffer()
        store(0, clamp(stack[0].multiply(stack[0], COMPUTATION_CTX)))
        isReplaceMode = true
        liftEnabled = true
    }

    fun inverse() {
        commitBuffer()
        val x = stack[0]
        val result = if (x.signum() == 0) {
            // 1/0: positive numerator clamps to +MAX.
            CLAMP_MAX
        } else {
            BigDecimal.ONE.divide(x, COMPUTATION_CTX)
        }
        store(0, clamp(result))
        isReplaceMode = true
        liftEnabled = true
    }

    private fun unaryDouble(op: (Double) -> Double) {
        commitBuffer()
        store(0, fromDoubleBridge(op(stack[0].toDouble())))
        isReplaceMode = true
        liftEnabled = true
    }

    // endregion

    // region Helpers

    /** Flush any in-progress buffer so the X register is authoritative. */
    private fun commitBuffer() {
        if (!isReplaceMode) {
            activeBuffer = null
            isReplaceMode = true
        }
    }

    /** Auto-lift on digit entry: Y -> Z, X -> Y, R63 dropped. */
    private fun lift() {
        stack = listOf(stack[0]) + stack.dropLast(1)
    }

    /** Write [value] to register [index], quantized to fixed-point representation. */
    private fun store(index: Int, value: BigDecimal) {
        val s = stack.toMutableList()
        s[index] = quantize(value)
        stack = s
    }

    /** Round to the fixed-point grid and clamp to the +/-MAX boundary. */
    private fun quantize(value: BigDecimal): BigDecimal = clamp(value.setScale(DISPLAY_SCALE, RoundingMode.HALF_UP))

    private fun clamp(value: BigDecimal): BigDecimal = when {
        value > CLAMP_LIMIT -> CLAMP_MAX
        value < CLAMP_LIMIT.negate() -> CLAMP_MAX.negate()
        else -> value
    }

    /**
     * Bridge a Double result back to BigDecimal with explicit boundary handling:
     * NaN coerces to 0, +/-Infinity and overflow clamp to +/-MAX.
     */
    private fun fromDoubleBridge(d: Double): BigDecimal = when {
        d.isNaN() -> ZERO
        d.isInfinite() || kotlin.math.abs(d) > CLAMP_LIMIT.toDouble() ->
            if (d < 0) CLAMP_MAX.negate() else CLAMP_MAX
        else -> BigDecimal.valueOf(d).setScale(DISPLAY_SCALE, RoundingMode.HALF_UP)
    }

    // endregion
}
