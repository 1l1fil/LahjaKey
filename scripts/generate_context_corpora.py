#!/usr/bin/env python3
"""
Generate rich offline local-AI corpora for LahjaKey v3.0:
  - app/src/main/assets/dictionaries/context_ngrams_ar.json (>= 1,500 Arabic contextual entries)
  - app/src/main/assets/dictionaries/context_ngrams_en.json (>= 400 English contextual entries)
  - app/src/main/assets/dictionaries/emoji_concepts.json    (>= 120 universal semantic emoji concepts + vibe phrases)
"""
import json
import os
from collections import defaultdict

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(ROOT, "app", "src", "main", "assets", "dictionaries")
CORE_LEXICON_PATH = os.path.join(ROOT, "app", "src", "main", "assets", "dialect_lexicon", "core_concepts.json")
PHRASES_PATH = os.path.join(ROOT, "app", "src", "main", "assets", "dialect_lexicon", "phrases.json")

# Rich handcrafted Arabic (MSA + Iraqi/Gulf/Levantine) contextual continuations & 2-word phrases
SEED_AR_CONTEXT: dict[str, list[tuple[str, int, bool]]] = {
    # Exact key phrases requested + everyday greetings
    "تحفة": [("فنية", 120, False), ("رائعة", 85, False), ("بكل معنى", 70, True), ("والله", 60, False)],
    "تحفه": [("فنية", 120, False), ("رائعة", 85, False)],
    "السلام": [("عليكم", 200, False), ("عليكم ورحمة الله", 160, True), ("عليك", 90, False)],
    "السلام عليكم": [("ورحمة الله", 180, True), ("شلونكم", 120, False), ("شلونك", 115, False), ("يا هلا", 85, True)],
    "وعليكم": [("السلام", 190, False), ("السلام ورحمة الله", 150, True)],
    "وعليكم السلام": [("ورحمة الله", 160, True), ("اهلا وسهلا", 120, True), ("حياك الله", 100, True)],
    "ان شاء": [("الله", 220, False), ("الله خير", 160, True), ("الله تمام", 95, True)],
    "إن شاء": [("الله", 220, False), ("الله خير", 160, True), ("الله تمام", 95, True)],
    "انشاء": [("الله", 170, False), ("الله خير", 120, True)],
    "شاء": [("الله", 210, False), ("الله خير", 140, True)],
    "صباح": [("الخير", 200, False), ("النور", 170, False), ("الورد", 130, False), ("الخير حبيبي", 100, True)],
    "صباح الخير": [("حبيبي", 120, False), ("شلونك اليوم", 110, True), ("عليك", 80, False)],
    "مساء": [("الخير", 200, False), ("النور", 170, False), ("الورد", 130, False), ("الخير عليك", 95, True)],
    "تصبح": [("على خير", 200, True), ("على الف خير", 150, True), ("بخير", 100, False)],
    "تصبح على": [("خير", 210, False), ("الف خير", 160, True)],
    "شلونك": [("اليوم", 180, False), ("شخبارك", 155, False), ("حبيبي", 145, False), ("شكو ماكو", 140, True)],
    "شلونج": [("اليوم", 160, False), ("شخبارج", 145, False), ("حبيبتي", 135, False), ("شكو ماكو", 125, True)],
    "شلونكم": [("اليوم", 170, False), ("شخباركم", 155, False), ("يا جماعة", 115, True), ("ان شاء الله", 100, True)],
    "شكو": [("ماكو", 200, False), ("جديد", 140, False), ("اليوم", 120, False), ("اخبار", 100, False)],
    "شكو ماكو": [("اليوم", 150, False), ("وين مختفي", 120, True), ("شخبارك", 110, False)],
    "الحمد": [("لله", 220, False), ("لله تمام", 160, True), ("لله بخير", 150, True)],
    "الحمد لله": [("تمام", 150, False), ("بخير", 145, False), ("على كل حال", 125, True), ("وانت شلونك", 110, True)],
    "الله": [("يسلمك", 190, False), ("يوفقك", 175, False), ("يعطيك العافية", 170, True), ("يحفظك", 165, False), ("يبارك فيك", 150, True), ("كريم", 120, False)],
    "يعطيك": [("العافية", 200, False), ("الف عافية", 165, True), ("الصحة والعافية", 140, True)],
    "يعطيكم": [("العافية", 195, False), ("الف عافية", 155, True)],
    "عاشت": [("ايدك", 190, False), ("ايدج", 130, False), ("ايدكم", 120, False), ("الايادي", 115, False)],
    "تسلم": [("يا غالي", 150, True), ("حبيبي", 140, False), ("ايدك", 130, False), ("ما قصرت", 120, True)],
    "شكرا": [("جزيلا", 180, False), ("حبيبي", 145, False), ("الك", 130, False), ("ما قصرت", 125, True)],
    "مشكور": [("حبيبي", 150, False), ("ما قصرت", 140, True), ("يا غالي", 135, True)],
    "على": [("راسي", 185, False), ("خير", 170, False), ("كيفك", 160, False), ("راحتك", 155, False), ("كل حال", 140, True), ("عيوني", 135, False)],
    "مع": [("السلامة", 200, False), ("الاسف", 150, False), ("بعض", 120, False), ("كل احترام", 110, True)],
    "في": [("امان الله", 170, True), ("البيت", 140, False), ("الجامعة", 125, False), ("الشغل", 120, False), ("الطريق", 115, False), ("الوقت", 110, False)],
    "من": [("فضللك", 90, False), ("فضلك", 180, False), ("عيوني", 145, False), ("الصبح", 135, False), ("زمان", 130, False), ("كل قلبي", 125, True)],
    "الى": [("اللقاء", 160, False), ("البيت", 120, False), ("اليوم", 100, False)],
    "إلى": [("اللقاء", 160, False), ("البيت", 120, False)],
    # First-person & pronoun context agreement (انا / اني / انتي / هو / هي / احنا)
    "انا": [("اريد", 190, False), ("جاي", 175, False), ("هسه", 165, False), ("ما عندي", 155, True), ("احب", 150, False), ("رايح", 145, False), ("موجود", 130, False), ("بخير", 125, False), ("تعبان", 120, False)],
    "أنا": [("أريد", 190, False), ("جاي", 160, False), ("هسه", 145, False), ("ما عندي", 140, True), ("أحب", 135, False), ("رايح", 130, False), ("بخير", 125, False)],
    "اني": [("اريد", 195, False), ("جاي", 180, False), ("هسه", 175, False), ("ما عندي", 160, True), ("رايح", 155, False), ("موجود", 135, False), ("تعبان", 125, False), ("احبك", 120, False)],
    "آني": [("اريد", 185, False), ("جاي", 170, False), ("هسه", 165, False), ("ما عندي", 150, True), ("رايح", 140, False)],
    "انت": [("وين", 175, False), ("شلونك", 170, False), ("تريد", 145, False), ("موجود", 135, False), ("رايح", 125, False), ("شخبارك", 120, False)],
    "أنت": [("وين", 160, False), ("شلونك", 155, False), ("تريد", 140, False), ("بخير", 125, False)],
    "انتي": [("شلونج", 175, False), ("وينج", 160, False), ("حلوة", 145, False), ("تريدين", 140, False), ("موجودة", 135, False), ("بخير", 125, False)],
    "احنا": [("رايحين", 165, False), ("موجودين", 155, False), ("جايين", 145, False), ("نريد", 140, False), ("كلنا", 130, False)],
    "احنه": [("رايحين", 165, False), ("موجودين", 155, False), ("جايين", 145, False), ("نريد", 140, False)],
    "هو": [("قال", 155, False), ("موجود", 150, False), ("يريد", 145, False), ("رايح", 135, False), ("جاي", 130, False), ("زين", 125, False)],
    "هي": [("قالت", 155, False), ("موجودة", 150, False), ("تريد", 145, False), ("رايحة", 135, False), ("حلوة", 130, False), ("زينة", 125, False)],
    # Negation & daily particles
    "ما": [("ادري", 190, False), ("عندي مشكلة", 180, True), ("يحتاج", 170, False), ("اكو", 165, False), ("اعرف", 160, False), ("عندي وقت", 155, True), ("صار شي", 135, True)],
    "ما عندي": [("مشكلة", 195, False), ("وقت", 185, False), ("فكرة", 150, False), ("شي", 140, False), ("مانع", 135, False), ("رقم", 110, False)],
    "مو": [("هيج", 160, False), ("مشكلة", 155, False), ("طبيعي", 140, False), ("بس", 130, False), ("لازم", 125, False), ("اكيد", 120, False)],
    "اكو": [("مشكلة", 150, False), ("شي", 145, False), ("جديد", 135, False), ("مكان", 120, False), ("احد", 115, False)],
    "ماكو": [("مشكلة", 190, False), ("شي", 175, False), ("احد", 145, False), ("جديد", 135, False), ("فرق", 120, False)],
    "لا": [("تخاف", 165, False), ("تقلق", 160, False), ("بأس", 145, False), ("تنسى", 140, False), ("تشيل هم", 135, True), ("شكرا", 130, False)],
    "والله": [("ما ادري", 170, True), ("تمام", 150, False), ("حلو", 140, False), ("صدك", 135, False), ("تعبان", 125, False), ("مشتاقلك", 120, False)],
    "هسه": [("اني", 165, False), ("جاي", 160, False), ("رايح", 150, False), ("اريد", 145, False), ("اشوف", 135, False), ("خلصت", 125, False)],
    "شنو": [("رايك", 175, False), ("السالفة", 165, False), ("تريد", 160, False), ("الاخبار", 150, False), ("المشكلة", 140, False), ("جديدك", 130, False)],
    "ليش": [("هيچ", 150, False), ("ما اجيت", 145, True), ("متأخر", 140, False), ("تزعل", 135, False), ("ما ترد", 130, True)],
    "وين": [("انت", 175, False), ("رايح", 170, False), ("صرت", 165, False), ("مختفي", 145, False), ("نلتقي", 135, False)],
    "يمته": [("تجي", 165, False), ("نلتقي", 155, False), ("تخلص", 150, False), ("نطلع", 140, False)],
    "ممكن": [("اسألك", 165, False), ("سؤال", 160, False), ("تساعدني", 150, False), ("ترسل لي", 145, True), ("اعرف", 130, False)],
    "لازم": [("اروح", 165, False), ("انام", 155, False), ("نشوفك", 145, False), ("نطلع", 140, False), ("ادرس", 135, False)],
    "اريد": [("اروح", 160, False), ("اطلب", 155, False), ("اشوفك", 150, False), ("اكول", 145, False), ("انام", 140, False), ("اكل", 135, False)],
    "أريد": [("أروح", 160, False), ("أشوفك", 150, False), ("أنام", 140, False), ("أعرف", 135, False)],
    "اليوم": [("تعبان", 145, False), ("حلو", 140, False), ("مشغول", 135, False), ("نلتقي", 130, False), ("المساء", 125, False), ("الجو", 120, False)],
    "باجر": [("الصبح", 165, False), ("نلتقي", 155, False), ("عندي دوام", 150, True), ("اشوفك", 145, False), ("ان شاء الله", 140, True)],
    "الجو": [("كلش بارد", 170, True), ("كلش حلو", 165, True), ("حار", 155, False), ("بارد", 150, False), ("يمطر", 140, False)],
    "رايح": [("للجيم", 170, False), ("للبيت", 165, False), ("للشغل", 155, False), ("للجامعة", 150, False), ("انام", 140, False)],
    "جوعان": [("اريد اكل", 175, True), ("كلش", 150, False), ("شنو ناكل", 140, True), ("حيل", 130, False)],
    "مشتاقلك": [("هواي", 180, False), ("كلش", 165, False), ("والله", 155, False), ("حبيبي", 145, False)],
    "اسف": [("على التأخير", 170, True), ("حبيبي", 145, False), ("والله", 135, False), ("ما شفت الرسالة", 130, True)],
    "آسف": [("على التأخير", 170, True), ("والله", 135, False)],
    "مبروك": [("الف مبروك", 180, True), ("حبيبي", 155, False), ("يا غالي", 145, True), ("تستاهل كل خير", 140, True)],
    "الف": [("مبروك", 200, False), ("عافية", 155, False), ("شكر", 145, False), ("سلامة", 140, False)],
    "كل": [("عام وانت بخير", 185, True), ("شي تمام", 165, True), ("الاحترام", 145, False), ("يوم", 140, False), ("التوفيق", 135, False)],
    "خوش": [("فكرة", 180, False), ("حجي", 165, False), ("شغل", 150, False), ("خبر", 145, False)],
    "كلش": [("حلو", 175, False), ("زين", 165, False), ("بارد", 150, False), ("تعبان", 145, False), ("مرتاح", 130, False)],
    "حبيبي": [("والله", 150, False), ("شلونك", 145, False), ("فديتك", 140, False), ("تسلم", 135, False)],
    "عندي": [("امتحان", 165, False), ("دوام", 160, False), ("شغل", 155, False), ("سؤال", 150, False), ("فكرة", 145, False), ("موضوع", 140, False)],
    "شلون": [("اسويها", 145, False), ("الجو", 140, False), ("الدوام", 135, False), ("الوضع", 130, False)],
    "اذا": [("تريد", 165, False), ("عندك وقت", 155, True), ("فاضي", 145, False), ("قدرت", 135, False)],
    "إذا": [("تريد", 160, False), ("عندك وقت", 150, True)],
    "بس": [("لحظة", 165, False), ("ثواني", 155, False), ("انتظرني", 145, False), ("قولي", 135, False)],
    "بعد": [("شوية", 175, False), ("ساعة", 155, False), ("الظهر", 145, False), ("ما اخلص", 135, True)],
    "قبل": [("شوية", 165, False), ("ما اطلع", 145, True), ("ما انام", 140, True)],
    "اول": [("شي", 175, False), ("مرة", 160, False), ("يوم", 145, False)],
    "اخر": [("شي", 165, False), ("مرة", 155, False), ("خبر", 140, False)],
    "يا": [("هلا", 180, False), ("غالي", 170, False), ("رب", 165, False), ("الله", 155, False), ("حبيبي", 150, False), ("جماعة", 135, False)],
    "يلا": [("نطلع", 165, False), ("حبيبي", 150, False), ("باي", 145, False), ("خلصنا", 135, False)],
    "هلا": [("والله", 180, False), ("حبيبي", 165, False), ("وغلأ", 100, False), ("بيك", 155, False)],
    "أهلاً": [("وسهلاً", 185, False), ("بيك", 150, False)],
    "اهلا": [("وسهلا", 185, False), ("حبيبي", 150, False)],
    "تمام": [("حبيبي", 155, False), ("ماشي", 150, False), ("ان شاء الله", 145, True), ("اتفقنا", 140, False)],
    "ماشي": [("تمام", 155, False), ("حبيبي", 145, False), ("ان شاء الله", 140, True)],
    "تعبان": [("كلش", 155, False), ("هواي", 150, False), ("والله", 145, False), ("اريد انام", 140, True)],
    "نعسان": [("اريد انام", 175, True), ("كلش", 150, False)],
    "بالتوفيق": [("حبيبي", 165, False), ("يارب", 160, False), ("ان شاء الله", 150, True)],
    "سلامتك": [("الف سلامة", 175, True), ("ما تشوف شر", 170, True)],
    "ما تشوف": [("شر", 200, False), ("غير الخير", 150, True)],
    "وقت": [("مناسب", 145, False), ("فراغ", 140, False), ("الثاني", 110, False)],
    "رقم": [("تلفونك", 150, False), ("الطلب", 140, False), ("الموبايل", 135, False)],
    "وينك": [("حبيبي", 150, False), ("مختفي", 145, False), ("هسه", 140, False)],
    "احبك": [("هواي", 175, False), ("كلش", 165, False), ("حبيبي", 150, False), ("من كل قلبي", 145, True)],
    "أحبك": [("جداً", 165, False), ("كثيراً", 155, False)],
    "شنو رايك": [("نطلع اليوم", 150, True), ("بهذا", 140, False), ("نروح", 135, False)],
    "تريد": [("نطلع", 155, False), ("شي", 150, False), ("اكل", 140, False), ("جاي", 135, False)],
    "نلتقي": [("اليوم", 160, False), ("باجر", 155, False), ("بالمساء", 135, False)],
    "ادري": [("والله", 140, False), ("بيك", 135, False), ("شنو تقصد", 130, True)],
    "فكرة": [("حلوة", 180, False), ("ممتازة", 165, False), ("رائعة", 150, False)],
    "خبر": [("حلو", 170, False), ("سعيد", 160, False), ("ممتاز", 145, False)],
    "شغل": [("كثير", 145, False), ("ممتاز", 140, False), ("حلو", 135, False)],
    "امتحان": [("صعب", 155, False), ("سهل", 150, False), ("باجر", 145, False)],
    "عيد": [("ميلاد سعيد", 190, True), ("مبارك", 185, False), ("سعيد", 165, False)],
    "رمضان": [("كريم", 195, False), ("مبارك", 180, False)],
    "جمعة": [("مباركة", 195, False), ("طيبة", 165, False)],
    "سنة": [("جديدة سعيدة", 175, True), ("حلوة عليك", 150, True)],
    "بيت": [("الوالد", 120, False), ("قريب", 120, False)],
    "سيارة": [("جديدة", 150, False), ("حلوة", 140, False), ("سريعة", 125, False)],
    "قهوة": [("سادة", 150, False), ("حلوة", 145, False), ("الصبح", 140, False)],
    "جاي": [("بالطريق", 165, False), ("هسه", 160, False), ("عليك", 135, False)],
    "دقيقة": [("وحدة", 170, False), ("بس", 155, False)],
    "لحظة": [("بس", 170, False), ("وحدة", 160, False), ("اشوف", 145, False)],
}

