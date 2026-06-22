package com.holoraperformance.shielddns.service.aidl

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * A DNS event marshalled across the AIDL boundary for the Logs / Timeline UI.
 * [appUid] uses -1 to represent "unknown". [result]: 0=ALLOWED, 1=BLOCKED,
 * 2=QUARANTINED, 3=SERVFAIL.
 */
@Parcelize
data class DnsEventParcel(
    val timestampMs: Long,
    val domain: String,
    val queryType: Int,
    val registrableDomain: String,
    val appUid: Int,
    val resolverUsed: String,
    val result: Int,
    val riskScore: Int,
    val resolvedIp: String?,
    val chainId: String?,
) : Parcelable
