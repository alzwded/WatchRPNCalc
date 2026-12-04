/*
 * Copyright (c) 2026 Vlad Meșco
 *
 * RPNCalc — a standalone Wear OS RPN calculator.
 *
 * BSD 2-Clause License; see the LICENSE file for the full text.
 */

package alzwded.rpncalc.presentation

import alzwded.rpncalc.engine.RpnEngine
import alzwded.rpncalc.engine.RpnKey
import alzwded.rpncalc.engine.RpnStateSnapshot as EngineSnapshot
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * UDF/MVI coordinator between the Wear Compose UI and the pure [RpnEngine].
 *
 * Every user event updates the engine, persists a [RpnStateSnapshot] to
 * [SavedStateHandle], and emits a fresh [RpnUiState].
 */
class RpnViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {

    private val engine = RpnEngine()

    private val _uiState: MutableStateFlow<RpnUiState>

    val uiState: StateFlow<RpnUiState>

    init {
        savedStateHandle.get<RpnStateSnapshot>(SNAPSHOT_KEY)?.let { saved ->
            engine.restoreFromSnapshot(
                EngineSnapshot(
                    stack = saved.stack,
                    activeBuffer = saved.activeBuffer,
                    isReplaceMode = saved.isReplaceMode,
                    liftEnabled = saved.liftEnabled,
                )
            )
        }
        _uiState = MutableStateFlow(buildUiState())
        uiState = _uiState.asStateFlow()
    }

    fun onKey(key: RpnKey) {
        engine.press(key)
        persist()
    }

    private fun persist() {
        val snapshot = engine.toSnapshot()
        savedStateHandle[SNAPSHOT_KEY] = RpnStateSnapshot(
            stack = snapshot.stack,
            activeBuffer = snapshot.activeBuffer,
            isReplaceMode = snapshot.isReplaceMode,
            liftEnabled = snapshot.liftEnabled,
        )
        _uiState.value = buildUiState()
    }

    private fun buildUiState(): RpnUiState {
        val stack = engine.stack
        val x = engine.activeBuffer ?: stack[0].toPlainString()
        return RpnUiState(
            xDisplay = x,
            yDisplay = stack[1].toPlainString(),
            zDisplay = stack[2].toPlainString(),
            registers = stack.map { it.toPlainString() },
        )
    }

    companion object {
        const val SNAPSHOT_KEY = "RPN_SNAPSHOT"
    }
}
