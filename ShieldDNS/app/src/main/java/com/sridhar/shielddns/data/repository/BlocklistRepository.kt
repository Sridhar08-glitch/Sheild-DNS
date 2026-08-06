package com.sridhar.shielddns.data.repository

import android.content.Context
import com.sridhar.shielddns.core.matcher.BloomFilter
import com.sridhar.shielddns.core.matcher.BlocklistParser
import com.sridhar.shielddns.core.matcher.DomainTrie
import com.sridhar.shielddns.core.matcher.SeedBlocklist
import com.sridhar.shielddns.data.db.dao.BlockedDomainDao
import com.sridhar.shielddns.data.db.dao.BlocklistDao
import com.sridhar.shielddns.data.db.entity.BlockedDomainEntity
import com.sridhar.shielddns.data.db.entity.BlocklistEntity
import com.sridhar.shielddns.data.db.entity.RuleCategory
import com.sridhar.shielddns.util.Constants
import com.sridhar.shielddns.util.DomainUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.util.zip.GZIPInputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Owns blocklist metadata and the raw domain rows in Room, plus the on-disk
 * serialised Trie/Bloom index that the engine loads at startup.
 *
 * Room is used ONLY to persist the raw domains so the in-memory Trie can be
 * rebuilt after an update; it is never queried on the DNS hot path.
 */
