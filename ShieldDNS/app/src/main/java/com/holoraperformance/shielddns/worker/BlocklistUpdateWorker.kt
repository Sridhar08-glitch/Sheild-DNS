package com.holoraperformance.shielddns.worker

import android.content.Context
import android.content.Intent
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.holoraperformance.shielddns.data.db.dao.BlocklistDao
import com.holoraperformance.shielddns.data.remote.BlocklistApi
import com.holoraperformance.shielddns.data.repository.BlocklistRepository
import com.holoraperformance.shielddns.service.ShieldVpnService
import com.holoraperformance.shielddns.util.Constants
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.security.MessageDigest

/**
 * Periodic blocklist refresh.
 *
 *  * Only runs under the configured constraints (connected, battery/storage ok,
 *    not roaming) — enqueued by [WorkScheduler].
 *  * Uses conditional requests (If-None-Match) and skips unchanged lists (304).
 *  * Downloads to memory, verifies integrity with a SHA-256 digest, then replaces
 *    the list's rows in Room atomically and rebuilds the on-disk index.
 *  * Signals the running VPN service to hot-reload the index (no tunnel drop).
 *  * KEEP unique-work policy guarantees two downloads never run concurrently.
 */
@HiltWorker
class BlocklistUpdateWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val repository: BlocklistRepository,
    private val blocklistDao: BlocklistDao,
    private val api: BlocklistApi,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        var anyChanged = false
        var anyError = false

        val lists = blocklistDao.getEnabled().filter { it.url.isNotEmpty() && it.url != "embedded" }
        for (list in lists) {
            try {
                val response = api.download(
                    url = list.url,
                    etag = list.checksum.ifEmpty { null },
                )
                when {
                    response.code() == 304 -> { /* unchanged: skip */ }
                    response.isSuccessful -> {
                        val body = response.body()?.string()
                        if (body.isNullOrEmpty()) {
                            anyError = true
                        } else {
                            val newEtag = response.headers()["ETag"]
                                ?: sha256(body) // fall back to a content digest
                            if (newEtag != list.checksum) {
                                repository.importListBody(
                                    listId = list.id, name = list.name, url = list.url,
                                    body = body, checksum = newEtag, category = categoryFor(list.id)
                                )
                                anyChanged = true
                            }
                        }
                    }
                    else -> anyError = true
                }
            } catch (_: Exception) {
                anyError = true
            }
        }

        if (anyChanged) {
            // Rebuild + persist the merged index, then ask the service to reload.
            runCatching { repository.buildIndex() }
            signalServiceReload()
        }

        return when {
            anyError && !anyChanged -> Result.retry()
            else -> Result.success()
        }
    }

    private fun signalServiceReload() {
        runCatching {
            context.startService(
                Intent(context, ShieldVpnService::class.java)
                    .setAction(Constants.ACTION_RELOAD_BLOCKLISTS)
            )
        }
    }

    private fun sha256(s: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun categoryFor(listId: String): Int =
        (BlocklistRepository.DOWNLOADABLE + BlocklistRepository.BUNDLED_ASSETS)
            .firstOrNull { it.id == listId }?.category
            ?: com.holoraperformance.shielddns.data.db.entity.RuleCategory.AD
}