# Semantic frame templates to generate broad, grammatical Arabic context pairs (> 1,500 entries)
VERB_1P = ["اريد", "احب", "اكول", "اشوف", "اسمع", "ادرس", "اشتغل", "اخلص", "اروح", "اجي", "اطلع", "انام", "اكل", "اشرب", "اعرف", "ادري", "افكر", "احاول", "انتظر", "ارجع", "اتفق", "اساعدك", "احجي", "اكدر", "اصور", "اقرا", "اكتب", "اتصل"]
VERB_2PM = ["تريد", "تحب", "تكول", "تشوف", "تسمع", "تدرس", "تشتغل", "تخلص", "تروح", "تجي", "تطلع", "تنام", "تاكل", "تشرب", "تعرف", "تدري", "تفكر", "تحاول", "تنتظر", "ترجع", "تساعدني", "تحجي", "تكدر"]
VERB_2PF = ["تريدين", "تحبين", "تكولين", "تشوفين", "تروحين", "تجين", "تطلعين", "تنامين", "تاكلين", "تشربين", "تعرفين", "تكدرين"]
TIME_MODS = ["اليوم", "باجر", "هسه", "بعد شوية", "الصبح", "الليل", "بالليل", "المساء", "هالأسبوع", "بسرعة"]
DEGREE_MODS = ["كلش", "هواي", "جداً", "حيل", "مرة", "شوية", "بشكل عام", "والله"]
PLACES = ["البيت", "الشغل", "الجامعة", "الكلية", "السوق", "المطعم", "الكوفي", "الجيم", "المستشفى", "الشارع", "الموصل", "بغداد", "البصرة", "أربيل"]
ADJECTIVES_POS = ["حلو", "زين", "رائع", "ممتاز", "فخم", "جميل", "لطيف", "مرتب", "سريع", "نظيف", "مريح", "مفيد", "ذكي"]
ADJECTIVES_NEG = ["صعب", "غالي", "بعيد", "متعب", "بطيء", "مزعج", "حار", "بارد", "طويل", "قديم"]
FOODS = ["بيتزا", "شاورما", "فلافل", "بركر", "كباب", "دجاج", "سمك", "تمن", "كيك", "قهوة", "جاي", "عصير", "مي"]
TECH_WORDS = ["التطبيق", "البرنامج", "الكيبورد", "الموبايل", "التلفون", "اللابتوب", "الرابط", "الملف", "الصورة", "الفيديو", "الرسالة", "الإيميل", "المشروع", "الكود"]
SOCIAL_WORDS = ["حبيبي", "اخوي", "صديقي", "يا غالي", "استاذ", "دكتور", "اختي", "خوي", "صاحبي"]

