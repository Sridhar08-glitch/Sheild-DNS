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
import androidx.room.RoomDatabaseKt;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.holoraperformance.shielddns.data.db.entity.StatisticsDailyEntity;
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
public final class StatisticsDao_Impl implements StatisticsDao {
  private final RoomDatabase __db;

  private final SharedSQLiteStatement __preparedStmtOfPurgeOlderThan;

  private final EntityUpsertionAdapter<StatisticsDailyEntity> __upsertionAdapterOfStatisticsDailyEntity;

  public StatisticsDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__preparedStmtOfPurgeOlderThan = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM statistics_daily WHERE date < ?";
        return _query;
      }
    };
    this.__upsertionAdapterOfStatisticsDailyEntity = new EntityUpsertionAdapter<StatisticsDailyEntity>(new EntityInsertionAdapter<StatisticsDailyEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT INTO `statistics_daily` (`date`,`queriesTotal`,`queriesBlocked`,`adsBlocked`,`trackersBlocked`,`malwareBlocked`,`popundersBlocked`,`threatsDetected`,`dataSavedKb`,`avgLatencyMs`) VALUES (?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final StatisticsDailyEntity entity) {
        statement.bindString(1, entity.getDate());
        statement.bindLong(2, entity.getQueriesTotal());
        statement.bindLong(3, entity.getQueriesBlocked());
        statement.bindLong(4, entity.getAdsBlocked());
        statement.bindLong(5, entity.getTrackersBlocked());
        statement.bindLong(6, entity.getMalwareBlocked());
        statement.bindLong(7, entity.getPopundersBlocked());
        statement.bindLong(8, entity.getThreatsDetected());
        statement.bindLong(9, entity.getDataSavedKb());
        statement.bindLong(10, entity.getAvgLatencyMs());
      }
    }, new EntityDeletionOrUpdateAdapter<StatisticsDailyEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE `statistics_daily` SET `date` = ?,`queriesTotal` = ?,`queriesBlocked` = ?,`adsBlocked` = ?,`trackersBlocked` = ?,`malwareBlocked` = ?,`popundersBlocked` = ?,`threatsDetected` = ?,`dataSavedKb` = ?,`avgLatencyMs` = ? WHERE `date` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final StatisticsDailyEntity entity) {
        statement.bindString(1, entity.getDate());
        statement.bindLong(2, entity.getQueriesTotal());
        statement.bindLong(3, entity.getQueriesBlocked());
        statement.bindLong(4, entity.getAdsBlocked());
        statement.bindLong(5, entity.getTrackersBlocked());
        statement.bindLong(6, entity.getMalwareBlocked());
        statement.bindLong(7, entity.getPopundersBlocked());
        statement.bindLong(8, entity.getThreatsDetected());
        statement.bindLong(9, entity.getDataSavedKb());
        statement.bindLong(10, entity.getAvgLatencyMs());
        statement.bindString(11, entity.getDate());
      }
    });
  }

  @Override
  public Object accumulate(final StatisticsDailyEntity delta,
      final Continuation<? super Unit> $completion) {
    return RoomDatabaseKt.withTransaction(__db, (__cont) -> StatisticsDao.DefaultImpls.accumulate(StatisticsDao_Impl.this, delta, __cont), $completion);
  }

  @Override
  public Object purgeOlderThan(final String olderThan,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfPurgeOlderThan.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, olderThan);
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
          __preparedStmtOfPurgeOlderThan.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object upsert(final StatisticsDailyEntity entity,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __upsertionAdapterOfStatisticsDailyEntity.upsert(entity);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<StatisticsDailyEntity>> observeRecent(final int limit) {
    final String _sql = "SELECT * FROM statistics_daily ORDER BY date DESC LIMIT ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, limit);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"statistics_daily"}, new Callable<List<StatisticsDailyEntity>>() {
      @Override
      @NonNull
      public List<StatisticsDailyEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfQueriesTotal = CursorUtil.getColumnIndexOrThrow(_cursor, "queriesTotal");
          final int _cursorIndexOfQueriesBlocked = CursorUtil.getColumnIndexOrThrow(_cursor, "queriesBlocked");
          final int _cursorIndexOfAdsBlocked = CursorUtil.getColumnIndexOrThrow(_cursor, "adsBlocked");
          final int _cursorIndexOfTrackersBlocked = CursorUtil.getColumnIndexOrThrow(_cursor, "trackersBlocked");
          final int _cursorIndexOfMalwareBlocked = CursorUtil.getColumnIndexOrThrow(_cursor, "malwareBlocked");
          final int _cursorIndexOfPopundersBlocked = CursorUtil.getColumnIndexOrThrow(_cursor, "popundersBlocked");
          final int _cursorIndexOfThreatsDetected = CursorUtil.getColumnIndexOrThrow(_cursor, "threatsDetected");
          final int _cursorIndexOfDataSavedKb = CursorUtil.getColumnIndexOrThrow(_cursor, "dataSavedKb");
          final int _cursorIndexOfAvgLatencyMs = CursorUtil.getColumnIndexOrThrow(_cursor, "avgLatencyMs");
          final List<StatisticsDailyEntity> _result = new ArrayList<StatisticsDailyEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final StatisticsDailyEntity _item;
            final String _tmpDate;
            _tmpDate = _cursor.getString(_cursorIndexOfDate);
            final long _tmpQueriesTotal;
            _tmpQueriesTotal = _cursor.getLong(_cursorIndexOfQueriesTotal);
            final long _tmpQueriesBlocked;
            _tmpQueriesBlocked = _cursor.getLong(_cursorIndexOfQueriesBlocked);
            final long _tmpAdsBlocked;
            _tmpAdsBlocked = _cursor.getLong(_cursorIndexOfAdsBlocked);
            final long _tmpTrackersBlocked;
            _tmpTrackersBlocked = _cursor.getLong(_cursorIndexOfTrackersBlocked);
            final long _tmpMalwareBlocked;
            _tmpMalwareBlocked = _cursor.getLong(_cursorIndexOfMalwareBlocked);
            final long _tmpPopundersBlocked;
            _tmpPopundersBlocked = _cursor.getLong(_cursorIndexOfPopundersBlocked);
            final long _tmpThreatsDetected;
            _tmpThreatsDetected = _cursor.getLong(_cursorIndexOfThreatsDetected);
            final long _tmpDataSavedKb;
            _tmpDataSavedKb = _cursor.getLong(_cursorIndexOfDataSavedKb);
            final int _tmpAvgLatencyMs;
            _tmpAvgLatencyMs = _cursor.getInt(_cursorIndexOfAvgLatencyMs);
            _item = new StatisticsDailyEntity(_tmpDate,_tmpQueriesTotal,_tmpQueriesBlocked,_tmpAdsBlocked,_tmpTrackersBlocked,_tmpMalwareBlocked,_tmpPopundersBlocked,_tmpThreatsDetected,_tmpDataSavedKb,_tmpAvgLatencyMs);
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
  public Object getRange(final String from, final String to,
      final Continuation<? super List<StatisticsDailyEntity>> $completion) {
    final String _sql = "SELECT * FROM statistics_daily WHERE date BETWEEN ? AND ? ORDER BY date ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, from);
    _argIndex = 2;
    _statement.bindString(_argIndex, to);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<StatisticsDailyEntity>>() {
      @Override
      @NonNull
      public List<StatisticsDailyEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfQueriesTotal = CursorUtil.getColumnIndexOrThrow(_cursor, "queriesTotal");
          final int _cursorIndexOfQueriesBlocked = CursorUtil.getColumnIndexOrThrow(_cursor, "queriesBlocked");
          final int _cursorIndexOfAdsBlocked = CursorUtil.getColumnIndexOrThrow(_cursor, "adsBlocked");
          final int _cursorIndexOfTrackersBlocked = CursorUtil.getColumnIndexOrThrow(_cursor, "trackersBlocked");
          final int _cursorIndexOfMalwareBlocked = CursorUtil.getColumnIndexOrThrow(_cursor, "malwareBlocked");
          final int _cursorIndexOfPopundersBlocked = CursorUtil.getColumnIndexOrThrow(_cursor, "popundersBlocked");
          final int _cursorIndexOfThreatsDetected = CursorUtil.getColumnIndexOrThrow(_cursor, "threatsDetected");
          final int _cursorIndexOfDataSavedKb = CursorUtil.getColumnIndexOrThrow(_cursor, "dataSavedKb");
          final int _cursorIndexOfAvgLatencyMs = CursorUtil.getColumnIndexOrThrow(_cursor, "avgLatencyMs");
          final List<StatisticsDailyEntity> _result = new ArrayList<StatisticsDailyEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final StatisticsDailyEntity _item;
            final String _tmpDate;
            _tmpDate = _cursor.getString(_cursorIndexOfDate);
            final long _tmpQueriesTotal;
            _tmpQueriesTotal = _cursor.getLong(_cursorIndexOfQueriesTotal);
            final long _tmpQueriesBlocked;
            _tmpQueriesBlocked = _cursor.getLong(_cursorIndexOfQueriesBlocked);
            final long _tmpAdsBlocked;
            _tmpAdsBlocked = _cursor.getLong(_cursorIndexOfAdsBlocked);
            final long _tmpTrackersBlocked;
            _tmpTrackersBlocked = _cursor.getLong(_cursorIndexOfTrackersBlocked);
            final long _tmpMalwareBlocked;
            _tmpMalwareBlocked = _cursor.getLong(_cursorIndexOfMalwareBlocked);
            final long _tmpPopundersBlocked;
            _tmpPopundersBlocked = _cursor.getLong(_cursorIndexOfPopundersBlocked);
            final long _tmpThreatsDetected;
            _tmpThreatsDetected = _cursor.getLong(_cursorIndexOfThreatsDetected);
            final long _tmpDataSavedKb;
            _tmpDataSavedKb = _cursor.getLong(_cursorIndexOfDataSavedKb);
            final int _tmpAvgLatencyMs;
            _tmpAvgLatencyMs = _cursor.getInt(_cursorIndexOfAvgLatencyMs);
            _item = new StatisticsDailyEntity(_tmpDate,_tmpQueriesTotal,_tmpQueriesBlocked,_tmpAdsBlocked,_tmpTrackersBlocked,_tmpMalwareBlocked,_tmpPopundersBlocked,_tmpThreatsDetected,_tmpDataSavedKb,_tmpAvgLatencyMs);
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
  public Object getForDate(final String date,
      final Continuation<? super StatisticsDailyEntity> $completion) {
    final String _sql = "SELECT * FROM statistics_daily WHERE date = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, date);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<StatisticsDailyEntity>() {
      @Override
      @Nullable
      public StatisticsDailyEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfQueriesTotal = CursorUtil.getColumnIndexOrThrow(_cursor, "queriesTotal");
          final int _cursorIndexOfQueriesBlocked = CursorUtil.getColumnIndexOrThrow(_cursor, "queriesBlocked");
          final int _cursorIndexOfAdsBlocked = CursorUtil.getColumnIndexOrThrow(_cursor, "adsBlocked");
          final int _cursorIndexOfTrackersBlocked = CursorUtil.getColumnIndexOrThrow(_cursor, "trackersBlocked");
          final int _cursorIndexOfMalwareBlocked = CursorUtil.getColumnIndexOrThrow(_cursor, "malwareBlocked");
          final int _cursorIndexOfPopundersBlocked = CursorUtil.getColumnIndexOrThrow(_cursor, "popundersBlocked");
          final int _cursorIndexOfThreatsDetected = CursorUtil.getColumnIndexOrThrow(_cursor, "threatsDetected");
          final int _cursorIndexOfDataSavedKb = CursorUtil.getColumnIndexOrThrow(_cursor, "dataSavedKb");
          final int _cursorIndexOfAvgLatencyMs = CursorUtil.getColumnIndexOrThrow(_cursor, "avgLatencyMs");
          final StatisticsDailyEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpDate;
            _tmpDate = _cursor.getString(_cursorIndexOfDate);
            final long _tmpQueriesTotal;
            _tmpQueriesTotal = _cursor.getLong(_cursorIndexOfQueriesTotal);
            final long _tmpQueriesBlocked;
            _tmpQueriesBlocked = _cursor.getLong(_cursorIndexOfQueriesBlocked);
            final long _tmpAdsBlocked;
            _tmpAdsBlocked = _cursor.getLong(_cursorIndexOfAdsBlocked);
            final long _tmpTrackersBlocked;
            _tmpTrackersBlocked = _cursor.getLong(_cursorIndexOfTrackersBlocked);
            final long _tmpMalwareBlocked;
            _tmpMalwareBlocked = _cursor.getLong(_cursorIndexOfMalwareBlocked);
            final long _tmpPopundersBlocked;
            _tmpPopundersBlocked = _cursor.getLong(_cursorIndexOfPopundersBlocked);
            final long _tmpThreatsDetected;
            _tmpThreatsDetected = _cursor.getLong(_cursorIndexOfThreatsDetected);
            final long _tmpDataSavedKb;
            _tmpDataSavedKb = _cursor.getLong(_cursorIndexOfDataSavedKb);
            final int _tmpAvgLatencyMs;
            _tmpAvgLatencyMs = _cursor.getInt(_cursorIndexOfAvgLatencyMs);
            _result = new StatisticsDailyEntity(_tmpDate,_tmpQueriesTotal,_tmpQueriesBlocked,_tmpAdsBlocked,_tmpTrackersBlocked,_tmpMalwareBlocked,_tmpPopundersBlocked,_tmpThreatsDetected,_tmpDataSavedKb,_tmpAvgLatencyMs);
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
