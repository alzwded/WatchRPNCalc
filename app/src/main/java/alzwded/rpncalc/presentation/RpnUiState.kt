/*
 * Copyright (c) 2026 Vlad Meșco
 *
 * RPNCalc — a standalone Wear OS RPN calculator.
 *
 * BSD 2-Clause License; see the LICENSE file for the full text.
 */

package alzwded.rpncalc.presentation

import android.os.Parcelable

/**
 * Immutable UI state for the calculator screen.
 *
 * [xDisplay] holds the raw in-progress entry buffer when present (e.g. "123."),
 * otherwise the formatted X register.
 */
data class RpnUiState(
    val xDisplay: String,
    val yDisplay: String,
    val zDisplay: String,
    /** All 64 registers formatted, index 0 = X. */
    val registers: List<String>,
)

/**
 * Type-safe engine snapshot persisted in SavedStateHandle across process death.
 *
 * Hand-written Parcelable: AGP 9 built-in Kotlin does not wire the KGP
 * parcelize subplugin, so the generated implementation is spelled out here.
 */
data class RpnStateSnapshot(
    val stack: List<String>,
    val activeBuffer: String?,
    val isReplaceMode: Boolean,
    val liftEnabled: Boolean,
) : Parcelable {

    private constructor(parcel: android.os.Parcel) : this(
        stack = parcel.createStringArrayList().orEmpty(),
        activeBuffer = parcel.readString(),
        isReplaceMode = parcel.readByte() != 0.toByte(),
        liftEnabled = parcel.readByte() != 0.toByte(),
    )

    override fun writeToParcel(parcel: android.os.Parcel, flags: Int) {
        parcel.writeStringList(stack)
        parcel.writeString(activeBuffer)
        parcel.writeByte(if (isReplaceMode) 1 else 0)
        parcel.writeByte(if (liftEnabled) 1 else 0)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<RpnStateSnapshot> {
        override fun createFromParcel(parcel: android.os.Parcel): RpnStateSnapshot =
            RpnStateSnapshot(parcel)

        override fun newArray(size: Int): Array<RpnStateSnapshot?> = arrayOfNulls(size)
    }
}
