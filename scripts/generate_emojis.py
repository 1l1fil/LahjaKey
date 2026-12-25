#!/usr/bin/env python3
"""
Generate app/src/main/assets/emojis_full.json from the official Unicode 16.0
emoji-test.txt dataset, keeping ALL fully-qualified emojis across the 9 official
user-facing groups, grouping Fitzpatrick skin-tone variants under each parent
base emoji, and attaching Arabic search aliases alongside English Unicode names.
"""
import json
import os
import re
import urllib.request
from collections import OrderedDict

UNICODE_URL = "https://unicode.org/Public/emoji/16.0/emoji-test.txt"
OUT_PATH = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    "app", "src", "main", "assets", "emojis_full.json"
)

SKIN_TONES = ("1F3FB", "1F3FC", "1F3FD", "1F3FE", "1F3FF")
SKIN_TONE_SET = set(SKIN_TONES)

CATEGORY_META = OrderedDict([
    ("Smileys & Emotion", ("smileys", "😀", "الوجوه والمشاعر", "Smileys & Emotion")),
    ("People & Body", ("people", "👋", "الأشخاص والجسم", "People & Body")),
    ("Animals & Nature", ("nature", "🌿", "الحيوانات والطبيعة", "Animals & Nature")),
    ("Food & Drink", ("food", "☕", "الطعام والشراب", "Food & Drink")),
    ("Travel & Places", ("travel", "✈️", "السفر والأماكن", "Travel & Places")),
    ("Activities", ("activities", "⚽", "الأنشطة والرياضة", "Activities")),
    ("Objects", ("objects", "📱", "الأدوات والأشياء", "Objects")),
    ("Symbols", ("symbols", "❤️", "الرموز والأشكال", "Symbols")),
    ("Flags", ("flags", "🇮🇶", "الأعلام", "Flags")),
])

