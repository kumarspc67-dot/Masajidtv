package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerScheduleDao {
    @Query("SELECT * FROM prayer_schedules WHERE scheduleKey = :key LIMIT 1")
    fun observeSchedule(key: String): Flow<PrayerScheduleEntity?>

    @Query("SELECT * FROM prayer_schedules WHERE scheduleKey = :key LIMIT 1")
    suspend fun getSchedule(key: String): PrayerScheduleEntity?

    @Query("SELECT * FROM prayer_schedules WHERE gregorianDateIso = :dateIso ORDER BY syncedAtMillis DESC LIMIT 1")
    suspend fun getAnyScheduleForDate(dateIso: String): PrayerScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(schedules: List<PrayerScheduleEntity>)

    @Query("SELECT COUNT(*) FROM prayer_schedules WHERE scheduleKey LIKE '%|' || :locationSuffix AND gregorianDateIso >= :fromIso")
    suspend fun countForLocationSuffix(locationSuffix: String, fromIso: String): Int

    @Query("DELETE FROM prayer_schedules WHERE gregorianDateIso < :cutoffIso")
    suspend fun deleteOlderThan(cutoffIso: String)
}

@Dao
interface RunningTextDao {
    @Query("SELECT * FROM running_texts ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<RunningTextEntity>>

    @Query("SELECT COUNT(*) FROM running_texts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<RunningTextEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RunningTextEntity)

    @Update
    suspend fun update(item: RunningTextEntity)

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM running_texts")
    suspend fun maxSortOrder(): Int

    @Query("UPDATE running_texts SET isEnabled = :enabled")
    suspend fun setAllEnabled(enabled: Boolean)

    @Query("DELETE FROM running_texts WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM running_texts")
    suspend fun deleteAll()
}

@Dao
interface AnnouncementDao {
    @Query("SELECT * FROM announcements ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<AnnouncementEntity>>

    @Query("SELECT COUNT(*) FROM announcements")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AnnouncementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AnnouncementEntity)

    @Update
    suspend fun update(item: AnnouncementEntity)

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM announcements")
    suspend fun deleteAll()
}

@Database(
    entities = [
        PrayerScheduleEntity::class,
        RunningTextEntity::class,
        AnnouncementEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MasajidunDatabase : RoomDatabase() {
    abstract fun prayerScheduleDao(): PrayerScheduleDao
    abstract fun runningTextDao(): RunningTextDao
    abstract fun announcementDao(): AnnouncementDao

    companion object {
        @Volatile
        private var INSTANCE: MasajidunDatabase? = null

        fun getInstance(context: Context): MasajidunDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MasajidunDatabase::class.java,
                    "masajidun_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
