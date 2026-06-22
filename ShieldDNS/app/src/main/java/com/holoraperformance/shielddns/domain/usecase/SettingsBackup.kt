package com.holoraperformance.shielddns.domain.usecase

import com.holoraperformance.shielddns.data.repository.BlacklistRepository
import com.holoraperformance.shielddns.data.repository.SettingsRepository
import com.holoraperformance.shielddns.data.repository.WhitelistRepository
import com.holoraperformance.shielddns.domain.model.DnsProtocol
import com.holoraperformance.shielddns.domain.model.OperatingMode
import com.holoraperformance.shielddns.domain.model.ShieldLevel
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Exports and imports all user settings + whitelist + blacklist as a single JSON
 * document, so the user can back up or move their configuration. No DNS history
 * is ever included — there is none to include.
 */
@Singleton
class SettingsBackup @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val whitelistRepo: WhitelistRepository,
    private val blacklistRepo: BlacklistRepository,
) {
    suspend fun export(): String {
        val s = settingsRepo.snapshot()
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val settings = JSONObject().apply {
            put("operatingMode", s.operatingMode.id)
            put("shieldLevel", s.shieldLevel.id)
            put("providerId", s.providerId)
            put("protocol", s.protocol.id)
            put("customDohUrl", s.customDohUrl)
            put("customIp", s.customIp)
            put("nextDnsConfig", s.nextDnsConfig)
            put("killSwitch", s.killSwitch)
            put("autoReconnect", s.autoReconnect)
            put("autoStart", s.autoStart)
            put("bufferRetentionSeconds", s.bufferRetentionSeconds)
            put("ublockConfirmed", s.ublockConfirmed)
        }
        root.put("settings", settings)

        val whitelist = JSONArray()
        whitelistRepo.activeEntries().forEach { (domain, expiry) ->
            whitelist.put(JSONObject().put("domain", domain).put("expiresAt", expiry ?: JSONObject.NULL))
        }
        root.put("whitelist", whitelist)

        val blacklist = JSONArray()
        blacklistRepo.all().forEach { entry ->
            blacklist.put(JSONObject().put("domain", entry.domain).put("source", entry.source))
        }
        root.put("blacklist", blacklist)

        return root.toString(2)
    }

    /** Returns true if the import parsed and applied successfully. */
    suspend fun import(json: String): Boolean {
        return try {
            val root = JSONObject(json)
            root.optJSONObject("settings")?.let { s ->
                settingsRepo.setOperatingMode(OperatingMode.fromId(s.optInt("operatingMode", 0)))
                settingsRepo.setShieldLevel(ShieldLevel.fromId(s.optInt("shieldLevel", 0)))
                settingsRepo.setProvider(s.optString("providerId", "cloudflare_family"))
                settingsRepo.setProtocol(DnsProtocol.fromId(s.optInt("protocol", 0)))
                settingsRepo.setCustomDoh(s.optString("customDohUrl", ""), s.optString("customIp", ""))
                settingsRepo.setNextDns(s.optString("nextDnsConfig", ""))
                settingsRepo.setKillSwitch(s.optBoolean("killSwitch", false))
                settingsRepo.setAutoReconnect(s.optBoolean("autoReconnect", true))
                settingsRepo.setAutoStart(s.optBoolean("autoStart", true))
                settingsRepo.setBufferRetention(s.optInt("bufferRetentionSeconds", 30))
                settingsRepo.setUblockConfirmed(s.optBoolean("ublockConfirmed", false))
            }
            root.optJSONArray("whitelist")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val domain = o.optString("domain")
                    if (domain.isNotEmpty()) whitelistRepo.add(domain, null)
                }
            }
            root.optJSONArray("blacklist")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val domain = o.optString("domain")
                    if (domain.isNotEmpty()) blacklistRepo.add(domain, o.optString("source", "import"))
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