# Rich Arabic search keyword map keyed by lowercase English token/phrase
ARABIC_ALIASES = {
    # Smileys & emotions
    "grinning": "ضحك ابتسامة فرح سعيد",
    "smile": "ابتسامة سعيد فرح",
    "smiling": "ابتسامة سعيد فرح",
    "joy": "ضحك فرح دموع ههه",
    "rofl": "ضحك ههه ميت ضحك",
    "rolling on the floor": "ضحك ههه",
    "laugh": "ضحك ههه",
    "wink": "غمزة",
    "blush": "خجل",
    "heart": "قلب حب عشق",
    "hearts": "قلوب حب",
    "kiss": "بوسة قبلة",
    "love": "حب عشق قلب",
    "angry": "غضب معصب زعلان",
    "rage": "غضب شديد معصب",
    "sad": "حزن حزين زعلان",
    "cry": "بكا بكاء دموع حزين",
    "crying": "بكا بكاء دموع حزين",
    "sob": "بكاء شديد دموع",
    "tear": "دمعة دموع",
    "sleep": "نوم نعسان نايم",
    "sleeping": "نوم نايم",
    "tired": "تعبان مرهق",
    "sick": "مريض تعبان",
    "thermometer": "مريض حرارة",
    "vomit": "استفراغ قرف",
    "sunglasses": "نظارة كول",
    "cool": "كول رائع",
    "nerd": "ذكي دراسة",
    "party": "حفلة احتفال مبروك عيد",
    "thinking": "تفكير يفكر",
    "confused": "محتار حيرة",
    "worried": "قلق خايف",
    "fear": "خوف خايف",
    "scream": "صرخة خوف صدمة",
    "shock": "صدمة",
    "exploding head": "صدمة انفجار عقل",
    "shush": "صمت اسكت",
    "pleading": "رجاء لطف",
    "hug": "حضن عناق",
    "hugging": "حضن عناق",
    "clown": "مهرج",
    "poop": "براز قرف",
    "ghost": "شبح",
    "skull": "جمجمة موت",
    "devil": "شيطان",
    "alien": "فضائي",
    "robot": "روبوت ذكاء",
    "fire": "نار حريق رائع",
    "hundred": "مئة 100 ممتاز",
    "sparkles": "لمعان بريق نجوم",
    "broken heart": "قلب مكسور حزن",
    "star": "نجمة",
    "eyes": "عيون عين",
    "eye": "عين",
    "tongue": "لسان",
    "lips": "شفاه بوسة",
    "salute": "تحية احترام",
    "saluting": "تحية احترام",
    "clap": "تصفيق برافو",
    "clapping": "تصفيق برافو",
    "thumbs up": "تمام ممتاز موافق لايك",
    "thumbs down": "سيء رفض لا",
    "folded hands": "شكرا دعاء رجاء",
    "palms up": "دعاء",
    "handshake": "مصافحة اتفاق",
    "wave": "سلام مرحبا باي",
    "waving": "سلام مرحبا",
    "muscle": "قوة عضلة جيم",
    "flexed biceps": "قوة عضلة",
    "ok hand": "تمام اوك ممتاز",
    "victory": "نصر سلام",
    "crown": "تاج ملك",
    "ring": "خاتم زواج",
    "baby": "طفل بيبي",
    "family": "عائلة أسرة",
    "bride": "عروس",
    "doctor": "طبيب دكتور",
    "police": "شرطة",
    "teacher": "معلم أستاذ",
    "student": "طالب جامعة",
    "pray": "دعاء صلاة شكرا",
    "pointing": "اشارة اصبع",
    "middle finger": "اصبع شتيمة",
    "brain": "عقل دماغ",
    "ear": "اذن سمع",
    "nose": "أنف",
    "mouth": "فم",
    "leg": "رجل ساق",
    "foot": "قدم",
    "bone": "عظم",
    # Animals & Nature
    "rose": "وردة ورد",
    "flower": "زهرة وردة",
    "blossom": "زهرة وردة",
    "tulip": "توليب ورد",
    "sunflower": "دوار الشمس",
    "tree": "شجرة",
    "palm": "نخلة",
    "cactus": "صبار",
    "leaf": "ورقة نبات",
    "sun": "شمس حار صباح",
    "moon": "قمر ليل هلال",
    "cloud": "غيم سحاب",
    "rain": "مطر",
    "snow": "ثلج برد",
    "lightning": "برق كهرباء",
    "rainbow": "قوس قزح",
    "water": "ماء",
    "ocean": "بحر موجة",
    "cat": "قطة بسة بزونة بزون قط",
    "dog": "كلب جرو",
    "lion": "أسد",
    "tiger": "نمر",
    "horse": "حصان",
    "eagle": "نسر",
    "bird": "طير عصفور",
    "dove": "حمامة سلام",
    "fish": "سمك",
    "snake": "أفعى حية",
    "camel": "جمل",
    "bee": "نحلة",
    "butterfly": "فراشة",
    "monkey": "قرد",
    "bear": "دب",
    "wolf": "ذئب",
    "fox": "ثعلب",
    "rabbit": "أرنب",
    "sheep": "خروف",
    "cow": "بقرة",
    "chicken": "دجاجة",
    # Food & Drink
    "coffee": "قهوة أكل شرب كافي",
    "tea": "شاي جاي چاي",
    "bread": "خبز أكل جوعان",
    "pizza": "بيتزا أكل جوعان مطعم",
    "burger": "برغر بركر أكل جوعان",
    "hamburger": "برغر بركر أكل جوعان",
    "fries": "بطاطا فنجر",
    "shawarma": "شاورما أكل جوعان",
    "flatbread": "شاورما فلافل خبز",
    "falafel": "فلافل أكل جوعان",
    "meat": "لحم أكل",
    "rice": "رز تمن أكل",
    "salad": "سلطة أكل",
    "egg": "بيض أكل",
    "cheese": "جبن أكل",
    "cake": "كيك حلوى عيد ميلاد",
    "chocolate": "شوكولاتة حلوى كاكاو",
    "ice cream": "آيس كريم موطا",
    "cookie": "بسكوت",
    "apple": "تفاح فواكه",
    "banana": "موز فواكه",
    "orange": "برتقال فواكه",
    "grape": "عنب فواكه",
    "watermelon": "بطيخ رقي",
    "strawberry": "فراولة",
    "lemon": "ليمون",
    "date": "تمر",
    "honey": "عسل",
    "milk": "حليب",
    "juice": "عصير",
    "drink": "مشروب شرب",
    # Travel & Places
    "car": "سيارة طريق سفر سياره",
    "automobile": "سيارة سياره",
    "taxi": "تكسي سيارة",
    "bus": "باص حافلة",
    "airplane": "طائرة طيارة سفر",
    "rocket": "صاروخ انطلاق",
    "ship": "سفينة بحر",
    "train": "قطار",
    "bicycle": "دراجة بايسكل",
    "motorcycle": "دراجة نارية",
    "house": "بيت منزل",
    "home": "بيت منزل",
    "building": "بناية عمارة",
    "hospital": "مستشفى",
    "school": "مدرسة",
    "mosque": "مسجد جامع صلاة",
    "kaaba": "كعبة مكة عمرة حج",
    "globe": "عالم أرض خريطة",
    "map": "خريطة",
    "compass": "بوصلة",
    "clock": "ساعة وقت",
    "beach": "شاطئ بحر",
    "mountain": "جبل",
    "desert": "صحراء",
    # Activities
    "soccer": "كرة قدم رياضة طوبة",
    "football": "كرة قدم رياضة",
    "basketball": "كرة سلة",
    "weight": "جيم تمرين نادي حديد عضلات رياضة",
    "lifting": "جيم تمرين نادي حديد عضلات",
    "running": "ركض جري تمرين رياضة",
    "trophy": "كأس فوز بطولة",
    "medal": "ميدالية",
    "game": "لعبة ألعاب",
    "video game": "ألعاب فيديو قيمنق",
    "gift": "هدية",
    "balloon": "بالون احتفال عيد ميلاد",
    "confetti": "احتفال مبروك الف مبروك حفلة",
    "music": "موسيقى أغنية",
    "guitar": "غيتار موسيقى",
    "microphone": "ميكروفون صوت",
    # Objects
    "phone": "هاتف موبايل تلفون",
    "telephone": "هاتف تلفون",
    "laptop": "لابتوب حاسوب كمبيوتر شغل",
    "keyboard": "كيبورد لوحة مفاتيح",
    "computer": "حاسوب كمبيوتر",
    "camera": "كاميرا صورة",
    "headphone": "سماعة",
    "book": "كتاب دراسة قراءة امتحان",
    "books": "كتب دراسة جامعة امتحان",
    "pencil": "قلم كتابة",
    "pen": "قلم كتابة",
    "memo": "ملاحظة كتابة",
    "envelope": "رسالة بريد إيميل",
    "money": "فلوس مال نقود دينار راتب",
    "dollar": "دولار فلوس",
    "coin": "عملة فلوس",
    "credit card": "بطاقة مصرفية دفع",
    "key": "مفتاح",
    "lock": "قفل أمان خصوصية",
    "locked": "قفل أمان",
    "light bulb": "فكرة لمبة",
    "alarm": "منبه وقت",
    "calendar": "تقويم تاريخ",
    "pill": "دواء علاج مريض",
    "battery": "بطارية شحن",
    "scissors": "مقص",
    "umbrella": "مظلة مطر",
    "watch": "ساعة يد",
    "mirror": "مرآة",
    "bed": "سرير نوم نعسان نايم",
    # Symbols
    "check": "صح تم موافق",
    "cross mark": "خطأ إلغاء لا",
    "warning": "تحذير تنبيه",
    "question": "سؤال استفهام",
    "exclamation": "تعجب تنبيه",
    "prayer beads": "سبحة تسبيح",
    "crescent": "هلال إسلام رمضان",
    "star and crescent": "هلال نجمة إسلام",
    "infinity": "لانهاية",
    "prohibited": "ممنوع",
    "peace": "سلام",
    "recycle": "إعادة تدوير",
    "plus": "زائد",
    "minus": "ناقص",
    "arrow": "سهم",
    "music note": "موسيقى نغمة",
    "bell": "جرس إشعار",
    # Arab & major countries for flag search
    "flag: iraq": "علم العراق بغداد الموصل عراقي",
    "flag: saudi arabia": "علم السعودية سعودي الرياض",
    "flag: egypt": "علم مصر مصري القاهرة",
    "flag: syria": "علم سوريا سوري دمشق",
    "flag: lebanon": "علم لبنان لبناني بيروت",
    "flag: jordan": "علم الأردن أردني عمان",
    "flag: palestine": "علم فلسطين فلسطيني القدس غزة",
    "flag: kuwait": "علم الكويت كويتي",
    "flag: united arab emirates": "علم الإمارات إماراتي دبي أبوظبي",
    "flag: qatar": "علم قطر قطري الدوحة",
    "flag: bahrain": "علم البحرين بحريني",
    "flag: oman": "علم عمان عماني",
    "flag: yemen": "علم اليمن يمني صنعاء",
    "flag: sudan": "علم السودان سوداني الخرطوم",
    "flag: morocco": "علم المغرب مغربي الرباط",
    "flag: algeria": "علم الجزائر جزائري",
    "flag: tunisia": "علم تونس تونسي",
    "flag: libya": "علم ليبيا ليبي",
    "flag: mauritania": "علم موريتانيا",
    "flag: somalia": "علم الصومال",
    "flag: djibouti": "علم جيبوتي",
    "flag: comoros": "علم جزر القمر",
    "flag: turkey": "علم تركيا تركي",
    "flag: united states": "علم أمريكا امريكا",
    "flag: united kingdom": "علم بريطانيا لندن",
    "flag: germany": "علم ألمانيا المانيا",
    "flag: france": "علم فرنسا",
    "flag: spain": "علم إسبانيا اسبانيا",
    "flag: italy": "علم إيطاليا ايطاليا",
    "flag: canada": "علم كندا",
    "flag: japan": "علم اليابان",
    "flag: south korea": "علم كوريا",
    "flag: china": "علم الصين",
    "flag: russia": "علم روسيا",
    "flag: brazil": "علم البرازيل",
    "flag: iran": "علم إيران ايران",
}


