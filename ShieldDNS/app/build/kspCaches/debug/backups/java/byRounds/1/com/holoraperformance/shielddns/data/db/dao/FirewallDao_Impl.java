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
import com.holoraperformance.shielddns.data.db.entity.FirewallRuleEntity;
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
public final class FirewallDao_Impl implements FirewallDao {
  private final RoomDatabase __db;

  private final EntityDeletionOrUpdateAdapter<FirewallRuleEntity> __updateAdapterOfFirewallRuleEntity;

  private final SharedSQLiteStatement __preparedStmtOfDelete;

  private final EntityUpsertionAdapter<FirewallRuleEntity> __upsertionAdapterOfFirewallRuleEntity;

  public FirewallDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__updateAdapterOfFirewallRuleEntity = new EntityDeletionOrUpdateAdapter<FirewallRuleEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `firewall_rules` SET `appUid` = ?,`packageName` = ?,`appName` = ?,`blockWifi` = ?,`blockMobile` = ?,`blockRoaming` = ?,`blockBackground` = ?,`updatedAt` = ? WHERE `appUid` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final FirewallRuleEntity entity) {
        statement.bindLong(1, entity.getAppUid());
        statement.bindString(2, entity.getPackageName());
        statement.bindString(3, entity.getAppName());
        final int _tmp = entity.getBlockWifi() ? 1 : 0;
        statement.bindLong(4, _tmp);
        final int _tmp_1 = entity.getBlockMobile() ? 1 : 0;
        statement.bindLong(5, _tmp_1);
        final int _tmp_2 = entity.getBlockRoaming() ? 1 : 0;
        statement.bindLong(6, _tmp_2);
        final int _tmp_3 = entity.getBlockBackground() ? 1 : 0;
        statement.bindLong(7, _tmp_3);
        statement.bindLong(8, entity.getUpdatedAt());
        statement.bindLong(9, entity.getAppUid());
      }
    };
    this.__preparedStmtOfDelete = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM firewall_rules WHERE appUid = ?";
        return _query;
      }
    };
    this.__upsertionAdapterOfFirewallRuleEntity = new EntityUpsertionAdapter<FirewallRuleEntity>(new EntityInsertionAdapter<FirewallRuleEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT INTO `firewall_rules` (`appUid`,`packageName`,`appName`,`blockWifi`,`blockMobile`,`blockRoaming`,`blockBackground`,`updatedAt`) VALUES (?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final FirewallRuleEntity entity) {
        statement.bindLong(1, entity.getAppUid());
        statement.bindString(2, entity.getPackageName());
        statement.bindString(3, entity.getAppName());
        final int _tmp = entity.getBlockWifi() ? 1 : 0;
        statement.bindLong(4, _tmp);
        final int _tmp_1 = entity.getBlockMobile() ? 1 : 0;
        statement.bindLong(5, _tmp_1);
        final int _tmp_2 = entity.getBlockRoaming() ? 1 : 0;
        statement.bindLong(6, _tmp_2);
        final int _tmp_3 = entity.getBlockBackground() ? 1 : 0;
        statement.bindLong(7, _tmp_3);
        statement.bindLong(8, entity.getUpdatedAt());
      }
    }, new EntityDeletionOrUpdateAdapter<FirewallRuleEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE `firewall_rules` SET `appUid` = ?,`packageName` = ?,`appName` = ?,`blockWifi` = ?,`blockMobile` = ?,`blockRoaming` = ?,`blockBackground` = ?,`updatedAt` = ? WHERE `appUid` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final FirewallRuleEntity entity) {
        statement.bindLong(1, entity.getAppUid());
        statement.bindString(2, entity.getPackageName());
        statement.bindString(3, entity.getAppName());
        final int _tmp = entity.getBlockWifi() ? 1 : 0;
        statement.bindLong(4, _tmp);
        final int _tmp_1 = entity.getBlockMobile() ? 1 : 0;
        statement.bindLong(5, _tmp_1);
        final int _tmp_2 = entity.getBlockRoaming() ? 1 : 0;
        statement.bindLong(6, _tmp_2);
        final int _tmp_3 = entity.getBlockBackground() ? 1 : 0;
        statement.bindLong(7, _tmp_3);
        statement.bindLong(8, entity.getUpdatedAt());
        statement.bindLong(9, entity.getAppUid());
      }
    });
  }

  @Override
  public Object update(final FirewallRuleEntity rule,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfFirewallRuleEntity.handle(rule);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object delete(final int uid, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDelete.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, uid);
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
          __preparedStmtOfDelete.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object upsert(final FirewallRuleEntity rule,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __upsertionAdapterOfFirewallRuleEntity.upsert(rule);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<FirewallRuleEntity>> observeAll() {
    final String _sql = "SELECT * FROM firewall_rules ORDER BY appName ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"firewall_rules"}, new Callable<List<FirewallRuleEntity>>() {
      @Override
      @NonNull
      public List<FirewallRuleEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfAppUid = CursorUtil.getColumnIndexOrThrow(_cursor, "appUid");
          final int _cursorIndexOfPackageName = CursorUtil.getColumnIndexOrThrow(_cursor, "packageName");
          final int _cursorIndexOfAppName = CursorUtil.getColumnIndexOrThrow(_cursor, "appName");
          final int _cursorIndexOfBlockWifi = CursorUtil.getColumnIndexOrThrow(_cursor, "blockWifi");
          final int _cursorIndexOfBlockMobile = CursorUtil.getColumnIndexOrThrow(_cursor, "blockMobile");
          final int _cursorIndexOfBlockRoaming = CursorUtil.getColumnIndexOrThrow(_cursor, "blockRoaming");
          final int _cursorIndexOfBlockBackground = CursorUtil.getColumnIndexOrThrow(_cursor, "blockBackground");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<FirewallRuleEntity> _result = new ArrayList<FirewallRuleEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final FirewallRuleEntity _item;
            final int _tmpAppUid;
            _tmpAppUid = _cursor.getInt(_cursorIndexOfAppUid);
            final String _tmpPackageName;
            _tmpPackageName = _cursor.getString(_cursorIndexOfPackageName);
            final String _tmpAppName;
            _tmpAppName = _cursor.getString(_cursorIndexOfAppName);
            final boolean _tmpBlockWifi;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfBlockWifi);
            _tmpBlockWifi = _tmp != 0;
            final boolean _tmpBlockMobile;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfBlockMobile);
            _tmpBlockMobile = _tmp_1 != 0;
            final boolean _tmpBlockRoaming;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfBlockRoaming);
            _tmpBlockRoaming = _tmp_2 != 0;
            final boolean _tmpBlockBackground;
            final int _tmp_3;
            _tmp_3 = _cursor.getInt(_cursorIndexOfBlockBackground);
            _tmpBlockBackground = _tmp_3 != 0;
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new FirewallRuleEntity(_tmpAppUid,_tmpPackageName,_tmpAppName,_tmpBlockWifi,_tmpBlockMobile,_tmpBlockRoaming,_tmpBlockBackground,_tmpUpdatedAt);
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
  public Object getAll(final Continuation<? super List<FirewallRuleEntity>> $completion) {
    final String _sql = "SELECT * FROM firewall_rules";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<FirewallRuleEntity>>() {
      @Override
      @NonNull
      public List<FirewallRuleEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfAppUid = CursorUtil.getColumnIndexOrThrow(_cursor, "appUid");
          final int _cursorIndexOfPackageName = CursorUtil.getColumnIndexOrThrow(_cursor, "packageName");
          final int _cursorIndexOfAppName = CursorUtil.getColumnIndexOrThrow(_cursor, "appName");
          final int _cursorIndexOfBlockWifi = CursorUtil.getColumnIndexOrThrow(_cursor, "blockWifi");
          final int _cursorIndexOfBlockMobile = CursorUtil.getColumnIndexOrThrow(_cursor, "blockMobile");
          final int _cursorIndexOfBlockRoaming = CursorUtil.getColumnIndexOrThrow(_cursor, "blockRoaming");
          final int _cursorIndexOfBlockBackground = CursorUtil.getColumnIndexOrThrow(_cursor, "blockBackground");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<FirewallRuleEntity> _result = new ArrayList<FirewallRuleEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final FirewallRuleEntity _item;
            final int _tmpAppUid;
            _tmpAppUid = _cursor.getInt(_cursorIndexOfAppUid);
            final String _tmpPackageName;
            _tmpPackageName = _cursor.getString(_cursorIndexOfPackageName);
            final String _tmpAppName;
            _tmpAppName = _cursor.getString(_cursorIndexOfAppName);
            final boolean _tmpBlockWifi;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfBlockWifi);
            _tmpBlockWifi = _tmp != 0;
            final boolean _tmpBlockMobile;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfBlockMobile);
            _tmpBlockMobile = _tmp_1 != 0;
            final boolean _tmpBlockRoaming;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfBlockRoaming);
            _tmpBlockRoaming = _tmp_2 != 0;
            final boolean _tmpBlockBackground;
            final int _tmp_3;
            _tmp_3 = _cursor.getInt(_cursorIndexOfBlockBackground);
            _tmpBlockBackground = _tmp_3 != 0;
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new FirewallRuleEntity(_tmpAppUid,_tmpPackageName,_tmpAppName,_tmpBlockWifi,_tmpBlockMobile,_tmpBlockRoaming,_tmpBlockBackground,_tmpUpdatedAt);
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
  public Object getForUid(final int uid,
      final Continuation<? super FirewallRuleEntity> $completion) {
    final String _sql = "SELECT * FROM firewall_rules WHERE appUid = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, uid);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<FirewallRuleEntity>() {
      @Override
      @Nullable
      public FirewallRuleEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfAppUid = CursorUtil.getColumnIndexOrThrow(_cursor, "appUid");
          final int _cursorIndexOfPackageName = CursorUtil.getColumnIndexOrThrow(_cursor, "packageName");
          final int _cursorIndexOfAppName = CursorUtil.getColumnIndexOrThrow(_cursor, "appName");
          final int _cursorIndexOfBlockWifi = CursorUtil.getColumnIndexOrThrow(_cursor, "blockWifi");
          final int _cursorIndexOfBlockMobile = CursorUtil.getColumnIndexOrThrow(_cursor, "blockMobile");
          final int _cursorIndexOfBlockRoaming = CursorUtil.getColumnIndexOrThrow(_cursor, "blockRoaming");
          final int _cursorIndexOfBlockBackground = CursorUtil.getColumnIndexOrThrow(_cursor, "blockBackground");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final FirewallRuleEntity _result;
          if (_cursor.moveToFirst()) {
            final int _tmpAppUid;
            _tmpAppUid = _cursor.getInt(_cursorIndexOfAppUid);
            final String _tmpPackageName;
            _tmpPackageName = _cursor.getString(_cursorIndexOfPackageName);
            final String _tmpAppName;
            _tmpAppName = _cursor.getString(_cursorIndexOfAppName);
            final boolean _tmpBlockWifi;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfBlockWifi);
            _tmpBlockWifi = _tmp != 0;
            final boolean _tmpBlockMobile;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfBlockMobile);
            _tmpBlockMobile = _tmp_1 != 0;
            final boolean _tmpBlockRoaming;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfBlockRoaming);
            _tmpBlockRoaming = _tmp_2 != 0;
            final boolean _tmpBlockBackground;
            final int _tmp_3;
            _tmp_3 = _cursor.getInt(_cursorIndexOfBlockBackground);
            _tmpBlockBackground = _tmp_3 != 0;
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new FirewallRuleEntity(_tmpAppUid,_tmpPackageName,_tmpAppName,_tmpBlockWifi,_tmpBlockMobile,_tmpBlockRoaming,_tmpBlockBackground,_tmpUpdatedAt);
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
