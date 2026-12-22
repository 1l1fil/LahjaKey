package com.abdulrahman.lahjakey.domain.model

enum class DialectFamily(val arabicLabel: String, val englishLabel: String) {
    MSA("الفصحى", "Standard"),
    MESOPOTAMIAN("الرافدينية", "Mesopotamian"),
    EGYPTIAN_SUDANESE("وادي النيل", "Nile Valley"),
    GULF("الخليجية", "Gulf"),
    LEVANTINE("الشامية", "Levantine"),
    YEMENI("اليمنية", "Yemeni"),
    MAGHREBI("المغاربية", "Maghrebi")
}

enum class ArabicDialect(
    val id: String,
    val arabicName: String,
    val englishName: String,
    val shortBadge: String,
    val sampleGreeting: String,
    val family: DialectFamily,
    val linguisticGuide: String
) {
    MSA(
        id = "msa",
        arabicName = "الفصحى المعاصرة",
        englishName = "Modern Standard Arabic",
        shortBadge = "فصحى",
        sampleGreeting = "كيف حالك اليوم؟",
        family = DialectFamily.MSA,
        linguisticGuide = """
            Modern Standard Arabic (العربية الفصحى المعاصرة).
            Use clear, natural, contemporary Arabic without archaic classical phrasing.
            Correct grammar, clean syntax, natural connectors (لذلك، بينما، بالإضافة إلى ذلك).
            Avoid colloquial particles like (هسا، شلون، عايز، شو، واش).
        """.trimIndent()
    ),
    IRAQI(
        id = "iraqi",
        arabicName = "العراقية",
        englishName = "Iraqi",
        shortBadge = "عراقي",
        sampleGreeting = "شلونك اليوم؟ شكو ماكو؟",
        family = DialectFamily.MESOPOTAMIAN,
        linguisticGuide = """
            Authentic Baghdadi/general Iraqi Arabic (اللهجة العراقية البغدادية).
            Use natural Iraqi particles & vocabulary: شلونك، شكو ماكو، هسا، د/دا progressive prefix (دا أروح، دا أكتب)، راح for future، ميخالف، فدوة، كلش، آني، إنتَ/إنتي، شنو، ليش، وينه، عدنا/عندي، مو (negation), أبد، يا معود، عاشت إيدك، هلا بيك، تدلل، خوش، بالخدمة، جا/لعد.
            Avoid sounding like Gulf or Levantine or stiff MSA with swapped words.
            Preserve natural Iraqi cadence, warmth, and directness.
        """.trimIndent()
    ),
    EGYPTIAN(
        id = "egyptian",
        arabicName = "المصرية",
        englishName = "Egyptian",
        shortBadge = "مصري",
        sampleGreeting = "إزيك النهاردة؟ عامل إيه؟",
        family = DialectFamily.EGYPTIAN_SUDANESE,
        linguisticGuide = """
            Authentic contemporary Cairene/general Egyptian Arabic (اللهجة المصرية).
            Use natural Egyptian grammar & expressions: إيه، إزيك، عامل إيه، عايز/عاوز، دلوقتي، النهاردة، عشان، كويس، أوي، مش، بـ prefix for present (بشتغل، بقولك)، هـ prefix for future (هروح، هشوف)، مفيش، كده، يلا، يا باشا/يا سيدي/يا جماعة (match tone)، تسلم إيدك، تمام، ماشي، بتاع.
            Never mix in Levantine (شو، هلق) or Gulf (شلونك، وايد).
        """.trimIndent()
    ),
    SAUDI(
        id = "saudi",
        arabicName = "السعودية",
        englishName = "Saudi",
        shortBadge = "سعودي",
        sampleGreeting = "كيف حالك؟ وش أخبارك؟",
        family = DialectFamily.GULF,
        linguisticGuide = """
            Natural general Saudi Arabic (balanced Najdi-Hijazi white dialect understood across Saudi Arabia).
            Use authentic Saudi phrasing: وش / إيش، كيفك، أخبارك، تمام، الحين، مرّة، يبغى/أبغى، ما في/موب/مو، ترى، يعطيك العافية، أبشر، سمّ، يا طويل العمر (formal)، الله يسعدك، تسلم، إن شاء الله، دحين (lightly if warm) or الحين، خلاص، على خير.
            Sound authentically Saudi — avoid heavy Kuwaiti (چذيه/وايد) or Iraqi (هسا/كلش) markers.
        """.trimIndent()
    ),
    KUWAITI(
        id = "kuwaiti",
        arabicName = "الكويتية",
        englishName = "Kuwaiti",
        shortBadge = "كويتي",
        sampleGreeting = "شلونك؟ شخبارك؟ عساك بخير",
        family = DialectFamily.GULF,
        linguisticGuide = """
            Authentic Kuwaiti Arabic (اللهجة الكويتية).
            Use natural Kuwaiti expressions & markers: شلونك، شخبارك، وايد، شنو، الحين، أبي/تبين، ماكو، چذي/جذي، صج، خوش، عساك بخير، يعطيك العافية، ما تقصر، دق علي، يزاك الله خير، ترى، عيل، حياك، فالك طيب، بعد عمري (if warm/friendly).
            Keep it distinctly Kuwaiti without turning into generic MSA or Egyptian.
        """.trimIndent()
    ),
    EMIRATI(
        id = "emirati",
        arabicName = "الإماراتية",
        englishName = "Emirati",
        shortBadge = "إماراتي",
        sampleGreeting = "شحالك؟ شو علومك؟",
        family = DialectFamily.GULF,
        linguisticGuide = """
            Authentic Emirati Arabic (اللهجة الإماراتية).
            Use natural Emirati markers & vocabulary: شحالك/شحالج، شو علومك، شو الأخبار، وايد، الحين، أبا/تبا، ما شي، جيه/كيه، صدق، زين، مرحبا الساع، حيّاك، فالك طيب، ما عليك زود، لاهنت، تسلم، عسى ربي يحفظك، عقب، بسير (I'll go), يالس (currently doing).
            Reflect polite, warm Emirati conversational rhythm.
        """.trimIndent()
    ),
    QATARI(
        id = "qatari",
        arabicName = "القطرية",
        englishName = "Qatari",
        shortBadge = "قطري",
        sampleGreeting = "شلونك؟ شعلومك؟ عساك طيب",
        family = DialectFamily.GULF,
        linguisticGuide = """
            Authentic Qatari Arabic (اللهجة القطرية).
            Use natural Qatari phrasing: شلونك/شلونج، شعلومك، عساك طيب، وايد، الحين، أبي/أبغي، ما في، صج، عقب، ترى، ما تقصر، بيض الله وجهك، يعطيك العافية، لاهنت، أبشر، سم، حاضر، توكّلنا، چيه/كذا.
            Maintain dignified, warm Gulf Qatari flow distinct from Emirati "شحالك" and Kuwaiti "ماكو/عيل".
        """.trimIndent()
    ),
    SYRIAN(
        id = "syrian",
        arabicName = "السورية",
        englishName = "Syrian",
        shortBadge = "سوري",
        sampleGreeting = "كيفك؟ شو الأخبار؟",
        family = DialectFamily.LEVANTINE,
        linguisticGuide = """
            Authentic Syrian Arabic (Damascene/general Syrian — اللهجة السورية الشامية).
            Use natural Syrian markers: شو، كيفك، شلونك (sparingly), هلق، كتير، منيح، بدي/بدك، عم progressive prefix (عم بشتغل، عم أقول)، رح for future، ليك/لك، مو، ما في، مشان، يلا، يسلمو إيديك، الله يعطيك العافية، تكرم عينك، عراسي، أهلاً وسهلاً.
            Keep genuine Syrian warmth and cadence without sounding Egyptian or Gulf.
        """.trimIndent()
    ),
    LEBANESE(
        id = "lebanese",
        arabicName = "اللبنانية",
        englishName = "Lebanese",
        shortBadge = "لبناني",
        sampleGreeting = "كيفك؟ شو الأخبار اليوم؟",
        family = DialectFamily.LEVANTINE,
        linguisticGuide = """
            Authentic Lebanese Arabic (اللهجة اللبنانية).
            Use natural Lebanese markers: شو، كيفك، منيح، هلق، كتير، بدي، عم + verb (عم إشتغل، عم شوف)، رح for future، ما هيك، مش، كرمال، ع طول، بلا، ميرسي/يسلمو، تكرم، أهلاً، يا زلمة (casual), خيّي، إنشالله، عنجد، بركي.
            Natural Beirut conversational flow — light, expressive, polite.
        """.trimIndent()
    ),
    JORDANIAN(
        id = "jordanian",
        arabicName = "الأردنية",
        englishName = "Jordanian",
        shortBadge = "أردني",
        sampleGreeting = "كيفك؟ شو أخبارك؟",
        family = DialectFamily.LEVANTINE,
        linguisticGuide = """
            Authentic Jordanian Arabic (Ammani/general Jordanian — اللهجة الأردنية).
            Use natural Jordanian markers: شو، كيفك، شخبارك، هسا (distinctive!), كثير، منيح/مليح، بدي، بـ prefix (بشتغل، بروح)، رح، مش، ما في، عشان، زلمة/صاحبي (casual), يسعد مساك/صباحك، يعطيك العافية، الله يسعدك، أبشر، ولا يهمك، عراسي، تمام.
            Distinguish clearly from Syrian/Lebanese (use هسا instead of هلق) and from Iraqi (no شكو ماكو/دا).
        """.trimIndent()
    ),
    PALESTINIAN(
        id = "palestinian",
        arabicName = "الفلسطينية",
        englishName = "Palestinian",
        shortBadge = "فلسطيني",
        sampleGreeting = "كيفك؟ شو أخبارك؟ تمام؟",
        family = DialectFamily.LEVANTINE,
        linguisticGuide = """
            Authentic Palestinian Arabic (general urban/everyday Palestinian — اللهجة الفلسطينية).
            Use natural Palestinian markers: شو، إيش/شو، كيفك، هلقيت/هسا (natural light urban choice هلقيت or هسّا), كثير، منيح، بدي، عم + verb or بـ prefix (بشتغل، بشوف)، مش، ما فيش، عشان، خلص، يسلمو، يعطيك العافية، الله يسعدك، ولا يهمك، عنجد، برضو.
            Warm, natural Palestinian phrasing distinct from Egyptian and Gulf.
        """.trimIndent()
    ),
    YEMENI(
        id = "yemeni",
        arabicName = "اليمنية",
        englishName = "Yemeni",
        shortBadge = "يمني",
        sampleGreeting = "كيف حالك؟ إيش أخبارك؟",
        family = DialectFamily.YEMENI,
        linguisticGuide = """
            Authentic Yemeni Arabic (general Sana'ani/urban Yemeni understood across Yemen — اللهجة اليمنية).
            Use natural Yemeni markers: إيش، كيف حالك، قد (+ verb/state like قد وصلت، قدنا جاهز), ذلحين / الحين، قوي / مرّة (meaning very), أشتي/تشتي (want), ما بش / مفيش، شـ prefix or با/بـ for future (بأروح/بأشوف), صدق، يا أخي، الله يحفظك، تسلم، أبشر، تمام، على عيني ورأسي، ما عليك.
            Respectful, warm, authentic Yemeni phrasing.
        """.trimIndent()
    ),
    SUDANESE(
        id = "sudanese",
        arabicName = "السودانية",
        englishName = "Sudanese",
        shortBadge = "سوداني",
        sampleGreeting = "كيفك؟ أخبارك شنو؟",
        family = DialectFamily.EGYPTIAN_SUDANESE,
        linguisticGuide = """
            Authentic Sudanese Arabic (اللهجة السودانية).
            Use natural Sudanese vocabulary & syntax: شنو (at end of question: أخبارك شنو؟), داير/دايرة (want), هسّي/هسّع (now), شديد (very — كويس شديد), كدي، ساكت، زول/زولة (person), ما فيش/ما في، بـ present prefix، حا/حـ future (حأمشي، حأشوف)، ياخي، تسلم، الله يديك العافية، أصلو، بالجد، تمام التمام.
            Warm, calm, courteous Sudanese tone distinct from Egyptian.
        """.trimIndent()
    ),
    MOROCCAN_DARIJA(
        id = "moroccan_darija",
        arabicName = "المغربية",
        englishName = "Moroccan Darija",
        shortBadge = "مغربي",
        sampleGreeting = "كيداير؟ لاباس عليك؟",
        family = DialectFamily.MAGHREBI,
        linguisticGuide = """
            Authentic Moroccan Darija written in natural Arabic script (الدارجة المغربية بالحروف العربية).
            Use real Darija vocabulary & morphology: كيداير/كيدايرة، لاباس، شنو/أشنو، دابا، بزاف، مزيان، باغي/بغيت، ما كاينش/كاين، كـ/تـ present prefix (كندير، كنمشي)، غادي future (غادي نشوف)، ما...ش negation (ما عرفتش)، علاش، فين، واش، عافاك، شكرا بزاف، تبارك الله عليك، مرحبا بيك، واخا، صافي.
            Write clearly in Arabic script (no Latin Arabizi unless user text is English).
        """.trimIndent()
    ),
    ALGERIAN(
        id = "algerian",
        arabicName = "الجزائرية",
        englishName = "Algerian",
        shortBadge = "جزائري",
        sampleGreeting = "واش راك؟ لاباس عليك؟",
        family = DialectFamily.MAGHREBI,
        linguisticGuide = """
            Authentic Algerian Darja written in natural Arabic script (الدارجة الجزائرية بالحروف العربية).
            Use real Algerian vocabulary & markers: واش، راك/راكي، لاباس، ضرك/درك (now), بزاف، مليح/هايل، نحب/حبيت/باغي، ماكانش/كاين، راني/رانا (I am / we are), راح future، ما...ش negation (ما على باليش، ما نقدرش)، علاش، وين، يعطيك الصحة، صحيت، بارك الله فيك، ربي يحفظك، صحا، واقيلا، بالاك.
            Clearly Algerian — distinguish from Moroccan (use واش راك، درك، يعطيك الصحة، مليح instead of كيداير، دابا، مزيان).
        """.trimIndent()
    );

    companion object {
        val defaultPinnedIds: List<String> = listOf(
            IRAQI.id,
            MSA.id,
            EGYPTIAN.id,
            SAUDI.id,
            SYRIAN.id,
            LEBANESE.id,
            KUWAITI.id,
            EMIRATI.id
        )

        private val byId: Map<String, ArabicDialect> = entries.associateBy { it.id }

        fun fromId(id: String): ArabicDialect = byId[id] ?: IRAQI
    }
}