SEED_EN_CONTEXT: dict[str, list[tuple[str, int, bool]]] = {
    "good": [("morning", 200, False), ("night", 185, False), ("afternoon", 150, False), ("job", 145, False), ("luck", 140, False), ("idea", 135, False)],
    "thank": [("you", 220, False), ("you so much", 180, True), ("god", 145, False)],
    "thank you": [("so much", 190, True), ("very much", 165, True), ("for your help", 145, True)],
    "thanks": [("a lot", 190, True), ("so much", 175, True), ("bro", 145, False), ("for everything", 135, True)],
    "how": [("are you", 210, True), ("is it going", 155, True), ("about", 145, False), ("much", 140, False)],
    "how are": [("you", 220, False), ("you doing", 180, True), ("things", 135, False)],
    "i": [("am", 195, False), ("want to", 175, True), ("need to", 165, True), ("think", 160, False), ("love", 155, False), ("don't know", 150, True), ("will", 145, False)],
    "i am": [("good", 165, False), ("coming", 155, False), ("sorry", 150, False), ("tired", 140, False), ("busy", 135, False), ("on my way", 175, True)],
    "on my": [("way", 210, False), ("own", 130, False)],
    "see": [("you", 200, False), ("you later", 185, True), ("you tomorrow", 175, True), ("you soon", 165, True)],
    "see you": [("later", 190, False), ("tomorrow", 180, False), ("soon", 170, False)],
    "happy": [("birthday", 210, False), ("new year", 170, True), ("to help", 145, True)],
    "let": [("me know", 205, True), ("us go", 140, True), ("me check", 135, True)],
    "let me": [("know", 210, False), ("check", 165, False), ("see", 155, False)],
    "no": [("problem", 210, False), ("worries", 195, False), ("way", 165, False), ("thanks", 150, False)],
    "of": [("course", 200, False), ("the", 120, False)],
    "take": [("care", 210, False), ("your time", 170, True), ("a look", 155, True)],
    "have a": [("good day", 195, True), ("great day", 180, True), ("nice day", 170, True), ("safe trip", 145, True)],
    "have": [("a great day", 180, True), ("fun", 155, False), ("time", 140, False)],
    "what": [("do you think", 185, True), ("is up", 165, True), ("time", 160, False), ("happened", 150, False)],
    "where": [("are you", 200, True), ("is it", 145, True), ("should we", 135, True)],
    "when": [("are you free", 175, True), ("can we meet", 160, True), ("do we start", 140, True)],
    "can": [("you help me", 185, True), ("we meet", 165, True), ("you send", 155, True)],
    "please": [("send me", 175, True), ("let me know", 170, True), ("help me", 155, True)],
    "sorry": [("for the delay", 185, True), ("about that", 165, True), ("i am late", 155, True)],
    "don't": [("worry", 195, False), ("forget", 180, False), ("know", 165, False)],
    "going": [("to bed", 165, True), ("home", 160, False), ("to the gym", 170, True), ("to work", 150, True)],
    "sounds": [("good", 200, False), ("great", 185, False), ("awesome", 160, False)],
    "talk to": [("you later", 195, True), ("you soon", 180, True)],
    "miss": [("you", 200, False), ("you so much", 170, True)],
    "love": [("you", 210, False), ("it", 175, False), ("this", 160, False)],
    "looking": [("forward to", 190, True), ("good", 160, False), ("for", 150, False)],
    "feel": [("free to", 185, True), ("better", 165, False), ("good", 145, False)],
    "call": [("me later", 175, True), ("me back", 165, True), ("me when", 145, True)],
    "send": [("me the", 165, True), ("it to me", 155, True), ("me a message", 145, True)],
    "at": [("home", 170, False), ("work", 165, False), ("the gym", 155, True), ("university", 145, False)],
    "in": [("the morning", 170, True), ("a minute", 165, True), ("touch", 155, False)],
    "for": [("sure", 190, False), ("now", 165, False), ("you", 160, False)],
    "be": [("safe", 180, False), ("right back", 175, True), ("careful", 160, False)],
    "right": [("now", 205, False), ("away", 165, False), ("back", 160, False)],
    "all": [("good", 195, False), ("the best", 180, True), ("right", 170, False)],
    "my": [("friend", 185, False), ("pleasure", 175, False), ("bad", 165, False), ("phone", 145, False)],
    "got": [("it", 210, False), ("to go", 175, True)],
    "makes": [("sense", 205, False), ("me happy", 150, True)],
    "by the": [("way", 215, False)],
    "as soon": [("as possible", 215, True)],
    "you": [("are welcome", 185, True), ("too", 170, False), ("know", 155, False), ("can do it", 145, True)],
    "are": [("you okay", 185, True), ("you free", 175, True), ("you coming", 165, True)],
    "best": [("wishes", 180, False), ("regards", 175, False), ("friend", 160, False)],
}

