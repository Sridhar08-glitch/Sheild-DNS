package com.holoraperformance.shielddns.data.repository

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.holoraperformance.shielddns.data.db.dao.FirewallDao
import com.holoraperformance.shielddns.data.db.entity.FirewallRuleEntity
import com.holoraperformance.shielddns.domain.model.AppEntry
import com.holoraperformance.shielddns.domain.model.FirewallRule
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirewallRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: FirewallDao,
) {
    fun observeRules(): Flow<List<FirewallRuleEntity>> = dao.observeAll()

    /** Rules keyed by uid, for the engine to enforce. */
    suspend fun rulesByUid(): Map<Int, FirewallRule> =
        dao.getAll().associate { it.appUid to it.toRule() }

    suspend fun setRule(entry: AppEntry, rule: FirewallRule) {
        dao.upsert(
            FirewallRuleEntity(
                appUid = entry.uid,
                packageName = entry.packageName,
                appName = entry.label,
                blockWifi = rule.blockWifi,
                blockMobile = rule.blockMobile,
                blockRoaming = rule.blockRoaming,
                blockBackground = rule.blockBackground,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun clearRule(uid: Int) = dao.delete(uid)

    /**
     * Enumerate installed apps, merged with any saved firewall rule. Apps without
     * the INTERNET permission are flagged (they can't make network requests, but
     * are still shown so the list is complete and predictable).
     */
    suspend fun listApps(includeSystem: Boolean = false): List<AppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val rules = dao.getAll().associateBy { it.appUid }
        val seenUids = HashSet<Int>()
        val result = ArrayList<AppEntry>(256)

        val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        for (app in packages) {
            val isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (isSystem && !includeSystem) {
                // Still include updated system apps that the user interacts with.
                val updatedSystem = (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                if (!updatedSystem) continue
            }
            // Collapse by uid (shared-uid apps share network identity).
            if (!seenUids.add(app.uid)) continue
            val hasInternet = pm.checkPermission(
                android.Manifest.permission.INTERNET, app.packageName
            ) == PackageManager.PERMISSION_GRANTED
            val label = runCatching { pm.getApplicationLabel(app).toString() }
                .getOrDefault(app.packageName)
            val rule = rules[app.uid]?.toRule() ?: FirewallRule()
            result.add(
                AppEntry(
                    uid = app.uid,
                    packageName = app.packageName,
                    label = label,
                    hasInternet = hasInternet,
                    isSystem = isSystem,
                    rule = rule,
                )
            )
        }
        result.sortBy { it.label.lowercase() }
        result
    }

    private fun FirewallRuleEntity.toRule() = FirewallRule(
        blockWifi = blockWifi, blockMobile = blockMobile,
        blockRoaming = blockRoaming, blockBackground = blockBackground
    )
}
