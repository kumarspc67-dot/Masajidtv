package com.example.data.model

enum class DisplayTheme(
    val displayName: String,
    val description: String
) {
    EMERALD_GOLD("Emerald Gold", "Hijau zamrud mewah dengan aksen emas hangat"),
    ISLAMIC_DARK("Islamic Dark", "Hitam obsidian elegan dengan cahaya emas"),
    WHITE_ELEGANT("White Elegant", "Putih gading cerah bersih untuk masjid terang"),
    ROYAL_GREEN("Royal Green", "Hijau kerajaan klasik dengan emas berkilau"),
    MIDNIGHT_BLUE("Midnight Blue", "Biru malam safir futuristik & tenang")
}

enum class DisplayMode(
    val label: String,
    val subtitle: String
) {
    NORMAL("Mode Normal", "Jam utama & jadwal salat 5 waktu"),
    AZAN("Mode Azan", "Panggilan azan saat waktu salat tiba"),
    IQAMAH("Mode Iqamah", "Hitung mundur menuju iqamah berjamaah"),
    SHOLAT("Mode Sholat", "Layar tenang saat jamaah melaksanakan salat"),
    JUMAT("Mode Jumat", "Informasi khutbah, khatib & adab Jumat"),
    PENGUMUMAN("Mode Pengumuman", "Papan informasi, agenda kajian & infaq"),
    ISTIRAHAT("Mode Istirahat", "Tampilan santai dengan ayat & pesan Islami")
}

enum class ClockStyle(val label: String) {
    DIGITAL_LED("Digital LED"),
    MODERN_FUTURISTIC("Modern Masajid"),
    CLASSIC_ELEGANT("Klasik Elegan")
}

enum class FontScalePreset(val label: String, val multiplier: Float) {
    NORMAL("Normal", 1.0f),
    LARGE_TV("Besar (TV)", 1.18f),
    EXTRA_LARGE_MOSQUE("Ekstra Besar", 1.34f)
}

enum class LayoutPreset(val label: String) {
    CLASSIC_16_9("Masajid Split"),
    FOCUS_CLOCK("Minimalis Tengah"),
    INFORMATIVE_GRID("Sidebar Informasi")
}

enum class IslamicOrnamentStyle(
    val label: String,
    val subtitle: String
) {
    OCTAGRAM_CORNERS("Rub el Hizb", "Bintang delapan sudut di tiap penjuru"),
    MOROCCAN_ZELLIJ("Geometris Zellij", "Tesselasi bintang & silang khas Maroko"),
    OTTOMAN_ARCH("Lengkungan Mihrab", "Siluet kubah & arkade khas Utsmani"),
    ARABESQUE_MANDALA("Rosette 12-Sudut", "Shamsa Islami simetris bercahaya"),
    TRELLIS_LATTICE("Kisi Mashrabiya", "Anyaman berlian ukiran kayu & GRC"),
    MINIMAL_FRAME("Minimalis Garis", "Bingkai halus elegan tanpa motif ramai")
}

enum class OrnamentFrameStyle(
    val label: String,
    val subtitle: String
) {
    MIHRAB_ARCH("Mihrab Klasik", "Lengkungan atas & siku sudut emas"),
    DOUBLE_GOLD_BORDER("Bingkai Ganda", "Garis rangkap dengan permata sudut"),
    CORNER_MEDALLION("Medali Sudut", "Rosette bintang kecil di empat sudut"),
    CLEAN_MODERN("Polos Modern", "Tepi lengkung bersih tanpa ukiran")
}

enum class BackgroundGradientStyle(val label: String) {
    VERTICAL("Vertikal"),
    DIAGONAL("Diagonal"),
    RADIAL_CENTER("Pendaran Tengah"),
    SOLID("Solid")
}

enum class OrnamentScalePreset(val label: String, val factor: Float) {
    COMPACT("Halus", 0.72f),
    MEDIUM("Sedang", 1.0f),
    GRAND("Megah", 1.36f)
}

enum class AlertToneType(
    val label: String,
    val description: String
) {
    CHIME("Nada Masjid", "Denting harmonis lembut & menenangkan"),
    BEEP("Bip Digital", "Bunyi bip tegas khas jam digital masjid"),
    DOUBLE_BEEP("Bip Ganda", "Pola bip ganda yang mudah terdengar")
}

enum class IndonesiaTimezone(
    val code: String,
    val zoneId: String,
    val fullLabel: String
) {
    WIB("WIB", "Asia/Jakarta", "WIB (UTC+7)"),
    WITA("WITA", "Asia/Makassar", "WITA (UTC+8)"),
    WIT("WIT", "Asia/Jayapura", "WIT (UTC+9)")
}