EMOJI_CONCEPTS = [
    # Emotions & faces
    {"id": "kiss", "emojis": ["😘", "💋", "😚", "😗"], "keywords": ["بوسة", "بوسه", "قبلة", "قبله", "امواح", "امح", "مواح", "اموه", "امواهه", "بوستك", "kiss", "smooch", "mwah"], "phrases": ["بوسة كبيرة", "فديتك امواح", "goodnight kiss"]},
    {"id": "hug", "emojis": ["🫂", "🤗", "🥹"], "keywords": ["حضن", "حظن", "عناق", "احضان", "ضمة", "احتضان", "احضنك", "حضني", "حضنتك", "تعانق", "مواساة", "hug", "hugs", "hugging", "cuddle"], "phrases": ["تعال احضنك", "محتاج حضن", "big hug"]},
    {"id": "love", "emojis": ["❤️", "😍", "🥰", "🫶", "💕", "💗", "💖", "🩷"], "keywords": ["حب", "احبك", "احبتج", "اعشقك", "عشق", "غرام", "قلب", "قلبي", "كلبي", "حبيبي", "حبيبتي", "فدوة", "فديتك", "عمري", "روحي", "كيوت", "غالي", "love", "heart", "adore", "sweetheart"], "phrases": ["احبك هواي", "من كل قلبي", "love you", "miss you"]},
    {"id": "miss", "emojis": ["🥺", "❤️", "🫂", "😔"], "keywords": ["مشتاق", "مشتاقلك", "اشتقتلك", "اشتقت", "وحشتني", "ولهان", "غيابك", "محتاجك", "miss", "missing"], "phrases": ["مشتاقلك هواي", "وحشتني كلش", "i miss you"]},
    {"id": "broken_heart", "emojis": ["💔", "🥀", "😢"], "keywords": ["مكسور", "فراق", "خسارة", "جرح", "انكسار", "خيانة", "موجوع", "heartbreak", "broken"], "phrases": ["قلبي مكسور", "broken heart"]},
    {"id": "laugh", "emojis": ["😂", "🤣", "😆", "😹"], "keywords": ["ضحك", "ههه", "هههههههه", "نكتة", "تحشيش", "موتتني", "متت", "اضحك", "قهقهة", "يموت", "funny", "lol", "lmao", "rofl", "haha", "laugh"], "phrases": ["موتتني ضحك", "متت من الضحك", "so funny"]},
    {"id": "smile", "emojis": ["😊", "😄", "😁", "🙂", "☺️"], "keywords": ["ابتسامة", "سعيد", "فرحان", "فرحانة", "مبسوط", "مرتاح", "وناسة", "حلوة", "لطيف", "بشوش", "happy", "smile", "glad", "cheerful"], "phrases": ["الحمد لله مرتاح", "كلش فرحان", "so happy"]},
    {"id": "cry", "emojis": ["😭", "😢", "😥", "💧", "😔"], "keywords": ["بجي", "بكاء", "دموع", "دمعة", "حزين", "حزن", "زعلان", "زعلانة", "مقهور", "ضايج", "يبجي", "قهر", "cry", "sad", "tears", "upset", "depressed"], "phrases": ["كلش ضايج", "ما اعرف شسوي", "so sad"]},
    {"id": "angry", "emojis": ["😡", "😠", "🤬", "😤"], "keywords": ["عصبي", "معصب", "غضب", "زعل", "مضوجني", "ضوجة", "منرفز", "نرفزة", "قرفان", "حقد", "angry", "mad", "furious", "annoyed"], "phrases": ["كلش عصبي", "ضوجتني هواي", "so mad"]},
    {"id": "shock", "emojis": ["😱", "😳", "🤯", "🫢", "😲"], "keywords": ["صدمة", "مصدوم", "مستحيل", "معقولة", "يا ساتر", "مفاجأة", "عجيب", "غريب", "انبهار", "shock", "omg", "wow", "no way", "unbelievable"], "phrases": ["مستحيل صدك", "ما اصدق", "no way"]},
    {"id": "fire_masterpiece", "emojis": ["🔥", "✨", "🤩", "💯", "👏"], "keywords": ["نار", "حريق", "تحفة", "فنية", "فني", "ابداع", "اسطوري", "خرافي", "فخم", "فخامة", "روعة", "يجنن", "رهيب", "قمة", "عظمة", "ممتاز", "حماس", "شعلل", "fire", "lit", "amazing", "masterpiece", "awesome", "epic", "legend"], "phrases": ["تحفة فنية", "شي فخم", "كلش حلو", "so good", "well done"]},
    {"id": "cool", "emojis": ["😎", "🕶️", "🔥", "👑"], "keywords": ["كول", "هيبة", "ثقة", "ملك", "تاج", "زعيم", "ستايلي", "كشخة", "شيك", "اناقه", "cool", "boss", "king", "swagger"], "phrases": ["كلك هيبة", "يا ملك"]},
    {"id": "shy", "emojis": ["🫣", "🤭", "😳", "🥰", "🙈"], "keywords": ["خجل", "خجلان", "استحي", "استحيت", "احراج", "محرج", "ذوق", "shy", "blush", "embarrassed", "awkward"], "phrases": ["والله استحيت", "كلش خجلان"]},
    {"id": "thinking", "emojis": ["🤔", "🧐", "💭"], "keywords": ["تفكير", "افكر", "يفكر", "سؤال", "محتار", "حيرة", "شك", "غريب", "شنو", "think", "thinking", "wonder", "hmm", "curious"], "phrases": ["خلي افكر", "ما ادري ليش", "let me think"]},
    {"id": "eyeroll_bored", "emojis": ["🙄", "😒", "😑", "🫤"], "keywords": ["ملل", "ممل", "طفشان", "زهقان", "سخيف", "تافه", "عادي", "بلا", "bored", "meh", "bruh", "annoying"], "phrases": ["كلش ملل", "ماكو واهس"]},
    {"id": "sleep", "emojis": ["😴", "🥱", "🌙", "🛏️", "💤"], "keywords": ["نوم", "نعسان", "نايم", "تعبان", "انام", "سرير", "تصبح", "نعس", "ارهاق", "دايخ", "sleep", "sleepy", "tired", "bed", "goodnight", "nap"], "phrases": ["تصبح على خير", "اريد انام", "كلش نعسان", "good night", "going to bed"]},
    {"id": "sick", "emojis": ["🤒", "🤧", "😷", "💊", "🏥"], "keywords": ["مريض", "مرض", "سخونة", "حرارة", "زكام", "انفلونزا", "صداع", "راسي", "الم", "علاج", "دواء", "مستشفى", "طبيب", "دكتور", "سلامتك", "sick", "ill", "fever", "headache", "medicine", "doctor"], "phrases": ["راسي يوجعني", "ما تشوف شر", "get well"]},
    {"id": "melt_hot", "emojis": ["🫠", "🥵", "☀️", "🔥"], "keywords": ["حر", "حار", "حران", "شوب", "صيف", "شمس", "اذوب", "يذوب", "ذبت", "حرارة", "hot", "melting", "summer", "heat"], "phrases": ["الدنيا كلش حارة", "الجو نار", "so hot"]},
    {"id": "cold_freeze", "emojis": ["🥶", "❄️", "🧣", "🧊"], "keywords": ["برد", "بارد", "بردان", "ثلج", "شتاء", "جميد", "تجمدت", "متلج", "رجفة", "cold", "freezing", "winter", "snow", "ice"], "phrases": ["الجو كلش بارد", "مطر وبرد", "so cold"]},
    {"id": "rain_weather", "emojis": ["🌧️", "☔", "⛈️", "🌦️", "🌈"], "keywords": ["مطر", "يمطر", "تمطر", "شتا", "غيم", "غيوم", "رعد", "برق", "مظلة", "قوس", "طقس", "جو", "rain", "raining", "storm", "cloud", "umbrella", "rainbow", "weather"], "phrases": ["الدنيا تمطر", "مطر وبرد", "raining outside"]},
    {"id": "devil_mischief", "emojis": ["😈", "😏", "😜", "🤪"], "keywords": ["خبيث", "شيطان", "مجنون", "مخبول", "مزح", "شقا", "غمزة", "لعب", "مقلب", "mischief", "devil", "crazy", "prank", "smirk", "wink"], "phrases": ["بس امزح", "يا خبيث"]},
    {"id": "clap_praise", "emojis": ["👏", "🙌", "💪", "👍", "🌟"], "keywords": ["برافو", "تصفيق", "احسنت", "ممتاز", "عاشت", "كفو", "شاطر", "بطل", "فخر", "مجهود", "bravo", "clap", "applause", "proud", "respect"], "phrases": ["عاشت ايدك", "كفو والله", "great job"]},
    {"id": "pray_thanks", "emojis": ["🙏", "🤍", "🌹", "🤲"], "keywords": ["شكرا", "شكر", "مشكور", "تسلم", "يعطيك", "دعاء", "الله", "يارب", "آمين", "امين", "رجاء", "بليز", "صلاة", "مسجد", "ثواب", "رحم", "thanks", "thank", "please", "pray", "blessed", "amin"], "phrases": ["شكرا جزيلا", "الله يسلمك", "يعطيك العافية", "ان شاء الله", "الحمد لله"]},
    {"id": "salute_ok", "emojis": ["🫡", "👍", "👌", "✅", "🤝"], "keywords": ["تمام", "حاضر", "ابشر", "ماشي", "اوك", "اوكي", "موافق", "اتفقنا", "صح", "اكيد", "تامر", "تدلل", "احترام", "تحية", "salute", "ok", "okay", "sure", "agree", "done", "deal", "yes"], "phrases": ["على راسي", "تم اتفاقنا", "sounds good", "got it"]},
    {"id": "celebrate", "emojis": ["🎉", "🥳", "🎊", "🎈", "🎁", "🎂"], "keywords": ["مبروك", "الف مبروك", "احتفال", "حفلة", "عيد", "ميلاد", "نجاح", "تخرج", "فوز", "هدية", "بالون", "كيك", "مناسبة", "فرح", "سنة", "congrats", "congratulations", "party", "birthday", "gift", "celebrate", "win"], "phrases": ["الف مبروك", "عيد ميلاد سعيد", "كل عام وانت بخير", "happy birthday"]},
    {"id": "ramadan_islamic", "emojis": ["🌙", "✨", "🕌", "📿", "🤲"], "keywords": ["رمضان", "كريم", "فطور", "سحور", "صيام", "مسجد", "جامع", "جمعة", "مباركة", "كعبة", "حج", "عمرة", "قرآن", "دعاء", "سبحة", "eid", "ramadan", "mosque", "jummah"], "phrases": ["رمضان كريم", "جمعة مباركة", "عيد مبارك"]},
    # Food & Drinks
    {"id": "hungry_eat", "emojis": ["😋", "🍽️", "🤤", "🍴"], "keywords": ["جوعان", "جوع", "جوعانه", "اكل", "ناكل", "عشاء", "غداء", "غدا", "فطور", "ريوق", "مطعم", "لذيذ", "طيب", "شهي", "يمي", "hungry", "eat", "food", "dinner", "lunch", "breakfast", "yummy", "delicious"], "phrases": ["جوعان اريد اكل", "شنو ناكل", "so hungry"]},
    {"id": "pizza", "emojis": ["🍕", "🧀", "🍟"], "keywords": ["بيتزا", "جبن", "ايطالي", "pizza", "cheese"], "phrases": ["نطلب بيتزا"]},
    {"id": "burger_fastfood", "emojis": ["🍔", "🍟", "🌭", "🥪"], "keywords": ["بركر", "برغر", "همبرغر", "فنجر", "بطاطا", "صاج", "فاست", "ساندويش", "لفه", "burger", "fries", "fast food", "sandwich"], "phrases": ["بركر وفنجر"]},
    {"id": "shawarma_middle_east", "emojis": ["🌯", "🥙", "🧆", "🍖", "🍗"], "keywords": ["شاورما", "فلافل", "كباب", "دجاج", "لحم", "مشاوي", "شوي", "تكة", "تمن", "برياني", "دولمة", "مسكوف", "خبز", "shawarma", "falafel", "kebab", "meat", "chicken", "grill"], "phrases": ["شاورما لحم", "فلافل حارة"]},
    {"id": "coffee", "emojis": ["☕", "🫘", "🥐"], "keywords": ["قهوة", "قهوه", "كوفي", "اسبريسو", "لاتيه", "نسكافيه", "كابتشينو", "كافيه", "coffee", "espresso", "latte", "cafe"], "phrases": ["فنجان قهوة", "morning coffee"]},
    {"id": "tea", "emojis": ["🍵", "🫖", "☕"], "keywords": ["شاي", "جاي", "چاي", "استكان", "نعناع", "هيل", "كرك", "tea", "chai"], "phrases": ["كلاص جاي", "استكان جاي"]},
    {"id": "sweets", "emojis": ["🍰", "🍫", "🍩", "🍪", "🍦", "🧁"], "keywords": ["كيك", "كعك", "شوكولاتة", "كاكاو", "نستله", "حلو", "حلويات", "موطا", "ايس كريم", "بسكوت", "بقلاوة", "كنافة", "cake", "chocolate", "ice cream", "cookie", "donut", "dessert", "sweet"], "phrases": ["اريد شي حلو"]},
    {"id": "fruits", "emojis": ["🍉", "🍎", "🍓", "🍇", "🍌", "🍊", "🥭", "🍋", "🌴"], "keywords": ["فاكهة", "فواكه", "رقي", "بطيخ", "تفاح", "فراولة", "عنب", "موز", "برتقال", "مانجو", "ليمون", "تمر", "رمان", "خوخ", "fruit", "watermelon", "apple", "strawberry", "banana", "orange", "mango"], "phrases": []},
    {"id": "drinks", "emojis": ["🥤", "🧃", "💧", "🧊", "🥛"], "keywords": ["عطشان", "عصير", "مي", "ماء", "بيبسي", "كولا", "حليب", "مشروب", "سموذي", "thirsty", "juice", "water", "soda", "milk", "drink"], "phrases": ["عطشان كلش"]},
    # Gym, Sports & Activities
    {"id": "gym_workout", "emojis": ["💪", "🏋️", "🔥", "🏃", "🥊"], "keywords": ["جيم", "نادي", "تمرين", "تمارين", "حديد", "عضلات", "رياضة", "لياقة", "كارديو", "ملاكمة", "فتنس", "بوش", "سكوات", "بروتين", "gym", "workout", "fitness", "muscle", "training", "exercise", "lift"], "phrases": ["رايح للجيم", "وقت التمرين", "hit the gym", "at the gym"]},
    {"id": "soccer_sports", "emojis": ["⚽", "🏆", "🥅", "🏟️", "🏀", "🎾"], "keywords": ["كرة", "قدم", "طوبة", "مباراة", "فريق", "ملعب", "هدف", "كأس", "بطولة", "ريال", "برشلونة", "منتخب", "سلة", "تنس", "سباحة", "football", "soccer", "match", "goal", "trophy", "sport", "basketball", "tennis"], "phrases": ["نتفرج مباراة", "فاز الفريق"]},
    {"id": "gaming", "emojis": ["🎮", "🕹️", "🎧", "💻", "👾"], "keywords": ["لعب", "لعبة", "العاب", "قيمنق", "ببجي", "فيفا", "بليستيشن", "بيسي", "كيم", "اونلاين", "سيرفر", "game", "gaming", "play", "playstation", "pubg", "fifa"], "phrases": ["ندخل كيم", "يلعب لعبة"]},
    {"id": "music", "emojis": ["🎵", "🎶", "🎧", "🎸", "🎤", "🎹"], "keywords": ["موسيقى", "اغنية", "اغاني", "سماعة", "غناء", "عزف", "صوت", "كيتار", "عود", "طرب", "music", "song", "listen", "guitar", "concert"], "phrases": ["اسمع اغنية"]},
    {"id": "movie_camera", "emojis": ["🎬", "🍿", "🎥", "📸", "📺"], "keywords": ["فيلم", "مسلسل", "سينما", "نتفلكس", "فشار", "كاميرا", "صورة", "تصوير", "فيديو", "سلفي", "movie", "film", "cinema", "camera", "photo", "video", "selfie"], "phrases": ["نتفرج فيلم"]},
    {"id": "art", "emojis": ["🎨", "🖌️", "✏️", "🖼️", "✨"], "keywords": ["رسم", "لوحة", "فن", "فنان", "تصميم", "الوان", "ديكور", "art", "draw", "paint", "design"], "phrases": ["تحفة فنية"]},
    # Travel & Vehicles
    {"id": "car_drive", "emojis": ["🚗", "🚙", "🏎️", "🚕", "🛵", "🛣️"], "keywords": ["سيارة", "سياره", "سياقة", "طريق", "شارع", "ازدحام", "ترافيك", "تكسي", "اوبر", "كريم", "بنزين", "دراجة", "بايسكل", "ماطور", "car", "drive", "driving", "taxi", "road", "traffic", "bike", "motorcycle"], "phrases": ["اني بالطريق", "في الطريق", "on my way"]},
    {"id": "travel_plane", "emojis": ["✈️", "🧳", "🌍", "🗺️", "🏖️", "🛂"], "keywords": ["سفر", "مسافر", "طائرة", "طيارة", "مطار", "رحلة", "اجازة", "عطلة", "سياحة", "فندق", "بحر", "شاطئ", "جواز", "travel", "flight", "plane", "airport", "vacation", "trip", "beach", "hotel"], "phrases": ["رايح اسافر", "safe trip"]},
    {"id": "home", "emojis": ["🏠", "🏡", "🛋️", "🔑"], "keywords": ["بيت", "منزل", "غرفة", "شقة", "رجعت", "مفتاح", "home", "house", "room", "apartment"], "phrases": ["رجعت للبيت", "at home"]},
    {"id": "rocket_speed", "emojis": ["🚀", "⚡", "💨", "🏃"], "keywords": ["صاروخ", "سريع", "انطلاق", "طاير", "مستعجل", "بسرعة", "فورا", "هجوم", "rocket", "fast", "speed", "hurry", "launch"], "phrases": ["بسرعة كلش"]},
    # Animals & Nature
    {"id": "cat", "emojis": ["🐱", "🐈", "😻", "🐾"], "keywords": ["قطة", "قطه", "بزونة", "بزون", "بسة", "قط", "مياو", "cat", "kitty", "kitten", "meow"], "phrases": ["بزونة حلوة"]},
    {"id": "dog", "emojis": ["🐶", "🐕", "🐾"], "keywords": ["كلب", "جرو", "dog", "puppy", "pet"], "phrases": []},
    {"id": "animals_wild", "emojis": ["🦁", "🐯", "🐺", "🦅", "🐻", "🦊", "🐎", "🐪"], "keywords": ["اسد", "نمر", "ذئب", "نسر", "دب", "ثعلب", "حصان", "جمل", "طير", "عصفور", "سمك", "فراشة", "نحلة", "ارنب", "خروف", "lion", "tiger", "wolf", "eagle", "horse", "camel", "bird", "fish"], "phrases": []},
    {"id": "flowers_nature", "emojis": ["🌹", "🌸", "🌺", "🌷", "🌻", "🌿", "🌴", "🌳"], "keywords": ["وردة", "ورد", "زهرة", "ياسمين", "ربيع", "شجرة", "نخلة", "حديقة", "طبيعة", "ورقة", "خضار", "rose", "flower", "garden", "tree", "nature", "palm"], "phrases": ["صباح الورد", "مساء الورد", "يا وردة"]},
    {"id": "moon_night", "emojis": ["🌙", "⭐", "🌟", "🌌", "🌃", "☀️", "🌅"], "keywords": ["قمر", "ليل", "هلال", "نجمة", "نجوم", "سماء", "فجر", "شمس", "صباح", "غروب", "شروق", "moon", "night", "star", "stars", "sky", "sun", "sunrise", "sunset"], "phrases": ["القمر حلو", "good evening"]},
    # Study, Work, Tech & Money
    {"id": "study_uni", "emojis": ["📚", "📖", "✍️", "🎓", "📝", "🧠"], "keywords": ["دراسة", "ادرس", "قراءة", "اقرا", "امتحان", "امتحانات", "جامعة", "كلية", "مدرسة", "طالب", "محاضرة", "تخرج", "كتاب", "كتب", "مذاكرة", "واجب", "قلم", "ملاحظة", "study", "exam", "university", "college", "school", "book", "books", "graduate", "homework"], "phrases": ["عندي امتحان", "رايح للجامعة"]},
    {"id": "work_tech", "emojis": ["💼", "💻", "🖥️", "⌨️", "📱", "🔧", "⚙️"], "keywords": ["شغل", "عمل", "دوام", "وظيفة", "اجتماع", "مكتب", "مشروع", "برمجة", "كود", "تطبيق", "برنامج", "كيبورد", "لابتوب", "كمبيوتر", "حاسوب", "موبايل", "تلفون", "هاتف", "شاحن", "انترنت", "وايفاي", "work", "job", "office", "meeting", "laptop", "computer", "code", "coding", "phone", "app", "keyboard", "tech"], "phrases": ["عندي دوام", "بالشغل", "working on"]},
    {"id": "money", "emojis": ["💰", "💵", "💸", "💳", "🪙", "🤑", "🛍️"], "keywords": ["فلوس", "مصاري", "مال", "نقود", "دينار", "دولار", "راتب", "دفع", "شراء", "سوق", "تسوق", "مول", "محل", "غالي", "رخيص", "تخفيض", "مفلس", "حوالة", "مصرف", "بنك", "money", "cash", "salary", "dollar", "pay", "shop", "shopping", "buy", "broke", "rich"], "phrases": ["ما عندي فلوس", "نزلت الرواتب", "go shopping"]},
    {"id": "idea_light", "emojis": ["💡", "🧠", "⚡", "✨"], "keywords": ["فكرة", "فكره", "ذكي", "ذكاء", "مخ", "عقل", "حل", "ابداع", "اختراع", "خطر ببالي", "idea", "smart", "brain", "genius", "solution"], "phrases": ["خوش فكرة", "فكرة حلوة", "good idea"]},
    {"id": "time_clock", "emojis": ["⏰", "⌚", "⏳", "📅", "📆"], "keywords": ["وقت", "ساعة", "دقيقة", "دقايق", "ثانية", "موعد", "متأخر", "تأخير", "تقويم", "تاريخ", "منبه", "اليوم", "باجر", "امس", "time", "clock", "late", "alarm", "schedule", "calendar", "minute", "hour"], "phrases": ["اسف على التأخير", "ما عندي وقت", "on time"]},
    {"id": "phone_msg", "emojis": ["📞", "📱", "💬", "📩", "📧", "🔔"], "keywords": ["اتصال", "اتصل", "مكالمة", "رسالة", "ارسل", "راسلني", "إيميل", "بريد", "إشعار", "تنبيه", "صوت", "ميكروفون", "call", "message", "email", "notification", "text", "reply"], "phrases": ["ارسل لي", "call me", "send me"]},
    {"id": "security_lock", "emojis": ["🔒", "🔐", "🛡️", "🔑", "⚠️"], "keywords": ["قفل", "أمان", "خصوصية", "حماية", "سري", "باسورد", "رمز", "تحذير", "خطر", "تنبيه", "ممنوع", "lock", "security", "privacy", "warning", "danger", "safe", "shield"], "phrases": []},
    # Flags & Places
    {"id": "iraq", "emojis": ["🇮🇶", "🕌", "🌴"], "keywords": ["العراق", "عراق", "عراقي", "بغداد", "الموصل", "موصل", "البصرة", "بصرة", "اربيل", "أربيل", "كربلاء", "النجف", "دجلة", "الفرات", "iraq", "iraqi", "baghdad", "mosul"], "phrases": ["يا عراق", "اهل الموصل", "اهل بغداد"]},
    {"id": "arab_world", "emojis": ["🇸🇦", "🇪🇬", "🇯🇴", "🇵🇸", "🇱🇧", "🇸🇾", "🇰🇼", "🇦🇪", "🇶🇦", "🇾🇪", "🇸🇩", "🇲🇦", "🇩🇿"], "keywords": ["السعودية", "مصر", "الاردن", "فلسطين", "غزة", "القدس", "لبنان", "سوريا", "الكويت", "الامارات", "دبي", "قطر", "اليمن", "السودان", "المغرب", "الجزائر", "علم", "saudi", "egypt", "palestine", "jordan", "lebanon", "syria", "kuwait", "uae", "dubai", "qatar", "yemen", "sudan", "morocco", "algeria", "flag"], "phrases": []},
    # Gestures & Misc
    {"id": "wave_hello", "emojis": ["👋", "😊", "🤝"], "keywords": ["سلام", "مرحبا", "اهلا", "هلا", "هلو", "باي", "مع السلامة", "وداعا", "صباح", "مساء", "hello", "hi", "hey", "bye", "goodbye", "welcome", "wave"], "phrases": ["السلام عليكم", "مع السلامة", "يا هلا", "see you"]},
    {"id": "no_stop", "emojis": ["✋", "🚫", "❌", "🙅", "🙂‍↔️"], "keywords": ["لا", "ممنوع", "توقف", "كافي", "خلص", "مستحيل", "رفض", "غلط", "خطأ", "no", "stop", "nope", "wrong", "never", "cancel"], "phrases": ["لا مستحيل", "كافي عاد"]},
    {"id": "pointer_eyes", "emojis": ["👀", "👉", "👈", "👇", "☝️"], "keywords": ["شوف", "عين", "عيون", "انتبه", "باوع", "انظر", "تحت", "فوق", "هنا", "eyes", "look", "see", "watch", "here"], "phrases": ["شوف هذا", "عيوني الك"]},
    {"id": "shrug_confused", "emojis": ["🤷", "❓", "😕", "😵"], "keywords": ["مادري", "مدري", "معرف", "شنو السالفة", "شلون يعني", "محتار", "دوخة", "دايخ", "تيهت", "idk", "confused", "shrug", "what", "dunno"], "phrases": ["ما ادري", "والله ما ادري"]},
    {"id": "clean_sparkle", "emojis": ["🫧", "✨", "🧹", "🚿"], "keywords": ["نظيف", "نظافة", "صابون", "فقاعات", "حمام", "تنظيف", "لمعان", "clean", "bubble", "shower", "fresh"], "phrases": []},
    {"id": "fashion_beauty", "emojis": ["👗", "👔", "👟", "💄", "💅", "💍", "👑"], "keywords": ["ملابس", "فستان", "قميص", "حذاء", "مكياج", "خاتم", "زواج", "عرس", "عروس", "خطوبة", "جمال", "fashion", "dress", "shoes", "makeup", "ring", "wedding", "bride"], "phrases": ["الف مبروك الزواج"]},
    {"id": "baby_family", "emojis": ["👶", "👨‍👩‍👧‍👦", "🤱", "🧒"], "keywords": ["طفل", "بيبي", "مولود", "عائلة", "اهل", "امي", "ابوي", "اخوي", "اختي", "ابن", "بنت", "baby", "family", "mom", "dad", "brother", "sister", "kids"], "phrases": ["مبروك المولود"]},
    {"id": "nature_beach", "emojis": ["🌊", "🏖️", "🏔️", "🏕️", "🌲", "🌵", "🏜️"], "keywords": ["بحر", "موج", "شاطئ", "جبل", "كشتة", "تخييم", "صحراء", "غابة", "سفرة", "نزهة", "sea", "ocean", "beach", "mountain", "camping", "desert", "forest"], "phrases": ["رايحين سفرة"]},
    {"id": "battery_low", "emojis": ["🪫", "🔋", "⚡", "🔌"], "keywords": ["شحن", "بطارية", "طافي", "شاحن", "كهرباء", "battery", "charge", "charger", "power"], "phrases": ["الشحن خلص", "battery low"]},
    {"id": "skull_dead", "emojis": ["💀", "☠️", "😂", "😵"], "keywords": ["متت", "موت", "جمجمة", "هلاك", "قاتل", "skull", "dead", "rip"], "phrases": ["متت ضحك", "i am dead"]},
    {"id": "peace_calm", "emojis": ["✌️", "🕊️", "☮️", "🧘", "🌿"], "keywords": ["سلام", "هدوء", "راحة", "تأمل", "استرخاء", "نفس", "نصر", "peace", "calm", "relax", "zen", "chill", "victory"], "phrases": ["اخذ نفس", "take it easy"]},
    {"id": "ghost_scary", "emojis": ["👻", "🎃", "🦇", "😨"], "keywords": ["شبح", "خوف", "خايف", "رعب", "يخوف", "مرعب", "جن", "وحش", "ghost", "scared", "scary", "spooky", "fear", "horror"], "phrases": ["والله يخوف"]},
    {"id": "magic_wish", "emojis": ["🪄", "🔮", "🧿", "🪬", "🍀", "🤞"], "keywords": ["حظ", "سحر", "خمسة", "حسد", "عين", "امنية", "انشاءالله", "luck", "magic", "wish", "fingers crossed", "hope"], "phrases": ["يا رب", "بالتوفيق"]},
    {"id": "music_dance", "emojis": ["💃", "🕺", "🪩", "🎉"], "keywords": ["رقص", "دبكة", "حفلة", "سهرة", "ديسكو", "وناسة", "dance", "disco", "party", "vibe"], "phrases": ["سهرة حلوة"]},
    {"id": "photo_id", "emojis": ["🪪", "📄", "📋", "📌"], "keywords": ["هوية", "بطاقة", "جواز", "ورقة", "مستند", "ملف", "توقيع", "عقد", "id", "card", "document", "contract"], "phrases": []},
    {"id": "check_done", "emojis": ["✅", "✔️", "🟢", "☑️"], "keywords": ["خلص", "خلصت", "انتهى", "كامل", "مكتمل", "جاهز", "تم", "نجح", "مقبول", "done", "finished", "ready", "completed", "approved", "check"], "phrases": ["الحمد لله خلصت", "كله تمام"]},
    {"id": "warn_oops", "emojis": ["⚠️", "🚨", "😅", "🙈"], "keywords": ["اوبس", "غلطت", "نسيت", "مشكلة", "عطل", "كارثة", "oops", "forgot", "mistake", "problem", "error", "warning"], "phrases": ["والله نسيت", "ما انتبهت"]},
    {"id": "strong_lion", "emojis": ["🦁", "💪", "🔥", "🏆"], "keywords": ["قوي", "اسد", "وحش", "بطل", "شجاع", "سبع", "ذيب", "strong", "brave", "champ", "beast"], "phrases": ["يا بطل", "يا سبع"]},
    {"id": "sun_morning", "emojis": ["☀️", "🌞", "🌅", "☕"], "keywords": ["صباح", "الصبح", "شمس", "فجر", "نشاط", "نهار", "morning", "sun", "sunny", "bright"], "phrases": ["صباح الخير", "صباح النور", "good morning"]},
    {"id": "star_shine", "emojis": ["⭐", "🌟", "💫", "✨"], "keywords": ["نجم", "نجمة", "تألق", "مشهور", "لمعان", "مبهر", "توب", "star", "shine", "sparkle", "glow"], "phrases": ["انت نجم"]},
    {"id": "gift_flower", "emojis": ["🎁", "💐", "🌹", "🎀"], "keywords": ["هدية", "باقة", "بوكيه", "مفاجأة", "مناسبة", "عيد", "gift", "present", "bouquet", "surprise"], "phrases": ["احلى هدية"]},
    {"id": "car_bus_train", "emojis": ["🚌", "🚆", "🚇", "🚕", "🚲"], "keywords": ["باص", "قطار", "مترو", "محطة", "توصيل", "طلب", "دلفري", "bus", "train", "metro", "delivery", "ride"], "phrases": ["جاي الدلفري"]},
    {"id": "pet_cute", "emojis": ["🐇", "🐼", "🐻", "🐨", "🦆", "🦋", "🐝"], "keywords": ["ارنب", "باندا", "دب", "فراشة", "نحلة", "عسل", "بطة", "rabbit", "panda", "bear", "butterfly", "bee", "honey"], "phrases": ["يا عسل"]},
    {"id": "weather_wind", "emojis": ["💨", "🌪️", "🌫️", "🔥"], "keywords": ["هواء", "عاصفة", "غبار", "تراب", "عج", "دخان", "wind", "dust", "storm", "smoke"], "phrases": ["الجو تراب"]},
    {"id": "sports_water", "emojis": ["🏊", "🚴", "🧗", "🏃"], "keywords": ["سباحة", "مسبح", "دراجة", "تسلق", "مشي", "ركض", "جري", "swim", "swimming", "cycling", "run", "running", "walk"], "phrases": ["طالع اتمشى"]},
    {"id": "cooking", "emojis": ["👨‍🍳", "🍳", "🍲", "🥗", "🧂"], "keywords": ["طبخ", "اطبخ", "مطبخ", "وصفة", "مرقة", "شوربة", "سلطة", "بيض", "طماطة", "بصل", "ثوم", "بهارات", "cook", "cooking", "kitchen", "recipe", "soup", "salad", "egg"], "phrases": ["قاعد اطبخ"]},
    {"id": "shopping_clothes", "emojis": ["🛍️", "🛒", "👕", "👖", "🧥", "🕶️"], "keywords": ["سوق", "سوبرماركت", "مسواك", "غراض", "جاكيت", "بنطرون", "تيشيرت", "نظارة", "shopping", "groceries", "clothes", "jacket", "sunglasses"], "phrases": ["رايح للسوق"]},
    {"id": "health_care", "emojis": ["🥗", "💧", "🧘", "❤️‍🩹", "🩹"], "keywords": ["صحة", "دايت", "رجيم", "فيتامين", "عافية", "شفا", "جرح", "نفسية", "health", "diet", "healthy", "healing", "selfcare"], "phrases": ["مسوي دايت"]},
    {"id": "handshake_business", "emojis": ["🤝", "📈", "💰", "🏢", "✍️"], "keywords": ["صفقة", "اتفاق", "شراكة", "ارباح", "شركة", "استثمار", "عقد", "مشروع", "business", "deal", "profit", "company", "startup", "growth"], "phrases": ["تم الاتفاق"]},
    {"id": "eyes_heart_crush", "emojis": ["😍", "🥰", "😘", "💘"], "keywords": ["اعجاب", "يجنن", "خرافي", "يخبل", "يموت", "ذبت", "كيوت", "crush", "gorgeous", "stunning", "pretty", "handsome"], "phrases": ["والله يخبل", "كلش كيوت"]},
    {"id": "sweat_relief", "emojis": ["😅", "🥲", "😮‍💨"], "keywords": ["أوف", "اوف", "الحمد", "سلكت", "عدت", "زحمة", "يا دوب", "خجل", "ضحكة", "phew", "relief", "awkward", "sweat"], "phrases": ["عدت على خير", "يا دوب"]},
    {"id": "sarcasm_clown", "emojis": ["🤡", "🎭", "🙃"], "keywords": ["مهرج", "كلاوات", "نصب", "خرط", "ضحكوا", "مسرحية", "مقلب", "clown", "joking", "sarcasm", "fake"], "phrases": ["كله كلاوات"]},
    {"id": "ghost_poop", "emojis": ["💩", "🤢", "🤮"], "keywords": ["قرف", "مقرف", "زفت", "خايس", "لعبان", "نفس", "سم", " gross", "disgusting", "vomit", "nasty", "trash", "poop"], "phrases": ["كلش زفت"]},
    {"id": "thumbs_down_bad", "emojis": ["👎", "❌", "😔", "😑"], "keywords": ["سيء", "فاشل", "مو زين", "خايس", "رفض", "لا يعجبني", "ضعيف", "bad", "terrible", "dislike", "fail", "worst"], "phrases": ["مو زين ابدا"]},
    {"id": "thumbs_up_good", "emojis": ["👍", "👌", "✅", "🔥"], "keywords": ["زين", "حلو", "تمام", "لايك", "ممتاز", "خوش", "رائع", "عجبني", "good", "nice", "great", "like", "approve", "cool"], "phrases": ["كلش زين", "خوش حجي"]},
    {"id": "handshake_friend", "emojis": ["🤝", "🫂", "❤️", "🤜🤛"], "keywords": ["صديق", "صاحبي", "اخوي", "ضلع", "ضلعي", "رفيق", "عشرة", "وفي", "سند", "friend", "bro", "brother", "bestie", "buddy"], "phrases": ["يا ضلعي", "اخوي الغالي"]},
    {"id": "crown_queen", "emojis": ["👑", "💎", "✨", "👸"], "keywords": ["ملكة", "اميرة", "الماس", "جوهرة", "نادرة", "غالية", "queen", "princess", "diamond", "royal"], "phrases": ["يا ملكة"]},
    {"id": "camera_memories", "emojis": ["📸", "🖼️", "🎞️", "✨"], "keywords": ["ذكرى", "ذكريات", "ايام", "زمان", "لحظة", "مصور", "صوري", "memory", "memories", "throwback", "pic"], "phrases": ["ايام حلوة"]},
    {"id": "map_mosul", "emojis": ["🇮🇶", "🌉", "🏛️", "❤️"], "keywords": ["جامعة الموصل", "موصلية", "حدباء", "نهر دجلة", "منارة"], "phrases": ["جامعة الموصل"]},
    {"id": "code_dev", "emojis": ["👨‍💻", "👩‍💻", "💻", "🤖", "⚡"], "keywords": ["برمجة", "مطور", "كود", "بايثون", "كوتلن", "اندرويد", "ذكاء", "اصطناعي", "خوارزمية", "سيرفر", "تطبيق", "developer", "android", "kotlin", "ai", "robot", "bug", "deploy"], "phrases": ["ذكاء اصطناعي", "computer science"]},
    {"id": "silence_secret", "emojis": ["🤫", "🤐", "😶"], "keywords": ["سكت", "اسكت", "صمت", "سر", "هسس", "محد", "quiet", "secret", "shh", "silent"], "phrases": ["لا تكول لاحد"]},
    {"id": "mind_blown_smart", "emojis": ["🤯", "🚀", "🧠", "⚡"], "keywords": ["مذهل", "خارق", "عبقري", "رهيبة", "تفجير", "mindblown", "insane", "genius"], "phrases": ["شي خارق"]},
    {"id": "heart_white", "emojis": ["🤍", "🕊️", "✨"], "keywords": ["ابيض", "صافي", "نقي", "طيب", "محترم", "ذوق", "pure", "white heart", "kind"], "phrases": ["قلب ابيض"]},
    {"id": "heart_black", "emojis": ["🖤", "🥀", "✨"], "keywords": ["اسود", "غامض", "فخم", "انيق", "black heart", "dark", "aesthetic"], "phrases": ["لون اسود"]},
    {"id": "heart_blue", "emojis": ["💙", "🩵", "🌊"], "keywords": ["ازرق", "سماوي", "بحر", "هادئ", "blue heart", "calm"], "phrases": []},
    {"id": "heart_green", "emojis": ["💚", "🌿", "🍀"], "keywords": ["اخضر", "ربيع", "طبيعة", "green heart"], "phrases": []},
    {"id": "heart_purple", "emojis": ["💜", "🔮", "✨"], "keywords": ["بنفسجي", "وردي", "لطيفة", "purple heart", "violet"], "phrases": []},
    {"id": "heart_yellow", "emojis": ["💛", "🌻", "☀️"], "keywords": ["اصفر", "ذهبي", "صداقة", "yellow heart", "gold"], "phrases": []},
    {"id": "heart_red", "emojis": ["❤️", "❣️", "💓"], "keywords": ["احمر", "دم", "عشق", "red heart"], "phrases": []},
    {"id": "eyes_look_up", "emojis": ["☝️", "✨", "🙏"], "keywords": ["معلومة", "نصيحة", "ملاحظة", "تذكير", "tip", "note", "reminder"], "phrases": []},
    {"id": "danger_fire", "emojis": ["🚨", "🆘", "❗", "⚠️"], "keywords": ["طارئ", "عاجل", "مساعدة", "نجدة", "سريع", "مهم", "urgent", "emergency", "important", "help", "sos"], "phrases": ["شي ضروري", "مهم جدا"]},
    {"id": "books_notes", "emojis": ["📓", "📔", "📑", "🗂️", "📎"], "keywords": ["ملزمة", "دفتر", "بحث", "تقرير", "ملف", "واجب", "مشروع", "محاضرة", "pdf", "report", "notes", "thesis"], "phrases": []},
    {"id": "medal_win", "emojis": ["🥇", "🥈", "🥉", "🏅", "🏆"], "keywords": ["اول", "الاول", "مرتبة", "ميدالية", "فائز", "جائزة", "بطولة", "winner", "first", "medal", "award", "champion"], "phrases": ["المركز الاول"]},
    {"id": "ticket_event", "emojis": ["🎟️", "🎫", "🎪", "🎭"], "keywords": ["تذكرة", "حجز", "مسرح", "حفلة", "فعالية", "مهرجان", "ticket", "event", "show", "festival"], "phrases": []},
    {"id": "rain_night_vibe", "emojis": ["🌧️", "☕", "🎶", "🌙"], "keywords": ["مزاج", "رايق", "رواق", "سكون", "وحدة", "chill", "mood", "vibes", "cozy"], "phrases": ["جو رايق", "مطر وقهوة"]},
    {"id": "muscle_flex", "emojis": ["💪", "🦾", "🔥"], "keywords": ["شد", "حيلك", "اكدر", "تحدي", "اصرار", "عزيمة", "قوة", "strength", "grind", "hustle", "motivation"], "phrases": ["شد حيلك", "keep going"]},
    {"id": "alarm_wake", "emojis": ["⏰", "☀️", "🥱"], "keywords": ["كعدت", "صحيت", "قمت", "منبه", "فقت", "wakeup", "awake"], "phrases": ["توني كعدت"]},
    {"id": "moon_ramadan_greeting", "emojis": ["🌙", "✨", "🤍"], "keywords": ["مساء", "ليلة", "سعيدة", "هادئة", "evening", "good evening"], "phrases": ["مساء الخير", "مساء النور"]},
    {"id": "flower_rose_love", "emojis": ["🌹", "❤️", "🤍"], "keywords": ["وردة", "يا ورد", "فواحة", "عطر", "perfume", "rose"], "phrases": ["انت وردة"]},
    {"id": "car_travel_iraq", "emojis": ["🚗", "⛽", "🛣️", "🧳"], "keywords": ["كراج", "طالع", "سفره", "طريق خارجي", "بنزين", "highway", "roadtrip"], "phrases": ["طالع هسه"]},
    {"id": "phone_battery", "emojis": ["📱", "🔌", "🔋"], "keywords": ["ايفون", "سامسونج", "هونر", "اندرويد", "تحديث", "نسخة", "iphone", "samsung", "honor", "update"], "phrases": []},
    {"id": "camera_video_call", "emojis": ["📹", "🎙️", "📡"], "keywords": ["لايف", "بث", "ستريم", "بودكاست", "مايك", "live", "stream", "podcast", "mic"], "phrases": []},
    {"id": "coffee_study", "emojis": ["☕", "📚", "💻"], "keywords": ["سهران", "اسهر", "مراجعة", "تلخيص", "finals", "late night"], "phrases": ["سهران ادرس"]},
    {"id": "sick_cold", "emojis": ["🤧", "🧣", "🍵"], "keywords": ["منشول", "نشلة", "كحة", "بلاعيم", "flu", "cough", "sore throat"], "phrases": ["عندي نشلة"]},
    {"id": "smile_wink", "emojis": ["😉", "😌", "😏"], "keywords": ["غمزة", "ذكي", "مرتب", "على كيفك", "wink", "relaxed", "confident"], "phrases": []},
    {"id": "hand_heart", "emojis": ["🫶", "❤️", "🙏"], "keywords": ["دعم", "سند", "امتنان", "مقدر", "تقدير", "support", "grateful", "appreciate"], "phrases": ["كل الدعم", "مقدر لك"]},
    {"id": "prayer_mosque", "emojis": ["🕌", "🤲", "🤍"], "keywords": ["صلاة", "الصلاة", "فجر", "ظهر", "عصر", "مغرب", "عشاء", "وضوء", "اذان", "prayer", "pray"], "phrases": ["الله يتقبل"]},
    {"id": "baby_bottle", "emojis": ["🍼", "🧸", "👶"], "keywords": ["رضيع", "دبدوب", "العاب اطفال", "لعبة طفل", "teddy", "infant"], "phrases": []},
    {"id": "money_rich", "emojis": ["🤑", "💎", "💵"], "keywords": ["غني", "ثروة", "مليون", "صفقة", "ربح", "million", "wealth", "rich"], "phrases": []},
    {"id": "clock_hourglass", "emojis": ["⏳", "⌛", "⏰"], "keywords": ["انتظار", "انتظر", "استنى", "طول", "تأخر", "صبر", "wait", "waiting", "patience"], "phrases": ["انتظر شوية", "لحظة بس"]},
    {"id": "question_help", "emojis": ["❓", "🤔", "🙋"], "keywords": ["سؤال", "استفسار", "توضيح", "ممكن سؤال", "question", "ask", "doubt"], "phrases": ["عندي سؤال", "ممكن سؤال"]},
    {"id": "warning_no_entry", "emojis": ["⛔", "🚫", "🛑"], "keywords": ["قف", "ممنوع", "خطر", "توقف", "حظر", "blocked", "ban", "stop"], "phrases": []},
    {"id": "earth_world", "emojis": ["🌍", "🌎", "🌏", "🌐"], "keywords": ["عالم", "العالم", "دولي", "كرة ارضية", "خريطة", "ترجمة", "world", "earth", "global", "translate"], "phrases": []},
    {"id": "star_eyes", "emojis": ["🤩", "✨", "🔥"], "keywords": ["مبهر", "مندهش", "روعة", "يجنن", "مو معقول", "stunning", "excited", "starstruck"], "phrases": ["شي مو معقول"]},
    {"id": "sad_rain", "emojis": ["😔", "🌧️", "💔"], "keywords": ["وحدي", "وحيد", "كئيب", "ضجر", "تعب نفسي", "lonely", "alone", "blue"], "phrases": ["كلش وحدي"]},
]


