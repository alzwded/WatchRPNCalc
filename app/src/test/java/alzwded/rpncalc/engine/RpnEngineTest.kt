/*
 * Copyright (c) 2026 Vlad Meșco
 *
 * RPNCalc — a standalone Wear OS RPN calculator.
 *
 * BSD 2-Clause License; see the LICENSE file for the full text.
 */

package alzwded.rpncalc.engine

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

class RpnEngineTest {

    private lateinit var engine: RpnEngine

    @Before
    fun setUp() {
        engine = RpnEngine()
    }

    private val max = "9999999999.0000000000"
    private val negMax = "-9999999999.0000000000"

    /** Push values onto the stack, leaving X = last value, isReplaceMode = true. */
    private fun push(vararg values: String) {
        for (v in values) {
            engine.inputDigitSequence(v)
            engine.enter()
        }
        // Cancel the final enter's duplicate of X so Y keeps the previous push.
        if (values.isNotEmpty()) engine.drop()
    }

    private fun RpnEngine.inputDigitSequence(text: String) {
        var negateAfter = false
        for (c in text) {
            when {
                c == '-' -> negateAfter = true
                c == '.' -> inputDot()
                else -> inputDigit(c)
            }
        }
        if (negateAfter) negate()
    }

    private fun x() = engine.stack[0].toPlainString()
    private fun y() = engine.stack[1].toPlainString()

    // region Fixed-point accuracy

    @Test
    fun `0_1 plus 0_9 equals exactly 1_0000000000`() {
        engine.inputDigitSequence("0.1")
        engine.enter()
        engine.inputDigitSequence("0.9")
        engine.add()
        assertEquals("1.0000000000", x())
    }

    @Test
    fun `division produces 10-decimal fixed point`() {
        push("1", "3")
        engine.divide()
        assertEquals("0.3333333333", x())
    }

    // endregion

    // region Stack cap

    @Test
    fun `pushing 65 items keeps latest at X and drops first item at R63`() {
        for (i in 1..65) {
            engine.inputDigitSequence(i.toString())
            engine.enter()
        }
        // 65 enters: X duplicated 65 times, first item (1) then second item (2)
        // sequentially evicted from R63.
        assertEquals("65.0000000000", x())
        assertEquals("65.0000000000", y())
        assertEquals("3.0000000000", engine.stack[63].toPlainString())
    }

    @Test
    fun `stack is pre-initialized to 64 zero registers`() {
        assertEquals(RpnEngine.STACK_SIZE, engine.stack.size)
        engine.stack.forEach { assertEquals(BigDecimal("0.0000000000"), it) }
    }

    // endregion

    // region Division by zero clamping

    @Test
    fun `12 divided by 0 clamps to plus max`() {
        push("12", "0")
        engine.divide()
        assertEquals(max, x())
    }

    @Test
    fun `-5 divided by 0 clamps to minus max`() {
        push("-5", "0")
        engine.divide()
        assertEquals(negMax, x())
    }

    @Test
    fun `0 divided by 0 coerces to zero`() {
        push("0", "0")
        engine.divide()
        assertEquals("0.0000000000", x())
    }

    // endregion

    // region Overflow / NaN / domain rules

    @Test
    fun `overflow clamps to plus max`() {
        push(max, "2")
        engine.multiply()
        assertEquals(max, x())
    }

    @Test
    fun `underflow clamps to minus max`() {
        push(negMax, "2")
        engine.multiply()
        assertEquals(negMax, x())
    }

    @Test
    fun `e to a huge power clamps to plus max`() {
        push("1000")
        engine.exp()
        assertEquals(max, x())
    }

    @Test
    fun `ln of 0 clamps to minus max`() {
        push("0")
        engine.ln()
        assertEquals(negMax, x())
    }

    @Test
    fun `ln of negative coerces NaN to zero`() {
        push("-1")
        engine.ln()
        assertEquals("0.0000000000", x())
    }

    @Test
    fun `sqrt of negative evaluates on absolute value`() {
        push("-4")
        engine.sqrt()
        assertEquals("2.0000000000", x())
    }

    @Test
    fun `sqrt of -1 equals 1`() {
        push("-1")
        engine.sqrt()
        assertEquals("1.0000000000", x())
    }

    @Test
    fun `asin clamps argument outside domain`() {
        push("2")
        engine.asin()
        assertEquals("1.5707963268", x()) // asin(1) = pi/2
    }

    @Test
    fun `acos clamps argument outside domain`() {
        push("-2")
        engine.acos()
        assertEquals("3.1415926536", x()) // acos(-1) = pi
    }

    @Test
    fun `trigonometry operates in radians`() {
        push("3.14159265358979")
        engine.sin()
        assertEquals("0.0000000000", x())
    }

    @Test
    fun `tan of pi over 2 clamps to max not error`() {
        // Slightly below pi/2 so tan is positive-huge and clamps to +MAX.
        push("1.5707963267")
        engine.tan()
        assertEquals(max, x())
    }

    @Test
    fun `negative base with fractional exponent coerces NaN to zero`() {
        push("-8", "0.5")
        engine.power()
        assertEquals("0.0000000000", x())
    }

    @Test
    fun `inverse of zero clamps to plus max`() {
        push("0")
        engine.inverse()
        assertEquals(max, x())
    }

    // endregion

    // region Stack transformations

    @Test
    fun `enter duplicates X into Y and sets replace mode`() {
        push("5")
        engine.enter()
        assertEquals("5.0000000000", x())
        assertEquals("5.0000000000", y())
        assertEquals(true, engine.isReplaceMode)
        assertEquals(false, engine.liftEnabled)
    }

