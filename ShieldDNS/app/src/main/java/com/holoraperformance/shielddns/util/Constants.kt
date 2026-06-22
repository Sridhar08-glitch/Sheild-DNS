package com.holoraperformance.shielddns.util

/**
 * Global, compile-time constants. Anything user-tunable lives in DataStore, not
 * here. These are engine invariants and on-disk file names.
 */
object Constants {

    // --- TUN interface --------------------------------------------------------
    const val TUN_IPV4_ADDRESS = "10.0.0.1"
    const val TUN_IPV4_PREFIX = 24
    const val TUN_IPV6_ADDRESS = "fd00::1"
    const val TUN_IPV6_PREFIX = 120
    const val VIRTUAL_DNS_IPV4 = "10.0.0.2"
    const val VIRTUAL_DNS_IPV6 = "fd00::2"
    const val TUN_MTU = 1500

    // --- Packet loop ----------------------------------------------------------
    const val BUFFER_POOL_SIZE = 128
    const val BUFFER_SIZE_BYTES = 512
    const val POLL_INTERVAL_SCREEN_ON_MS = 5L
    const val POLL_INTERVAL_SCREEN_OFF_MS = 50L
    const val POLL_INTERVAL_LOW_BATTERY_MS = 100L

    // --- DNS ------------------------------------------------------------------
    const val DNS_PORT = 53
    const val DOT_PORT = 853
    const val UPSTREAM_TIMEOUT_MS = 2_000L
    const val DNS_CACHE_CAPACITY = 8_192

    // DNS query types
    const val QTYPE_A = 1
    const val QTYPE_NS = 2
    const val QTYPE_CNAME = 5
    const val QTYPE_SOA = 6
    const val QTYPE_PTR = 12
    const val QTYPE_MX = 15
    const val QTYPE_TXT = 16
    const val QTYPE_AAAA = 28
    const val QTYPE_SRV = 33
    const val QTYPE_HTTPS = 65

    // DNS response codes (RCODE)
    const val RCODE_NOERROR = 0
    const val RCODE_FORMERR = 1
    const val RCODE_SERVFAIL = 2
    const val RCODE_NXDOMAIN = 3
    const val RCODE_NOTIMP = 4
    const val RCODE_REFUSED = 5

    const val DNS_CLASS_IN = 1

    // --- Rolling buffer -------------------------------------------------------
    const val BUFFER_CAPACITY = 20_000
    const val BUFFER_DEDUP_WINDOW_NS = 100_000_000L // 100ms
    const val BUFFER_BURST_PAUSE_NS = 2_000_000_000L // 2s eviction pause

    // --- Seen-before cache ----------------------------------------------------
    const val BLOOM_SEEN_CAPACITY = 200_000L
    const val BLOOM_SEEN_FPP = 0.001
    const val SEEN_ROTATION_INTERVAL_MS = 60L * 60L * 1000L // 1 hour
    const val FREQUENCY_TRUST_THRESHOLD = 10
    const val FREQUENCY_SOFT_THRESHOLD = 5
    const val FREQUENCY_TTL_MS = 24L * 60L * 60L * 1000L
    const val FREQUENCY_SAVE_INTERVAL_MS = 15L * 60L * 1000L

    // --- Static blocklist Bloom prefilter ------------------------------------
    const val BLOOM_BLOCKLIST_CAPACITY = 5_000_000L
    const val BLOOM_BLOCKLIST_FPP = 0.0001
    const val HOT_CACHE_CAPACITY = 50_000

    // --- Behavioural detection ------------------------------------------------
    const val BURST_UNIQUE_DOMAIN_THRESHOLD = 5
    const val BURST_WINDOW_NS = 800_000_000L // 800ms
    const val CHAIN_MIN_HOPS = 3
    const val CHAIN_WINDOW_NS = 1_500_000_000L // 1.5s
    const val CHAIN_MAX_GAP_NS = 150_000_000L // 150ms between consecutive hops

    // --- Reputation thresholds ------------------------------------------------
    const val SCORE_AUTOBLOCK = 80
    const val SCORE_QUARANTINE = 60
    const val SCORE_DECAY_INTERVAL_MS = 10L * 60L * 1000L // halve every 10 min
    const val SCORE_EXPIRY_MS = 60L * 60L * 1000L // drop after 1h inactivity
    const val ENTROPY_THRESHOLD = 3.5
    const val DOMAIN_LENGTH_THRESHOLD = 40
    const val HOMOGLYPH_LEVENSHTEIN_MAX = 2

    // --- On-disk file names (under filesDir) ----------------------------------
    const val FILE_TRIE = "blocklist_trie.bin"
    const val FILE_BLOOM = "blocklist_bloom.bin"
    const val FILE_FREQUENCY = "frequency_cache.json"
    const val DIR_BLOCKLISTS = "blocklists"

    // --- Notification IDs / channels -----------------------------------------
    const val CHANNEL_PROTECTION = "shield_protection"
    const val CHANNEL_THREATS = "shield_threats"
    const val CHANNEL_UPDATES = "shield_updates"
    const val NOTIF_ID_PROTECTION = 1001
    const val NOTIF_ID_THREAT_BASE = 2000
    const val NOTIF_ID_BATTERY = 1002
    const val NOTIF_ID_LEARNING = 1003
    const val THREAT_NOTIF_RATE_LIMIT_MS = 30_000L

    // --- WorkManager unique names --------------------------------------------
    const val WORK_BLOCKLIST_UPDATE = "blocklist_update"
    const val WORK_STATS_AGGREGATE = "stats_aggregate"

    // --- Stats flush ----------------------------------------------------------
    const val STATS_FLUSH_INTERVAL_MS = 60_000L

    // --- Service actions ------------------------------------------------------
    const val ACTION_START_VPN = "com.holoraperformance.shielddns.START_VPN"
    const val ACTION_STOP_VPN = "com.holoraperformance.shielddns.STOP_VPN"
    const val ACTION_RESTART_VPN = "com.holoraperformance.shielddns.RESTART_VPN"
    const val ACTION_RELOAD_BLOCKLISTS = "com.holoraperformance.shielddns.RELOAD_BLOCKLISTS"
    const val ACTION_PAUSE_1H = "com.holoraperformance.shielddns.PAUSE_1H"
    const val ACTION_NOTIF_BLOCK = "com.holoraperformance.shielddns.NOTIF_BLOCK"
    const val ACTION_NOTIF_ALLOW_ONCE = "com.holoraperformance.shielddns.NOTIF_ALLOW_ONCE"
    const val EXTRA_DOMAIN = "extra_domain"
    const val EXTRA_UID = "extra_uid"
}