def add_pair(store: dict[str, dict[str, list]], ctx: str, nxt: str, count: int, is_phrase: bool) -> None:
    ctx_clean = ctx.strip()
    nxt_clean = nxt.strip()
    if not ctx_clean or not nxt_clean or ctx_clean == nxt_clean:
        return
    bucket = store.setdefault(ctx_clean, {})
    prev = bucket.get(nxt_clean)
    if prev is None or count > prev[0]:
        bucket[nxt_clean] = [count, is_phrase]


def build_ar_corpus() -> dict[str, list[dict]]:
    raw: dict[str, dict[str, list]] = {}

    # 1. Seed handcrafted contextual & phrase continuations
    for ctx, items in SEED_AR_CONTEXT.items():
        for nxt, cnt, is_phrase in items:
            add_pair(raw, ctx, nxt, cnt, is_phrase)

    # 2. Grammatical pronoun/subject frames (broad coverage across Iraqi & MSA)
    for v in VERB_1P:
        add_pair(raw, "انا", v, 85, False)
        add_pair(raw, "اني", v, 85, False)
        add_pair(raw, "أنا", v, 80, False)
        add_pair(raw, "آني", v, 75, False)
        add_pair(raw, "هسه", v, 65, False)
        add_pair(raw, "لازم", v, 70, False)
        add_pair(raw, "اريد", v, 65, False)
        add_pair(raw, "اريد هسه", v, 60, False)
        add_pair(raw, "ما", v, 60, False)
        add_pair(raw, "اني هسه", v, 75, False)
        add_pair(raw, "انا اليوم", v, 70, False)
    for v in VERB_2PM:
        add_pair(raw, "انت", v, 80, False)
        add_pair(raw, "أنت", v, 75, False)
        add_pair(raw, "تريد", v, 55, False)
        add_pair(raw, "ممكن", v, 65, False)
        add_pair(raw, "شنو", v, 55, False)
    for v in VERB_2PF:
        add_pair(raw, "انتي", v, 85, False)
        add_pair(raw, "أنتي", v, 80, False)

    # 3. Time, degree, place, adjective, food, tech, and social collocations
    for t in TIME_MODS:
        add_pair(raw, "اشوفك", t, 90, " " in t)
        add_pair(raw, "نلتقي", t, 90, " " in t)
        add_pair(raw, "اروح", t, 75, " " in t)
        add_pair(raw, "اجي", t, 75, " " in t)
        add_pair(raw, "اخلص", t, 70, " " in t)
        add_pair(raw, "نتواصل", t, 75, " " in t)
        add_pair(raw, "اتصل بيك", t, 80, " " in t)
    for d in DEGREE_MODS:
        for adj in ADJECTIVES_POS[:8]:
            add_pair(raw, f"{d}", adj, 65, False)
            add_pair(raw, f"{adj}", d, 50, False)
        add_pair(raw, "تعبان", d, 75, False)
        add_pair(raw, "فرحان", d, 75, False)
        add_pair(raw, "مشتاقلك", d, 80, False)
        add_pair(raw, "زعلان", d, 70, False)
        add_pair(raw, "بردان", d, 75, False)
        add_pair(raw, "جوعان", d, 75, False)
    for p in PLACES:
        add_pair(raw, "في", p, 65, False)
        add_pair(raw, "من", p, 60, False)
        add_pair(raw, "رايح الى", p, 70, False)
        add_pair(raw, "وصلت", p, 70, False)
        add_pair(raw, "رجعت من", p, 75, False)
    for a in ADJECTIVES_POS:
        add_pair(raw, "شي", a, 75, False)
        add_pair(raw, "شغل", a, 70, False)
        add_pair(raw, "فيديو", a, 65, False)
        add_pair(raw, "تصميم", a, 65, False)
        add_pair(raw, "يوم", a, 65, False)
        add_pair(raw, "مكان", a, 60, False)
        add_pair(raw, "الجو", a, 65, False)
        add_pair(raw, "خبر", a, 65, False)
    for a in ADJECTIVES_NEG:
        add_pair(raw, "الوضع", a, 60, False)
        add_pair(raw, "الطريق", a, 65, False)
        add_pair(raw, "الامتحان", a, 65, False)
        add_pair(raw, "الشغل", a, 60, False)
    for food in FOODS:
        add_pair(raw, "اريد", food, 60, False)
        add_pair(raw, "ناكل", food, 80, False)
        add_pair(raw, "نطلب", food, 85, False)
        add_pair(raw, "اكلت", food, 70, False)
        add_pair(raw, "اشرب", food, 55, False)
    for tw in TECH_WORDS:
        add_pair(raw, "افتح", tw, 65, False)
        add_pair(raw, "ارسلت", tw, 70, False)
        add_pair(raw, "شفت", tw, 65, False)
        add_pair(raw, "حدث", tw, 60, False)
        add_pair(raw, "صلح", tw, 55, False)
    for sw in SOCIAL_WORDS:
        add_pair(raw, "شكرا", sw, 75, False)
        add_pair(raw, "تسلم", sw, 75, False)
        add_pair(raw, "شلونك", sw, 75, False)
        add_pair(raw, "هلا", sw, 70, False)
        add_pair(raw, "مبروك", sw, 75, False)
        add_pair(raw, "اسف", sw, 65, False)
        add_pair(raw, "بالتوفيق", sw, 70, False)
        add_pair(raw, "صباح الخير", sw, 80, False)
        add_pair(raw, "مساء الخير", sw, 80, False)
        add_pair(raw, "الله يسلمك", sw, 75, False)

    # Extra rich everyday frames: plans, questions, compliments, family, health, shopping
    QUESTION_WORDS = ["شنو", "ليش", "وين", "يمته", "شلون", "منو", "شقد", "شكد"]
    FAMILY_WORDS = ["الوالد", "الوالدة", "ابوي", "امي", "اخوي", "اختي", "الاهل", "العائلة", "البيت"]
    COMPLIMENTS = ["ماشاءالله", "رائع", "فنان", "مبدع", "ذوقك حلو", "تستاهل كل خير", "عاشت ايدك", "كلك ذوق", "مرتب كلش"]
    APOLOGY_PHRASES = ["على التأخير", "والله ما قصدت", "ما شفت الرسالة", "اني غلطان", "سامحني", "حقك علي"]
    STUDY_SUBJECTS = ["البرمجة", "الرياضيات", "الانجليزي", "المشروع", "البحث", "التقرير", "المحاضرة", "المادة", "الامتحان"]
    HEALTH_STATES = ["تعبان", "مريض", "منشول", "راسي يوجعني", "ظهري يوجعني", "نعسان", "دايخ", "مرتاح", "احسن"]

    for q in QUESTION_WORDS:
        add_pair(raw, f"كلي {q}", "صار", 65, False)
        add_pair(raw, f"اكلك {q}", "الوضع", 60, False)
    for fam in FAMILY_WORDS:
        add_pair(raw, "شلون", fam, 70, False)
        add_pair(raw, "سلم على", fam, 85, False)
        add_pair(raw, "مع", fam, 70, False)
        add_pair(raw, "عند", fam, 65, False)
        add_pair(raw, "رايح ل", fam, 60, False)
    for comp in COMPLIMENTS:
        add_pair(raw, "والله", comp, 65, " " in comp)
        add_pair(raw, "شغلك", comp, 80, " " in comp)
        add_pair(raw, "تصميمك", comp, 85, " " in comp)
        add_pair(raw, "كلامك", comp, 75, " " in comp)
    for ap in APOLOGY_PHRASES:
        add_pair(raw, "اعتذر", ap, 85, " " in ap)
        add_pair(raw, "المعذرة", ap, 80, " " in ap)
        add_pair(raw, "سامحني", ap, 75, " " in ap)
    for subj in STUDY_SUBJECTS:
        add_pair(raw, "ادرس", subj, 80, False)
        add_pair(raw, "عندي امتحان", subj, 85, False)
        add_pair(raw, "خلصت", subj, 75, False)
        add_pair(raw, "اكتب", subj, 70, False)
        add_pair(raw, "اقرا", subj, 70, False)
    for hs in HEALTH_STATES:
        add_pair(raw, "اني شوية", hs, 75, " " in hs)
        add_pair(raw, "حاس نفسي", hs, 80, " " in hs)
        add_pair(raw, "اليوم", hs, 65, " " in hs)
    for p in PLACES:
        add_pair(raw, "نلتقي في", p, 80, False)
        add_pair(raw, "طالع على", p, 75, False)
        add_pair(raw, "موجود في", p, 80, False)
        add_pair(raw, "جاي من", p, 75, False)
    for food in FOODS:
        add_pair(raw, "مسوي", food, 65, False)
        add_pair(raw, "اشتهيت", food, 80, False)
        add_pair(raw, "عشانا", food, 75, False)
        add_pair(raw, "غدانا", food, 75, False)
    for tw in TECH_WORDS:
        add_pair(raw, "ارسلت لك", tw, 85, False)
        add_pair(raw, "شفت", tw, 70, False)
        add_pair(raw, "مشكلة في", tw, 80, False)
        add_pair(raw, "تحديث", tw, 75, False)
        add_pair(raw, "حمل", tw, 70, False)
    for v in VERB_1P[:16]:
        add_pair(raw, "اني هم", v, 70, False)
        add_pair(raw, "انا بعد", v, 65, False)
        add_pair(raw, "هسه راح", v, 80, False)
        add_pair(raw, "باجر راح", v, 75, False)
        add_pair(raw, "ما اكدر", v, 75, False)
        add_pair(raw, "ما لحكت", v, 70, False)
        add_pair(raw, "خليني", v, 75, False)
        add_pair(raw, "احاول", v, 65, False)
    for v in VERB_2PM[:14]:
        add_pair(raw, "اكدر", v, 50, False)
        add_pair(raw, "تقدر", v, 70, False)
        add_pair(raw, "لازم", v, 65, False)
        add_pair(raw, "ليش ما", v, 80, False)
        add_pair(raw, "يمته راح", v, 80, False)
        add_pair(raw, "اذا تقدر", v, 85, False)
    # 2-word useful phrase triggers across greetings/daily life
    for phrase, replies in [
        ("الله يعطيك", [("العافية", 190, False), ("الف عافية", 160, True), ("الصحة", 140, False)]),
        ("في امان", [("الله", 210, False), ("الله حبيبي", 150, True)]),
        ("على كل", [("حال", 200, False), ("شي", 150, False)]),
        ("بكل صراحة", [("عجبني كلش", 160, True), ("ما عجبني", 140, True), ("رايي", 130, False)]),
        ("من زمان", [("ما شفتك", 180, True), ("عنك", 150, False), ("والله", 140, False)]),
        ("يعني هسه", [("شنو نسوي", 165, True), ("نطلع", 155, False), ("خلصنا", 145, False)]),
        ("خليها على", [("الله", 195, False), ("باجر", 160, False), ("غير يوم", 145, True)]),
        ("رايح انام", [("تصبح على خير", 190, True), ("باي", 145, False)]),
        ("عندي شغلة", [("مهمة", 170, False), ("ضرورية", 165, False), ("بسيطة", 150, False)]),
        ("الموضوع كلش", [("مهم", 180, False), ("بسيط", 165, False), ("حلو", 150, False)]),
        ("ارسل لي", [("الرابط", 175, False), ("الموقع", 170, False), ("الصورة", 165, False), ("رقمك", 160, False)]),
        ("ما صار", [("وقت", 180, False), ("شي", 170, False), ("نصيب", 150, False)]),
        ("لا تشيل", [("هم", 205, False), ("بال", 150, False)]),
        ("كل عام", [("وانت بخير", 210, True), ("وانتم بخير", 185, True)]),
        ("عيد ميلاد", [("سعيد", 215, False), ("مبارك", 175, False)]),
        ("ما اعرف", [("والله", 175, False), ("ليش", 165, False), ("شلون", 160, False), ("وين", 150, False)]),
        ("لا تنسى", [("تتصل", 165, False), ("تجيب", 155, False), ("الموعد", 150, False)]),
        ("اكو احد", [("موجود", 180, False), ("يعرف", 165, False), ("يقدر يساعدني", 150, True)]),
        ("بالنسبة الي", [("عادي", 175, False), ("تمام", 170, False), ("ما عندي مشكلة", 165, True)]),
        ("حسب ما", [("اعرف", 185, False), ("شفت", 175, False), ("سمعت", 165, False)]),
    ]:
        for nxt, cnt, is_p in replies:
            add_pair(raw, phrase, nxt, cnt, is_p)

    # 4. Extract natural bigrams & trigrams from existing dialect_lexicon/phrases.json
    if os.path.exists(PHRASES_PATH):
        with open(PHRASES_PATH, "r", encoding="utf-8") as f:
            pdata = json.load(f)
        for entry in pdata.get("phrases", []):
            forms = entry.get("forms", {})
            for text in forms.values():
                if not isinstance(text, str):
                    continue
                toks = [t.strip("،.؟!:;\"'()") for t in text.split() if t.strip("،.؟!:;\"'()")]
                for i in range(len(toks) - 1):
                    add_pair(raw, toks[i], toks[i + 1], 70, False)
                    if i + 2 < len(toks):
                        add_pair(raw, f"{toks[i]} {toks[i + 1]}", toks[i + 2], 85, False)
                        add_pair(raw, toks[i], f"{toks[i + 1]} {toks[i + 2]}", 60, True)

    # Convert to sorted compact JSON structure
    out: dict[str, list[dict]] = {}
    total_edges = 0
    for ctx, targets in raw.items():
        sorted_targets = sorted(targets.items(), key=lambda kv: (-kv[1][0], kv[0]))[:18]
        out[ctx] = [
            {"t": tok, "c": val[0], "p": bool(val[1])}
            for tok, val in sorted_targets
        ]
        total_edges += len(out[ctx])

    return out, total_edges


