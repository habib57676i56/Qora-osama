package com.example.data.metadata

data class QuranicDua(
    val id: String,
    val titleAr: String,
    val arabicText: String,
    val translationEn: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int
)

data class QuranVocabularyItem(
    val word: String,
    val meaningAr: String,
    val source: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int
)

data class AsbabAlNuzulItem(
    val titleAr: String,
    val narrationAr: String,
    val source: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int
)

data class QuranicThemeItem(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val references: List<Triple<Int, Int, Int>> // surah, ayah, page
)

data class SurahIntroduction(
    val surahNumber: Int,
    val themeSummaryAr: String,
    val virtueSourceAr: String
)

object IslamicKnowledgeData {

    val quranicDuas: List<QuranicDua> = listOf(
        QuranicDua(
            id = "dua_fatihah",
            titleAr = "دعاء الهداية",
            arabicText = "ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ ۝ صِرَٰطَ ٱلَّذِينَ أَنْعَمْتَ عَلَيْهِمْ",
            translationEn = "Guide us to the straight path — the path of those upon whom You have bestowed favor.",
            surahNumber = 1,
            ayahNumber = 6,
            pageNumber = 1
        ),
        QuranicDua(
            id = "dua_hasanah",
            titleAr = "دعاء خيري الدنيا والآخرة",
            arabicText = "رَبَّنَآ ءَاتِنَا فِى ٱلدُّنْيَا حَسَنَةً وَفِى ٱلْءَاخِرَةِ حَسَنَةً وَقِنَا عَذَابَ ٱلنَّارِ",
            translationEn = "Our Lord, give us in this world [that which is] good and in the Hereafter [that which is] good and protect us from the punishment of the Fire.",
            surahNumber = 2,
            ayahNumber = 201,
            pageNumber = 31
        ),
        QuranicDua(
            id = "dua_sabr",
            titleAr = "دعاء الصبر والثبات",
            arabicText = "رَبَّنَآ أَفْرِغْ عَلَيْنَا صَبْرًا وَثَبِّتْ أَقْدَامَنَا وَٱنصُرْنَا عَلَى ٱلْقَوْمِ ٱلْكَٰفِرِينَ",
            translationEn = "Our Lord, pour upon us patience and plant firmly our feet and give us victory over the disbelieving people.",
            surahNumber = 2,
            ayahNumber = 250,
            pageNumber = 41
        ),
        QuranicDua(
            id = "dua_hidayah",
            titleAr = "دعاء الثبات على الحق",
            arabicText = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً ۚ إِنَّكَ أَنتَ ٱلْوَهَّابُ",
            translationEn = "Our Lord, let not our hearts deviate after You have guided us and grant us from Yourself mercy.",
            surahNumber = 3,
            ayahNumber = 8,
            pageNumber = 50
        ),
        QuranicDua(
            id = "dua_ibrahim",
            titleAr = "دعاء إقامة الصلاة",
            arabicText = "رَبِّ ٱجْعَلْنِى مُقِيمَ ٱلصَّلَوٰةِ وَمِن ذُرِّيَّتِى ۚ رَبَّنَا وَتَقَبَّلْ دُعَآءِ",
            translationEn = "My Lord, make me an establisher of prayer, and [many] from my descendants. Our Lord, and accept my supplication.",
            surahNumber = 14,
            ayahNumber = 40,
            pageNumber = 260
        ),
        QuranicDua(
            id = "dua_ilm",
            titleAr = "دعاء الزيادة في العلم",
            arabicText = "رَّبِّ زِدْنِى عِلْمًا",
            translationEn = "My Lord, increase me in knowledge.",
            surahNumber = 20,
            ayahNumber = 114,
            pageNumber = 320
        ),
        QuranicDua(
            id = "dua_musa",
            titleAr = "دعاء انشراح الصدر",
            arabicText = "رَبِّ ٱشْرَحْ لِى صَدْرِى ۝ وَيَسِّرْ لِىٓ أَمْرِى",
            translationEn = "My Lord, expand for me my breast and ease for me my task.",
            surahNumber = 20,
            ayahNumber = 25,
            pageNumber = 313
        ),
        QuranicDua(
            id = "dua_yunus",
            titleAr = "دعاء ذي النون عند الكرب",
            arabicText = "لَّآ إِلَٰهَ إِلَّآ أَنتَ سُبْحَٰنَكَ إِنِّى كُنتُ مِنَ ٱلظَّٰلِمِينَ",
            translationEn = "There is no deity except You; exalted are You. Indeed, I have been of the wrongdoers.",
            surahNumber = 21,
            ayahNumber = 87,
            pageNumber = 329
        ),
        QuranicDua(
            id = "dua_furqan",
            titleAr = "دعاء الذرية الصالحة",
            arabicText = "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَٰجِنَا وَذُرِّيَّٰتِنَا قُرَّةَ أَعْيُنٍ وَٱجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا",
            translationEn = "Our Lord, grant us from among our wives and offspring comfort to our eyes and make us an example for the righteous.",
            surahNumber = 25,
            ayahNumber = 74,
            pageNumber = 366
        )
    )

