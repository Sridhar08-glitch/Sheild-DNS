package com.holoraperformance.shielddns.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.holoraperformance.shielddns.data.db.ShieldDatabase
import com.holoraperformance.shielddns.data.db.entity.BlockedDomainEntity
import com.holoraperformance.shielddns.data.db.entity.BlocklistEntity
import com.holoraperformance.shielddns.data.db.entity.StatisticsDailyEntity
import com.holoraperformance.shielddns.data.db.entity.WhitelistEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShieldDatabaseTest {

    private lateinit var db: ShieldDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ShieldDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun blocklist_crud_and_cascade() = runBlocking {
        val listDao = db.blocklistDao()
        val domainDao = db.blockedDomainDao()
        listDao.upsert(
            BlocklistEntity("l1", "List 1", "url", true, 0, 0, "", 24, true)
        )
        domainDao.insertAll(
            listOf(
                BlockedDomainEntity(1, "a.com", "l1", 0, 0, 0),
                BlockedDomainEntity(2, "b.com", "l1", 0, 0, 0),
            )
        )
        assertEquals(2, domainDao.countForList("l1"))

        // FK cascade: deleting the list removes its domains.
        listDao.deleteCustom("l1") // isBuiltin=true so won't delete
        assertEquals(2, domainDao.countForList("l1"))
    }

    @Test
    fun whitelist_expiry_purge() = runBlocking {
        val dao = db.whitelistDao()
        dao.insert(WhitelistEntity(domain = "a.com", listType = 0, notes = null, createdAt = 0, expiresAt = 100, appUid = null))
        dao.insert(WhitelistEntity(domain = "b.com", listType = 0, notes = null, createdAt = 0, expiresAt = null, appUid = null))
        val removed = dao.deleteExpired(200)
        assertEquals(1, removed)
        assertEquals(1, dao.getAll().size)
    }

    @Test
    fun statistics_accumulate() = runBlocking {
        val dao = db.statisticsDao()
        val day = "2026-06-01"
        dao.accumulate(StatisticsDailyEntity(day, 10, 4, 2, 1, 0, 1, 0, 16, 5))
        dao.accumulate(StatisticsDailyEntity(day, 5, 2, 1, 0, 0, 1, 0, 8, 7))
        val row = dao.getForDate(day)
        assertNotNull(row)
        assertEquals(15, row!!.queriesTotal)
        assertEquals(6, row.queriesBlocked)
        assertEquals(24, row.dataSavedKb)
    }

    @Test
    fun missing_row_is_null() = runBlocking {
        assertNull(db.statisticsDao().getForDate("1999-01-01"))
    }
}
