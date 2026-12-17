package com.example.data.model

data class SurahInfo(
    val number: Int,
    val arabicName: String,
    val englishName: String,
    val englishTranslation: String,
    val ayahCount: Int,
    val startPage: Int,
    val isMakki: Boolean,
    val revelationOrder: Int
)

data class JuzInfo(
    val number: Int,
    val arabicName: String,
    val startSurah: Int,
    val startAyah: Int,
    val startPage: Int
)

data class HizbInfo(
    val number: Int,
    val juzNumber: Int,
    val startPage: Int,
    val startSurah: Int,
    val startAyah: Int
)

data class PageMetadata(
    val pageNumber: Int,
    val juzNumber: Int,
    val hizbNumber: Int,
    val hizbQuarterLabelAr: String,
    val primarySurah: SurahInfo
)

data class Reciter(
    val id: String,
    val arabicName: String,
    val englishName: String,
    val styleAr: String,
    val everyAyahFolder: String,
    val bitrateKbps: Int
)

enum class ReadingColorMode(val labelAr: String, val labelEn: String) {
    MUSHAF_CLASSIC("الورق الكلاسيكي", "Classic Cream"),
    SEPIA("بني دافئ", "Sepia"),
    WARM_COMFORT("راحة العين", "Warm Comfort"),
    NIGHT("الوضع الليلي", "Night"),
    AMOLED("أسود AMOLED", "Pure Black")
}

enum class AppThemeMode(val labelAr: String, val labelEn: String) {
    AUTO("تلقائي", "Automatic"),
    LIGHT("نهاري", "Light"),
    DARK("ليلي", "Dark"),
    AMOLED("AMOLED", "AMOLED")
}

enum class PageTransitionStyle(val labelAr: String, val labelEn: String) {
    SLIDE("انزلاق", "Slide"),
    FADE("تلاشي ناعم", "Fade"),
    CURL("تقليب الورق", "Page Flip")
}

enum class PageOrientationMode(val labelAr: String, val labelEn: String) {
    HORIZONTAL("أفقي (صفحة بصفحة)", "Horizontal Pager"),
    VERTICAL("عمودي (تمرير متصل)", "Vertical Scroll")
}

enum class ArabicFontChoice(val labelAr: String, val labelEn: String) {
    AMIRI("خط أميري", "Amiri"),
    SCHEHERAZADE("شهرزاد الجديد", "Scheherazade New"),
    NOTO_NASKH("نسخ عربي", "Noto Naskh"),
    CAIRO("القاهرة العصري", "Cairo")
}

enum class InterfaceDensity(val labelAr: String, val labelEn: String) {
    COMFORTABLE("مريح", "Comfortable"),
    COMPACT("مكثف", "Compact")
}

enum class AccentPalette(val labelAr: String, val labelEn: String, val primaryHex: Long, val accentHex: Long) {
    EMERALD_GOLD("زمرد وذهب", "Emerald & Gold", 0xFF0B4635, 0xFFC8A14D),
    ROYAL_TEAL("فيروزي ملكي", "Royal Teal", 0xFF0E4D52, 0xFFD4AF37),
    MADINAH_SAND("رمال المدينة", "Madinah Sand", 0xFF5D4037, 0xFFC59B27),
    DEEP_SAPPHIRE("ياقوت ليلي", "Deep Sapphire", 0xFF16324F, 0xFFD4AF37)
}

enum class RepeatModeOption(val labelAr: String, val labelEn: String) {
    NONE("بدون تكرار", "No Repeat"),
    VERSE("تكرار الآية", "Repeat Verse"),
    RANGE("تكرار نطاق", "Repeat Range"),
    SURAH("تكرار السورة", "Repeat Surah")
}

enum class MemorizationStatus(val labelAr: String, val labelEn: String) {
    NOT_STARTED("غير محفوظ", "Not Started"),
    IN_PROGRESS("قيد الحفظ", "In Progress"),
    MEMORIZED("محفوظ", "Memorized"),
    REVISION_DUE("يحتاج مراجعة", "Revision Due")
}