    val vocabularyList: List<QuranVocabularyItem> = listOf(
        QuranVocabularyItem("ٱلصَّمَدُ", "السيد الذي يُقصد في الحوائج كلها، الكامل في صفاته الذي لا جوف له.", "تفسير الميسر وابن كثير", 112, 2, 604),
        QuranVocabularyItem("لَا رَيْبَ فِيهِ", "لا شك فيه أنه من عند الله، ووضوحه ينفي كل ارتياب.", "التفسير الميسر", 2, 2, 2),
        QuranVocabularyItem("ٱلْقَيُّومُ", "القائم بنفسه الغني عن خلقه، القائم بتدبير جميع المخلوقات.", "تفسير السعدي", 2, 255, 42),
        QuranVocabularyItem("لَا يَـُٔودُهُۥ", "لا يثقله ولا يشق عليه سبحانه حفظ السماوات والأرض.", "تفسير الطبري والميسر", 2, 255, 42),
        QuranVocabularyItem("سِنَةٌ", "النعاس ومقدمات النوم.", "تفسير البغوي", 2, 255, 42),
        QuranVocabularyItem("إِصْرًا", "عهداً ثقيلاً وتكليفاً شاقاً.", "تفسير ابن كثير", 2, 286, 49),
        QuranVocabularyItem("غَاسِقٍ إِذَا وَقَبَ", "الليل الشديد الظلمة إذا دخل وتغلغل ظلامه.", "التفسير الميسر", 113, 3, 604),
        QuranVocabularyItem("ٱلْخَنَّاسِ", "المتأخر المنقبض عن الوسوسة عند ذكر الله تعالى.", "تفسير ابن عباس / ابن كثير", 114, 4, 604),
        QuranVocabularyItem("ظَهِيرٌ", "معينٌ ونصيرٌ.", "التفسير الميسر", 66, 4, 560),
        QuranVocabularyItem("مَّقْعَدِ صِدْقٍ", "مكان حق ورضا وكرامة في الجنة لا لغو فيه.", "تفسير السعدي", 54, 55, 531)
    )

    val asbabAlNuzulList: List<AsbabAlNuzulItem> = listOf(
        AsbabAlNuzulItem(
            titleAr = "سورة الإخلاص (أسباب النزول)",
            narrationAr = "سأل المشركون رسول الله صلى الله عليه وسلم: انسب لنا ربك، فأنزل الله تعالى: ﴿قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ﴾ إلى آخر السورة.",
            source = "مسند أحمد والترمذي وأسباب النزول للواحدي",
            surahNumber = 112,
            ayahNumber = 1,
            pageNumber = 604
        ),
        AsbabAlNuzulItem(
            titleAr = "القبلة وتحويلها (البقرة: 144)",
            narrationAr = "كان النبي صلى الله عليه وسلم يقلب وجهه في السماء رجاء أن يصرفه الله إلى قبلة إبراهيم عليه السلام (الكعبة المشرفة)، فأنزل الله: ﴿قَدْ نَرَىٰ تَقَلُّبَ وَجْهِكَ فِي السَّمَاءِ﴾.",
            source = "صحيح البخاري ومسلم",
            surahNumber = 2,
            ayahNumber = 144,
            pageNumber = 22
        ),
        AsbabAlNuzulItem(
            titleAr = "آية ﴿وَإِذَا سَأَلَكَ عِبَادِي عَنِّي﴾ (البقرة: 186)",
            narrationAr = "جاء أعرابي إلى النبي صلى الله عليه وسلم فقال: أقريب ربنا فنناجيه، أم بعيد فنناديه؟ فسكت النبي صلى الله عليه وسلم فأنزل الله: ﴿وَإِذَا سَأَلَكَ عِبَادِي عَنِّي فَإِنِّي قَرِيبٌ﴾.",
            source = "تفسير الطبري وأسباب النزول للواحدي",
            surahNumber = 2,
            ayahNumber = 186,
            pageNumber = 29
        ),
        AsbabAlNuzulItem(
            titleAr = "مطلع سورة الضحى",
            narrationAr = "أبطأ الوحي على النبي صلى الله عليه وسلم أياماً، فقالت امرأة من قريش: ما أرى شيطانك إلا قد تركك، فأنزل الله: ﴿وَالضُّحَىٰ ۝ وَاللَّيْلِ إِذَا سَجَىٰ ۝ مَا وَدَّعَكَ رَبُّكَ وَمَا قَلَىٰ﴾.",
            source = "صحيح البخاري ومسلم",
            surahNumber = 93,
            ayahNumber = 1,
            pageNumber = 596
        ),
        AsbabAlNuzulItem(
            titleAr = "سورة الكوثر",
            narrationAr = "لما توفي ابن رسول الله صلى الله عليه وسلم سماه العاص بن وائل السهمي «أبتر»، فأنزل الله تسليةً وتكريماً لنبيه: ﴿إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ﴾.",
            source = "أسباب النزول للواحدي وتفسير ابن كثير",
            surahNumber = 108,
            ayahNumber = 1,
            pageNumber = 602
        )
    )

