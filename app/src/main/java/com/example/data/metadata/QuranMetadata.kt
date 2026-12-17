package com.example.data.metadata

import com.example.data.model.HizbInfo
import com.example.data.model.JuzInfo
import com.example.data.model.PageMetadata
import com.example.data.model.Reciter
import com.example.data.model.SurahInfo

object QuranMetadata {

    const val TOTAL_PAGES = 604
    const val TOTAL_SURAHS = 114
    const val TOTAL_JUZ = 30
    const val TOTAL_HIZB = 60
    const val TOTAL_VERSES = 6236

    val reciters: List<Reciter> = listOf(
        Reciter(
            id = "maher",
            arabicName = "ماهر المعيقلي",
            englishName = "Maher Al-Muaiqly",
            styleAr = "تلاوة الحرم المكي - مرتل",
            everyAyahFolder = "MaherAlMuaiqly128kbps",
            bitrateKbps = 128
        ),
        Reciter(
            id = "dosari",
            arabicName = "ياسر الدوسري",
            englishName = "Yasser Al-Dosari",
            styleAr = "تلاوة خاشعة - مرتل",
            everyAyahFolder = "Yasser_Ad-Dussary_128kbps",
            bitrateKbps = 128
        ),
        Reciter(
            id = "sudais",
            arabicName = "عبدالرحمن السديس",
            englishName = "Abdul Rahman Al-Sudais",
            styleAr = "إمام الحرم المكي - مرتل",
            everyAyahFolder = "Abdurrahmaan_As-Sudais_192kbps",
            bitrateKbps = 192
        ),
        Reciter(
            id = "shuraym",
            arabicName = "سعود الشريم",
            englishName = "Saood Ash-Shuraym",
            styleAr = "إمام الحرم المكي - مرتل",
            everyAyahFolder = "Shuraym_128kbps",
            bitrateKbps = 128
        ),
        Reciter(
            id = "alafasy",
            arabicName = "مشاري راشد العفاسي",
            englishName = "Mishary Rashid Alafasy",
            styleAr = "تلاوة متقنة - مرتل",
            everyAyahFolder = "Alafasy_128kbps",
            bitrateKbps = 128
        ),
        Reciter(
            id = "husary",
            arabicName = "محمود خليل الحصري",
            englishName = "Mahmoud Khalil Al-Husary",
            styleAr = "إمام القراء - مرتل",
            everyAyahFolder = "Husary_128kbps",
            bitrateKbps = 128
        ),
        Reciter(
            id = "husary_muallim",
            arabicName = "محمود خليل الحصري (المعلم)",
            englishName = "Al-Husary (Muallim)",
            styleAr = "المصحف المعلم للحفظ - معلم",
            everyAyahFolder = "Husary_Muallim_128kbps",
            bitrateKbps = 128
        ),
        Reciter(
            id = "minshawi",
            arabicName = "محمد صديق المنشاوي",
            englishName = "Muhammad Siddiq Al-Minshawi",
            styleAr = "تلاوة خاشعة - مرتل",
            everyAyahFolder = "Minshawy_Murattal_128kbps",
            bitrateKbps = 128
        ),
        Reciter(
            id = "abdulbasit_murattal",
            arabicName = "عبدالباسط عبدالصمد (مرتل)",
            englishName = "Abdul Basit (Murattal)",
            styleAr = "الحنجرة الذهبية - مرتل",
            everyAyahFolder = "Abdul_Basit_Murattal_192kbps",
            bitrateKbps = 192
        ),
        Reciter(
            id = "abdulbasit_mujawwad",
            arabicName = "عبدالباسط عبدالصمد (مجود)",
            englishName = "Abdul Basit (Mujawwad)",
            styleAr = "تحقيق وإتقان - مجود",
            everyAyahFolder = "Abdul_Basit_Mujawwad_128kbps",
            bitrateKbps = 128
        ),
        Reciter(
            id = "ajamy",
            arabicName = "أحمد بن علي العجمي",
            englishName = "Ahmed Al-Ajamy",
            styleAr = "صوت شجي - مرتل",
            everyAyahFolder = "ahmed_ibn_ali_al_ajamy_128kbps",
            bitrateKbps = 128
        ),
        Reciter(
            id = "ghamadi",
            arabicName = "سعد الغامدي",
            englishName = "Saad Al-Ghamadi",
            styleAr = "تلاوة هادئة - مرتل",
            everyAyahFolder = "Ghamadi_40kbps",
            bitrateKbps = 40
        ),
        Reciter(
            id = "hudhaify",
            arabicName = "علي بن عبدالرحمن الحذيفي",
            englishName = "Ali Al-Hudhaify",
            styleAr = "إمام المسجد النبوي - مرتل",
            everyAyahFolder = "Hudhaify_128kbps",
            bitrateKbps = 128
        ),
        Reciter(
            id = "ayyoub",
            arabicName = "محمد أيوب",
            englishName = "Muhammad Ayyoub",
            styleAr = "التلاوة المدنية - مرتل",
            everyAyahFolder = "Muhammad_Ayyoub_128kbps",
            bitrateKbps = 128
        ),
        Reciter(
            id = "jibreel",
            arabicName = "محمد جبريل",
            englishName = "Muhammad Jibreel",
            styleAr = "تلاوة خاشعة - مرتل",
            everyAyahFolder = "Muhammad_Jibreel_128kbps",
            bitrateKbps = 128
        ),
        Reciter(
            id = "qatami",
            arabicName = "ناصر القطامي",
            englishName = "Nasser Al-Qatami",
            styleAr = "تلاوة مؤثرة - مرتل",
            everyAyahFolder = "Nasser_Alqatami_128kbps",
            bitrateKbps = 128
        ),
        Reciter(
            id = "fares",
            arabicName = "فارس عباد",
            englishName = "Fares Abbad",
            styleAr = "قراءة ندية - مرتل",
            everyAyahFolder = "Fares_Abbad_64kbps",
            bitrateKbps = 64
        ),
        Reciter(
            id = "shatri",
            arabicName = "أبو بكر الشاطري",
            englishName = "Abu Bakr Ash-Shatree",
            styleAr = "تلاوة عذبة - مرتل",
            everyAyahFolder = "Abu_Bakr_Ash-Shaatree_128kbps",
            bitrateKbps = 128
        ),
        Reciter(
            id = "rifai",
            arabicName = "هانئ الرفاعي",
            englishName = "Hani Ar-Rifai",
            styleAr = "تلاوة خاشعة - مرتل",
            everyAyahFolder = "Hani_Rifai_192kbps",
            bitrateKbps = 192
        ),
        Reciter(
            id = "juhany",
            arabicName = "عبدالله عواد الجهني",
            englishName = "Abdullah Al-Juhany",
            styleAr = "إمام الحرم المكي - مرتل",
            everyAyahFolder = "Abdullaah_3awwaad_Al-Juhaynee_128kbps",
            bitrateKbps = 128
        ),
        Reciter(
            id = "basfar",
            arabicName = "عبدالله بصفر",
            englishName = "Abdullah Basfar",
            styleAr = "تلاوة واضحة للتعلم - مرتل",
            everyAyahFolder = "Abdullah_Basfar_192kbps",
            bitrateKbps = 192
        )
    )

