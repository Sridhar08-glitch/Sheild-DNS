package com.holoraperformance.shielddns.core.redirectchain

import com.holoraperformance.shielddns.util.DomainUtils

/**
 * A compact embedded set of very-high-traffic registrable domains used to damp
 * burst-detection false positives — a normal page load fans out to many of these
 * legitimately. For stronger coverage, a full Tranco top-100K can be bundled as
 * an asset and merged via [load]; the embedded set keeps the feature working out
 * of the box.
 */
object TopDomainsSeed {

    private val EMBEDDED: Set<String> = hashSetOf(
        "google.com", "googleapis.com", "gstatic.com", "googletagmanager.com",
        "google-analytics.com", "doubleclick.net", "youtube.com", "ytimg.com",
        "facebook.com", "fbcdn.net", "instagram.com", "cdninstagram.com",
        "twitter.com", "twimg.com", "x.com", "tiktokcdn.com", "tiktok.com",
        "apple.com", "icloud.com", "mzstatic.com", "microsoft.com", "office.com",
        "live.com", "windows.com", "bing.com", "msn.com", "amazon.com",
        "amazonaws.com", "cloudfront.net", "media-amazon.com", "ssl-images-amazon.com",
        "cloudflare.com", "cloudflareinsights.com", "akamai.net", "akamaihd.net",
        "akamaized.net", "fastly.net", "fbsbx.com", "whatsapp.net", "whatsapp.com",
        "netflix.com", "nflxvideo.net", "nflximg.net", "spotify.com", "scdn.co",
        "reddit.com", "redd.it", "redditstatic.com", "wikipedia.org", "wikimedia.org",
        "linkedin.com", "licdn.com", "github.com", "githubusercontent.com",
        "githubassets.com", "jsdelivr.net", "cdnjs.cloudflare.com", "unpkg.com",
        "gravatar.com", "wp.com", "wordpress.org", "shopify.com", "shopifycdn.com",
        "paypal.com", "paypalobjects.com", "stripe.com", "stripe.network",
        "yahoo.com", "yimg.com", "bbc.co.uk", "bbci.co.uk", "cnn.com", "nytimes.com",
        "adobe.com", "typekit.net", "gvt1.com", "gvt2.com", "ggpht.com",
        "googleusercontent.com", "googlevideo.com", "android.com", "gpw.com",
        "snapchat.com", "sc-cdn.net", "pinterest.com", "pinimg.com", "twitch.tv",
        "ttvnw.net", "jtvnw.net", "discord.com", "discordapp.com", "discord.gg",
        "zoom.us", "slack.com", "slack-edge.com", "dropbox.com", "dropboxstatic.com",
        "office365.com", "sharepointonline.com", "outlook.com", "skype.com",
        "samsung.com", "samsungcloud.com", "xiaomi.com", "miui.com", "huawei.com",
        "cloudflare-dns.com", "1e100.net", "gandi.net", "digicert.com", "letsencrypt.org",
        "ocsp.pki.goog", "sectigo.com", "verisign.com", "godaddy.com", "namecheap.com"
    )

    @Volatile private var extra: Set<String> = emptySet()

    fun contains(host: String): Boolean {
        val r = DomainUtils.registrableDomain(host)
        return EMBEDDED.contains(r) || extra.contains(r)
    }

    /** Merge a bundled Tranco-style top list (one registrable domain per line). */
    fun load(lines: Sequence<String>) {
        val set = HashSet<String>(120_000)
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            // Tranco rows are often "rank,domain".
            val domain = if (line.contains(',')) line.substringAfterLast(',') else line
            val r = DomainUtils.registrableDomain(domain)
            if (r.isNotEmpty()) set.add(r)
        }
        if (set.isNotEmpty()) extra = set
    }
}
