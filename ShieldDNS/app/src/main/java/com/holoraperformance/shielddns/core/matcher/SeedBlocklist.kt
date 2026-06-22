package com.holoraperformance.shielddns.core.matcher

/**
 * A small, curated, hand-maintained seed list of popunder / redirect ad-network
 * domains and their known CDN / redirect-intermediary hosts. This ships embedded
 * in code so ShieldDNS blocks the most common click-hijack networks out of the
 * box, even before any blocklist download runs.
 *
 * This is intentionally NOT a full ad/tracker list — the large lists (OISD,
 * EasyList, Hagezi, etc.) are bundled as compressed assets and/or downloaded.
 * Inserting these as `*.domain` blocks the network plus every subdomain it
 * spins up.
 *
 * Maintenance: review quarterly. These are well-documented commercial popunder
 * networks repeatedly cited in adblock filter lists.
 */
object SeedBlocklist {

    /** Block the registrable domain and all subdomains for each entry. */
    val POPUNDER_NETWORKS: List<String> = listOf(
        // Adsterra
        "adsterra.com", "adsterra.net", "ad-maven.com", "admngr.com",
        // PropellerAds / Propeller
        "propellerads.com", "propellerclick.com", "propu.sh", "propeller-tracking.com",
        // PopAds
        "popads.net", "popadscdn.net", "serving-sys.com",
        // Adcash
        "adcash.com", "adcashpop.com", "alooi.com", "dukeallowprevailing.com",
        // ExoClick
        "exoclick.com", "exosrv.com", "exdynsrv.com", "exoticads.com",
        // Clickadu
        "clickadu.com", "click-network.com", "fxxav.com",
        // TrafficJunky
        "trafficjunky.com", "trafficjunky.net",
        // JuicyAds
        "juicyads.com", "juicyads.rocks", "adsmoke.com",
        // HilltopAds
        "hilltopads.com", "hilltopads.net",
        // TabooBucks / Taboola-style redirectors
        "taboobucks.com",
        // Adnium
        "adnium.com", "admexchange.com",
        // Common popunder redirect intermediaries
        "go.pub2srv.com", "onclickalgo.com", "onclkds.com", "popcash.net",
        "pushwhy.com", "richpush.co", "datspringsoul.com", "bodelen.com",
        "lazypitbetsy.com", "highperformanceformat.com", "displaycontentnetwork.com"
    )

    /** Returns wildcard rules so subdomains are also blocked. */
    fun wildcardRules(): List<String> = POPUNDER_NETWORKS.map { "*.$it" } + POPUNDER_NETWORKS

    const val LIST_ID = "builtin_popunder"
    const val LIST_NAME = "Popunder / Redirect networks"
}