    val surahs: List<SurahInfo> = listOf(
        SurahInfo(1, "الفاتحة", "Al-Fatihah", "The Opening", 7, 1, true, 5),
        SurahInfo(2, "البقرة", "Al-Baqarah", "The Cow", 286, 2, false, 87),
        SurahInfo(3, "آل عمران", "Ali 'Imran", "Family of Imran", 200, 50, false, 89),
        SurahInfo(4, "النساء", "An-Nisa", "The Women", 176, 77, false, 92),
        SurahInfo(5, "المائدة", "Al-Ma'idah", "The Table Spread", 120, 106, false, 112),
        SurahInfo(6, "الأنعام", "Al-An'am", "The Cattle", 165, 128, true, 55),
        SurahInfo(7, "الأعراف", "Al-A'raf", "The Heights", 206, 151, true, 39),
        SurahInfo(8, "الأنفال", "Al-Anfal", "The Spoils of War", 75, 177, false, 88),
        SurahInfo(9, "التوبة", "At-Tawbah", "The Repentance", 129, 187, false, 113),
        SurahInfo(10, "يونس", "Yunus", "Jonah", 109, 208, true, 51),
        SurahInfo(11, "هود", "Hud", "Hud", 123, 221, true, 52),
        SurahInfo(12, "يوسف", "Yusuf", "Joseph", 111, 235, true, 53),
        SurahInfo(13, "الرعد", "Ar-Ra'd", "The Thunder", 43, 249, false, 96),
        SurahInfo(14, "إبراهيم", "Ibrahim", "Abraham", 52, 255, true, 72),
        SurahInfo(15, "الحجر", "Al-Hijr", "The Rocky Tract", 99, 262, true, 54),
        SurahInfo(16, "النحل", "An-Nahl", "The Bee", 128, 267, true, 70),
        SurahInfo(17, "الإسراء", "Al-Isra", "The Night Journey", 111, 282, true, 50),
        SurahInfo(18, "الكهف", "Al-Kahf", "The Cave", 110, 293, true, 69),
        SurahInfo(19, "مريم", "Maryam", "Mary", 98, 305, true, 44),
        SurahInfo(20, "طه", "Taha", "Ta-Ha", 135, 312, true, 45),
        SurahInfo(21, "الأنبياء", "Al-Anbya", "The Prophets", 112, 322, true, 73),
        SurahInfo(22, "الحج", "Al-Hajj", "The Pilgrimage", 78, 332, false, 103),
        SurahInfo(23, "المؤمنون", "Al-Mu'minun", "The Believers", 118, 342, true, 74),
        SurahInfo(24, "النور", "An-Nur", "The Light", 64, 350, false, 102),
        SurahInfo(25, "الفرقان", "Al-Furqan", "The Criterion", 77, 359, true, 42),
        SurahInfo(26, "الشعراء", "Ash-Shu'ara", "The Poets", 227, 367, true, 47),
        SurahInfo(27, "النمل", "An-Naml", "The Ant", 93, 377, true, 48),
        SurahInfo(28, "القصص", "Al-Qasas", "The Stories", 88, 385, true, 49),
        SurahInfo(29, "العنكبوت", "Al-'Ankabut", "The Spider", 69, 396, true, 85),
        SurahInfo(30, "الروم", "Ar-Rum", "The Romans", 60, 404, true, 84),
        SurahInfo(31, "لقمان", "Luqman", "Luqman", 34, 411, true, 57),
        SurahInfo(32, "السجدة", "As-Sajdah", "The Prostration", 30, 415, true, 75),
        SurahInfo(33, "الأحزاب", "Al-Ahzab", "The Combined Forces", 73, 418, false, 90),
        SurahInfo(34, "سبأ", "Saba", "Sheba", 54, 428, true, 58),
        SurahInfo(35, "فاطر", "Fatir", "Originator", 45, 434, true, 43),
        SurahInfo(36, "يس", "Ya-Sin", "Ya Sin", 83, 440, true, 41),
        SurahInfo(37, "الصافات", "As-Saffat", "Those Who Set the Ranks", 182, 446, true, 56),
        SurahInfo(38, "ص", "Sad", "The Letter Sad", 88, 453, true, 38),
        SurahInfo(39, "الزمر", "Az-Zumar", "The Troops", 75, 458, true, 59),
        SurahInfo(40, "غافر", "Ghafir", "The Forgiver", 85, 467, true, 60),
        SurahInfo(41, "فصلت", "Fussilat", "Explained in Detail", 54, 477, true, 61),
        SurahInfo(42, "الشورى", "Ash-Shuraa", "The Consultation", 53, 483, true, 62),
        SurahInfo(43, "الزخرف", "Az-Zukhruf", "The Ornaments of Gold", 89, 489, true, 63),
        SurahInfo(44, "الدخان", "Ad-Dukhan", "The Smoke", 59, 496, true, 64),
        SurahInfo(45, "الجاثية", "Al-Jathiyah", "The Crouching", 37, 499, true, 65),
        SurahInfo(46, "الأحقاف", "Al-Ahqaf", "The Wind-Curved Sandhills", 35, 502, true, 66),
        SurahInfo(47, "محمد", "Muhammad", "Muhammad", 38, 507, false, 95),
        SurahInfo(48, "الفتح", "Al-Fath", "The Victory", 29, 511, false, 111),
        SurahInfo(49, "الحجرات", "Al-Hujurat", "The Rooms", 18, 515, false, 106),
        SurahInfo(50, "ق", "Qaf", "The Letter Qaf", 45, 518, true, 34),
        SurahInfo(51, "الذاريات", "Adh-Dhariyat", "The Winnowing Winds", 60, 520, true, 67),
        SurahInfo(52, "الطور", "At-Tur", "The Mount", 49, 523, true, 76),
        SurahInfo(53, "النجم", "An-Najm", "The Star", 62, 526, true, 23),
        SurahInfo(54, "القمر", "Al-Qamar", "The Moon", 55, 528, true, 37),
        SurahInfo(55, "الرحمن", "Ar-Rahman", "The Beneficent", 78, 531, false, 97),
        SurahInfo(56, "الواقعة", "Al-Waqi'ah", "The Inevitable", 96, 534, true, 46),
        SurahInfo(57, "الحديد", "Al-Hadid", "The Iron", 29, 537, false, 94),
        SurahInfo(58, "المجادلة", "Al-Mujadila", "The Pleading Woman", 22, 542, false, 105),
        SurahInfo(59, "الحشر", "Al-Hashr", "The Exile", 24, 545, false, 101),
        SurahInfo(60, "الممتحنة", "Al-Mumtahanah", "She That Is to Be Examined", 13, 549, false, 91),
        SurahInfo(61, "الصف", "As-Saf", "The Ranks", 14, 551, false, 109),
        SurahInfo(62, "الجمعة", "Al-Jumu'ah", "The Congregation", 11, 553, false, 110),
        SurahInfo(63, "المنافقون", "Al-Munafiqun", "The Hypocrites", 11, 554, false, 104),
        SurahInfo(64, "التغابن", "At-Taghabun", "The Mutual Disillusion", 18, 556, false, 108),
        SurahInfo(65, "الطلاق", "At-Talaq", "The Divorce", 12, 558, false, 99),
        SurahInfo(66, "التحريم", "At-Tahrim", "The Prohibition", 12, 560, false, 107),
        SurahInfo(67, "الملك", "Al-Mulk", "The Sovereignty", 30, 562, true, 77),
        SurahInfo(68, "القلم", "Al-Qalam", "The Pen", 52, 564, true, 2),
        SurahInfo(69, "الحاقة", "Al-Haqqah", "The Reality", 52, 566, true, 78),
        SurahInfo(70, "المعارج", "Al-Ma'arij", "The Ascending Stairways", 44, 568, true, 79),
        SurahInfo(71, "نوح", "Nuh", "Noah", 28, 570, true, 71),
        SurahInfo(72, "الجن", "Al-Jinn", "The Jinn", 28, 572, true, 40),
        SurahInfo(73, "المزمل", "Al-Muzzammil", "The Enshrouded One", 20, 574, true, 3),
        SurahInfo(74, "المدثر", "Al-Muddaththir", "The Cloaked One", 56, 575, true, 4),
        SurahInfo(75, "القيامة", "Al-Qiyamah", "The Resurrection", 40, 577, true, 31),
        SurahInfo(76, "الإنسان", "Al-Insan", "The Man", 31, 578, false, 98),
        SurahInfo(77, "المرسلات", "Al-Mursalat", "The Emissaries", 50, 580, true, 33),
        SurahInfo(78, "النبأ", "An-Naba", "The Tidings", 40, 582, true, 80),
        SurahInfo(79, "النازعات", "An-Nazi'at", "Those Who Drag Forth", 46, 583, true, 81),
        SurahInfo(80, "عبس", "'Abasa", "He Frowned", 42, 585, true, 24),
        SurahInfo(81, "التكوير", "At-Takwir", "The Overthrowing", 29, 586, true, 7),
        SurahInfo(82, "الانفطار", "Al-Infitar", "The Cleaving", 19, 587, true, 82),
        SurahInfo(83, "المطففين", "Al-Mutaffifin", "The Defrauding", 36, 587, true, 86),
        SurahInfo(84, "الانشقاق", "Al-Inshiqaq", "The Sundering", 25, 589, true, 83),
        SurahInfo(85, "البروج", "Al-Buruj", "The Mansions of the Stars", 22, 590, true, 27),
        SurahInfo(86, "الطارق", "At-Tariq", "The Nightcommer", 17, 591, true, 36),
        SurahInfo(87, "الأعلى", "Al-A'la", "The Most High", 19, 591, true, 8),
        SurahInfo(88, "الغاشية", "Al-Ghashiyah", "The Overwhelming", 26, 592, true, 68),
        SurahInfo(89, "الفجر", "Al-Fajr", "The Dawn", 30, 593, true, 10),
        SurahInfo(90, "البلد", "Al-Balad", "The City", 20, 594, true, 35),
        SurahInfo(91, "الشمس", "Ash-Shams", "The Sun", 15, 595, true, 26),
        SurahInfo(92, "الليل", "Al-Layl", "The Night", 21, 595, true, 9),
        SurahInfo(93, "الضحى", "Ad-Duhaa", "The Morning Hours", 11, 596, true, 11),
        SurahInfo(94, "الشرح", "Ash-Sharh", "The Relief", 8, 596, true, 12),
        SurahInfo(95, "التين", "At-Tin", "The Fig", 8, 597, true, 28),
        SurahInfo(96, "العلق", "Al-'Alaq", "The Clot", 19, 597, true, 1),
        SurahInfo(97, "القدر", "Al-Qadr", "The Power", 5, 598, true, 25),
        SurahInfo(98, "البينة", "Al-Bayyinah", "The Clear Proof", 8, 598, false, 100),
        SurahInfo(99, "الزلزلة", "Az-Zalzalah", "The Earthquake", 8, 599, false, 93),
        SurahInfo(100, "العاديات", "Al-'Adiyat", "The Courser", 11, 599, true, 14),
        SurahInfo(101, "القارعة", "Al-Qari'ah", "The Calamity", 11, 600, true, 30),
        SurahInfo(102, "التكاثر", "At-Takathur", "The Rivalry in World Increase", 8, 600, true, 16),
        SurahInfo(103, "العصر", "Al-'Asr", "The Declining Day", 3, 601, true, 13),
        SurahInfo(104, "الهمزة", "Al-Humazah", "The Traducer", 9, 601, true, 32),
        SurahInfo(105, "الفيل", "Al-Fil", "The Elephant", 5, 601, true, 19),
        SurahInfo(106, "قريش", "Quraysh", "Quraysh", 4, 602, true, 29),
        SurahInfo(107, "الماعون", "Al-Ma'un", "The Small Kindnesses", 7, 602, true, 17),
        SurahInfo(108, "الكوثر", "Al-Kawthar", "The Abundance", 3, 602, true, 15),
        SurahInfo(109, "الكافرون", "Al-Kafirun", "The Disbelievers", 6, 603, true, 18),
        SurahInfo(110, "النصر", "An-Nasr", "The Divine Support", 3, 603, false, 114),
        SurahInfo(111, "المسد", "Al-Masad", "The Palm Fiber", 5, 603, true, 6),
        SurahInfo(112, "الإخلاص", "Al-Ikhlas", "The Sincerity", 4, 604, true, 22),
        SurahInfo(113, "الفلق", "Al-Falaq", "The Daybreak", 5, 604, true, 20),
        SurahInfo(114, "الناس", "An-Nas", "Mankind", 6, 604, true, 21)
    )