def build_en_corpus() -> tuple[dict[str, list[dict]], int]:
    raw: dict[str, dict[str, list]] = {}
    for ctx, items in SEED_EN_CONTEXT.items():
        for nxt, cnt, is_phrase in items:
            add_pair(raw, ctx, nxt, cnt, is_phrase)

    en_verbs = ["work", "study", "sleep", "eat", "go home", "check it", "call you", "text you", "meet you", "try it", "fix it", "send it", "finish this"]
    for v in en_verbs:
        add_pair(raw, "want to", v, 85, " " in v)
        add_pair(raw, "need to", v, 85, " " in v)
        add_pair(raw, "going to", v, 85, " " in v)
        add_pair(raw, "will", v, 75, " " in v)
        add_pair(raw, "have to", v, 80, " " in v)
        add_pair(raw, "trying to", v, 75, " " in v)
        add_pair(raw, "i want to", v, 90, " " in v)
        add_pair(raw, "i need to", v, 90, " " in v)
    en_times = ["today", "tomorrow", "tonight", "later", "soon", "now", "this evening", "next week"]
    for t in en_times:
        add_pair(raw, "meet", t, 80, " " in t)
        add_pair(raw, "start", t, 75, " " in t)
        add_pair(raw, "finish", t, 75, " " in t)
        add_pair(raw, "call you", t, 85, " " in t)
        add_pair(raw, "text you", t, 80, " " in t)
        add_pair(raw, "see you", t, 90, " " in t)
    en_adjs = ["good", "great", "awesome", "amazing", "nice", "perfect", "cool", "funny", "helpful", "important", "easy", "hard", "busy"]
    for a in en_adjs:
        add_pair(raw, "so", a, 75, False)
        add_pair(raw, "very", a, 75, False)
        add_pair(raw, "really", a, 80, False)
        add_pair(raw, "pretty", a, 70, False)
        add_pair(raw, "that is", a, 75, False)
        add_pair(raw, "looks", a, 70, False)
        add_pair(raw, "feels", a, 65, False)
    en_places = ["home", "work", "school", "university", "the gym", "the store", "the cafe", "the mall"]
    for p in en_places:
        add_pair(raw, "going to", p, 80, " " in p)
        add_pair(raw, "at", p, 70, " " in p)
        add_pair(raw, "left", p, 65, " " in p)
        add_pair(raw, "reached", p, 70, " " in p)
    en_social = ["bro", "friend", "buddy", "mate", "man", "guys", "team", "everyone"]
    for s in en_social:
        add_pair(raw, "thanks", s, 75, False)
        add_pair(raw, "hey", s, 75, False)
        add_pair(raw, "hello", s, 70, False)
        add_pair(raw, "good morning", s, 70, False)
        add_pair(raw, "sorry", s, 65, False)

    out: dict[str, list[dict]] = {}
    total_edges = 0
    for ctx, targets in raw.items():
        sorted_targets = sorted(targets.items(), key=lambda kv: (-kv[1][0], kv[0]))[:10]
        out[ctx] = [
            {"t": tok, "c": val[0], "p": bool(val[1])}
            for tok, val in sorted_targets
        ]
        total_edges += len(out[ctx])

    return out, total_edges


