package com.abdulrahman.lahjakey.ime

import androidx.compose.runtime.Immutable

@Immutable
data class EmojiEntry(
    val emoji: String,
    val keywords: String
)

@Immutable
data class EmojiCategory(
    val id: String,
    val icon: String,
    val arabicLabel: String,
    val englishLabel: String,
    val items: List<EmojiEntry>
)

object EmojiCatalog {

    val categories: List<EmojiCategory> = listOf(
        EmojiCategory(
            id = "smileys",
            icon = "😊",
            arabicLabel = "الوجوه",
            englishLabel = "Smileys",
            items = listOf(
                EmojiEntry("😀", "smile happy ابتسامة سعيد"),
                EmojiEntry("😃", "happy grin فرح"),
                EmojiEntry("😄", "laugh smile ضحك"),
                EmojiEntry("😁", "grin teeth ضحكة"),
                EmojiEntry("😅", "sweat laugh محرج"),
                EmojiEntry("🤣", "rofl laugh ههه ضحك"),
                EmojiEntry("😂", "joy tears laugh ضحك دموع"),
                EmojiEntry("🙂", "slight smile ابتسامة"),
                EmojiEntry("🙃", "upside down مقلوب"),
                EmojiEntry("😉", "wink غمزة"),
                EmojiEntry("😊", "blush happy خجل سعيد"),
                EmojiEntry("😇", "angel halo ملاك"),
                EmojiEntry("🥰", "love hearts حب"),
                EmojiEntry("😍", "heart eyes حب عشق"),
                EmojiEntry("🤩", "star eyes مذهول"),
                EmojiEntry("😘", "kiss قبلة"),
                EmojiEntry("😗", "kiss قبلة"),
                EmojiEntry("😋", "yummy لذيذ"),
                EmojiEntry("😛", "tongue لسان"),
                EmojiEntry("😜", "wink tongue مزح"),
                EmojiEntry("🤪", "zany crazy مجنون"),
                EmojiEntry("😎", "cool sunglasses نظارة"),
                EmojiEntry("🤓", "nerd ذكي"),
                EmojiEntry("🥳", "party celebrate احتفال"),
                EmojiEntry("😏", "smirk ابتسامة جانبية"),
                EmojiEntry("😒", "unamused ملل"),
                EmojiEntry("😞", "sad حزين"),
                EmojiEntry("😔", "pensive حزن"),
                EmojiEntry("😟", "worried قلق"),
                EmojiEntry("😕", "confused محتار"),
                EmojiEntry("🙁", "frown عبوس"),
                EmojiEntry("😣", "persevere"),
                EmojiEntry("😫", "tired تعبان"),
                EmojiEntry("😩", "weary"),
                EmojiEntry("🥺", "pleading رجاء"),
                EmojiEntry("😢", "cry دمعة"),
                EmojiEntry("😭", "sob cry بكاء"),
                EmojiEntry("😤", "triumph anger غضب"),
                EmojiEntry("😠", "angry غاضب"),
                EmojiEntry("😡", "rage غضب شديد"),
                EmojiEntry("🤯", "mind blown صدمة"),
                EmojiEntry("😳", "flushed مذهول"),
                EmojiEntry("😱", "scream خوف"),
                EmojiEntry("🤔", "think تفكير"),
                EmojiEntry("🤫", "shush صمت"),
                EmojiEntry("🤭", "oops ضحك"),
                EmojiEntry("😴", "sleep نوم"),
                EmojiEntry("🤤", "drool"),
                EmojiEntry("🤒", "sick مريض"),
                EmojiEntry("🤗", "hug عناق")
            )
        ),
        EmojiCategory(
            id = "gestures",
            icon = "👍",
            arabicLabel = "الإيماءات",
            englishLabel = "Gestures",
            items = listOf(
                EmojiEntry("👍", "thumbs up ok تمام ممتاز"),
                EmojiEntry("👎", "thumbs down لا"),
                EmojiEntry("👌", "ok ممتاز"),
                EmojiEntry("🤌", "pinched إيطالي"),
                EmojiEntry("✌️", "peace victory نصر"),
                EmojiEntry("🤞", "crossed fingers حظ"),
                EmojiEntry("🤟", "love you أحبك"),
                EmojiEntry("👋", "wave hello سلام مرحبا"),
                EmojiEntry("🤚", "raised hand يد"),
                EmojiEntry("👏", "clap تصفيق برافو"),
                EmojiEntry("🙌", "hooray احتفال"),
                EmojiEntry("🤲", "dua pray دعاء"),
                EmojiEntry("🤝", "handshake مصافحة"),
                EmojiEntry("🙏", "pray thanks شكرا رجاء"),
                EmojiEntry("💪", "strong muscle قوة"),
                EmojiEntry("🫡", "salute تحية"),
                EmojiEntry("🫶", "heart hands قلب"),
                EmojiEntry("✍️", "write كتابة"),
                EmojiEntry("👀", "eyes عيون"),
                EmojiEntry("🧠", "brain عقل"),
                EmojiEntry("💯", "hundred 100 ممتاز"),
                EmojiEntry("👑", "crown ملك"),
                EmojiEntry("🫶", "love heart حب"),
                EmojiEntry("🫶🏻", "love heart")
            ).distinctBy { it.emoji }
        ),
        EmojiCategory(
            id = "hearts",
            icon = "❤️",
            arabicLabel = "القلوب",
            englishLabel = "Hearts",
            items = listOf(
                EmojiEntry("❤️", "red heart قلب أحمر حب"),
                EmojiEntry("🧡", "orange heart برتقالي"),
                EmojiEntry("💛", "yellow heart أصفر"),
                EmojiEntry("💚", "green heart أخضر"),
                EmojiEntry("💙", "blue heart أزرق"),
                EmojiEntry("💜", "purple heart بنفسجي"),
                EmojiEntry("🖤", "black heart أسود"),
                EmojiEntry("🤍", "white heart أبيض"),
                EmojiEntry("🤎", "brown heart بني"),
                EmojiEntry("🩷", "pink heart وردي"),
                EmojiEntry("🩵", "light blue سماوي"),
                EmojiEntry("💔", "broken heart مكسور"),
                EmojiEntry("❤️‍🔥", "fire heart شغف"),
                EmojiEntry("💕", "two hearts قلوب"),
                EmojiEntry("💞", "revolving hearts"),
                EmojiEntry("💓", "beating heart"),
                EmojiEntry("💗", "growing heart"),
                EmojiEntry("💖", "sparkling heart"),
                EmojiEntry("💘", "arrow heart"),
                EmojiEntry("💝", "gift heart هدية"),
                EmojiEntry("✨", "sparkles لمعان"),
                EmojiEntry("🔥", "fire نار رائع"),
                EmojiEntry("⭐", "star نجمة"),
                EmojiEntry("🌟", "glowing star")
            )
        ),
        EmojiCategory(
            id = "nature",
            icon = "🌹",
            arabicLabel = "الطبيعة",
            englishLabel = "Nature",
            items = listOf(
                EmojiEntry("🌹", "rose وردة"),
                EmojiEntry("🌸", "flower زهرة"),
                EmojiEntry("🌺", "hibiscus ورد"),
                EmojiEntry("🌻", "sunflower دوار الشمس"),
                EmojiEntry("🌷", "tulip توليب"),
                EmojiEntry("🌿", "leaf نبات"),
                EmojiEntry("🌴", "palm نخلة"),
                EmojiEntry("🌵", "cactus صبار"),
                EmojiEntry("☀️", "sun شمس"),
                EmojiEntry("🌙", "moon قمر ليل"),
                EmojiEntry("⛅", "cloud غيم"),
                EmojiEntry("🌧️", "rain مطر"),
                EmojiEntry("🌈", "rainbow قوس قزح"),
                EmojiEntry("❄️", "snow ثلج"),
                EmojiEntry("⚡", "lightning برق"),
                EmojiEntry("🌊", "wave بحر"),
                EmojiEntry("🐱", "cat قطة"),
                EmojiEntry("🦁", "lion أسد"),
                EmojiEntry("🦅", "eagle نسر"),
                EmojiEntry("🕊️", "dove سلام حمامة")
            )
        ),
        EmojiCategory(
            id = "food",
            icon = "☕",
            arabicLabel = "الطعام",
            englishLabel = "Food",
            items = listOf(
                EmojiEntry("☕", "coffee قهوة شاي"),
                EmojiEntry("🍵", "tea شاي"),
                EmojiEntry("🧃", "juice عصير"),
                EmojiEntry("🥤", "drink مشروب"),
                EmojiEntry("💧", "water ماء"),
                EmojiEntry("🍕", "pizza بيتزا"),
                EmojiEntry("🍔", "burger برغر"),
                EmojiEntry("🥙", "falafel shawarma شاورما"),
                EmojiEntry("🍖", "meat لحم"),
                EmojiEntry("🍗", "chicken دجاج"),
                EmojiEntry("🍚", "rice رز"),
                EmojiEntry("🍞", "bread خبز"),
                EmojiEntry("🥗", "salad سلطة"),
                EmojiEntry("🍰", "cake كيك حلوى"),
                EmojiEntry("🎂", "birthday عيد ميلاد"),
                EmojiEntry("🍫", "chocolate شوكولاتة"),
                EmojiEntry("🍦", "ice cream"),
                EmojiEntry("🍎", "apple تفاح"),
                EmojiEntry("🍇", "grape عنب"),
                EmojiEntry("🍉", "watermelon بطيخ")
            )
        ),
        EmojiCategory(
            id = "objects",
            icon = "📱",
            arabicLabel = "الأدوات",
            englishLabel = "Objects",
            items = listOf(
                EmojiEntry("📱", "phone هاتف"),
                EmojiEntry("💻", "laptop حاسوب"),
                EmojiEntry("⌨️", "keyboard لوحة مفاتيح"),
                EmojiEntry("🎧", "headphones سماعة"),
                EmojiEntry("📷", "camera كاميرا"),
                EmojiEntry("📚", "books كتب دراسة"),
                EmojiEntry("📝", "note ملاحظة"),
                EmojiEntry("✉️", "email رسالة"),
                EmojiEntry("📌", "pin تثبيت"),
                EmojiEntry("🔑", "key مفتاح"),
                EmojiEntry("🔒", "lock قفل أمان"),
                EmojiEntry("💡", "idea فكرة"),
                EmojiEntry("⏰", "clock وقت"),
                EmojiEntry("📅", "calendar تقويم"),
                EmojiEntry("🎁", "gift هدية"),
                EmojiEntry("🎉", "party احتفال مبروك"),
                EmojiEntry("🎊", "confetti فرح"),
                EmojiEntry("🏆", "trophy كأس فوز"),
                EmojiEntry("⚽", "football كرة قدم"),
                EmojiEntry("🚗", "car سيارة طريق")
            )
        ),
        EmojiCategory(
            id = "symbols",
            icon = "🕌",
            arabicLabel = "رموز",
            englishLabel = "Symbols",
            items = listOf(
                EmojiEntry("✅", "check صح تم"),
                EmojiEntry("❌", "cross خطأ لا"),
                EmojiEntry("⚠️", "warning تحذير"),
                EmojiEntry("ℹ️", "info معلومات"),
                EmojiEntry("❓", "question سؤال"),
                EmojiEntry("❗", "exclamation تعجب"),
                EmojiEntry("💬", "chat رسالة"),
                EmojiEntry("🔔", "bell تنبيه"),
                EmojiEntry("🕌", "mosque مسجد"),
                EmojiEntry("🕋", "kaaba كعبة"),
                EmojiEntry("📿", "prayer beads تسبيح"),
                EmojiEntry("☪️", "crescent هلال"),
                EmojiEntry("🇮🇶", "iraq العراق"),
                EmojiEntry("🇸🇦", "saudi السعودية"),
                EmojiEntry("🇪🇬", "egypt مصر"),
                EmojiEntry("🇸🇾", "syria سوريا"),
                EmojiEntry("🇱🇧", "lebanon لبنان"),
                EmojiEntry("🇯🇴", "jordan الأردن"),
                EmojiEntry("🇵🇸", "palestine فلسطين"),
                EmojiEntry("🇰🇼", "kuwait الكويت"),
                EmojiEntry("🇦🇪", "uae الإمارات"),
                EmojiEntry("🇶🇦", "qatar قطر"),
                EmojiEntry("🇾🇪", "yemen اليمن"),
                EmojiEntry("🇸🇩", "sudan السودان"),
                EmojiEntry("🇲🇦", "morocco المغرب"),
                EmojiEntry("🇩🇿", "algeria الجزائر")
            )
        )
    )

    val allEntries: List<EmojiEntry> = categories.flatMap { it.items }.distinctBy { it.emoji }

    fun search(query: String): List<EmojiEntry> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return allEntries
        return allEntries.filter { it.keywords.lowercase().contains(trimmed) || it.emoji.contains(trimmed) }
    }
}