    val juzList: List<JuzInfo> = listOf(
        JuzInfo(1, "الجزء الأول", 1, 1, 1),
        JuzInfo(2, "الجزء الثاني", 2, 142, 22),
        JuzInfo(3, "الجزء الثالث", 2, 253, 42),
        JuzInfo(4, "الجزء الرابع", 3, 93, 62),
        JuzInfo(5, "الجزء الخامس", 4, 24, 82),
        JuzInfo(6, "الجزء السادس", 4, 148, 102),
        JuzInfo(7, "الجزء السابع", 5, 82, 121),
        JuzInfo(8, "الجزء الثامن", 6, 111, 142),
        JuzInfo(9, "الجزء التاسع", 7, 88, 162),
        JuzInfo(10, "الجزء العاشر", 8, 41, 182),
        JuzInfo(11, "الجزء الحادي عشر", 9, 93, 201),
        JuzInfo(12, "الجزء الثاني عشر", 11, 6, 222),
        JuzInfo(13, "الجزء الثالث عشر", 12, 53, 242),
        JuzInfo(14, "الجزء الرابع عشر", 15, 1, 262),
        JuzInfo(15, "الجزء الخامس عشر", 17, 1, 282),
        JuzInfo(16, "الجزء السادس عشر", 18, 75, 302),
        JuzInfo(17, "الجزء السابع عشر", 21, 1, 322),
        JuzInfo(18, "الجزء الثامن عشر", 23, 1, 342),
        JuzInfo(19, "الجزء التاسع عشر", 25, 21, 362),
        JuzInfo(20, "الجزء العشرون", 27, 56, 382),
        JuzInfo(21, "الجزء الحادي والعشرون", 29, 46, 402),
        JuzInfo(22, "الجزء الثاني والعشرون", 33, 31, 422),
        JuzInfo(23, "الجزء الثالث والعشرون", 36, 28, 442),
        JuzInfo(24, "الجزء الرابع والعشرون", 39, 32, 462),
        JuzInfo(25, "الجزء الخامس والعشرون", 41, 47, 482),
        JuzInfo(26, "الجزء السادس والعشرون", 46, 1, 502),
        JuzInfo(27, "الجزء السابع والعشرون", 51, 31, 522),
        JuzInfo(28, "الجزء الثامن والعشرون", 58, 1, 542),
        JuzInfo(29, "الجزء التاسع والعشرون", 67, 1, 562),
        JuzInfo(30, "الجزء الثلاثون", 78, 1, 582)
    )