enum class CalculationMethod(
    val apiId: Int,
    val label: String,
    val shortLabel: String
) {
    KEMENAG_RI(20, "Kementerian Agama RI (Kemenag)", "Kemenag RI"),
    MWL(3, "Muslim World League (MWL)", "MWL"),
    UMM_AL_QURA(4, "Umm Al-Qura University, Makkah", "Umm Al-Qura"),
    EGYPTIAN(5, "Egyptian General Authority of Survey", "Mesir"),
    MUIS(11, "Majlis Ugama Islam Singapura (MUIS)", "MUIS"),
    JAKIM(17, "Jabatan Kemajuan Islam Malaysia (JAKIM)", "JAKIM"),
    ISNA(2, "Islamic Society of North America (ISNA)", "ISNA"),
    KARACHI(1, "University of Islamic Sciences, Karachi", "Karachi")
}

enum class PrayerName(
    val label: String,
    val arabicLabel: String
) {
    SUBUH("SUBUH", "الفجر"),
    DZUHUR("DZUHUR", "الظهر"),
    ASHAR("ASHAR", "العصر"),
    MAGHRIB("MAGHRIB", "المغرب"),
    ISYA("ISYA", "العشاء")
}

data class IndonesianCityPreset(
    val name: String,
    val province: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: IndonesiaTimezone
)

enum class LocationInputMode(val label: String) {
    CITY("Pilihan Kota"),
    COORDINATES("Koordinat GPS")
}

enum class AsrSchool(val apiId: Int, val label: String, val subtitle: String) {
    STANDARD(0, "Syafi'i / Standar", "Umum di Indonesia (Syafi'i, Maliki, Hanbali)"),
    HANAFI(1, "Hanafi", "Mazhab Hanafi (waktu Ashar lebih akhir)")
}

data class CitySearchResult(
    val id: String,
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: IndonesiaTimezone,
    val isFromOnlineSearch: Boolean = false
) {
    val displayLabel: String
        get() = listOf(name, region.ifBlank { country }).filter { it.isNotBlank() }.joinToString(", ")
}