    val themesList: List<QuranicThemeItem> = listOf(
        QuranicThemeItem(
            id = "tawhid",
            titleAr = "التوحيد وعظمة الله",
            titleEn = "Oneness & Majesty of Allah",
            descriptionAr = "آيات تتناول وحدانية الله تعالى وأسماءه الحسنى وصفاته العلى.",
            references = listOf(Triple(112, 1, 604), Triple(2, 255, 42), Triple(59, 22, 548))
        ),
        QuranicThemeItem(
            id = "quran_guidance",
            titleAr = "فضل القرآن وهدايته",
            titleEn = "Guidance of the Quran",
            descriptionAr = "بيان أن القرآن هدى ونور وشفاء لما في الصدور.",
            references = listOf(Triple(2, 2, 2), Triple(17, 9, 283), Triple(10, 57, 215))
        ),
        QuranicThemeItem(
            id = "patience_trust",
            titleAr = "الصبر والتوكل والطمأنينة",
            titleEn = "Patience, Reliance & Tranquility",
            descriptionAr = "مواطن السكينة بذكر الله واليقين بفرج الله بعد العسر.",
            references = listOf(Triple(13, 28, 252), Triple(94, 5, 596), Triple(2, 153, 23))
        ),
        QuranicThemeItem(
            id = "ethics_family",
            titleAr = "الأخلاق وبر الوالدين",
            titleEn = "Character & Honoring Parents",
            descriptionAr = "وصايا القرآن في الإحسان والعدل والتواضع وصلة الأرحام.",
            references = listOf(Triple(17, 23, 284), Triple(49, 11, 516), Triple(31, 17, 412))
        ),
        QuranicThemeItem(
            id = "supplication",
            titleAr = "الدعاء والاستغفار",
            titleEn = "Supplication & Seeking Forgiveness",
            descriptionAr = "قرب الله من الداعين ووعده بالإجابة والمغفرة.",
            references = listOf(Triple(2, 186, 29), Triple(40, 60, 474), Triple(39, 53, 464))
        )
    )

    private val specificSurahThemes: Map<Int, SurahIntroduction> = mapOf(
        1 to SurahIntroduction(1, "أم القرآن والسبع المثاني؛ تجمع مقاصد التوحيد والعبادة والدعاء بالهداية للصراط المستقيم.", "صحيح البخاري — أعظم سورة في القرآن"),
        2 to SurahIntroduction(2, "أطول سور القرآن، تعالج بناء الأمة المسلمة وتشريعاتها، وتضم آية الكرسي وخواتيم البقرة.", "صحيح مسلم — اقرؤوا سورة البقرة فإن أخذها بركة"),
        3 to SurahIntroduction(3, "تركز على الثبات على العقيدة الإسلامية ومحاجة أهل الكتاب وعبر غزوتي بدر وأحد.", "صحيح مسلم — الزهراوان: البقرة وآل عمران"),
        18 to SurahIntroduction(18, "تعصم من الفتن الأربع: فتنة الدين (أصحاب الكهف)، والمال (صاحب الجنتين)، والعلم (موسى والخضر)، والسلطان (ذو القرنين).", "صحيح مسلم — نور بين الجمعتين وعصمة من الدجال"),
        36 to SurahIntroduction(36, "تؤكد صدق الرسالة والبعث بعد الموت وآيات الله الكونية في الخلق والرزق.", "التفسير الميسر ومقدمة السور"),
        55 to SurahIntroduction(55, "عروس القرآن في تعداد آلاء الله ونعمه في الدنيا والآخرة بأسلوب بديع مؤثر.", "التفسير الميسر وتفسير ابن كثير"),
        66 to SurahIntroduction(66, "توجيهات تربوية لبيت النبوة والأمر بتقوى الله والتوبة النصوح وحفظ النفس والأهل.", "التفسير الميسر"),
        67 to SurahIntroduction(67, "إثبات ملك الله المطلق وإتقان خلقه وتذكير الإنسان بمسؤوليته يوم القيامة.", "سنن الترمذي — المانعة من عذاب القبر"),
        112 to SurahIntroduction(112, "تقرر توحيد الله الخالص ونفي الولد والشريك والكفء، وهي تعدل ثلث القرآن.", "صحيح البخاري — تعدل ثلث القرآن")
    )

    fun getSurahIntroduction(surahNumber: Int): SurahIntroduction {
        specificSurahThemes[surahNumber]?.let { return it }
        val surah = QuranMetadata.getSurah(surahNumber)
        val period = if (surah.isMakki) "سورة مكية تُعنى بترسيخ العقيدة والتوحيد واليوم الآخر" else "سورة مدنية تُعنى بالتشريع وبناء المجتمع المسلم"
        return SurahIntroduction(
            surahNumber = surahNumber,
            themeSummaryAr = "$period. تقع سورة ${surah.arabicName} في المصحف الشريف بدءاً من الصفحة ${surah.startPage} وتضم ${surah.ayahCount} آية كريمة، وترتيبها في النزول ${surah.revelationOrder}.",
            virtueSourceAr = "موسوعة التفسير الميسر ومجمع الملك فهد لطباعة المصحف الشريف"
        )
    }
}