# Explicit per-emoji Arabic & Iraqi colloquial aliases (highest priority for search)
EXACT_EMOJI_ARABIC_ALIASES = {
    "🫂": "حضن عناق احضان حظن ضمة احتضان تعانق مواساة احضنك حضني",
    "🤗": "حضن عناق مبتسم ترحيب احضان حظن دافئ احضنك حضني",
    "🥹": "دموع فرح تأثر كيوت لطيف رجاء عيون دامعة",
    "🫠": "ذوبان احراج حر تعبانه يذوب",
    "🫶": "قلب ايدين حب دعم شكر امتنان",
    "🩷": "قلب وردي حب لطيف",
    "🩵": "قلب سماوي ازرق فاتح حب",
    "🩶": "قلب رمادي حب",
    "🫨": "رجفة هزة صدمة دوخة",
    "🫡": "تحية عسكرية حاضر تمام ابشر احترام",
    "🫢": "احراج صدمة مفاجأة يغطي فمه",
    "🫣": "تخفي خجل نظرة فضول",
    "🫤": "ملل حيرة عدم اقتناع",
    "🫥": "اختفاء شفاف غير مرئي",
    "🫦": "عض شفاه توتر دلع",
    "🫧": "فقاعات صابون نظافة",
    "🪩": "ديسكو كرة حفلة لمعان",
    "🪪": "هوية بطاقة تعريف",
    "🪫": "بطارية فارغة شحن قليل تعبان",
    "🪬": "خمسة خمسه كف عين حماية",
    "🐦‍🔥": "عنقاء طائر النار فينيكس نار",
    "🙂‍↔️": "لا هز الراس رفض",
    "🙂‍↕️": "نعم اي هز الراس موافق",
    "😂": "ضحك ههه دموع فرح ميت ضحك نكتة موتتني",
    "🤣": "ضحك ههه ميت ضحك قهقهة موتتني",
    "😭": "بكاء بجي دموع حزن صياح",
    "❤️": "قلب احمر حب عشق غرام حبيبي فدوة",
    "🔥": "نار حريق حماس روعة شعلل تحفة فخم اسطوري",
    "😍": "حب عيون قلوب اعجاب عشق",
    "👍": "لايك تمام موافق ممتاز احسنت",
    "🙏": "شكرا دعاء رجاء فدوة صلاة",
    "✨": "لمعان بريق نجوم سحر حلو تحفة فنية",
    "🥺": "رجاء لطيف عيون دامعة كيوت مشتاقلك",
    "😊": "ابتسامة سعيد فرح خجل لطيف",
    "😘": "بوسة قبلة حب امواح امح مواح اموه",
    "💋": "بوسة قبلة شفاه امواح امح مواح",
    "😚": "بوسة قبلة حب امواح خجل",
    "💪": "جيم تمرين نادي عضلات قوة حماس",
    "🏋️": "جيم تمرين نادي حديد عضلات",
    "🥶": "برد بارد بردان ثلج شتاء",
    "🌧️": "مطر غيم شتاء برد",
    "🎉": "مبروك حفلة احتفال عيد ميلاد",
    "😋": "جوعان لذيذ اكل شهي",
    "🇮🇶": "علم العراق بغداد الموصل البصرة اربيل عراقي",
}