val INDONESIAN_CITY_PRESETS = listOf(
    // WIB — Jawa
    IndonesianCityPreset("Jakarta Pusat", "DKI Jakarta", -6.1865, 106.8341, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Jakarta Selatan", "DKI Jakarta", -6.2615, 106.8106, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Bogor", "Jawa Barat", -6.5971, 106.8060, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Depok", "Jawa Barat", -6.4025, 106.7942, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Tangerang", "Banten", -6.1783, 106.6319, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Tangerang Selatan", "Banten", -6.2886, 106.7179, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Bekasi", "Jawa Barat", -6.2383, 106.9756, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Bandung", "Jawa Barat", -6.9175, 107.6191, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Cirebon", "Jawa Barat", -6.7320, 108.5523, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Tasikmalaya", "Jawa Barat", -7.3274, 108.2207, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Serang", "Banten", -6.1200, 106.1503, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Semarang", "Jawa Tengah", -6.9932, 110.4203, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Surakarta", "Jawa Tengah", -7.5755, 110.8243, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Purwokerto", "Jawa Tengah", -7.4244, 109.2302, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Tegal", "Jawa Tengah", -6.8797, 109.1256, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Yogyakarta", "DI Yogyakarta", -7.7956, 110.3695, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Surabaya", "Jawa Timur", -7.2575, 112.7521, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Sidoarjo", "Jawa Timur", -7.4478, 112.7183, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Malang", "Jawa Timur", -7.9666, 112.6326, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Kediri", "Jawa Timur", -7.8480, 112.0178, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Jember", "Jawa Timur", -8.1845, 113.6681, IndonesiaTimezone.WIB),
    // WIB — Sumatera & Kalimantan Barat/Tengah
    IndonesianCityPreset("Banda Aceh", "Aceh", 5.5483, 95.3238, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Medan", "Sumatera Utara", 3.5952, 98.6722, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Padang", "Sumatera Barat", -0.9471, 100.4172, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Pekanbaru", "Riau", 0.5071, 101.4478, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Batam", "Kepulauan Riau", 1.0456, 104.0305, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Jambi", "Jambi", -1.6101, 103.6131, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Bengkulu", "Bengkulu", -3.7928, 102.2608, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Palembang", "Sumatera Selatan", -2.9761, 104.7754, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Pangkalpinang", "Bangka Belitung", -2.1316, 106.1169, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Bandar Lampung", "Lampung", -5.4292, 105.2610, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Pontianak", "Kalimantan Barat", -0.0263, 109.3425, IndonesiaTimezone.WIB),
    IndonesianCityPreset("Palangkaraya", "Kalimantan Tengah", -2.2136, 113.9108, IndonesiaTimezone.WIB),
    // WITA — Bali, Nusa Tenggara, Kalimantan Selatan/Timur/Utara, Sulawesi
    IndonesianCityPreset("Denpasar", "Bali", -8.6705, 115.2126, IndonesiaTimezone.WITA),
    IndonesianCityPreset("Mataram", "Nusa Tenggara Barat", -8.5833, 116.1167, IndonesiaTimezone.WITA),
    IndonesianCityPreset("Kupang", "Nusa Tenggara Timur", -10.1772, 123.6070, IndonesiaTimezone.WITA),
    IndonesianCityPreset("Banjarmasin", "Kalimantan Selatan", -3.3186, 114.5944, IndonesiaTimezone.WITA),
    IndonesianCityPreset("Balikpapan", "Kalimantan Timur", -1.2379, 116.8529, IndonesiaTimezone.WITA),
    IndonesianCityPreset("Samarinda", "Kalimantan Timur", -0.5022, 117.1536, IndonesiaTimezone.WITA),
    IndonesianCityPreset("Makassar", "Sulawesi Selatan", -5.1477, 119.4327, IndonesiaTimezone.WITA),
    IndonesianCityPreset("Palu", "Sulawesi Tengah", -0.9003, 119.8780, IndonesiaTimezone.WITA),
    IndonesianCityPreset("Kendari", "Sulawesi Tenggara", -3.9985, 122.5129, IndonesiaTimezone.WITA),
    IndonesianCityPreset("Manado", "Sulawesi Utara", 1.4748, 124.8421, IndonesiaTimezone.WITA),
    IndonesianCityPreset("Gorontalo", "Gorontalo", 0.5435, 123.0568, IndonesiaTimezone.WITA),
    // WIT — Maluku & Papua
    IndonesianCityPreset("Ambon", "Maluku", -3.6954, 128.1814, IndonesiaTimezone.WIT),
    IndonesianCityPreset("Ternate", "Maluku Utara", 0.7893, 127.3870, IndonesiaTimezone.WIT),
    IndonesianCityPreset("Sorong", "Papua Barat Daya", -0.8761, 131.2558, IndonesiaTimezone.WIT),
    IndonesianCityPreset("Jayapura", "Papua", -2.5916, 140.6690, IndonesiaTimezone.WIT),
    IndonesianCityPreset("Merauke", "Papua Selatan", -8.4932, 140.4018, IndonesiaTimezone.WIT)
)

