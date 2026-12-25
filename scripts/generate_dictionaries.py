#!/usr/bin/env python3
"""
Generate bundled frequency-ranked Arabic and English dictionaries for LahjaKey v2.1:
  - app/src/main/assets/dictionaries/ar_freq.tsv (~12,000 high-frequency words)
  - app/src/main/assets/dictionaries/en_freq.tsv (~6,000 high-frequency words)

Sources: OpenSubtitles 2018 frequency wordlists (hermitdave/FrequencyWords),
merged with curated Iraqi, Gulf, Levantine, Egyptian, North African, and MSA
everyday vocabulary plus single-word entries from dialect_lexicon/core_concepts.json.
"""
import json
import os
import re
import urllib.request
from collections import defaultdict

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(ROOT, "app", "src", "main", "assets", "dictionaries")
CORE_LEXICON_PATH = os.path.join(ROOT, "app", "src", "main", "assets", "dialect_lexicon", "core_concepts.json")

AR_URL = "https://raw.githubusercontent.com/hermitdave/FrequencyWords/master/content/2018/ar/ar_50k.txt"
EN_URL = "https://raw.githubusercontent.com/hermitdave/FrequencyWords/master/content/2018/en/en_50k.txt"

AR_TARGET = 12000
EN_TARGET = 6000

DIACRITICS_RE = re.compile(r"[\u064B-\u065F\u0670\u0640]")
PURE_AR_RE = re.compile(r"^[\u0621-\u063A\u0641-\u064A\u0671\u067E\u0686\u06AF\u06A4\u0698]+$")
PURE_EN_RE = re.compile(r"^[a-z]+$")

# Explicitly exclude noisy typos that must never pollute the base dictionary
EXCLUDED_AR_TYPOS = {
    "اويد", "شلوذك", "السلاو", "حبيبب", "اليومم", "شلوونك", "مرححبا",
    "اقزل", "افول", "اقوول", "انتتي", "شوفف",
}

