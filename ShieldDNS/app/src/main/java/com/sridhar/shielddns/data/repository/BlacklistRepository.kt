package com.sridhar.shielddns.data.repository

import com.sridhar.shielddns.data.db.dao.BlacklistDao
import com.sridhar.shielddns.data.db.entity.BlacklistEntity
import com.sridhar.shielddns.util.DomainUtils
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BlacklistRepository @Inject constructor(
    private val dao: BlacklistDao,
) {
    fun observe(): Flow<List<BlacklistEntity>> = dao.observeAll()

    suspend fun all(): List<BlacklistEntity> = dao.getAll()

    suspend fun add(domain: String, source: String, riskScore: Int = 0, notes: String? = null): Long {
        return dao.insert(
            BlacklistEntity(
                domain = DomainUtils.normalize(domain),
                source = source,
                notes = notes,
                createdAt = System.currentTimeMillis(),
                riskScore = riskScore,
            )
        )
    }

    suspend fun addAll(domains: Collection<String>, source: String) {
        for (d in domains) add(d, source)
    }

    suspend fun removeByDomain(domain: String) = dao.deleteByDomain(DomainUtils.normalize(domain))
    suspend fun removeById(id: Long) = dao.deleteById(id)
}
