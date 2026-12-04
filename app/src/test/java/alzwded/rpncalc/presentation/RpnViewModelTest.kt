/*
 * Copyright (c) 2026 Vlad Meșco
 *
 * RPNCalc — a standalone Wear OS RPN calculator.
 *
 * BSD 2-Clause License; see the LICENSE file for the full text.
 */

package alzwded.rpncalc.presentation

import alzwded.rpncalc.engine.RpnKey
import androidx.lifecycle.SavedStateHandle
import org.junit.Assert.assertEquals

import org.junit.Test

class RpnViewModelTest {

    private fun newViewModel(handle: SavedStateHandle = SavedStateHandle()) =
        RpnViewModel(handle)

    @Test
    fun `fresh viewmodel starts with zeroed 64-level stack`() {
        val vm = newViewModel()
        val state = vm.uiState.value
        assertEquals(RpnEngineTotalRegisters, state.registers.size)
        state.registers.forEach { assertEquals("0.0000000000", it) }
        assertEquals("0.0000000000", state.xDisplay)
    }

    @Test
    fun `digit entry reflects buffer in x display and persists snapshot`() {
        val handle = SavedStateHandle()
        val vm = newViewModel(handle)

        vm.onKey(RpnKey.DIGIT_1)
        vm.onKey(RpnKey.DIGIT_2)
        vm.onKey(RpnKey.DIGIT_3)
        vm.onKey(RpnKey.DOT)

        assertEquals("123.", vm.uiState.value.xDisplay)

        val saved = handle.get<RpnStateSnapshot>(RpnViewModel.SNAPSHOT_KEY)
        assertEquals("123.", saved!!.activeBuffer)
        assertEquals(false, saved.isReplaceMode)
    }

    @Test
    fun `process death mid-buffer restores exact stack, buffer and flags`() {
        // Arrange: enter 2.5, entr, then start typing "123." to simulate mid-entry.
        val handle = SavedStateHandle()
        val vm = newViewModel(handle)
        vm.onKey(RpnKey.DIGIT_2)
        vm.onKey(RpnKey.DOT)
        vm.onKey(RpnKey.DIGIT_5)
        vm.onKey(RpnKey.ENTER)
        vm.onKey(RpnKey.DIGIT_1)
        vm.onKey(RpnKey.DIGIT_2)
        vm.onKey(RpnKey.DIGIT_3)
        vm.onKey(RpnKey.DOT)

        val saved = handle.get<RpnStateSnapshot>(RpnViewModel.SNAPSHOT_KEY)!!

        // Simulate process death: a brand-new handle restored from the persisted snapshot.
        val restoredHandle = SavedStateHandle(mapOf(RpnViewModel.SNAPSHOT_KEY to saved))
        val restored = newViewModel(restoredHandle)

        val state = restored.uiState.value
        assertEquals("123.", state.xDisplay)
        assertEquals("2.5000000000", state.yDisplay)
        assertEquals(vm.uiState.value.registers, state.registers)

        // Buffer entry continues seamlessly: 4 -> "123.4", then + computes 123.4 + 2.5.
        restored.onKey(RpnKey.DIGIT_4)
        assertEquals("123.4", restored.uiState.value.xDisplay)
        restored.onKey(RpnKey.ADD)
        assertEquals("125.9000000000", restored.uiState.value.xDisplay)
        assertEquals(RpnEngineTotalRegisters, restored.uiState.value.registers.size)
    }

    @Test
    fun `computed state survives recreation`() {
        val handle = SavedStateHandle()
        val vm = newViewModel(handle)
        vm.onKey(RpnKey.DIGIT_2)
        vm.onKey(RpnKey.ENTER)
        vm.onKey(RpnKey.DIGIT_3)
        vm.onKey(RpnKey.ADD)

        val saved = handle.get<RpnStateSnapshot>(RpnViewModel.SNAPSHOT_KEY)!!
        val restored = newViewModel(SavedStateHandle(mapOf(RpnViewModel.SNAPSHOT_KEY to saved)))

        assertEquals("5.0000000000", restored.uiState.value.xDisplay)
        assertEquals(true, restored.uiState.value.registers.size == RpnEngineTotalRegisters)
    }

    private companion object {
        const val RpnEngineTotalRegisters = 64
    }
}