# Curated Iraqi / Gulf / Levantine / MSA everyday words with strong base frequency floors
CURATED_AR_BOOST = [
    "اريد", "أريد", "تريد", "يريد", "نريد", "اريدك", "اريده", "اريدها",
    "شلونك", "شلونج", "شلونكم", "شلونه", "شلونها", "شلون", "شخبارك", "اخبارك",
    "حبيبي", "حبيبتي", "حبيب", "حبيباتي", "عزيزي", "عزيزتي", "عمري", "روحي", "كلبي", "قلبي",
    "هسه", "هسا", "هسة", "الآن", "هالحين", "الحين", "دلوقتي", "هلق", "توا", "دحين",
    "شنو", "شكو", "ماكو", "اكو", "أكو", "ليش", "وين", "يمته", "يمتى", "شقد", "شكد", "كم", "شلون", "منو", "شبيك", "شبيج", "شصاير",
    "تحفة", "فنية", "فني", "ابداع", "إبداع", "اسطوري", "خرافي", "فخم", "فخامة",
    "جيم", "تمرين", "نادي", "عضلات", "رياضة", "مطر", "برد", "بارد", "بزونة", "قطة", "كلب", "بيتزا", "بركر", "برغر", "شاورما", "فلافل",
    "انتي", "أنتي", "احنه", "إحنا", "آني", "اقول", "أقول", "نقول", "يقول", "تقول",
    "اليوم", "باجر", "باچر", "امس", "أمس", "البارحة", "البارحه", "غدا", "غداً", "بكرة", "بكرا", "بعدين", "قبل", "شوية", "شوي",
    "عادي", "تمام", "زين", "زينة", "خوش", "حلو", "حلوة", "جميل", "جميلة", "روعة", "ممتاز", "رائع", "فدوة", "فديتك",
    "شكرا", "شكراً", "مشكور", "مشكورة", "يسلمك", "تسلم", "تسلمين", "يعطيك", "العافية", "الله", "والله", "انشاءالله", "إن", "شاء", "الحمد", "لله",
    "السلام", "عليك", "عليكم", "ورحمة", "وبركاته", "وعليكم", "مرحبا", "مرحباً", "اهلا", "أهلاً", "هلا", "هلو", "صباح", "الخير", "النور", "مساء",
    "خطية", "مسكين", "مو", "مش", "ما", "لا", "نعم", "اي", "أي", "ايوه", "أكيد", "اكيد", "طبعا", "طبعاً", "فعلا", "فعلاً",
    "هواية", "هوايه", "كلش", "صدك", "صدگ", "حيل", "كثير", "واجد", "وايد", "مرة", "جدا", "جداً",
    "هيج", "هيك", "كذا", "جذي", "چذي", "هكذا", "يعني", "علمود", "لأن", "لان", "حتى", "بس", "لكن", "لو", "او", "أو", "اذا", "إذا",
    "اني", "أني", "انا", "أنا", "انت", "أنت", "انتي", "إنتي", "احنا", "إحنا", "نحن", "هم", "هما", "هو", "هي",
    "شسوي", "اسوي", "أسوي", "تسوي", "يسوي", "نسوي", "اروح", "أروح", "تروح", "يروح", "نروح",
    "اجي", "أجي", "تجي", "يجي", "نجي", "جاي", "جاية", "راح", "رايح", "رايحة",
    "اكول", "أكول", "اكل", "أكل", "تكل", "يكول", "أقول", "اقول", "تقول", "يقول", "كال", "قال", "گال",
    "عندي", "عندك", "عندج", "عنده", "عندها", "عندنا", "عندهم", "ممكن", "لازم", "احسن", "أحسن", "افضل", "أفضل",
    "ماشي", "حاضر", "طيب", "تفضل", "تفضلي", "تعال", "تعالي", "كعد", "كعدي", "امشي", "يلا", "يالله", "يلة",
    "خوي", "أخوي", "اخوي", "اختي", "أختي", "صديقي", "صاحبي", "ضلع", "ضلعي", "وردة", "غالي", "عيني", "فرحان", "زعلان", "تعبان", "مريض",
    "بغداد", "الموصل", "العراق", "البصرة", "أربيل", "كربلاء", "النجف", "عراق", "عراقي", "سعودي", "مصري", "سوري", "لبناني", "أردني", "فلسطيني", "كويتي", "إماراتي", "قطري", "يمني", "سوداني", "مغربي", "جزائري",
    "رسالة", "موبايل", "تلفون", "هاتف", "شغل", "دوام", "جامعة", "كلية", "امتحان", "دراسة", "بيت", "شارع", "سيارة", "طريق", "سفر", "وقت", "ساعة", "دقيقة", "لحظة",
    "صباحو", "تصبح", "تصح", "مسائكم", "الله", "يبارك", "فيك", "بالتوفيق", "مبروك", "الف", "ألف", "سلامة", "مع", "السلامة", "باي", "احبك", "أحبك", "احبتج", "اشتقتلك", "مشتاقلك", "وحشتني",
    "صحيح", "صح", "غلط", "خطأ", "عيب", "حرام", "حلال", "عجيب", "غريب", "كبير", "صغير", "جديد", "قديم", "سريع", "بطيء", "قريب", "بعيد", "فوق", "تحت", "يمين", "يسار",
    "مي", "ماء", "شاي", "جاي", "قهوة", "اكل", "خبز", "تمن", "مطعم", "فلوس", "دينار", "دولار", "سوق", "محل", "غالي", "رخيص",
    "فهمت", "مافهمت", "اعرف", "أعرف", "ماعرف", "ادري", "أدري", "مادري", "اشوف", "أشوف", "شوف", "اسمع", "أسمع", "اسف", "آسف", "عذرا", "سامحني", "ولا", "يهمك", "تدلل", "دلل", "عيوني", "تامر", "ابشر",
    "كيبورد", "لهجة", "تطبيق", "برنامج", "مشكلة", "حل", "سريع", "سؤال", "جواب", "موضوع", "كلام", "حجي", "حكي", "فكرة", "صورة", "فيديو", "صوت", "رقم", "اسم", "عنوان", "رابط", "إيميل", "بريد",
    "سلام", "رحمة", "بركة", "عمر", "حياة", "دنيا", "ناس", "عالم", "مكان", "شخص", "رجل", "بنت", "ولد", "طفل", "اهل", "أهل", "عائلة", "أب", "أم", "ابوي", "امي", "أمي", "جدو", "بيبي",
    "نوم", "نايم", "كاعد", "صاحي", "جوعان", "عطشان", "بردان", "حران", "خايف", "مستعجل", "متأخر", "جاهز", "موجود", "مشغول", "فاضي", "مرتاح", "ضايج", "مضوجني",
    "شوكت", "شوقت", "البارحة", "الاسبوع", "الأسبوع", "الشهر", "السنة", "الدنيا", "الليل", "الصبح", "الظهر", "العصر", "المغرب", "العشاء", "رمضان", "عيد",
    "كافي", "خلص", "يخلص", "بسرعة", "على", "كيفك", "راحتك", "خير", "شر", "مهم", "ضروري", "بسيط", "صعب", "سهل", "طويل", "قصير", "ثقيل", "خفيف",
    "يد", "رجل", "راس", "رأس", "عين", "وجه", "لسان", "شعر", "ظهر", "بطن", "صدر", "صوت", "نفس", "بال", "خاطر",
    "هسه", "منور", "يسعد", "مساك", "صباحك", "اوقاتك", "تعبك", "عافيتك", "كلامك", "رايك", "رأيك", "حياتك", "نورت", "شرفت", "اهلين", "أهلين", "يخليك", "يحفظك", "الله",
    "عاشت", "ايدك", "أيدك", "ماقصرت", "تستاهل", "فد", "هالشي", "هاي", "هذا", "هذه", "هذول", "هذولة", "ذيج", "ذاك", "تلك", "اللي", "الذي", "التي", "الي",
]