def main() -> None:
    os.makedirs(OUT_DIR, exist_ok=True)
    ar_out, ar_edges = build_ar_corpus()
    en_out, en_edges = build_en_corpus()

    ar_path = os.path.join(OUT_DIR, "context_ngrams_ar.json")
    en_path = os.path.join(OUT_DIR, "context_ngrams_en.json")
    emoji_path = os.path.join(OUT_DIR, "emoji_concepts.json")

    with open(ar_path, "w", encoding="utf-8") as f:
        json.dump({"version": "3.0", "entries": ar_out}, f, ensure_ascii=False, separators=(",", ":"))
    with open(en_path, "w", encoding="utf-8") as f:
        json.dump({"version": "3.0", "entries": en_out}, f, ensure_ascii=False, separators=(",", ":"))
    with open(emoji_path, "w", encoding="utf-8") as f:
        json.dump({"version": "3.0", "concepts": EMOJI_CONCEPTS}, f, ensure_ascii=False, separators=(",", ":"))

    assert ar_edges >= 1500, f"Expected >= 1500 Arabic context edges, got {ar_edges}"
    assert en_edges >= 400, f"Expected >= 400 English context edges, got {en_edges}"
    assert len(EMOJI_CONCEPTS) >= 100, f"Expected >= 100 emoji concepts, got {len(EMOJI_CONCEPTS)}"

    print(f"Wrote {ar_path}: {len(ar_out)} contexts, {ar_edges} edges ({os.path.getsize(ar_path)/1024:.1f} KB)")
    print(f"Wrote {en_path}: {len(en_out)} contexts, {en_edges} edges ({os.path.getsize(en_path)/1024:.1f} KB)")
    print(f"Wrote {emoji_path}: {len(EMOJI_CONCEPTS)} concepts ({os.path.getsize(emoji_path)/1024:.1f} KB)")


if __name__ == "__main__":
    main()
