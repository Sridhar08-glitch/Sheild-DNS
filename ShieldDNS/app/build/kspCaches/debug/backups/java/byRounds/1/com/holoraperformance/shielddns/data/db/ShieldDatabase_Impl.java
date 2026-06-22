package com.holoraperformance.shielddns.data.db;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import com.holoraperformance.shielddns.data.db.dao.BlacklistDao;
import com.holoraperformance.shielddns.data.db.dao.BlacklistDao_Impl;
import com.holoraperformance.shielddns.data.db.dao.BlockedDomainDao;
import com.holoraperformance.shielddns.data.db.dao.BlockedDomainDao_Impl;
import com.holoraperformance.shielddns.data.db.dao.BlocklistDao;
import com.holoraperformance.shielddns.data.db.dao.BlocklistDao_Impl;
import com.holoraperformance.shielddns.data.db.dao.FirewallDao;
import com.holoraperformance.shielddns.data.db.dao.FirewallDao_Impl;
import com.holoraperformance.shielddns.data.db.dao.StatisticsDao;
import com.holoraperformance.shielddns.data.db.dao.StatisticsDao_Impl;
import com.holoraperformance.shielddns.data.db.dao.WhitelistDao;
import com.holoraperformance.shielddns.data.db.dao.WhitelistDao_Impl;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class ShieldDatabase_Impl extends ShieldDatabase {
  private volatile BlocklistDao _blocklistDao;

  private volatile BlockedDomainDao _blockedDomainDao;

  private volatile WhitelistDao _whitelistDao;

  private volatile BlacklistDao _blacklistDao;

  private volatile StatisticsDao _statisticsDao;

  private volatile FirewallDao _firewallDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(1) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `blocklists` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `url` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `lastUpdated` INTEGER NOT NULL, `domainCount` INTEGER NOT NULL, `checksum` TEXT NOT NULL, `updateIntervalHours` INTEGER NOT NULL, `isBuiltin` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `blocked_domains` (`domainHash` INTEGER NOT NULL, `domain` TEXT NOT NULL, `listId` TEXT NOT NULL, `ruleType` INTEGER NOT NULL, `category` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`domainHash`), FOREIGN KEY(`listId`) REFERENCES `blocklists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_blocked_domains_domain` ON `blocked_domains` (`domain`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_blocked_domains_listId` ON `blocked_domains` (`listId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_blocked_domains_category` ON `blocked_domains` (`category`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `whitelist` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `domain` TEXT NOT NULL, `listType` INTEGER NOT NULL, `notes` TEXT, `createdAt` INTEGER NOT NULL, `expiresAt` INTEGER, `appUid` INTEGER)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_whitelist_domain` ON `whitelist` (`domain`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `blacklist` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `domain` TEXT NOT NULL, `source` TEXT NOT NULL, `notes` TEXT, `createdAt` INTEGER NOT NULL, `riskScore` INTEGER NOT NULL)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_blacklist_domain` ON `blacklist` (`domain`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `statistics_daily` (`date` TEXT NOT NULL, `queriesTotal` INTEGER NOT NULL, `queriesBlocked` INTEGER NOT NULL, `adsBlocked` INTEGER NOT NULL, `trackersBlocked` INTEGER NOT NULL, `malwareBlocked` INTEGER NOT NULL, `popundersBlocked` INTEGER NOT NULL, `threatsDetected` INTEGER NOT NULL, `dataSavedKb` INTEGER NOT NULL, `avgLatencyMs` INTEGER NOT NULL, PRIMARY KEY(`date`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `firewall_rules` (`appUid` INTEGER NOT NULL, `packageName` TEXT NOT NULL, `appName` TEXT NOT NULL, `blockWifi` INTEGER NOT NULL, `blockMobile` INTEGER NOT NULL, `blockRoaming` INTEGER NOT NULL, `blockBackground` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`appUid`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '314071b374b09a9ca7eef8cf2b2b4736')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `blocklists`");
        db.execSQL("DROP TABLE IF EXISTS `blocked_domains`");
        db.execSQL("DROP TABLE IF EXISTS `whitelist`");
        db.execSQL("DROP TABLE IF EXISTS `blacklist`");
        db.execSQL("DROP TABLE IF EXISTS `statistics_daily`");
        db.execSQL("DROP TABLE IF EXISTS `firewall_rules`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        db.execSQL("PRAGMA foreign_keys = ON");
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsBlocklists = new HashMap<String, TableInfo.Column>(9);
        _columnsBlocklists.put("id", new TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlocklists.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlocklists.put("url", new TableInfo.Column("url", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlocklists.put("enabled", new TableInfo.Column("enabled", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlocklists.put("lastUpdated", new TableInfo.Column("lastUpdated", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlocklists.put("domainCount", new TableInfo.Column("domainCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlocklists.put("checksum", new TableInfo.Column("checksum", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlocklists.put("updateIntervalHours", new TableInfo.Column("updateIntervalHours", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlocklists.put("isBuiltin", new TableInfo.Column("isBuiltin", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysBlocklists = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesBlocklists = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoBlocklists = new TableInfo("blocklists", _columnsBlocklists, _foreignKeysBlocklists, _indicesBlocklists);
        final TableInfo _existingBlocklists = TableInfo.read(db, "blocklists");
        if (!_infoBlocklists.equals(_existingBlocklists)) {
          return new RoomOpenHelper.ValidationResult(false, "blocklists(com.holoraperformance.shielddns.data.db.entity.BlocklistEntity).\n"
                  + " Expected:\n" + _infoBlocklists + "\n"
                  + " Found:\n" + _existingBlocklists);
        }
        final HashMap<String, TableInfo.Column> _columnsBlockedDomains = new HashMap<String, TableInfo.Column>(6);
        _columnsBlockedDomains.put("domainHash", new TableInfo.Column("domainHash", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlockedDomains.put("domain", new TableInfo.Column("domain", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlockedDomains.put("listId", new TableInfo.Column("listId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlockedDomains.put("ruleType", new TableInfo.Column("ruleType", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlockedDomains.put("category", new TableInfo.Column("category", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlockedDomains.put("addedAt", new TableInfo.Column("addedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysBlockedDomains = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysBlockedDomains.add(new TableInfo.ForeignKey("blocklists", "CASCADE", "NO ACTION", Arrays.asList("listId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesBlockedDomains = new HashSet<TableInfo.Index>(3);
        _indicesBlockedDomains.add(new TableInfo.Index("index_blocked_domains_domain", true, Arrays.asList("domain"), Arrays.asList("ASC")));
        _indicesBlockedDomains.add(new TableInfo.Index("index_blocked_domains_listId", false, Arrays.asList("listId"), Arrays.asList("ASC")));
        _indicesBlockedDomains.add(new TableInfo.Index("index_blocked_domains_category", false, Arrays.asList("category"), Arrays.asList("ASC")));
        final TableInfo _infoBlockedDomains = new TableInfo("blocked_domains", _columnsBlockedDomains, _foreignKeysBlockedDomains, _indicesBlockedDomains);
        final TableInfo _existingBlockedDomains = TableInfo.read(db, "blocked_domains");
        if (!_infoBlockedDomains.equals(_existingBlockedDomains)) {
          return new RoomOpenHelper.ValidationResult(false, "blocked_domains(com.holoraperformance.shielddns.data.db.entity.BlockedDomainEntity).\n"
                  + " Expected:\n" + _infoBlockedDomains + "\n"
                  + " Found:\n" + _existingBlockedDomains);
        }
        final HashMap<String, TableInfo.Column> _columnsWhitelist = new HashMap<String, TableInfo.Column>(7);
        _columnsWhitelist.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWhitelist.put("domain", new TableInfo.Column("domain", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWhitelist.put("listType", new TableInfo.Column("listType", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWhitelist.put("notes", new TableInfo.Column("notes", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWhitelist.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWhitelist.put("expiresAt", new TableInfo.Column("expiresAt", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWhitelist.put("appUid", new TableInfo.Column("appUid", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysWhitelist = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesWhitelist = new HashSet<TableInfo.Index>(1);
        _indicesWhitelist.add(new TableInfo.Index("index_whitelist_domain", true, Arrays.asList("domain"), Arrays.asList("ASC")));
        final TableInfo _infoWhitelist = new TableInfo("whitelist", _columnsWhitelist, _foreignKeysWhitelist, _indicesWhitelist);
        final TableInfo _existingWhitelist = TableInfo.read(db, "whitelist");
        if (!_infoWhitelist.equals(_existingWhitelist)) {
          return new RoomOpenHelper.ValidationResult(false, "whitelist(com.holoraperformance.shielddns.data.db.entity.WhitelistEntity).\n"
                  + " Expected:\n" + _infoWhitelist + "\n"
                  + " Found:\n" + _existingWhitelist);
        }
        final HashMap<String, TableInfo.Column> _columnsBlacklist = new HashMap<String, TableInfo.Column>(6);
        _columnsBlacklist.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlacklist.put("domain", new TableInfo.Column("domain", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlacklist.put("source", new TableInfo.Column("source", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlacklist.put("notes", new TableInfo.Column("notes", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlacklist.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBlacklist.put("riskScore", new TableInfo.Column("riskScore", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysBlacklist = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesBlacklist = new HashSet<TableInfo.Index>(1);
        _indicesBlacklist.add(new TableInfo.Index("index_blacklist_domain", true, Arrays.asList("domain"), Arrays.asList("ASC")));
        final TableInfo _infoBlacklist = new TableInfo("blacklist", _columnsBlacklist, _foreignKeysBlacklist, _indicesBlacklist);
        final TableInfo _existingBlacklist = TableInfo.read(db, "blacklist");
        if (!_infoBlacklist.equals(_existingBlacklist)) {
          return new RoomOpenHelper.ValidationResult(false, "blacklist(com.holoraperformance.shielddns.data.db.entity.BlacklistEntity).\n"
                  + " Expected:\n" + _infoBlacklist + "\n"
                  + " Found:\n" + _existingBlacklist);
        }
        final HashMap<String, TableInfo.Column> _columnsStatisticsDaily = new HashMap<String, TableInfo.Column>(10);
        _columnsStatisticsDaily.put("date", new TableInfo.Column("date", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStatisticsDaily.put("queriesTotal", new TableInfo.Column("queriesTotal", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStatisticsDaily.put("queriesBlocked", new TableInfo.Column("queriesBlocked", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStatisticsDaily.put("adsBlocked", new TableInfo.Column("adsBlocked", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStatisticsDaily.put("trackersBlocked", new TableInfo.Column("trackersBlocked", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStatisticsDaily.put("malwareBlocked", new TableInfo.Column("malwareBlocked", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStatisticsDaily.put("popundersBlocked", new TableInfo.Column("popundersBlocked", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStatisticsDaily.put("threatsDetected", new TableInfo.Column("threatsDetected", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStatisticsDaily.put("dataSavedKb", new TableInfo.Column("dataSavedKb", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStatisticsDaily.put("avgLatencyMs", new TableInfo.Column("avgLatencyMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysStatisticsDaily = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesStatisticsDaily = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoStatisticsDaily = new TableInfo("statistics_daily", _columnsStatisticsDaily, _foreignKeysStatisticsDaily, _indicesStatisticsDaily);
        final TableInfo _existingStatisticsDaily = TableInfo.read(db, "statistics_daily");
        if (!_infoStatisticsDaily.equals(_existingStatisticsDaily)) {
          return new RoomOpenHelper.ValidationResult(false, "statistics_daily(com.holoraperformance.shielddns.data.db.entity.StatisticsDailyEntity).\n"
                  + " Expected:\n" + _infoStatisticsDaily + "\n"
                  + " Found:\n" + _existingStatisticsDaily);
        }
        final HashMap<String, TableInfo.Column> _columnsFirewallRules = new HashMap<String, TableInfo.Column>(8);
        _columnsFirewallRules.put("appUid", new TableInfo.Column("appUid", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFirewallRules.put("packageName", new TableInfo.Column("packageName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFirewallRules.put("appName", new TableInfo.Column("appName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFirewallRules.put("blockWifi", new TableInfo.Column("blockWifi", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFirewallRules.put("blockMobile", new TableInfo.Column("blockMobile", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFirewallRules.put("blockRoaming", new TableInfo.Column("blockRoaming", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFirewallRules.put("blockBackground", new TableInfo.Column("blockBackground", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFirewallRules.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysFirewallRules = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesFirewallRules = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoFirewallRules = new TableInfo("firewall_rules", _columnsFirewallRules, _foreignKeysFirewallRules, _indicesFirewallRules);
        final TableInfo _existingFirewallRules = TableInfo.read(db, "firewall_rules");
        if (!_infoFirewallRules.equals(_existingFirewallRules)) {
          return new RoomOpenHelper.ValidationResult(false, "firewall_rules(com.holoraperformance.shielddns.data.db.entity.FirewallRuleEntity).\n"
                  + " Expected:\n" + _infoFirewallRules + "\n"
                  + " Found:\n" + _existingFirewallRules);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "314071b374b09a9ca7eef8cf2b2b4736", "ce1d62b027f02a859db95287919a47d1");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "blocklists","blocked_domains","whitelist","blacklist","statistics_daily","firewall_rules");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    final boolean _supportsDeferForeignKeys = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP;
    try {
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = FALSE");
      }
      super.beginTransaction();
      if (_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA defer_foreign_keys = TRUE");
      }
      _db.execSQL("DELETE FROM `blocklists`");
      _db.execSQL("DELETE FROM `blocked_domains`");
      _db.execSQL("DELETE FROM `whitelist`");
      _db.execSQL("DELETE FROM `blacklist`");
      _db.execSQL("DELETE FROM `statistics_daily`");
      _db.execSQL("DELETE FROM `firewall_rules`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = TRUE");
      }
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(BlocklistDao.class, BlocklistDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(BlockedDomainDao.class, BlockedDomainDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(WhitelistDao.class, WhitelistDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(BlacklistDao.class, BlacklistDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(StatisticsDao.class, StatisticsDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(FirewallDao.class, FirewallDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public BlocklistDao blocklistDao() {
    if (_blocklistDao != null) {
      return _blocklistDao;
    } else {
      synchronized(this) {
        if(_blocklistDao == null) {
          _blocklistDao = new BlocklistDao_Impl(this);
        }
        return _blocklistDao;
      }
    }
  }

  @Override
  public BlockedDomainDao blockedDomainDao() {
    if (_blockedDomainDao != null) {
      return _blockedDomainDao;
    } else {
      synchronized(this) {
        if(_blockedDomainDao == null) {
          _blockedDomainDao = new BlockedDomainDao_Impl(this);
        }
        return _blockedDomainDao;
      }
    }
  }

  @Override
  public WhitelistDao whitelistDao() {
    if (_whitelistDao != null) {
      return _whitelistDao;
    } else {
      synchronized(this) {
        if(_whitelistDao == null) {
          _whitelistDao = new WhitelistDao_Impl(this);
        }
        return _whitelistDao;
      }
    }
  }

  @Override
  public BlacklistDao blacklistDao() {
    if (_blacklistDao != null) {
      return _blacklistDao;
    } else {
      synchronized(this) {
        if(_blacklistDao == null) {
          _blacklistDao = new BlacklistDao_Impl(this);
        }
        return _blacklistDao;
      }
    }
  }

  @Override
  public StatisticsDao statisticsDao() {
    if (_statisticsDao != null) {
      return _statisticsDao;
    } else {
      synchronized(this) {
        if(_statisticsDao == null) {
          _statisticsDao = new StatisticsDao_Impl(this);
        }
        return _statisticsDao;
      }
    }
  }

  @Override
  public FirewallDao firewallDao() {
    if (_firewallDao != null) {
      return _firewallDao;
    } else {
      synchronized(this) {
        if(_firewallDao == null) {
          _firewallDao = new FirewallDao_Impl(this);
        }
        return _firewallDao;
      }
    }
  }
}