    val hizbList: List<HizbInfo> = (1..60).map { hizb ->
        val juzIndex = (hizb - 1) / 2
        val juz = juzList[juzIndex]
        val nextJuzStart = if (juzIndex < 29) juzList[juzIndex + 1].startPage else 605
        val page = if (hizb % 2 == 1) juz.startPage else (juz.startPage + nextJuzStart) / 2
        val surah = getSurahForPage(page)
        HizbInfo(
            number = hizb,
            juzNumber = juz.number,
            startPage = page,
            startSurah = surah.number,
            startAyah = 1
        )
    }

    fun getSurah(number: Int): SurahInfo =
        surahs.getOrElse((number - 1).coerceIn(0, surahs.lastIndex)) { surahs.first() }

    fun getSurahForPage(page: Int): SurahInfo {
        val clamped = page.coerceIn(1, TOTAL_PAGES)
        return surahs.lastOrNull { it.startPage <= clamped } ?: surahs.first()
    }

    fun getJuzForPage(page: Int): JuzInfo {
        val clamped = page.coerceIn(1, TOTAL_PAGES)
        return juzList.lastOrNull { it.startPage <= clamped } ?: juzList.first()
    }

    fun getPageMetadata(page: Int): PageMetadata {
        val clamped = page.coerceIn(1, TOTAL_PAGES)
        val juz = getJuzForPage(clamped)
        val hizb = hizbList.lastOrNull { it.startPage <= clamped } ?: hizbList.first()
        val nextHizbStart = hizbList.getOrNull(hizb.number)?.startPage ?: 605
        val span = (nextHizbStart - hizb.startPage).coerceAtLeast(1)
        val offset = clamped - hizb.startPage
        val quarterIdx = ((offset * 4) / span).coerceIn(0, 3)
        val quarterLabel = when (quarterIdx) {
            0 -> "بداية الحزب ${hizb.number}"
            1 -> "ربع الحزب ${hizb.number}"
            2 -> "نصف الحزب ${hizb.number}"
            else -> "ثلاثة أرباع الحزب ${hizb.number}"
        }
        return PageMetadata(
            pageNumber = clamped,
            juzNumber = juz.number,
            hizbNumber = hizb.number,
            hizbQuarterLabelAr = quarterLabel,
            primarySurah = getSurahForPage(clamped)
        )
    }

    fun getPageImagePrimaryUrl(page: Int): String {
        val padded = page.coerceIn(1, TOTAL_PAGES).toString().padStart(3, '0')
        return "https://android.quran.com/data/width_1260/page$padded.png"
    }

    fun getPageImageMirrorUrls(page: Int): List<String> {
        val clamped = page.coerceIn(1, TOTAL_PAGES)
        val padded = clamped.toString().padStart(3, '0')
        return listOf(
            "https://android.quran.com/data/width_1260/page$padded.png",
            "https://android.quran.com/data/width_1024/page$padded.png",
            "https://raw.githubusercontent.com/GovarJabbar/Quran-PNG/master/$padded.png"
        )
    }

    fun getAyahAudioUrl(reciter: Reciter, surah: Int, ayah: Int): String {
        val s = surah.coerceIn(1, 114).toString().padStart(3, '0')
        val a = ayah.coerceIn(1, 286).toString().padStart(3, '0')
        return "https://everyayah.com/data/${reciter.everyAyahFolder}/$s$a.mp3"
    }

    fun stripArabicDiacritics(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '\u064B'..'\u065F',
                '\u0670',
                in '\u06D6'..'\u06ED',
                '\u0640' -> Unit
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
