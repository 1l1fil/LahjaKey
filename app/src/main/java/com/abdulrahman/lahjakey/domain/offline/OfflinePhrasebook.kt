package com.abdulrahman.lahjakey.domain.offline

import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.util.CacheKeyNormalizer

data class PhrasebookEntry(
    val id: String,
    val msaSource: String,
    val triggers: List<String>,
    val translations: Map<ArabicDialect, String>
)

object OfflinePhrasebook {

    val entries: List<PhrasebookEntry> = listOf(
        PhrasebookEntry(
            id = "how_are_you",
            msaSource = "كيف حالك؟",
            triggers = listOf("كيف حالك", "كيف حالك؟", "شلونك", "ازيك", "إزيك", "كيفك", "شحالك", "واش راك", "كيداير"),
            translations = mapOf(
                ArabicDialect.MSA to "كيف حالك؟",
                ArabicDialect.IRAQI to "شلونك؟ شكو ماكو؟",
                ArabicDialect.EGYPTIAN to "إزيك؟ عامل إيه؟",
                ArabicDialect.SAUDI to "كيفك؟ وش أخبارك؟",
                ArabicDialect.KUWAITI to "شلونك؟ شخبارك؟",
                ArabicDialect.EMIRATI to "شحالك؟ شو علومك؟",
                ArabicDialect.QATARI to "شلونك؟ شعلومك؟",
                ArabicDialect.SYRIAN to "كيفك؟ شو الأخبار؟",
                ArabicDialect.LEBANESE to "كيفك؟ شو أخبارك اليوم؟",
                ArabicDialect.JORDANIAN to "كيفك؟ شو أخبارك؟",
                ArabicDialect.PALESTINIAN to "كيفك؟ شو أخبارك؟ تمام؟",
                ArabicDialect.YEMENI to "كيف حالك؟ إيش أخبارك؟",
                ArabicDialect.SUDANESE to "كيفك؟ أخبارك شنو؟",
                ArabicDialect.MOROCCAN_DARIJA to "كيداير؟ لاباس عليك؟",
                ArabicDialect.ALGERIAN to "واش راك؟ لاباس عليك؟"
            )
        ),
        PhrasebookEntry(
            id = "thank_you",
            msaSource = "شكراً جزيلاً لك",
            triggers = listOf("شكرا", "شكراً", "شكرا جزيلا", "شكراً جزيلاً", "شكراً جزيلاً لك", "شكرا جزيلا لك", "يسلمو", "مشكور"),
            translations = mapOf(
                ArabicDialect.MSA to "شكراً جزيلاً لك.",
                ArabicDialect.IRAQI to "ممنون منك، عاشت إيدك.",
                ArabicDialect.EGYPTIAN to "شكراً أوي، تسلم إيدك.",
                ArabicDialect.SAUDI to "يعطيك العافية، ما قصرت.",
                ArabicDialect.KUWAITI to "يزاك الله خير، ما تقصر.",
                ArabicDialect.EMIRATI to "مشكور وايد، ما عليك زود.",
                ArabicDialect.QATARI to "ما تقصر، يعطيك العافية.",
                ArabicDialect.SYRIAN to "يسلمو إيديك، الله يعطيك العافية.",
                ArabicDialect.LEBANESE to "ميرسي كتير، يسلمو إيديك.",
                ArabicDialect.JORDANIAN to "يسلمو، الله يعطيك العافية.",
                ArabicDialect.PALESTINIAN to "يسلمو كثير، الله يسعدك.",
                ArabicDialect.YEMENI to "تسلم قوي، الله يحفظك.",
                ArabicDialect.SUDANESE to "تسلم شديد، الله يديك العافية.",
                ArabicDialect.MOROCCAN_DARIJA to "شكرا بزاف، تبارك الله عليك.",
                ArabicDialect.ALGERIAN to "صحيت بزاف، يعطيك الصحة."
            )
        ),
        PhrasebookEntry(
            id = "good_morning",
            msaSource = "صباح الخير",
            triggers = listOf("صباح الخير", "صباح النور", "يسعد صباحك"),
            translations = mapOf(
                ArabicDialect.MSA to "صباح الخير، أتمنى لك يوماً سعيداً.",
                ArabicDialect.IRAQI to "صباح الخير والورد، إن شاء الله يومك حلو.",
                ArabicDialect.EGYPTIAN to "صباح الفل، يومك جميل إن شاء الله.",
                ArabicDialect.SAUDI to "صباح الخير، الله يسعد صباحك.",
                ArabicDialect.KUWAITI to "صباح الخير، عسى يومك حلو.",
                ArabicDialect.EMIRATI to "صباح الخير والسعادة، حيّاك الله.",
                ArabicDialect.QATARI to "صباح الخير، عساك طيب اليوم.",
                ArabicDialect.SYRIAN to "يسعد صباحك، صباح الخير.",
                ArabicDialect.LEBANESE to "بونجور، صباح الخير.",
                ArabicDialect.JORDANIAN to "يسعد صباحك، صباح الورد.",
                ArabicDialect.PALESTINIAN to "صباح الخير، يسعد هالصباح.",
                ArabicDialect.YEMENI to "صباح الخير والعافية.",
                ArabicDialect.SUDANESE to "صباح الخير، يومك مبارك إن شاء الله.",
                ArabicDialect.MOROCCAN_DARIJA to "صباح الخير، نهارك مبروك.",
                ArabicDialect.ALGERIAN to "صباح الخير، نهارك زين."
            )
        ),
        PhrasebookEntry(
            id = "good_evening",
            msaSource = "مساء الخير",
            triggers = listOf("مساء الخير", "مساء النور", "يسعد مساك"),
            translations = mapOf(
                ArabicDialect.MSA to "مساء الخير.",
                ArabicDialect.IRAQI to "مساء الخير والعافية.",
                ArabicDialect.EGYPTIAN to "مساء الفل عليك.",
                ArabicDialect.SAUDI to "مساء الخير، الله يسعد مساك.",
                ArabicDialect.KUWAITI to "مساء الخير، شلونك هالمساء؟",
                ArabicDialect.EMIRATI to "مساك الله بالخير.",
                ArabicDialect.QATARI to "مساء الخير والنور.",
                ArabicDialect.SYRIAN to "يسعد مساك، مساء الورد.",
                ArabicDialect.LEBANESE to "مساء الخير، كيفك هالمساء؟",
                ArabicDialect.JORDANIAN to "يسعد مساك، مساء الخير.",
                ArabicDialect.PALESTINIAN to "مساء الخير والبركة.",
                ArabicDialect.YEMENI to "مساء الخير والسرور.",
                ArabicDialect.SUDANESE to "مساء الخير عليك.",
                ArabicDialect.MOROCCAN_DARIJA to "مساء الخير، ليلتك مبروكة.",
                ArabicDialect.ALGERIAN to "مساء الخير، صحا عشاك."
            )
        ),
        PhrasebookEntry(
            id = "on_my_way",
            msaSource = "أنا في طريقي الآن",
            triggers = listOf("انا في طريقي الان", "أنا في طريقي الآن", "انا في الطريق", "جاي بالطريق", "في الطريق"),
            translations = mapOf(
                ArabicDialect.MSA to "أنا في طريقي الآن.",
                ArabicDialect.IRAQI to "آني بالطريق هسا جاي.",
                ArabicDialect.EGYPTIAN to "أنا في الطريق دلوقتي، جاي أهو.",
                ArabicDialect.SAUDI to "أنا بالطريق الحين، شوي وأوصل.",
                ArabicDialect.KUWAITI to "أنا بالطريج الحين، قريب أوصل.",
                ArabicDialect.EMIRATI to "أنا في الدرب الحين، بسير صوبكم.",
                ArabicDialect.QATARI to "أنا في الطريق الحين، شوي وأكون عندكم.",
                ArabicDialect.SYRIAN to "أنا عالطريق هلق، قربت أوصل.",
                ArabicDialect.LEBANESE to "أنا عالطريق هلق، دقايق وبوصل.",
                ArabicDialect.JORDANIAN to "أنا بالطريق هسا، شوي وبوصل.",
                ArabicDialect.PALESTINIAN to "أنا بالطريق هلقيت، قريب أوصل.",
                ArabicDialect.YEMENI to "أنا في الطريق ذلحين، قريب أوصل.",
                ArabicDialect.SUDANESE to "أنا في الطريق هسي، قربت أصل.",
                ArabicDialect.MOROCCAN_DARIJA to "أنا فالطريق دابا، شوية ونوصل.",
                ArabicDialect.ALGERIAN to "راني فالطريق درك، قريب نوصل."
            )
        ),
        PhrasebookEntry(
            id = "no_problem",
            msaSource = "لا مشكلة، بكل سرور",
            triggers = listOf("لا مشكلة", "بكل سرور", "ميخالف", "ولا يهمك", "عادي"),
            translations = mapOf(
                ArabicDialect.MSA to "لا توجد مشكلة، بكل سرور.",
                ArabicDialect.IRAQI to "ميخالف، تدلل وبالخدمة.",
                ArabicDialect.EGYPTIAN to "ولا يهمك، مفيش أي مشكلة خالص.",
                ArabicDialect.SAUDI to "ما في مشكلة، أبشر من عيوني.",
                ArabicDialect.KUWAITI to "عادي ماكو مشكلة، فالك طيب.",
                ArabicDialect.EMIRATI to "ما شي مشكلة، فالك طيب وحاضرين.",
                ArabicDialect.QATARI to "ما في مشكلة، أبشر وحاضر.",
                ArabicDialect.SYRIAN to "ولا يهمك، تكرم عينك.",
                ArabicDialect.LEBANESE to "ولو، تكرم عينك ما في مشكلة.",
                ArabicDialect.JORDANIAN to "ولا يهمك، عراسي أبشر.",
                ArabicDialect.PALESTINIAN to "ولا يهمك، مش مشكلة أبداً.",
                ArabicDialect.YEMENI to "ما عليك، أبشر على عيني ورأسي.",
                ArabicDialect.SUDANESE to "ما في مشكلة، أبشر تمام التمام.",
                ArabicDialect.MOROCCAN_DARIJA to "ما كاين حتى مشكل، مرحبا بيك.",
                ArabicDialect.ALGERIAN to "ماكانش مشكل، على الراس والعين."
            )
        ),
        PhrasebookEntry(
            id = "sorry",
            msaSource = "أعتذر عن التأخير",
            triggers = listOf("اعتذر عن التاخير", "أعتذر عن التأخير", "آسف على التأخير", "اسف على التاخير", "آسف"),
            translations = mapOf(
                ArabicDialect.MSA to "أعتذر بشدة عن التأخير.",
                ArabicDialect.IRAQI to "آسف كلش على التأخير، المعذرة منك.",
                ArabicDialect.EGYPTIAN to "آسف أوي إني اتأخرت عليك.",
                ArabicDialect.SAUDI to "أعتذر منك على التأخير، السموحة.",
                ArabicDialect.KUWAITI to "السموحة منك على التأخير، ما قصرت.",
                ArabicDialect.EMIRATI to "السموحة منك، تأخرت عليك شوي.",
                ArabicDialect.QATARI to "السموحة منك على التأخير.",
                ArabicDialect.SYRIAN to "بعتذر منك كتير عالتأخير.",
                ArabicDialect.LEBANESE to "سوري كتير عالتأخير.",
                ArabicDialect.JORDANIAN to "بعتذر منك على التأخير.",
                ArabicDialect.PALESTINIAN to "آسف كثير على التأخير.",
                ArabicDialect.YEMENI to "المعذرة منك، تأخرت عليك.",
                ArabicDialect.SUDANESE to "معليش شديد على التأخير.",
                ArabicDialect.MOROCCAN_DARIJA to "سمح ليا بزاف على التعطال.",
                ArabicDialect.ALGERIAN to "سمحلي بزاف على الروطار."
            )
        ),
        PhrasebookEntry(
            id = "what_do_you_want",
            msaSource = "ماذا تريد أن نفعل؟",
            triggers = listOf("ماذا تريد", "ماذا تريد أن نفعل", "ماذا تريد ان نفعل", "شنو تريد", "عايز ايه", "شو بدك"),
            translations = mapOf(
                ArabicDialect.MSA to "ماذا تريد أن نفعل؟",
                ArabicDialect.IRAQI to "شنو تريد نسوي؟",
                ArabicDialect.EGYPTIAN to "عايزنا نعمل إيه؟",
                ArabicDialect.SAUDI to "وش تبي نسوي؟",
                ArabicDialect.KUWAITI to "شنو تبي نسوي؟",
                ArabicDialect.EMIRATI to "شو تبا نسوي؟",
                ArabicDialect.QATARI to "شنو تبغي نسوي؟",
                ArabicDialect.SYRIAN to "شو بدك نعمل؟",
                ArabicDialect.LEBANESE to "شو بدك نعمل؟",
                ArabicDialect.JORDANIAN to "شو بدك نساوي؟",
                ArabicDialect.PALESTINIAN to "شو بدك نعمل؟",
                ArabicDialect.YEMENI to "إيش تشتي نسوي؟",
                ArabicDialect.SUDANESE to "دايرنا نعمل شنو؟",
                ArabicDialect.MOROCCAN_DARIJA to "شنو بغيتي نديرو؟",
                ArabicDialect.ALGERIAN to "واش تحب نديرو؟"
            )
        ),
        PhrasebookEntry(
            id = "i_am_busy",
            msaSource = "أنا مشغول الآن، سأتصل بك لاحقاً",
            triggers = listOf("انا مشغول الان", "أنا مشغول الآن", "أنا مشغول الآن، سأتصل بك لاحقاً", "مشغول"),
            translations = mapOf(
                ArabicDialect.MSA to "أنا مشغول الآن، سأتواصل معك لاحقاً.",
                ArabicDialect.IRAQI to "هسا مشغول شوية، بعدين أخابرك.",
                ArabicDialect.EGYPTIAN to "أنا مشغول دلوقتي، هكلمك بعدين.",
                ArabicDialect.SAUDI to "مشغول الحين شوي، بتواصل معك بعدين.",
                ArabicDialect.KUWAITI to "مشغول الحين، أدق عليك عقب.",
                ArabicDialect.EMIRATI to "مشغول الحين، بتصل فيك عقب.",
                ArabicDialect.QATARI to "مشغول الحين، بأتصل بك عقب.",
                ArabicDialect.SYRIAN to "مشغول هلق شوي، بحكيك بعدين.",
                ArabicDialect.LEBANESE to "مشغول هلق، بحكيك بعد شوي.",
                ArabicDialect.JORDANIAN to "مشغول هسا، بحكي معك بعدين.",
                ArabicDialect.PALESTINIAN to "مشغول هلقيت، برن عليك بعدين.",
                ArabicDialect.YEMENI to "مشغول ذلحين، بأتصل لك بعدين.",
                ArabicDialect.SUDANESE to "مشغول هسي، حأتصل عليك بعدين.",
                ArabicDialect.MOROCCAN_DARIJA to "أنا مشغول دابا، غادي نعيط ليك من بعد.",
                ArabicDialect.ALGERIAN to "راني مشغول درك، نعيطلك من بعد."
            )
        ),
        PhrasebookEntry(
            id = "well_done",
            msaSource = "أحسنت، عمل رائع جداً",
            triggers = listOf("احسنت", "أحسنت", "عمل رائع", "ممتاز", "عاشت ايدك", "برافو"),
            translations = mapOf(
                ArabicDialect.MSA to "أحسنت، عمل رائع جداً!",
                ArabicDialect.IRAQI to "عاشت إيدك، خوش شغل كلش!",
                ArabicDialect.EGYPTIAN to "برافو عليك، شغل جامد أوي!",
                ArabicDialect.SAUDI to "ما شاء الله عليك، شغل مرتب مرة!",
                ArabicDialect.KUWAITI to "قواك الله، خوش شغل وايد!",
                ArabicDialect.EMIRATI to "بيض الله وجهك، شغل وايد حلو!",
                ArabicDialect.QATARI to "ما شاء الله، شغل ممتاز وايد!",
                ArabicDialect.SYRIAN to "يعطيك العافية، شغل بجنن!",
                ArabicDialect.LEBANESE to "برافو، شغل كتير حلو!",
                ArabicDialect.JORDANIAN to "وحش، شغل مرتب كثير!",
                ArabicDialect.PALESTINIAN to "يسلمو إيديك، شغل كثير مرتب!",
                ArabicDialect.YEMENI to "أحسنت قوي، عمل ممتاز!",
                ArabicDialect.SUDANESE to "ما شاء الله، شغل كويس شديد!",
                ArabicDialect.MOROCCAN_DARIJA to "تبارك الله عليك، خدمة واعرة بزاف!",
                ArabicDialect.ALGERIAN to "يعطيك الصحة، خدمة هايلة بزاف!"
            )
        ),
        PhrasebookEntry(
            id = "good_night",
            msaSource = "تصبح على خير",
            triggers = listOf("تصبح على خير", "تصبحين على خير", "ليلة سعيدة", "تنام بخير"),
            translations = mapOf(
                ArabicDialect.MSA to "تصبح على خير وأحلام سعيدة.",
                ArabicDialect.IRAQI to "تصبح على خير وعافية.",
                ArabicDialect.EGYPTIAN to "تصبح على خير وأحلام جميلة.",
                ArabicDialect.SAUDI to "تصبح على خير، نوم العوافي.",
                ArabicDialect.KUWAITI to "تصبح على خير، نوم العافية.",
                ArabicDialect.EMIRATI to "تمسي على خير وأحلام سعيدة.",
                ArabicDialect.QATARI to "تصبح على خير وعافية.",
                ArabicDialect.SYRIAN to "تلاقي الخير، تصبح على خير.",
                ArabicDialect.LEBANESE to "تصبح على خير، بون نوي.",
                ArabicDialect.JORDANIAN to "تلاقي الخير، تصبح على خير.",
                ArabicDialect.PALESTINIAN to "تصبح على خير وأحلام حلوة.",
                ArabicDialect.YEMENI to "تمسي وتصبح على خير.",
                ArabicDialect.SUDANESE to "تصبح على خير وأحلام سعيدة.",
                ArabicDialect.MOROCCAN_DARIJA to "تصبح على خير، ليلة سعيدة.",
                ArabicDialect.ALGERIAN to "تصبح بخير، ليلة سعيدة."
            )
        ),
        PhrasebookEntry(
            id = "congrats",
            msaSource = "ألف مبروك، بالتوفيق",
            triggers = listOf("مبروك", "الف مبروك", "ألف مبروك", "بالتوفيق", "مبارك"),
            translations = mapOf(
                ArabicDialect.MSA to "ألف مبارك، أتمنى لك كل التوفيق.",
                ArabicDialect.IRAQI to "ألف مبروك، تستاهل كل الخير بالتوفيق.",
                ArabicDialect.EGYPTIAN to "ألف مبروك، ربنا يوفقك دايماً.",
                ArabicDialect.SAUDI to "ألف مبروك، الله يوفقك ويتمم لك على خير.",
                ArabicDialect.KUWAITI to "ألف مبروك، ومنها للأعلى إن شاء الله.",
                ArabicDialect.EMIRATI to "ألف مبروك، ربي يوفقك ويسعدك.",
                ArabicDialect.QATARI to "ألف مبروك، منها للأعلى يا رب.",
                ArabicDialect.SYRIAN to "ألف مبروك، بالتوفيق دايماً.",
                ArabicDialect.LEBANESE to "ألف مبروك، إنشالله بالتوفيق.",
                ArabicDialect.JORDANIAN to "ألف مبروك، ربي يوفقك ويسعدك.",
                ArabicDialect.PALESTINIAN to "ألف مبروك، بالتوفيق إن شاء الله.",
                ArabicDialect.YEMENI to "ألف مبروك، بالتوفيق الدائم.",
                ArabicDialect.SUDANESE to "ألف مبروك، ربنا يوفقك شديد.",
                ArabicDialect.MOROCCAN_DARIJA to "ألف مبروك، الله يوفقك دايما.",
                ArabicDialect.ALGERIAN to "ألف مبروك، ربي يوفقك دايما."
            )
        ),
        PhrasebookEntry(
            id = "where_are_you",
            msaSource = "أين أنت الآن؟",
            triggers = listOf("اين انت", "أين أنت", "أين أنت الآن", "وينك", "فينك"),
            translations = mapOf(
                ArabicDialect.MSA to "أين أنت الآن؟",
                ArabicDialect.IRAQI to "وينك هسا؟",
                ArabicDialect.EGYPTIAN to "إنت فين دلوقتي؟",
                ArabicDialect.SAUDI to "وينك الحين؟",
                ArabicDialect.KUWAITI to "وينك الحين؟",
                ArabicDialect.EMIRATI to "وينك الحين؟",
                ArabicDialect.QATARI to "وينك الحين؟",
                ArabicDialect.SYRIAN to "وينك هلق؟",
                ArabicDialect.LEBANESE to "وينك هلق؟",
                ArabicDialect.JORDANIAN to "وينك هسا؟",
                ArabicDialect.PALESTINIAN to "وينك هلقيت؟",
                ArabicDialect.YEMENI to "أين أنت ذلحين؟",
                ArabicDialect.SUDANESE to "إنت وين هسي؟",
                ArabicDialect.MOROCCAN_DARIJA to "فين راك دابا؟",
                ArabicDialect.ALGERIAN to "وين راك درك؟"
            )
        ),
        PhrasebookEntry(
            id = "very_good",
            msaSource = "هذا رائع جداً",
            triggers = listOf("هذا رائع جدا", "هذا رائع جداً", "رائع", "جميل جدا", "حلو كتير", "كلش حلو"),
            translations = mapOf(
                ArabicDialect.MSA to "هذا رائع جداً.",
                ArabicDialect.IRAQI to "هذا كلش حلو.",
                ArabicDialect.EGYPTIAN to "ده جميل أوي.",
                ArabicDialect.SAUDI to "هذا حلو مرّة.",
                ArabicDialect.KUWAITI to "هذا وايد حلو.",
                ArabicDialect.EMIRATI to "هذا وايد غاوي وحلو.",
                ArabicDialect.QATARI to "هذا حلو وايد.",
                ArabicDialect.SYRIAN to "هاد كتير حلو.",
                ArabicDialect.LEBANESE to "هيدا كتير حلو.",
                ArabicDialect.JORDANIAN to "هاظ كثير حلو.",
                ArabicDialect.PALESTINIAN to "هذا كثير حلو.",
                ArabicDialect.YEMENI to "هذا حلو قوي.",
                ArabicDialect.SUDANESE to "ده سمح شديد.",
                ArabicDialect.MOROCCAN_DARIJA to "هادشي زوين بزاف.",
                ArabicDialect.ALGERIAN to "هادا شباب بزاف."
            )
        ),
        PhrasebookEntry(
            id = "welcome",
            msaSource = "أهلاً وسهلاً بك",
            triggers = listOf("اهلا وسهلا", "أهلاً وسهلاً", "أهلاً وسهلاً بك", "هلا", "مرحبا", "مرحباً"),
            translations = mapOf(
                ArabicDialect.MSA to "أهلاً وسهلاً بك.",
                ArabicDialect.IRAQI to "هلا بيك، نوّرت.",
                ArabicDialect.EGYPTIAN to "أهلاً بيك، نوّرتنا.",
                ArabicDialect.SAUDI to "يا هلا والله ومسهلا.",
                ArabicDialect.KUWAITI to "يا هلا وغلا، حيّاك الله.",
                ArabicDialect.EMIRATI to "مرحبا الساع، حيّاك الله.",
                ArabicDialect.QATARI to "يا هلا ومرحبا، نوّرت.",
                ArabicDialect.SYRIAN to "أهلاً وسهلاً، نورت.",
                ArabicDialect.LEBANESE to "أهلاً وسهلاً فيك.",
                ArabicDialect.JORDANIAN to "يا هلا فيك، نوّرت.",
                ArabicDialect.PALESTINIAN to "أهلاً وسهلاً فيك، نورت.",
                ArabicDialect.YEMENI to "حياك الله، أهلاً وسهلاً.",
                ArabicDialect.SUDANESE to "مرحب بيك، نوّرتنا شديد.",
                ArabicDialect.MOROCCAN_DARIJA to "مرحبا بيك، شرّفتينا.",
                ArabicDialect.ALGERIAN to "مرحبا بيك، نورتنا."
            )
        ),
        PhrasebookEntry(
            id = "wait_a_minute",
            msaSource = "انتظر لحظة من فضلك",
            triggers = listOf("انتظر لحظة", "انتظر لحظة من فضلك", "لحظة", "ثواني", "اصبر شوية"),
            translations = mapOf(
                ArabicDialect.MSA to "انتظر لحظة من فضلك.",
                ArabicDialect.IRAQI to "اصبر شوية فدوة.",
                ArabicDialect.EGYPTIAN to "استنى لحظة بعد إذنك.",
                ArabicDialect.SAUDI to "لحظة بس لو سمحت.",
                ArabicDialect.KUWAITI to "نطر لحظة ما عليك أمر.",
                ArabicDialect.EMIRATI to "اتريا شوي لا هنت.",
                ArabicDialect.QATARI to "انطر شوي لا هنت.",
                ArabicDialect.SYRIAN to "استنى شوي لو سمحت.",
                ArabicDialect.LEBANESE to "نطرني لحظة إذا بتريد.",
                ArabicDialect.JORDANIAN to "استنى لحظة لو سمحت.",
                ArabicDialect.PALESTINIAN to "استنى شوية لو سمحت.",
                ArabicDialect.YEMENI to "انتظر لحظة لو سمحت.",
                ArabicDialect.SUDANESE to "اصبر لحظة عليك الله.",
                ArabicDialect.MOROCCAN_DARIJA to "تسنى شوية عافاك.",
                ArabicDialect.ALGERIAN to "اصبر شوية من فضلك."
            )
        )
    )

    private val lookupMap: Map<String, PhrasebookEntry> = buildMap {
        for (entry in this@OfflinePhrasebook.entries) {
            put(normalizeForLookup(entry.msaSource), entry)
            for (trigger in entry.triggers) {
                put(normalizeForLookup(trigger), entry)
            }
            for (translation in entry.translations.values) {
                put(normalizeForLookup(translation), entry)
            }
        }
    }

    private fun normalizeForLookup(text: String): String {
        return CacheKeyNormalizer.normalizeText(text, stripDiacritics = true)
            .replace(Regex("""[؟?!.,،؛:]"""), "")
            .trim()
    }

    fun lookup(text: String, targetDialect: ArabicDialect): String? {
        val key = normalizeForLookup(text)
        if (key.isEmpty()) return null
        val entry = lookupMap[key] ?: return null
        return entry.translations[targetDialect] ?: entry.msaSource
    }
}