data class MosqueSettings(
    val mosqueName: String = "Masjid Agung Al-Munawwarah",
    val mosqueAddress: String = "Jl. Merdeka Raya No. 1, Pusat Kota",
    val mosqueLocationLabel: String = "Jakarta Pusat, DKI Jakarta",
    val locationInputMode: LocationInputMode = LocationInputMode.CITY,
    val selectedCityName: String = "Jakarta Pusat",
    val selectedCountryName: String = "Indonesia",
    val useCityEndpoint: Boolean = false,
    val latitude: Double = -6.1865,
    val longitude: Double = 106.8341,
    val timezone: IndonesiaTimezone = IndonesiaTimezone.WIB,
    val calculationMethod: CalculationMethod = CalculationMethod.KEMENAG_RI,
    val asrSchool: AsrSchool = AsrSchool.STANDARD,
    val autoSyncEnabled: Boolean = true,
    val autoSyncIntervalHours: Int = 6,
    val logoUri: String = "",
    val backgroundImageUri: String = "",
    val theme: DisplayTheme = DisplayTheme.EMERALD_GOLD,
    val customBgTopHex: String = "",
    val customBgBottomHex: String = "",
    val customOrnamentHex: String = "",
    val customAccentHex: String = "",
    val backgroundGradientStyle: BackgroundGradientStyle = BackgroundGradientStyle.VERTICAL,
    val showBackdropTexture: Boolean = true,
    val ambientGlowEnabled: Boolean = true,
    val backgroundImageDim: Float = 0.54f,
    val ornamentStyle: IslamicOrnamentStyle = IslamicOrnamentStyle.MINIMAL_FRAME,
    val ornamentFrameStyle: OrnamentFrameStyle = OrnamentFrameStyle.CLEAN_MODERN,
    val ornamentScale: OrnamentScalePreset = OrnamentScalePreset.MEDIUM,
    val ornamentAnimationEnabled: Boolean = true,
    val clockStyle: ClockStyle = ClockStyle.MODERN_FUTURISTIC,
    val fontScale: FontScalePreset = FontScalePreset.NORMAL,
    val layoutPreset: LayoutPreset = LayoutPreset.CLASSIC_16_9,
    val patternOpacity: Float = 0.08f,
    val azanDurationSeconds: Int = 90,
    val iqamahSubuhMinutes: Int = 12,
    val iqamahDzuhurMinutes: Int = 10,
    val iqamahAsharMinutes: Int = 10,
    val iqamahMaghribMinutes: Int = 7,
    val iqamahIsyaMinutes: Int = 10,
    val sholatDurationMinutes: Int = 12,
    val autoPrayerModeEnabled: Boolean = true,
    val autoJumatModeEnabled: Boolean = true,
    val alertSoundEnabled: Boolean = true,
    val alertBlinkEnabled: Boolean = true,
    val iqamahFinalBeepEnabled: Boolean = true,
    val iqamahWarningSeconds: Int = 10,
    val preAzanAlertEnabled: Boolean = true,
    val alertToneType: AlertToneType = AlertToneType.CHIME,
    val hijriAdjustmentDays: Int = 0,
    val manualHijriOverride: String = "",
    val jumatKhatib: String = "Ust. H. Ahmad Fauzan, Lc., M.A.",
    val jumatImam: String = "Ust. Muhammad Ridwan, Al-Hafidz",
    val jumatMuadzin: String = "Sdr. Bilal Ramadhan",
    val jumatTopic: String = "Menjaga Persatuan Umat & Kemakmuran Masjid",
    val runningTextSpeed: Float = 1.0f,
    val runningTextEnabled: Boolean = true,
    val runningTextBgHex: String = "",
    val runningTextColorHex: String = "",
    val runningTextBadgeHex: String = "",
    val runningTextBorderHex: String = "",
    val runningTextBadgeLabel: String = "INFO MASJID",
    val runningTextSeparator: String = "✦",
    val runningTextFontSizeSp: Int = 15,
    val runningTextBold: Boolean = false,
    val showIslamicInsights: Boolean = true,
    val showSeconds: Boolean = true,
    val showTerbitTime: Boolean = true,
    val fullscreenByDefault: Boolean = false,
    val ihtiyatSubuh: Int = 0,
    val ihtiyatDzuhur: Int = 0,
    val ihtiyatAshar: Int = 0,
    val ihtiyatMaghrib: Int = 0,
    val ihtiyatIsya: Int = 0
) {
    fun iqamahMinutesFor(prayer: PrayerName): Int = when (prayer) {
        PrayerName.SUBUH -> iqamahSubuhMinutes
        PrayerName.DZUHUR -> iqamahDzuhurMinutes
        PrayerName.ASHAR -> iqamahAsharMinutes
        PrayerName.MAGHRIB -> iqamahMaghribMinutes
        PrayerName.ISYA -> iqamahIsyaMinutes
    }

    fun ihtiyatFor(prayer: PrayerName): Int = when (prayer) {
        PrayerName.SUBUH -> ihtiyatSubuh
        PrayerName.DZUHUR -> ihtiyatDzuhur
        PrayerName.ASHAR -> ihtiyatAshar
        PrayerName.MAGHRIB -> ihtiyatMaghrib
        PrayerName.ISYA -> ihtiyatIsya
    }
}

data class PrayerTimeSlot(
    val prayer: PrayerName,
    val time24: String,
    val hour: Int,
    val minute: Int,
    val isNext: Boolean = false,
    val isCurrentActive: Boolean = false
)

data class VerifiedPrayerSchedule(
    val gregorianDateIso: String,
    val hijriDay: String,
    val hijriMonthEn: String,
    val hijriMonthAr: String,
    val hijriYear: String,
    val terbitTime: String,
    val slots: List<PrayerTimeSlot>,
    val sourceLabel: String,
    val methodLabel: String,
    val isFromCache: Boolean,
    val syncedAtMillis: Long,
    val cachedDaysAhead: Int = 1
)

data class AsmaulHusnaItem(
    val number: Int,
    val arabic: String,
    val latin: String,
    val meaning: String
)

data class QuranVerseItem(
    val id: Int,
    val surahName: String,
    val ayatNumber: String,
    val arabic: String,
    val translation: String,
    val themeTag: String
)

data class HadithItem(
    val id: Int,
    val title: String,
    val arabic: String,
    val translation: String,
    val narrator: String
)

data class DuaItem(
    val id: Int,
    val title: String,
    val arabic: String,
    val latin: String,
    val translation: String
)