@Singleton
class BlocklistRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val blocklistDao: BlocklistDao,
    private val blockedDomainDao: BlockedDomainDao,
) {
    private val trieFile get() = File(context.filesDir, Constants.FILE_TRIE)
    private val bloomFile get() = File(context.filesDir, Constants.FILE_BLOOM)

    fun observeLists(): Flow<List<BlocklistEntity>> = blocklistDao.observeAll()

    suspend fun setEnabled(id: String, enabled: Boolean) = blocklistDao.setEnabled(id, enabled)

    suspend fun deleteCustomList(id: String) = blocklistDao.deleteCustom(id)

    /**
     * First-run seeding: register built-in lists and load the embedded popunder
     * seed + any bundled compressed assets into Room. Idempotent.
     *
     * Returns `true` when at least one enabled list has zero domains — the caller
     * should immediately schedule a one-shot download rather than waiting 24 hours.
     */
    suspend fun seedBuiltinsIfNeeded(): Boolean {
        val existing = blocklistDao.getAll().associateBy { it.id }
        var needsImmediateDownload = false

        // 1. Embedded popunder seed (always present, ships in the APK code).
        if (existing[SeedBlocklist.LIST_ID] == null) {
            val rules = SeedBlocklist.POPUNDER_NETWORKS
            blocklistDao.upsert(
                BlocklistEntity(
                    id = SeedBlocklist.LIST_ID, name = SeedBlocklist.LIST_NAME,
                    url = "embedded", enabled = true, lastUpdated = System.currentTimeMillis(),
                    domainCount = rules.size, checksum = "", updateIntervalHours = 0,
                    isBuiltin = true
                )
            )
            persistDomains(SeedBlocklist.LIST_ID, rules, RuleCategory.POPUNDER)
        }

        // 2. Bundled compressed assets (if present in assets/blocklists/).
        for (def in BUNDLED_ASSETS) {
            if (existing[def.id] != null) continue
            val rules = loadBundledAsset(def.assetName)
            if (rules.isEmpty() && def.enabledByDefault) {
                android.util.Log.w(TAG,
                    "SHIELD-DNS: Bundled asset '${def.assetName}' is MISSING from the APK. " +
                    "Run './gradlew downloadBlocklistAssets' and rebuild, or an immediate " +
                    "network download will be triggered at startup. Blocking coverage is " +
                    "severely reduced until lists are loaded."
                )
                needsImmediateDownload = true
            }
            blocklistDao.upsert(
                BlocklistEntity(
                    id = def.id, name = def.name, url = def.url,
                    enabled = def.enabledByDefault,
                    lastUpdated = if (rules.isEmpty()) 0L else System.currentTimeMillis(),
                    domainCount = rules.size, checksum = "",
                    updateIntervalHours = def.updateHours, isBuiltin = true
                )
            )
            if (rules.isNotEmpty()) persistDomains(def.id, rules, def.category)
        }

        // 3. Register downloadable lists as metadata-only (0 domains until fetched).
        for (def in DOWNLOADABLE) {
            if (existing[def.id] != null) continue
            blocklistDao.upsert(
                BlocklistEntity(
                    id = def.id, name = def.name, url = def.url,
                    enabled = def.enabledByDefault, lastUpdated = 0L, domainCount = 0,
                    checksum = "", updateIntervalHours = def.updateHours, isBuiltin = true
                )
            )
            if (def.enabledByDefault) needsImmediateDownload = true
        }

        return needsImmediateDownload
    }

    /** Total number of domains currently stored in Room across all enabled lists. */
    suspend fun totalEnabledDomainCount(): Long {
        val enabled = blocklistDao.getEnabled().map { it.id }
        if (enabled.isEmpty()) return 0L
        return enabled.sumOf { blockedDomainDao.countForList(it).toLong() }
    }

    private suspend fun persistDomains(listId: String, rules: List<String>, category: Int) {
        val now = System.currentTimeMillis()
        val entities = rules.map { rule ->
            val domain = if (rule.startsWith("*.")) rule.substring(2) else rule
            BlockedDomainEntity(
                domainHash = DomainUtils.stableHash64(if (rule.startsWith("*.")) "*.$domain" else domain),
                domain = if (rule.startsWith("*.")) "*.$domain" else domain,
                listId = listId, ruleType = 0, category = category, addedAt = now
            )
        }
        blockedDomainDao.replaceListDomains(listId, entities)
    }

    /**
     * Import a freshly downloaded/parsed list body for [listId]. Parses the raw
     * text, replaces the list's domains in Room, and marks the list updated.
     * Returns the number of rules imported.
     */
    suspend fun importListBody(listId: String, name: String, url: String, body: String, checksum: String, category: Int): Int {
        val rules = BlocklistParser.parse(body.lineSequence())
        // Ensure a metadata row exists (custom imports).
        if (blocklistDao.getById(listId) == null) {
            blocklistDao.upsert(
                BlocklistEntity(
                    id = listId, name = name, url = url, enabled = true,
                    lastUpdated = System.currentTimeMillis(), domainCount = rules.size,
                    checksum = checksum, updateIntervalHours = 24, isBuiltin = false
                )
            )
        }
        persistDomains(listId, rules, category)
        blocklistDao.markUpdated(listId, System.currentTimeMillis(), rules.size, checksum)
        return rules.size
    }

    // --- Index build / load ---------------------------------------------------

    /**
     * Build the Trie + Bloom from all enabled lists' domains (read paged to bound
     * memory), serialise them to disk, and return them for the matcher to swap in.
     */
    suspend fun buildIndex(): Pair<DomainTrie, BloomFilter> {
        val enabled = blocklistDao.getEnabled().map { it.id }
        val trie = DomainTrie()
        var total = blockedDomainDao.countAll().toLong()
        if (enabled.isNotEmpty()) {
            // count enabled domains for bloom sizing
            var count = 0L
            for (id in enabled) count += blockedDomainDao.countForList(id)
            total = maxOf(total, count)
        }
        val bloom = BloomFilter.create(maxOf(1024L, total), Constants.BLOOM_BLOCKLIST_FPP)

        if (enabled.isNotEmpty()) {
            val page = 20_000
            var offset = 0
            while (true) {
                val rows = blockedDomainDao.getDomainsPaged(enabled, page, offset)
                if (rows.isEmpty()) break
                for (rule in rows) {
                    if (rule.startsWith("*.")) {
                        val parent = rule.substring(2)
                        trie.insertWildcard(parent)
                        bloom.put(DomainUtils.normalize(parent))
                    } else {
                        trie.insert(rule)
                        bloom.put(DomainUtils.normalize(rule))
                    }
                }
                offset += rows.size
                if (rows.size < page) break
            }
        }
        trie.compress()
        persistIndex(trie, bloom)
        return trie to bloom
    }

    private fun persistIndex(trie: DomainTrie, bloom: BloomFilter) {
        runCatching {
            File(trieFile.parentFile, trieFile.name + ".tmp").let { tmp ->
                tmp.outputStream().use { trie.writeTo(it) }
                if (!tmp.renameTo(trieFile)) { trieFile.delete(); tmp.renameTo(trieFile) }
            }
            File(bloomFile.parentFile, bloomFile.name + ".tmp").let { tmp ->
                tmp.outputStream().use { bloom.writeTo(it) }
                if (!tmp.renameTo(bloomFile)) { bloomFile.delete(); tmp.renameTo(bloomFile) }
            }
        }
    }

    /** Load the serialised index from disk, or null if missing/corrupt. */
    fun loadIndex(): Pair<DomainTrie, BloomFilter>? {
        if (!trieFile.exists() || !bloomFile.exists()) return null
        return runCatching {
            val trie = trieFile.inputStream().use { DomainTrie.readFrom(it) }
            val bloom = bloomFile.inputStream().use { BloomFilter.readFrom(it) }
            trie to bloom
        }.getOrNull()
    }

    /** Load from disk if available, else build from Room. */
    suspend fun ensureIndex(): Pair<DomainTrie, BloomFilter> = loadIndex() ?: buildIndex()

    fun invalidateIndexFiles() {
        trieFile.delete(); bloomFile.delete()
    }

    // --- Bundled asset loading ------------------------------------------------

    /**
     * Load and parse a bundled blocklist asset. Supports plain `.txt` and gzipped
     * `.txt.gz`. Returns empty if the asset is absent (so a clean build with no
     * heavy data files still runs — drop the real files into assets/blocklists/).
     */
    private fun loadBundledAsset(assetName: String): List<String> {
        return runCatching {
            context.assets.open("${Constants.DIR_BLOCKLISTS}/$assetName").use { raw ->
                val stream = if (assetName.endsWith(".gz")) GZIPInputStream(raw) else raw
                stream.bufferedReader().useLines { lines -> BlocklistParser.parse(lines) }
            }
        }.getOrDefault(emptyList())
    }

    data class ListDef(
        val id: String, val name: String, val url: String, val assetName: String,
        val enabledByDefault: Boolean, val updateHours: Int, val category: Int,
    )

    companion object {
        private const val TAG = "BlocklistRepository"

        // Bundled: shipped as compressed APK assets (see downloadBlocklistAssets Gradle task).
        // The URLs here are the canonical download endpoints used both by the Gradle download
        // task AND by BlocklistUpdateWorker for periodic refresh.
        val BUNDLED_ASSETS = listOf(
            ListDef(
                id = "oisd_small", name = "OISD Small",
                url = "https://small.oisd.nl/domainswild2",
                assetName = "oisd_small.txt.gz",
                enabledByDefault = true, updateHours = 24, category = RuleCategory.AD
            ),
            ListDef(
                id = "adguard_popup", name = "AdGuard Popups",
                url = "https://filters.adtidy.org/extension/ublock/filters/19.txt",
                assetName = "adguard_popup.txt.gz",
                enabledByDefault = true, updateHours = 24, category = RuleCategory.POPUNDER
            ),
            ListDef(
                id = "hagezi_tif", name = "Hagezi Threat Intel",
                url = "https://raw.githubusercontent.com/hagezi/dns-blocklists/main/hosts/tif.txt",
                assetName = "hagezi_tif.txt.gz",
                enabledByDefault = true, updateHours = 24, category = RuleCategory.MALWARE
            ),
        )

        // Downloadable-only: enabled by default means the worker fetches them on first launch.
        val DOWNLOADABLE = listOf(
            ListDef(
                id = "stevenblack", name = "StevenBlack Unified",
                url = "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts",
                assetName = "", enabledByDefault = true, updateHours = 24, category = RuleCategory.AD
            ),
            ListDef(
                id = "oisd_full", name = "OISD Full",
                url = "https://big.oisd.nl/domainswild2",
                assetName = "", enabledByDefault = false, updateHours = 24, category = RuleCategory.AD
            ),
            ListDef(
                id = "easylist", name = "EasyList + EasyPrivacy",
                url = "https://easylist.to/easylist/easylist.txt",
                assetName = "", enabledByDefault = false, updateHours = 24, category = RuleCategory.AD
            ),
            ListDef(
                id = "urlhaus", name = "URLhaus Malware",
                url = "https://urlhaus.abuse.ch/downloads/hostfile/",
                assetName = "", enabledByDefault = true, updateHours = 6, category = RuleCategory.MALWARE
            ),
        )
    }
}