CURATED_EN_BOOST = [
    "i", "you", "the", "to", "and", "a", "of", "in", "is", "it", "that", "for", "on", "with", "this", "are",
    "hello", "hi", "hey", "thanks", "thank", "please", "sorry", "okay", "ok", "yes", "no", "good", "morning",
    "evening", "night", "today", "tomorrow", "yesterday", "later", "now", "soon", "always", "never", "maybe",
    "love", "miss", "friend", "family", "brother", "sister", "mother", "father", "happy", "sad", "tired", "busy",
    "iraq", "mosul", "baghdad", "arabic", "english", "keyboard", "lahjakey", "dialect", "translate", "message",
    "email", "phone", "work", "home", "school", "university", "study", "computer", "science", "project", "app",
    "great", "nice", "awesome", "perfect", "beautiful", "really", "very", "much", "want", "need", "know", "think",
    "going", "coming", "doing", "making", "looking", "feeling", "welcome", "congratulations", "care", "safe",
]


def fetch_lines(url: str) -> list[str]:
    req = urllib.request.Request(url, headers={"User-Agent": "LahjaKey-DictGen/2.1"})
    with urllib.request.urlopen(req, timeout=30) as resp:
        return resp.read().decode("utf-8", errors="ignore").splitlines()


def load_core_lexicon_ar_words() -> set[str]:
    words: set[str] = set()
    if not os.path.exists(CORE_LEXICON_PATH):
        return words
    with open(CORE_LEXICON_PATH, "r", encoding="utf-8") as f:
        data = json.load(f)
    for entry in data.get("concepts", []):
        forms = entry.get("forms", {})
        for val in forms.values():
            if not isinstance(val, str):
                continue
            for tok in val.split():
                clean = DIACRITICS_RE.sub("", tok.strip())
                if 2 <= len(clean) <= 20 and PURE_AR_RE.match(clean):
                    words.add(clean)
    return words


