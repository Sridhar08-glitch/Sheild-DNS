package com.holoraperformance.shielddns.ui.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe Navigation-Compose destinations. Each route is a @Serializable object
 * (or class, for routes with args), used directly with the type-safe
 * `composable<T>` / `navigate(T)` APIs.
 */
sealed interface Dest {
    @Serializable data object Onboarding : Dest
    @Serializable data object Dashboard : Dest
    @Serializable data object Chains : Dest
    @Serializable data object Protection : Dest
    @Serializable data object Dns : Dest
    @Serializable data object Blocklists : Dest
    @Serializable data object Statistics : Dest
    @Serializable data object Logs : Dest
    @Serializable data object Firewall : Dest
    @Serializable data object Whitelist : Dest
    @Serializable data object Settings : Dest
    @Serializable data object About : Dest
}
