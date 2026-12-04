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