def build_arabic_dict() -> list[tuple[str, int]]:
    lines = fetch_lines(AR_URL)
    freq: dict[str, int] = defaultdict(int)
    max_raw = 0

    for line in lines:
        parts = line.strip().split()
        if len(parts) != 2:
            continue
        raw_word, raw_count = parts
        if not raw_count.isdigit():
            continue
        count = int(raw_count)
        clean = DIACRITICS_RE.sub("", raw_word)
        if not (2 <= len(clean) <= 20):
            continue
        if not PURE_AR_RE.match(clean):
            continue
        if clean in EXCLUDED_AR_TYPOS:
            continue
        if count > max_raw:
            max_raw = count
        if count > freq[clean]:
            freq[clean] = count

    # Ensure curated everyday words have strong ranks so typo correction hits them cleanly
    floor_high = max(250_000, int(max_raw * 0.08))
    for idx, w in enumerate(CURATED_AR_BOOST):
        clean = DIACRITICS_RE.sub("", w.strip())
        if clean in EXCLUDED_AR_TYPOS or not PURE_AR_RE.match(clean):
            continue
        boost_val = max(40_000, floor_high - idx * 350)
        if freq[clean] < boost_val:
            freq[clean] = boost_val

    # Ensure dialect_lexicon single-word vocabulary is included with solid frequency
    for w in load_core_lexicon_ar_words():
        if w in EXCLUDED_AR_TYPOS:
            continue
        if freq[w] < 25_000:
            freq[w] = 25_000

    # Keep curated words guaranteed + top frequent words up to AR_TARGET
    sorted_items = sorted(freq.items(), key=lambda kv: (-kv[1], kv[0]))
    selected = sorted_items[:AR_TARGET]
    selected_set = {w for w, _ in selected}
    for w in CURATED_AR_BOOST:
        clean = DIACRITICS_RE.sub("", w.strip())
        if clean not in selected_set and clean not in EXCLUDED_AR_TYPOS and PURE_AR_RE.match(clean):
            selected.append((clean, freq[clean]))
            selected_set.add(clean)
    return selected


def build_english_dict() -> list[tuple[str, int]]:
    lines = fetch_lines(EN_URL)
    freq: dict[str, int] = defaultdict(int)
    max_raw = 0

    for line in lines:
        parts = line.strip().split()
        if len(parts) != 2:
            continue
        raw_word, raw_count = parts
        if not raw_count.isdigit():
            continue
        w = raw_word.lower()
        if w not in ("i", "a") and not (2 <= len(w) <= 20):
            continue
        if not PURE_EN_RE.match(w):
            continue
        count = int(raw_count)
        if count > max_raw:
            max_raw = count
        if count > freq[w]:
            freq[w] = count

    floor_high = max(200_000, int(max_raw * 0.02))
    for idx, w in enumerate(CURATED_EN_BOOST):
        boost_val = max(50_000, floor_high - idx * 500)
        if freq[w] < boost_val:
            freq[w] = boost_val

    sorted_items = sorted(freq.items(), key=lambda kv: (-kv[1], kv[0]))
    return sorted_items[:EN_TARGET]


def write_tsv(path: str, items: list[tuple[str, int]]) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        for word, count in items:
            f.write(f"{word}\t{count}\n")


def main() -> None:
    ar_items = build_arabic_dict()
    en_items = build_english_dict()

    ar_path = os.path.join(OUT_DIR, "ar_freq.tsv")
    en_path = os.path.join(OUT_DIR, "en_freq.tsv")
    write_tsv(ar_path, ar_items)
    write_tsv(en_path, en_items)

    ar_words = {w for w, _ in ar_items}
    en_words = {w for w, _ in en_items}

    assert len(ar_items) >= 8000, f"Expected >= 8000 Arabic words, got {len(ar_items)}"
    assert len(en_items) >= 5000, f"Expected >= 5000 English words, got {len(en_items)}"
    for required in ("اريد", "أريد", "شلونك", "حبيبي", "هسه", "شنو", "اكو", "ماكو", "اليوم", "باجر", "عادي", "تمام", "شكرا", "والله", "السلام", "عليك", "خوش", "زين"):
        assert required in ar_words, f"Missing required Arabic word: {required}"
    for excluded in EXCLUDED_AR_TYPOS:
        assert excluded not in ar_words, f"Unexpected typo leaked into Arabic dict: {excluded}"
    for required in ("the", "hello", "thanks", "tomorrow", "message", "arabic"):
        assert required in en_words, f"Missing required English word: {required}"

    print(f"Wrote {ar_path}: {len(ar_items)} words ({os.path.getsize(ar_path)/1024:.1f} KB)")
    print(f"Wrote {en_path}: {len(en_items)} words ({os.path.getsize(en_path)/1024:.1f} KB)")


if __name__ == "__main__":
    main()
