package com.holoraperformance.shielddns.service.aidl

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class ChainHopParcel(
    val domain: String,
    val resolvedIp: String?,
    val riskScore: Int,
    val gapMs: Long,
) : Parcelable

/** [confidence]: 0=LOW, 1=MEDIUM, 2=HIGH. */
@Parcelize
data class RedirectChainParcel(
    val chainId: String,
    val confidence: Int,
    val hops: List<ChainHopParcel>,
) : Parcelable
