package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prayer_schedules")
data class PrayerScheduleEntity(
    @PrimaryKey val scheduleKey: String, // e.g. "2026-12-12|-6.17|106.83|20"
    val gregorianDateIso: String,
    val hijriDay: String,
    val hijriMonthEn: String,
    val hijriMonthAr: String,
    val hijriYear: String,
    val subuh: String,
    val terbit: String,
    val dzuhur: String,
    val ashar: String,
    val maghrib: String,
    val isya: String,
    val sourceLabel: String,
    val methodLabel: String,
    val syncedAtMillis: Long
)

@Entity(tableName = "running_texts")
data class RunningTextEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val content: String,
    val isEnabled: Boolean = true,
    val sortOrder: Int = 0
)

@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val category: String, // "KAJIAN", "PENGUMUMAN", "INFAQ"
    val speakerOrOrganizer: String = "",
    val scheduleText: String = "",
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)
