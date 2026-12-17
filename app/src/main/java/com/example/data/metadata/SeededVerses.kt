package com.example.data.metadata

import com.example.data.local.AyahEntity

/**
 * Verified initial seed of authentic Quranic verses (Uthmani script, Al-Muyassar Tafsir,
 * Sahih International translation) so the Home Daily Verse, Al-Fatihah, Ayat al-Kursi,
 * Al-Ikhlas/Al-Falaq/An-Nas, and initial Tafsir/Audio work immediately offline on first launch
 * prior to the full 6,236-verse offline pack download.
 */
object SeededVerses {

    private fun ayah(
        id: Int,
        surah: Int,
        ayah: Int,
        page: Int,
        juz: Int,
        hizbQuarter: Int,
        sajda: Boolean,
        uthmani: String,
        en: String,
        tafsir: String
    ) = AyahEntity(
        id = id,
        surahNumber = surah,
        ayahNumber = ayah,
        pageNumber = page,
        juzNumber = juz,
        hizbQuarter = hizbQuarter,
        sajda = sajda,
        uthmaniText = uthmani,
        normalizedText = QuranMetadata.stripArabicDiacritics(uthmani),
        englishTranslation = en,
        tafsirMuyassar = tafsir
    )

    val initialVerses: List<AyahEntity> = listOf(
        // Surah Al-Fatihah (Page 1)
        ayah(1, 1, 1, 1, 1, 1, false,
            "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
            "In the name of Allah, the Entirely Merciful, the Especially Merciful.",
            "أبتدئ قراءة القرآن باسم الله مستعيناً به، (اللهِ) علم على الرب -تبارك وتعالى- المعبود بحق دون سواه، (الرَّحْمَنِ) ذي الرحمة العامة التي وسعت جميع الخلق، (الرَّحِيمِ) بالمؤمنين."
        ),
        ayah(2, 1, 2, 1, 1, 1, false,
            "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ",
            "All praise is due to Allah, Lord of the worlds -",
            "الثناء على الله بصفاته التي كلُّها أوصاف كمال، وبنعمه الظاهرة والباطنة، الدينية والدنيوية، وفي ضمنه أَمْرٌ لعباده أن يحمدوه، فهو المستحق له وحده، وهو سبحانه المنشئ للخلق، القائم بأمورهم، المربي لجميع خلقه بنعمه."
        ),
        ayah(3, 1, 3, 1, 1, 1, false,
            "ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
            "The Entirely Merciful, the Especially Merciful,",
            "الرحمن الذي وسعت رحمته جميع الخلق، الرحيم بالمؤمنين، وهما اسمان من أسماء الله تعالى."
        ),
        ayah(4, 1, 4, 1, 1, 1, false,
            "مَٰلِكِ يَوْمِ ٱلدِّينِ",
            "Sovereign of the Day of Recompense.",
            "وهو سبحانه وحده مالك يوم القيامة، وهو يوم الجزاء على الأعمال. وفي قراءة المسلم لهذه الآية في كل ركعة من صلواته تذكير له باليوم الآخر، وحثٌّ له على الاستعداد بالعمل الصالح."
        ),
        ayah(5, 1, 5, 1, 1, 1, false,
            "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",
            "It is You we worship and You we ask for help.",
            "إنا نخصك وحدك بالعبادة، ونستعين بك وحدك في جميع أمورنا، فالأمر كله بيدك، لا يملك منه أحد مثقال ذرة."
        ),
        ayah(6, 1, 6, 1, 1, 1, false,
            "ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ",
            "Guide us to the straight path -",
            "دُلَّنا وأرشدنا، ووفقنا إلى الطريق المستقيم، وثبتنا عليه حتى نلقاك، وهو الإسلام، الذي هو الطريق الواضح الموصل إلى رضوان الله وإلى جنته."
        ),
        ayah(7, 1, 7, 1, 1, 1, false,
            "صِرَٰطَ ٱلَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ ٱلْمَغْضُوبِ عَلَيْهِمْ وَلَا ٱلضَّآلِّينَ",
            "The path of those upon whom You have bestowed favor, not of those who have evoked [Your] anger or of those who are astray.",
            "طريق الذين أنعمت عليهم من النبيين والصديقين والشهداء والصالحين، فهم أهل الهداية والاستقامة، ولا تجعلنا ممن سلك طريق المغضوب عليهم الذين عرفوا الحق ولم يعملوا به، ولا الضالين الذين لم يهتدوا عن جهل منهم."
        ),
        // Al-Baqarah opening & Ayat al-Kursi & closing
        ayah(8, 2, 1, 2, 1, 1, false,
            "الٓمٓ",
            "Alif, Lam, Meem.",
            "هذه الحروف وغيرها من الحروف المقطعة في أوائل السور فيها إشارة إلى إعجاز القرآن؛ فقد وقع به تحدي المشركين، فعجزوا عن معارضته، مع أنه مركب من هذه الحروف التي تتكون منها لغة العرب."
        ),
        ayah(9, 2, 2, 2, 1, 1, false,
            "ذَٰلِكَ ٱلْكِتَٰبُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ",
            "This is the Book about which there is no doubt, a guidance for those conscious of Allah -",
            "ذلك القرآن هو الكتاب العظيم الذي لا شَكَّ أنه من عند الله، لا يصح أن يرتاب فيه أحد لوضوحه، ينتفع به المتقون بالعلم النافع والعمل الصالح."
        ),
        ayah(262, 2, 255, 42, 3, 17, false,
            "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلْحَىُّ ٱلْقَيُّومُ ۚ لَا تَأْخُذُهُۥ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُۥ مَا فِى ٱلسَّمَٰوَٰتِ وَمَا فِى ٱلْأَرْضِ ۗ مَن ذَا ٱلَّذِى يَشْفَعُ عِندَهُۥٓ إِلَّا بِإِذْنِهِۦ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَىْءٍ مِّنْ عِلْمِهِۦٓ إِلَّا بِمَا شَآءَ ۚ وَسِعَ كُرْسِيُّهُ ٱلسَّمَٰوَٰتِ وَٱلْأَرْضَ ۖ وَلَا يَـُٔودُهُۥ حِفْظُهُمَا ۚ وَهُوَ ٱلْعَلِىُّ ٱلْعَظِيمُ",
            "Allah - there is no deity except Him, the Ever-Living, the Sustainer of [all] existence. Neither drowsiness overtakes Him nor sleep. To Him belongs whatever is in the heavens and whatever is on the earth. Who is it that can intercede with Him except by His permission? He knows what is [presently] before them and what will be after them, and they encompass not a thing of His knowledge except for what He wills. His Kursi extends over the heavens and the earth, and their preservation tires Him not. And He is the Most High, the Most Great.",
            "الله الذي لا معبود بحق سواه، هو الحي الذي له جميع معاني الحياة الكاملة، القيوم القائم على كل شيء، لا يعتريه نعاس ولا نوم، له ملك السماوات والأرض، لا يشفع أحد عنده إلا بإذنه، علمه محيط بجميع الكائنات، وكرسيه وسع السماوات والأرض، ولا يثقله حفظهما، وهو العلي العظيم."
        ),
        ayah(292, 2, 285, 49, 3, 20, false,
            "ءَامَنَ ٱلرَّسُولُ بِمَآ أُنزِلَ إِلَيْهِ مِن رَّبِّهِۦ وَٱلْمُؤْمِنُونَ ۚ كُلٌّ ءَامَنَ بِٱللَّهِ وَمَلَٰٓئِكَتِهِۦ وَكُتُبِهِۦ وَرُسُلِهِۦ لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِّن رُّسُلِهِۦ ۚ وَقَالُوا۟ سَمِعْنَا وَأَطَعْنَا ۖ غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ ٱلْمَصِيرُ",
            "The Messenger has believed in what was revealed to him from his Lord, and [so have] the believers. All of them have believed in Allah and His angels and His books and His messengers, [saying], \"We make no distinction between any of His messengers.\" And they say, \"We hear and we obey. [We seek] Your forgiveness, our Lord, and to You is the [final] destination.\"",
            "صدَّق رسول الله محمد صلى الله عليه وسلم بما أُوحي إليه من ربه، والمؤمنون كذلك صدَّقوا وعملوا بالقرآن، كل منهم آمن بالله وملائكته وكتبه ورسله دون تفريق، وقالوا: سمعنا قولك ربنا وأطعنا أمرك، نرجو مغفرتك، وإليك المرجع والمآب."
        ),
        ayah(293, 2, 286, 49, 3, 20, false,
            "لَا يُكَلِّفُ ٱللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا ٱكْتَسَبَتْ ۗ رَبَّنَا لَا تُؤَاخِذْنَآ إِن نَّسِينَآ أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَآ إِصْرًا كَمَا حَمَلْتَهُۥ عَلَى ٱلَّذِينَ مِن قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِۦ ۖ وَٱعْفُ عَنَّا وَٱغْفِرْ لَنَا وَٱرْحَمْنَآ ۚ أَنتَ مَوْلَىٰنَا فَٱنصُرْنَا عَلَى ٱلْقَوْمِ ٱلْكَٰفِرِينَ",
            "Allah does not charge a soul except [with that within] its capacity. It will have [the consequence of] what [good] it has gained, and it will bear [the consequence of] what [evil] it has earned. \"Our Lord, do not impose blame upon us if we have forgotten or erred. Our Lord, and lay not upon us a burden like that which You laid upon those before us. Our Lord, and burden us not with that which we have no ability to bear. And pardon us; and forgive us; and have mercy upon us. You are our protector, so give us victory over the disbelieving people.\"",
            "من رحمة الله بعباده أنه لا يكلف أحداً إلا ما يطيقه، فمن عمل خيراً نال جزاءه ومن عمل سوءاً نال عقابه، ويدعو المؤمنون ربهم ألا يؤاخذهم بالنسيان والخطأ، وألا يحمّلهم التكاليف الشاقة، وأن يعفو عنهم ويغفر لهم ويرحمهم وينصرهم على الكافرين."
        ),
        // Daily spiritual gems
        ayah(1742, 13, 28, 252, 13, 101, false,
            "ٱلَّذِينَ ءَامَنُوا۟ وَتَطْمَئِنُّ قُلُوبُهُم بِذِكْرِ ٱللَّهِ ۗ أَلَا بِذِكْرِ ٱللَّهِ تَطْمَئِنُّ ٱلْقُلُوبُ",
            "Those who have believed and whose hearts are assured by the remembrance of Allah. Unquestionably, by the remembrance of Allah hearts are assured.",
            "الذين آمنوا بالله ورسوله تسكن قلوبهم وتستقر بتوحيد الله وذكره، ألا بذكر الله وطاعته وثوابه تحصل الطمأنينة والسكينة للقلوب."
        ),
        ayah(6092, 94, 5, 596, 30, 239, false,
            "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا",
            "For indeed, with hardship [will be] ease.",
            "فإن مع الضيق والشدة فرجاً وسعة، وهو وعد إلهي كريم للمؤمنين بالفرج بعد الشدة."
        ),
        ayah(6093, 94, 6, 596, 30, 239, false,
            "إِنَّ مَعَ ٱلْعُسْرِ يُسْرًا",
            "Indeed, with hardship [will be] ease.",
            "تأكيد أن مع كل عسر يسراً، ولا يغلب عسر واحد يسرين."
        ),
        // Al-Ikhlas, Al-Falaq, An-Nas (Page 604)
        ayah(6222, 112, 1, 604, 30, 240, false,
            "قُلْ هُوَ ٱللَّهُ أَحَدٌ",
            "Say, \"He is Allah, [who is] One,",
            "قل -أيها الرسول-: هو الله الواحد الأحد، المنفرد بالألوهية والربوبية والأسماء والصفات."
        ),
        ayah(6223, 112, 2, 604, 30, 240, false,
            "ٱللَّهُ ٱلصَّمَدُ",
            "Allah, the Eternal Refuge.",
            "الله المقصود في قضاء الحوائج والرغائب على الدوام."
        ),
        ayah(6224, 112, 3, 604, 30, 240, false,
            "لَمْ يَلِدْ وَلَمْ يُولَدْ",
            "He neither begets nor is born,",
            "ليس له ولد ولا والد ولا صاحبة."
        ),
        ayah(6225, 112, 4, 604, 30, 240, false,
            "وَلَمْ يَكُن لَّهُۥ كُفُوًا أَحَدٌۢ",
            "Nor is there to Him any equivalent.\"",
            "ولم يكن له مماثل ولا مشابه في أسمائه ولا صفاته ولا أفعاله."
        ),
        ayah(6226, 113, 1, 604, 30, 240, false,
            "قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ",
            "Say, \"I seek refuge in the Lord of daybreak",
            "قل -أيها الرسول-: أعتصم وأستجير برب الصبح الذي يفلقه ويكشف ظلمته."
        ),
        ayah(6227, 113, 2, 604, 30, 240, false,
            "مِن شَرِّ مَا خَلَقَ",
            "From the evil of that which He created",
            "من شر جميع المخلوقات وأذاها."
        ),
        ayah(6228, 113, 3, 604, 30, 240, false,
            "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ",
            "And from the evil of darkness when it settles",
            "ومن شر ليل شديد الظلمة إذا دخل وتغلغل."
        ),
        ayah(6229, 113, 4, 604, 30, 240, false,
            "وَمِن شَرِّ ٱلنَّفَّٰثَٰتِ فِى ٱلْعُقَدِ",
            "And from the evil of the blowers in knots",
            "ومن شر الساحرات اللاتي ينفخن فيما يعقدن من عقد بقصد السحر."
        ),
        ayah(6230, 113, 5, 604, 30, 240, false,
            "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ",
            "And from the evil of an envier when he envies.\"",
            "ومن شر حاسد مبغض للناس إذا حسدهم على ما وهبهم الله من نعم وأراد زوالها عنهم."
        ),
        ayah(6231, 114, 1, 604, 30, 240, false,
            "قُلْ أَعُوذُ بِرَبِّ ٱلنَّاسِ",
            "Say, \"I seek refuge in the Lord of mankind,",
            "قل -أيها الرسول-: أعتصم وأستجير برب الناس، القادر وحده على رد شر الوسواس."
        ),
        ayah(6232, 114, 2, 604, 30, 240, false,
            "مَلِكِ ٱلنَّاسِ",
            "The Sovereign of mankind,",
            "ملك الناس المتصرف في كل شؤونهم، الغني عنهم."
        ),
        ayah(6233, 114, 3, 604, 30, 240, false,
            "إِلَٰهِ ٱلنَّاسِ",
            "The God of mankind,",
            "إله الناس الذي لا معبود بحق سواه."
        ),
        ayah(6234, 114, 4, 604, 30, 240, false,
            "مِن شَرِّ ٱلْوَسْوَاسِ ٱلْخَنَّاسِ",
            "From the evil of the retreating whisperer -",
            "من أذى الشيطان الذي يوسوس عند غفلة الإنسان، ويتأخر وينقبض عند ذكر الله."
        ),
        ayah(6235, 114, 5, 604, 30, 240, false,
            "ٱلَّذِى يُوَسْوِسُ فِى صُدُورِ ٱلنَّاسِ",
            "Who whispers [evil] into the breasts of mankind -",
            "الذي يبث الشر والشكوك في صدور الناس."
        ),
        ayah(6236, 114, 6, 604, 30, 240, false,
            "مِنَ ٱلْجِنَّةِ وَٱلنَّاسِ",
            "From among the jinn and mankind.\"",
            "من شياطين الجن وشياطين الإنس."
        )
    )

    val dailyFeaturedRefs: List<Pair<Int, Int>> = listOf(
        13 to 28,
        2 to 255,
        94 to 5,
        2 to 286,
        1 to 5
    )
}
