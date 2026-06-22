package com.holoraperformance.shielddns.service.aidl

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/** Live counters surfaced to the dashboard via AIDL polling. */
@Parcelize
data class RealtimeStats(
    val blockedToday: Long,
    val totalQueries: Long,
    val avgLatencyMs: Int,
    val activeChains: Int,
    val bufferSize: Int,
) : Parcelable