    @Test
    fun `drop discards X and shifts stack down`() {
        push("1", "2", "3")
        engine.drop()
        assertEquals("2.0000000000", x())
        assertEquals("1.0000000000", y())
        assertEquals(true, engine.isReplaceMode)
    }

    @Test
    fun `clear resets all 64 registers`() {
        push("7", "8")
        engine.clear()
        assertEquals(RpnEngine.STACK_SIZE, engine.stack.size)
        engine.stack.forEach { assertEquals(BigDecimal("0.0000000000"), it) }
        assertEquals(true, engine.isReplaceMode)
    }

    @Test
    fun `swap exchanges X and Y only`() {
        push("1", "2", "3")
        engine.swapXY()
        assertEquals("2.0000000000", x())
        assertEquals("3.0000000000", y())
        assertEquals("1.0000000000", engine.stack[2].toPlainString())
    }

    @Test
    fun `binary operation collapses stack`() {
        push("10", "20", "30")
        engine.add()
        assertEquals("50.0000000000", x())
        assertEquals("10.0000000000", y())
        assertEquals("0.0000000000", engine.stack[2].toPlainString())
        assertEquals(true, engine.liftEnabled)
    }

    @Test
    fun `unary operation leaves indices 1-63 unchanged`() {
        push("4", "9")
        engine.sqrt()
        assertEquals("3.0000000000", x())
        assertEquals("4.0000000000", y())
    }

    @Test
    fun `y to x power computes correctly`() {
        push("2", "10")
        engine.power()
        assertEquals("1024.0000000000", x())
    }

    @Test
    fun `x root of y computes correctly`() {
        push("27", "3")
        engine.root()
        assertEquals("3.0000000000", x())
    }

    @Test
    fun `subtract is Y minus X`() {
        push("3", "10")
        engine.subtract()
        assertEquals("-7.0000000000", x())
    }

    // endregion

    // region Stack lift logic (acceptance sequence)

    @Test
    fun `sequence 2 entr 3 plus then 4 yields X=4 Y=5`() {
        engine.inputDigitSequence("2")
        engine.enter()
        engine.inputDigitSequence("3")
        engine.add()
        engine.inputDigitSequence("4")
        assertEquals("4.0000000000", x())
        assertEquals("5.0000000000", y())
    }

    @Test
    fun `digit after binary result lifts the stack`() {
        engine.inputDigitSequence("1")
        engine.enter()
        engine.inputDigitSequence("2")
        engine.add()
        assertEquals(true, engine.liftEnabled)
        engine.inputDigitSequence("7")
        assertEquals("7.0000000000", x())
        assertEquals("3.0000000000", y())
    }

    // endregion

    // region Input buffer state machine

    @Test
    fun `decimal point tap is ignored after first`() {
        engine.inputDigitSequence("1")
        engine.inputDot()
        engine.inputDot()
        engine.inputDigitSequence("5")
        assertEquals("1.5", engine.activeBuffer)
    }

    @Test
    fun `leading dot becomes 0 dot`() {
        engine.inputDot()
        assertEquals("0.", engine.activeBuffer)
        assertEquals("0.0000000000", x())
    }

    @Test
    fun `backspace strips trailing character`() {
        engine.inputDigitSequence("123")
        engine.backspace()
        assertEquals("12", engine.activeBuffer)
    }

    @Test
    fun `backspace to empty resets X and returns to replace mode`() {
        engine.inputDigitSequence("9")
        engine.backspace()
        assertEquals(null, engine.activeBuffer)
        assertEquals(true, engine.isReplaceMode)
        assertEquals("0.0000000000", x())
    }

    @Test
    fun `backspace in replace mode zeroes X without shifting stack`() {
        push("5", "7")
        engine.backspace()
        assertEquals("0.0000000000", x())
        assertEquals("5.0000000000", y())
        assertEquals(false, engine.liftEnabled)
    }

    @Test
    fun `backspace removing decimal point resumes integer entry`() {
        engine.inputDigitSequence("1.5")
        engine.backspace()
        assertEquals("1.", engine.activeBuffer)
        engine.backspace()
        assertEquals("1", engine.activeBuffer)
        engine.inputDigitSequence("2")
        assertEquals("12", engine.activeBuffer)
    }

    @Test
    fun `negate toggles leading sign during entry`() {
        engine.inputDigitSequence("5")
        engine.negate()
        assertEquals("-5", engine.activeBuffer)
        engine.negate()
        assertEquals("5", engine.activeBuffer)
        assertEquals(false, engine.liftEnabled)
    }

    @Test
    fun `negate in replace mode negates register X`() {
        push("5")
        engine.negate()
        assertEquals("-5.0000000000", x())
        assertEquals(true, engine.isReplaceMode)
    }

    @Test
    fun `leading zeros collapse during entry`() {
        engine.inputDigitSequence("0")
        engine.inputDigitSequence("5")
        assertEquals("5", engine.activeBuffer)
    }

    @Test
    fun `buffer value above clamp limit quantizes into X`() {
        engine.inputDigitSequence("99999999999")
        assertEquals(max, x())
    }

    // endregion

    // region Snapshot round-trip

    @Test
    fun `snapshot and restore reproduce engine state exactly`() {
        push("2.5")
        engine.inputDigitSequence("123.")
        val snapshot = engine.toSnapshot()

        val restored = RpnEngine()
        restored.restoreFromSnapshot(snapshot)

        assertEquals(engine.stack, restored.stack)
        assertEquals("123.", restored.activeBuffer)
        assertEquals(engine.isReplaceMode, restored.isReplaceMode)
        assertEquals(engine.liftEnabled, restored.liftEnabled)
    }

    // endregion
}
