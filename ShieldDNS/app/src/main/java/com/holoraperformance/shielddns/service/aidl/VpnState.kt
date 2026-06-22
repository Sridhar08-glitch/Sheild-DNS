package com.holoraperformance.shielddns.service.aidl

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Snapshot of VPN service status, returned across the AIDL boundary to the UI.
 * [status] values: 0=STOPPED, 1=CONNECTING, 2=RUNNING, 3=RECONNECTING, 4=PAUSED,
 * 5=ERROR.
 */
@Parcelize
data class VpnState(
    val status: Int,
    val mode: Int,
    val level: Int,
    val killSwitch: Boolean,
    val providerName: String,
    val cpuLoad: Int,           // 0=low,1=moderate,2=high (Full-VPN CPU proxy)
    val errorMessage: String?,
) : Parcelable {
    companion object {
        const val STOPPED = 0
        const val CONNECTING = 1
        const val RUNNING = 2
        const val RECONNECTING = 3
        const val PAUSED = 4
        const val ERROR = 5
    }
}
