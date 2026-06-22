package com.holoraperformance.shielddns.data.db.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.EntityUpsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.holoraperformance.shielddns.data.db.entity.BlocklistEntity;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class BlocklistDao_Impl implements BlocklistDao {
  private final RoomDatabase __db;

  private final SharedSQLiteStatement __preparedStmtOfSetEnabled;

  private final SharedSQLiteStatement __preparedStmtOfMarkUpdated;

  private final SharedSQLiteStatement __preparedStmtOfDeleteCustom;

  private final EntityUpsertionAdapter<BlocklistEntity> __upsertionAdapterOfBlocklistEntity;

  public BlocklistDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__preparedStmtOfSetEnabled = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE blocklists SET enabled = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfMarkUpdated = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE blocklists SET lastUpdated = ?, domainCount = ?, checksum = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteCustom = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM blocklists WHERE id = ? AND isBuiltin = 0";
        return _query;
      }
    };
    this.__upsertionAdapterOfBlocklistEntity = new EntityUpsertionAdapter<BlocklistEntity>(new EntityInsertionAdapter<BlocklistEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT INTO `blocklists` (`id`,`name`,`url`,`enabled`,`lastUpdated`,`domainCount`,`checksum`,`updateIntervalHours`,`isBuiltin`) VALUES (?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final BlocklistEntity entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getName());
        statement.bindString(3, entity.getUrl());
        final int _tmp = entity.getEnabled() ? 1 : 0;
        statement.bindLong(4, _tmp);
        statement.bindLong(5, entity.getLastUpdated());
        statement.bindLong(6, entity.getDomainCount());
        statement.bindString(7, entity.getChecksum());
        statement.bindLong(8, entity.getUpdateIntervalHours());
        final int _tmp_1 = entity.isBuiltin() ? 1 : 0;
        statement.bindLong(9, _tmp_1);
      }
    }, new EntityDeletionOrUpdateAdapter<BlocklistEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE `blocklists` SET `id` = ?,`name` = ?,`url` = ?,`enabled` = ?,`lastUpdated` = ?,`domainCount` = ?,`checksum` = ?,`updateIntervalHours` = ?,`isBuiltin` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final BlocklistEntity entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getName());
        statement.bindString(3, entity.getUrl());
        final int _tmp = entity.getEnabled() ? 1 : 0;
        statement.bindLong(4, _tmp);
        statement.bindLong(5, entity.getLastUpdated());
        statement.bindLong(6, entity.getDomainCount());
        statement.bindString(7, entity.getChecksum());
        statement.bindLong(8, entity.getUpdateIntervalHours());
        final int _tmp_1 = entity.isBuiltin() ? 1 : 0;
        statement.bindLong(9, _tmp_1);
        statement.bindString(10, entity.getId());
      }
    });
  }

  @Override
  public Object setEnabled(final String id, final boolean enabled,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfSetEnabled.acquire();
        int _argIndex = 1;
        final int _tmp = enabled ? 1 : 0;
        _stmt.bindLong(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindString(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfSetEnabled.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object markUpdated(final String id, final long ts, final int count, final String checksum,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkUpdated.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, ts);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, count);
        _argIndex = 3;
        _stmt.bindString(_argIndex, checksum);
        _argIndex = 4;
        _stmt.bindString(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfMarkUpdated.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteCustom(final String id, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteCustom.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteCustom.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object upsert(final BlocklistEntity list, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __upsertionAdapterOfBlocklistEntity.upsert(list);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object upsertAll(final List<BlocklistEntity> lists,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __upsertionAdapterOfBlocklistEntity.upsert(lists);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<BlocklistEntity>> observeAll() {
    final String _sql = "SELECT * FROM blocklists ORDER BY isBuiltin DESC, name ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"blocklists"}, new Callable<List<BlocklistEntity>>() {
      @Override
      @NonNull
      public List<BlocklistEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "url");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final int _cursorIndexOfLastUpdated = CursorUtil.getColumnIndexOrThrow(_cursor, "lastUpdated");
          final int _cursorIndexOfDomainCount = CursorUtil.getColumnIndexOrThrow(_cursor, "domainCount");
          final int _cursorIndexOfChecksum = CursorUtil.getColumnIndexOrThrow(_cursor, "checksum");
          final int _cursorIndexOfUpdateIntervalHours = CursorUtil.getColumnIndexOrThrow(_cursor, "updateIntervalHours");
          final int _cursorIndexOfIsBuiltin = CursorUtil.getColumnIndexOrThrow(_cursor, "isBuiltin");
          final List<BlocklistEntity> _result = new ArrayList<BlocklistEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BlocklistEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpUrl;
            _tmpUrl = _cursor.getString(_cursorIndexOfUrl);
            final boolean _tmpEnabled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp != 0;
            final long _tmpLastUpdated;
            _tmpLastUpdated = _cursor.getLong(_cursorIndexOfLastUpdated);
            final int _tmpDomainCount;
            _tmpDomainCount = _cursor.getInt(_cursorIndexOfDomainCount);
            final String _tmpChecksum;
            _tmpChecksum = _cursor.getString(_cursorIndexOfChecksum);
            final int _tmpUpdateIntervalHours;
            _tmpUpdateIntervalHours = _cursor.getInt(_cursorIndexOfUpdateIntervalHours);
            final boolean _tmpIsBuiltin;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsBuiltin);
            _tmpIsBuiltin = _tmp_1 != 0;
            _item = new BlocklistEntity(_tmpId,_tmpName,_tmpUrl,_tmpEnabled,_tmpLastUpdated,_tmpDomainCount,_tmpChecksum,_tmpUpdateIntervalHours,_tmpIsBuiltin);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getAll(final Continuation<? super List<BlocklistEntity>> $completion) {
    final String _sql = "SELECT * FROM blocklists";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<BlocklistEntity>>() {
      @Override
      @NonNull
      public List<BlocklistEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "url");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final int _cursorIndexOfLastUpdated = CursorUtil.getColumnIndexOrThrow(_cursor, "lastUpdated");
          final int _cursorIndexOfDomainCount = CursorUtil.getColumnIndexOrThrow(_cursor, "domainCount");
          final int _cursorIndexOfChecksum = CursorUtil.getColumnIndexOrThrow(_cursor, "checksum");
          final int _cursorIndexOfUpdateIntervalHours = CursorUtil.getColumnIndexOrThrow(_cursor, "updateIntervalHours");
          final int _cursorIndexOfIsBuiltin = CursorUtil.getColumnIndexOrThrow(_cursor, "isBuiltin");
          final List<BlocklistEntity> _result = new ArrayList<BlocklistEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BlocklistEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpUrl;
            _tmpUrl = _cursor.getString(_cursorIndexOfUrl);
            final boolean _tmpEnabled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp != 0;
            final long _tmpLastUpdated;
            _tmpLastUpdated = _cursor.getLong(_cursorIndexOfLastUpdated);
            final int _tmpDomainCount;
            _tmpDomainCount = _cursor.getInt(_cursorIndexOfDomainCount);
            final String _tmpChecksum;
            _tmpChecksum = _cursor.getString(_cursorIndexOfChecksum);
            final int _tmpUpdateIntervalHours;
            _tmpUpdateIntervalHours = _cursor.getInt(_cursorIndexOfUpdateIntervalHours);
            final boolean _tmpIsBuiltin;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsBuiltin);
            _tmpIsBuiltin = _tmp_1 != 0;
            _item = new BlocklistEntity(_tmpId,_tmpName,_tmpUrl,_tmpEnabled,_tmpLastUpdated,_tmpDomainCount,_tmpChecksum,_tmpUpdateIntervalHours,_tmpIsBuiltin);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getEnabled(final Continuation<? super List<BlocklistEntity>> $completion) {
    final String _sql = "SELECT * FROM blocklists WHERE enabled = 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<BlocklistEntity>>() {
      @Override
      @NonNull
      public List<BlocklistEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "url");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final int _cursorIndexOfLastUpdated = CursorUtil.getColumnIndexOrThrow(_cursor, "lastUpdated");
          final int _cursorIndexOfDomainCount = CursorUtil.getColumnIndexOrThrow(_cursor, "domainCount");
          final int _cursorIndexOfChecksum = CursorUtil.getColumnIndexOrThrow(_cursor, "checksum");
          final int _cursorIndexOfUpdateIntervalHours = CursorUtil.getColumnIndexOrThrow(_cursor, "updateIntervalHours");
          final int _cursorIndexOfIsBuiltin = CursorUtil.getColumnIndexOrThrow(_cursor, "isBuiltin");
          final List<BlocklistEntity> _result = new ArrayList<BlocklistEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BlocklistEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpUrl;
            _tmpUrl = _cursor.getString(_cursorIndexOfUrl);
            final boolean _tmpEnabled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp != 0;
            final long _tmpLastUpdated;
            _tmpLastUpdated = _cursor.getLong(_cursorIndexOfLastUpdated);
            final int _tmpDomainCount;
            _tmpDomainCount = _cursor.getInt(_cursorIndexOfDomainCount);
            final String _tmpChecksum;
            _tmpChecksum = _cursor.getString(_cursorIndexOfChecksum);
            final int _tmpUpdateIntervalHours;
            _tmpUpdateIntervalHours = _cursor.getInt(_cursorIndexOfUpdateIntervalHours);
            final boolean _tmpIsBuiltin;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsBuiltin);
            _tmpIsBuiltin = _tmp_1 != 0;
            _item = new BlocklistEntity(_tmpId,_tmpName,_tmpUrl,_tmpEnabled,_tmpLastUpdated,_tmpDomainCount,_tmpChecksum,_tmpUpdateIntervalHours,_tmpIsBuiltin);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getById(final String id, final Continuation<? super BlocklistEntity> $completion) {
    final String _sql = "SELECT * FROM blocklists WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<BlocklistEntity>() {
      @Override
      @Nullable
      public BlocklistEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "url");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final int _cursorIndexOfLastUpdated = CursorUtil.getColumnIndexOrThrow(_cursor, "lastUpdated");
          final int _cursorIndexOfDomainCount = CursorUtil.getColumnIndexOrThrow(_cursor, "domainCount");
          final int _cursorIndexOfChecksum = CursorUtil.getColumnIndexOrThrow(_cursor, "checksum");
          final int _cursorIndexOfUpdateIntervalHours = CursorUtil.getColumnIndexOrThrow(_cursor, "updateIntervalHours");
          final int _cursorIndexOfIsBuiltin = CursorUtil.getColumnIndexOrThrow(_cursor, "isBuiltin");
          final BlocklistEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpUrl;
            _tmpUrl = _cursor.getString(_cursorIndexOfUrl);
            final boolean _tmpEnabled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp != 0;
            final long _tmpLastUpdated;
            _tmpLastUpdated = _cursor.getLong(_cursorIndexOfLastUpdated);
            final int _tmpDomainCount;
            _tmpDomainCount = _cursor.getInt(_cursorIndexOfDomainCount);
            final String _tmpChecksum;
            _tmpChecksum = _cursor.getString(_cursorIndexOfChecksum);
            final int _tmpUpdateIntervalHours;
            _tmpUpdateIntervalHours = _cursor.getInt(_cursorIndexOfUpdateIntervalHours);
            final boolean _tmpIsBuiltin;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsBuiltin);
            _tmpIsBuiltin = _tmp_1 != 0;
            _result = new BlocklistEntity(_tmpId,_tmpName,_tmpUrl,_tmpEnabled,_tmpLastUpdated,_tmpDomainCount,_tmpChecksum,_tmpUpdateIntervalHours,_tmpIsBuiltin);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