def fetch_unicode_text() -> str:
    req = urllib.request.Request(UNICODE_URL, headers={"User-Agent": "LahjaKey-EmojiGen/2.1"})
    with urllib.request.urlopen(req, timeout=30) as resp:
        return resp.read().decode("utf-8")


def build_ar_keywords(emoji: str, name: str, group: str) -> str:
    low = name.lower()
    found = []
    if emoji in EXACT_EMOJI_ARABIC_ALIASES:
        found.append(EXACT_EMOJI_ARABIC_ALIASES[emoji])
    if low in ARABIC_ALIASES:
        found.append(ARABIC_ALIASES[low])
    else:
        for k, v in ARABIC_ALIASES.items():
            if len(k) <= 4:
                if re.search(rf"\b{re.escape(k)}\b", low):
                    found.append(v)
            elif k in low:
                found.append(v)
    if group == "Flags" and not found:
        found.append("علم دولة")
    elif group == "Smileys & Emotion" and "face" in low:
        found.append("وجه إيموجي")
    # Deduplicate words while keeping order
    words = []
    seen = set()
    for chunk in found:
        for w in chunk.split():
            if w not in seen:
                seen.add(w)
                words.append(w)
    return " ".join(words)


def main():
    raw = fetch_unicode_text()
    categories = OrderedDict()
    for group_name, (cid, icon, ar_label, en_label) in CATEGORY_META.items():
        categories[group_name] = {
            "id": cid,
            "icon": icon,
            "arabicLabel": ar_label,
            "englishLabel": en_label,
            "items": [],
            "_by_base_key": {},
        }

    current_group = None
    line_re = re.compile(r"^([0-9A-F ]+?)\s*;\s*fully-qualified\s*#\s*(\S+)\s+E[\d.]+\s+(.+)$")

    for line in raw.splitlines():
        if line.startswith("# group:"):
            current_group = line.split(":", 1)[1].strip()
            continue
        if current_group not in categories:
            continue
        m = line_re.match(line)
        if not m:
            continue
        hex_seq = m.group(1).strip()
        emoji = m.group(2)
        name = m.group(3).strip()
        codepoints = hex_seq.split()

        has_skin_tone = any(cp in SKIN_TONE_SET for cp in codepoints)
        cat = categories[current_group]
        base_map = cat["_by_base_key"]

        if not has_skin_tone:
            base_key = tuple(c for c in codepoints if c != "FE0F")
            if base_key in base_map:
                continue
            item = {
                "emoji": emoji,
                "name": name,
            }
            ar_kw = build_ar_keywords(emoji, name, current_group)
            if ar_kw:
                item["keywordsAr"] = ar_kw
            cat["items"].append(item)
            base_map[base_key] = item
        else:
            # Strip skin tone modifiers & VS16 to match parent base emoji
            stripped = tuple(c for c in codepoints if c not in SKIN_TONE_SET and c != "FE0F")
            parent = base_map.get(stripped)
            if parent is None:
                # For multi-person skin-tone combos without a direct single-tone parent, skip flooding
                continue
            tones = parent.setdefault("skinTones", [])
            if emoji not in tones:
                # Keep single-tone variants in Fitzpatrick order (up to 5) or clean distinct list
                if sum(1 for c in codepoints if c in SKIN_TONE_SET) == 1 or len(tones) < 5:
                    if emoji != parent["emoji"]:
                        tones.append(emoji)

    final_categories = []
    total_base = 0
    total_skin_variants = 0
    for group_name, cat in categories.items():
        items = cat["items"]
        total_base += len(items)
        for it in items:
            if "skinTones" in it:
                # Cap cleanly at 5 primary Fitzpatrick variants when available
                single_variants = [v for v in it["skinTones"]]
                it["skinTones"] = single_variants[:5]
                total_skin_variants += len(it["skinTones"])
        final_categories.append({
            "id": cat["id"],
            "icon": cat["icon"],
            "arabicLabel": cat["arabicLabel"],
            "englishLabel": cat["englishLabel"],
            "items": items,
        })

    dataset = {
        "version": "16.0",
        "categories": final_categories,
    }

    os.makedirs(os.path.dirname(OUT_PATH), exist_ok=True)
    with open(OUT_PATH, "w", encoding="utf-8") as f:
        json.dump(dataset, f, ensure_ascii=False, separators=(",", ":"))

    size_kb = os.path.getsize(OUT_PATH) / 1024
    print(f"Wrote {OUT_PATH} ({size_kb:.1f} KB)")
    print(f"Categories: {len(final_categories)}, Base emojis: {total_base}, Skin-tone variants: {total_skin_variants}")
    for c in final_categories:
        print(f"  - {c['id']}: {len(c['items'])} emojis")

    # Sanity assertions
    assert len(final_categories) == 9, "Expected 9 official Unicode groups"
    assert total_base >= 1850, f"Expected >= 1850 emojis, got {total_base}"
    all_items = {it["emoji"]: it for c in final_categories for it in c["items"]}
    assert "🇮🇶" in all_items, "Missing Iraq flag!"
    assert "🫂" in all_items and "حضن" in all_items["🫂"].get("keywordsAr", ""), "Missing 🫂 with حضن alias!"
    assert "🤗" in all_items and "حضن" in all_items["🤗"].get("keywordsAr", ""), "Missing 🤗 with حضن alias!"
    assert len(all_items) == total_base, "Duplicate emojis found!"


if __name__ == "__main__":
    main()
