package com.holoraperformance.shielddns.service.aidl

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/** A per-app firewall rule passed to the VPN process to enforce live. */
@Parcelize
data class FirewallRuleParcel(
    val uid: Int,
    val blockWifi: Boolean,
    val blockMobile: Boolean,
    val blockRoaming: Boolean,
    val blockBackground: Boolean,
) : Parcelable
