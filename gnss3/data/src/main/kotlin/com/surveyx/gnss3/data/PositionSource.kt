package com.surveyx.gnss3.data

import com.surveyx.gnss3.model.PositionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A live grid position (metres in the project's coordinate system) with its status */
data class LivePosition(val e: Double, val n: Double, val z: Double?, val status: PositionStatus)

/** Where positions come from. Until the GNSS engine (R2) is in, there is no position: nothing is invented. */
interface PositionSource {
    val status: StateFlow<PositionStatus>
    val position: StateFlow<LivePosition?>
}

class NoPositionSource : PositionSource {
    override val status: StateFlow<PositionStatus> = MutableStateFlow(PositionStatus())
    override val position: StateFlow<LivePosition?> = MutableStateFlow(null)
}
