package com.holoraperformance.shielddns.data.repository

import com.holoraperformance.shielddns.data.db.dao.WhitelistDao
import com.holoraperformance.shielddns.data.db.entity.WhitelistEntity
import com.holoraperformance.shielddns.util.DomainUtils
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WhitelistRepository @Inject constructor(
    private val dao: WhitelistDao,
) {
    fun observe(): Flow<List<WhitelistEntity>> = dao.observeAll()

    /** All non-expired entries as domain -> expiry (null = forever) for engine load. */
    suspend fun activeEntries(nowMs: Long = System.currentTimeMillis()): Map<String, Long?> {
        dao.deleteExpired(nowMs)
        return dao.getAll().associate { it.domain to it.expiresAt }
    }

    suspend fun add(domain: String, durationMs: Long?, appUid: Int? = null, notes: String? = null): Long {
        val normalized = DomainUtils.normalize(domain)
        val now = System.currentTimeMillis()
        return dao.insert(
            WhitelistEntity(
                domain = normalized,
                listType = if (appUid != null) 1 else 0,
                notes = notes,
                createdAt = now,
                expiresAt = durationMs?.let { now + it },
                appUid = appUid,
            )
        )
    }

    suspend fun removeByDomain(domain: String) = dao.deleteByDomain(DomainUtils.normalize(domain))
    suspend fun removeById(id: Long) = dao.deleteById(id)
    suspend fun pruneExpired() = dao.deleteExpired(System.currentTimeMillis())
}
