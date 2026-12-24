package com.mindsparq.keyboard.engine.emoji

import com.mindsparq.keyboard.core.data.EmojiStatDao
import com.mindsparq.keyboard.core.data.EmojiStatEntity
import kotlinx.coroutines.flow.Flow
import java.util.Locale

data class EmojiItem(
    val char: String,
    val name: String,
    val category: String,
    val keywords: List<String>,
    val supportsSkinTone: Boolean = false
)

enum class SkinTone(val modifier: String, val label: String) {
    NONE("", "Default"),
    LIGHT("\uD83C\uDFFB", "Light"),
    MEDIUM_LIGHT("\uD83C\uDFFC", "Medium-Light"),
    MEDIUM("\uD83C\uDFFD", "Medium"),
    MEDIUM_DARK("\uD83C\uDFFE", "Medium-Dark"),
    DARK("\uD83C\uDFFF", "Dark")
}

class EmojiRepository(private val statDao: EmojiStatDao) {

    val recentEmojis: Flow<List<EmojiStatEntity>> = statDao.observeRecent()
    val favoriteEmojis: Flow<List<EmojiStatEntity>> = statDao.observeFavorites()

    val categories = listOf(
        "Smileys", "Gestures", "Hearts", "Nature", "Food", "Activities", "Travel", "Objects", "Symbols", "Flags", "Kaomoji"
    )

    val catalog: List<EmojiItem> = listOf(
        // Smileys
        EmojiItem("😀", "Grinning Face", "Smileys", listOf("happy", "smile", "joy", "खुसी")),
        EmojiItem("😃", "Grinning Big Eyes", "Smileys", listOf("happy", "cheerful", "smile")),
        EmojiItem("😄", "Grinning Smiling Eyes", "Smileys", listOf("laugh", "happy", "glad")),
        EmojiItem("😁", "Beaming Face", "Smileys", listOf("grin", "excited", "proud")),
        EmojiItem("😆", "Grinning Squinting", "Smileys", listOf("haha", "lol", "laugh")),
        EmojiItem("😅", "Grinning Sweat", "Smileys", listOf("phew", "relief", "nervous")),
        EmojiItem("🤣", "Rolling on Floor Laughing", "Smileys", listOf("rofl", "funny", "lmao")),
        EmojiItem("😂", "Face with Tears of Joy", "Smileys", listOf("laugh", "crying", "funny")),
        EmojiItem("🙂", "Slightly Smiling", "Smileys", listOf("calm", "nice", "gentle")),
        EmojiItem("😉", "Winking Face", "Smileys", listOf("wink", "playful", "hint")),
        EmojiItem("😊", "Smiling Eyes", "Smileys", listOf("warm", "blush", "happy", "खुसी")),
        EmojiItem("😇", "Smiling Halo", "Smileys", listOf("angel", "innocent", "blessed")),
        EmojiItem("🥰", "Smiling with Hearts", "Smileys", listOf("love", "adore", "माया", "खुसी")),
        EmojiItem("😍", "Heart Eyes", "Smileys", listOf("love", "crush", "beautiful", "सुन्दर")),
        EmojiItem("🤩", "Star Struck", "Smileys", listOf("wow", "amazing", "excited")),
        EmojiItem("😘", "Blowing a Kiss", "Smileys", listOf("kiss", "love", "care")),
        EmojiItem("😋", "Savoring Food", "Smileys", listOf("yum", "delicious", "tasty")),
        EmojiItem("😜", "Winking Tongue", "Smileys", listOf("silly", "fun", "joke")),
        EmojiItem("🤔", "Thinking Face", "Smileys", listOf("think", "hmm", "wonder", "question")),
        EmojiItem("🤨", "Raised Eyebrow", "Smileys", listOf("skeptic", "really", "curious")),
        EmojiItem("😐", "Neutral Face", "Smileys", listOf("meh", "okay", "plain")),
        EmojiItem("🙄", "Rolling Eyes", "Smileys", listOf("sarcasm", "sigh", "annoyed")),
        EmojiItem("😌", "Relieved Face", "Smileys", listOf("peace", "calm", "relief")),
        EmojiItem("😴", "Sleeping Face", "Smileys", listOf("sleep", "tired", "goodnight")),
        EmojiItem("🥳", "Partying Face", "Smileys", listOf("party", "celebrate", "congratulations", "बधाई")),
        EmojiItem("🥺", "Pleading Face", "Smileys", listOf("miss", "please", "cute", "sad")),
        EmojiItem("😢", "Crying Face", "Smileys", listOf("sad", "tear", "sorry")),
        EmojiItem("😭", "Loudly Crying", "Smileys", listOf("sad", "miss", "heartbreak")),
        EmojiItem("😤", "Face with Steam", "Smileys", listOf("determined", "angry", "huff")),
        EmojiItem("😡", "Pouting Face", "Smileys", listOf("angry", "mad", "furious")),
        EmojiItem("🤯", "Exploding Head", "Smileys", listOf("mindblown", "shocked", "wow")),
        EmojiItem("😎", "Sunglasses", "Smileys", listOf("cool", "chill", "confident")),
        EmojiItem("🤓", "Nerd Face", "Smileys", listOf("study", "smart", "code")),
        // Gestures (skin tone aware)
        EmojiItem("🙏", "Folded Hands / Namaste", "Gestures", listOf("namaste", "नमस्ते", "thank", "pray", "please"), true),
        EmojiItem("👋", "Waving Hand", "Gestures", listOf("hello", "hi", "bye", "namaste"), true),
        EmojiItem("👍", "Thumbs Up", "Gestures", listOf("ok", "yes", "good", "approve", "राम्रो"), true),
        EmojiItem("👎", "Thumbs Down", "Gestures", listOf("no", "bad", "dislike"), true),
        EmojiItem("👏", "Clapping Hands", "Gestures", listOf("congratulations", "bravo", "बधाई"), true),
        EmojiItem("🙌", "Raising Hands", "Gestures", listOf("celebrate", "hooray", "praise"), true),
        EmojiItem("🤝", "Handshake", "Gestures", listOf("deal", "agree", "partner", "meeting")),
        EmojiItem("✌️", "Victory Hand", "Gestures", listOf("peace", "win", "two"), true),
        EmojiItem("🤞", "Crossed Fingers", "Gestures", listOf("luck", "hope", "wish"), true),
        EmojiItem("👌", "OK Hand", "Gestures", listOf("perfect", "nice", "ok"), true),
        EmojiItem("💪", "Flexed Biceps", "Gestures", listOf("strong", "power", "workout", "productive"), true),
        EmojiItem("✍️", "Writing Hand", "Gestures", listOf("write", "note", "sign"), true),
        // Hearts
        EmojiItem("❤️", "Red Heart", "Hearts", listOf("love", "miss", "माया", "heart")),
        EmojiItem("🧡", "Orange Heart", "Hearts", listOf("love", "warm", "care")),
        EmojiItem("💛", "Yellow Heart", "Hearts", listOf("friend", "sunshine", "happy")),
        EmojiItem("💚", "Green Heart", "Hearts", listOf("nature", "peace", "green")),
        EmojiItem("💙", "Blue Heart", "Hearts", listOf("trust", "calm", "blue")),
        EmojiItem("💜", "Purple Heart", "Hearts", listOf("compassion", "purple")),
        EmojiItem("🤍", "White Heart", "Hearts", listOf("pure", "peace")),
        EmojiItem("💖", "Sparkling Heart", "Hearts", listOf("love", "sparkle")),
        EmojiItem("💔", "Broken Heart", "Hearts", listOf("sad", "miss", "breakup")),
        // Nature
        EmojiItem("🏔️", "Snow-Capped Mountain", "Nature", listOf("nepal", "himalaya", "everest", "सगरमाथा")),
        EmojiItem("⛰️", "Mountain", "Nature", listOf("hill", "trek", "nature")),
        EmojiItem("🌅", "Sunrise", "Nature", listOf("morning", "bihana", "बिहान", "sun")),
        EmojiItem("🌙", "Crescent Moon", "Nature", listOf("night", "rati", "राति", "sleep")),
        EmojiItem("☀️", "Sun", "Nature", listOf("bright", "day", "warm", "morning")),
        EmojiItem("🌸", "Cherry Blossom", "Nature", listOf("flower", "spring", "beautiful")),
        EmojiItem("🌺", "Hibiscus", "Nature", listOf("flower", "red", "nepal")),
        EmojiItem("🌿", "Herb", "Nature", listOf("green", "fresh", "leaf")),
        EmojiItem("🔥", "Fire", "Nature", listOf("hot", "lit", "productive", "awesome")),
        EmojiItem("✨", "Sparkles", "Nature", listOf("ai", "magic", "clean", "shine")),
        EmojiItem("⚡", "High Voltage", "Nature", listOf("fast", "energy", "quick")),
        EmojiItem("🌈", "Rainbow", "Nature", listOf("colorful", "hope", "happy")),
        // Food
        EmojiItem("☕", "Hot Beverage / Chiya", "Food", listOf("tea", "coffee", "chiya", "चिया", "morning")),
        EmojiItem("🍵", "Teacup", "Food", listOf("tea", "green tea", "relax")),
        EmojiItem("🍛", "Curry Rice / Dal Bhat", "Food", listOf("food", "dal bhat", "lunch", "dinner", "खाना")),
        EmojiItem("🥟", "Dumpling / Momo", "Food", listOf("momo", "मःम", "snack", "nepal")),
        EmojiItem("🍕", "Pizza", "Food", listOf("party", "food", "slice")),
        EmojiItem("🎂", "Birthday Cake", "Food", listOf("birthday", "celebrate", "party", "जन्मदिन")),
        // Activities
        EmojiItem("🎉", "Party Popper", "Activities", listOf("congratulations", "party", "celebrate", "बधाई")),
        EmojiItem("🏆", "Trophy", "Activities", listOf("win", "award", "congratulations", "success")),
        EmojiItem("🎯", "Bullseye", "Activities", listOf("goal", "focus", "target", "productive")),
        EmojiItem("🎵", "Musical Note", "Activities", listOf("music", "song", "listen")),
        EmojiItem("⚽", "Soccer Ball", "Activities", listOf("football", "sport", "game")),
        // Travel
        EmojiItem("🚀", "Rocket", "Travel", listOf("launch", "fast", "productive", "startup")),
        EmojiItem("✈️", "Airplane", "Travel", listOf("flight", "trip", "travel")),
        EmojiItem("🏡", "House with Garden", "Travel", listOf("home", "ghar", "घर")),
        // Objects
        EmojiItem("💻", "Laptop", "Objects", listOf("work", "code", "productive", "office")),
        EmojiItem("📱", "Mobile Phone", "Objects", listOf("phone", "call", "app")),
        EmojiItem("📝", "Memo", "Objects", listOf("write", "note", "draft", "writing")),
        EmojiItem("📧", "E-Mail", "Objects", listOf("email", "mail", "message")),
        EmojiItem("🔒", "Locked", "Objects", listOf("privacy", "secure", "password")),
        EmojiItem("🎙️", "Studio Microphone", "Objects", listOf("voice", "speak", "dictation")),
        EmojiItem("📚", "Books", "Objects", listOf("study", "education", "शिक्षा", "read")),
        EmojiItem("💡", "Light Bulb", "Objects", listOf("idea", "smart", "ai", "tip")),
        // Symbols
        EmojiItem("🕉️", "Om", "Symbols", listOf("om", "ॐ", "peace", "spiritual")),
        EmojiItem("☮️", "Peace Symbol", "Symbols", listOf("peace", "calm")),
        EmojiItem("✅", "Check Mark Button", "Symbols", listOf("done", "yes", "verified", "ok")),
        EmojiItem("❌", "Cross Mark", "Symbols", listOf("no", "cancel", "wrong")),
        EmojiItem("⚠️", "Warning", "Symbols", listOf("alert", "caution")),
        EmojiItem("💯", "Hundred Points", "Symbols", listOf("perfect", "100", "agree")),
        EmojiItem("।", "Devanagari Danda", "Symbols", listOf("nepali", "fullstop", "danda", "विराम")),
        EmojiItem("॥", "Devanagari Double Danda", "Symbols", listOf("nepali", "shloka")),
        EmojiItem("रू", "Nepalese Rupee Symbol", "Symbols", listOf("rupee", "money", "nepal", "npr")),
        EmojiItem("₹", "Indian Rupee Sign", "Symbols", listOf("rupee", "inr", "currency")),
        EmojiItem("$", "Dollar Sign", "Symbols", listOf("usd", "money", "currency")),
        EmojiItem("→", "Right Arrow", "Symbols", listOf("arrow", "next", "to")),
        EmojiItem("•", "Bullet", "Symbols", listOf("list", "dot", "bullet")),
        // Flags
        EmojiItem("🇳🇵", "Flag: Nepal", "Flags", listOf("nepal", "नेपाल", "np", "kathmandu")),
        EmojiItem("🇮🇳", "Flag: India", "Flags", listOf("india", "in", "hindi")),
        EmojiItem("🇺🇸", "Flag: United States", "Flags", listOf("usa", "us", "english")),
        EmojiItem("🇬🇧", "Flag: United Kingdom", "Flags", listOf("uk", "britain", "english")),
        EmojiItem("🇯🇵", "Flag: Japan", "Flags", listOf("japan", "jp")),
        EmojiItem("🇦🇺", "Flag: Australia", "Flags", listOf("australia", "au")),
        // Kaomoji
        EmojiItem("(◕‿◕)", "Happy Kaomoji", "Kaomoji", listOf("happy", "cute", "smile")),
        EmojiItem("¯\\_(ツ)_/¯", "Shrug Kaomoji", "Kaomoji", listOf("shrug", "dunno", "meh")),
        EmojiItem("(づ｡◕‿‿◕｡)づ", "Hug Kaomoji", "Kaomoji", listOf("hug", "love", "warm")),
        EmojiItem("ʕ•ᴥ•ʔ", "Bear Kaomoji", "Kaomoji", listOf("bear", "cute")),
        EmojiItem("(｡♥‿♥｡)", "Love Kaomoji", "Kaomoji", listOf("love", "hearts")),
        EmojiItem("٩(◕‿◕｡)۶", "Cheer Kaomoji", "Kaomoji", listOf("excited", "cheer", "party"))
    )

    fun search(query: String, category: String? = null, skinTone: SkinTone = SkinTone.NONE): List<EmojiItem> {
        val clean = query.trim().lowercase(Locale.US)
        return catalog.asSequence()
            .filter { category == null || it.category == category }
            .filter { item ->
                if (clean.isEmpty()) true
                else item.name.lowercase(Locale.US).contains(clean) ||
                    item.keywords.any { it.lowercase(Locale.US).contains(clean) } ||
                    item.char == clean
            }
            .map { item ->
                if (item.supportsSkinTone && skinTone != SkinTone.NONE) {
                    item.copy(char = applySkinTone(item.char, skinTone))
                } else {
                    item
                }
            }
            .toList()
    }

    fun applySkinTone(emoji: String, tone: SkinTone): String {
        if (tone == SkinTone.NONE) return emoji
        return when (emoji) {
            "✍️" -> "✍" + tone.modifier + "\uFE0F"
            else -> emoji + tone.modifier
        }
    }

    /**
     * Offline semantic emoji combo recommender used for instant suggestions while typing.
     */
    fun suggestCombosForText(text: String): List<String> {
        val lower = text.lowercase(Locale.US)
        val combos = mutableListOf<String>()
        if (lower.contains("miss") || lower.contains("remember")) combos.add("🥺❤️")
        if (lower.contains("congrat") || lower.contains("बधाई")) combos.add("🎉👏🏆")
        if (lower.contains("productiv") || lower.contains("work") || lower.contains("code")) combos.add("🚀💻🔥")
        if (lower.contains("खुसी") || lower.contains("happy")) combos.add("😍🥰🎉")
        if (lower.contains("namaste") || lower.contains("नमस्ते")) combos.add("🙏🇳🇵✨")
        if (lower.contains("morning") || lower.contains("बिहान")) combos.add("🌅☕😊")
        if (lower.contains("love") || lower.contains("माया")) combos.add("❤️💖🥰")
        if (lower.contains("thank") || lower.contains("धन्यवाद")) combos.add("🙏💐😊")
        return combos.distinct()
    }

    suspend fun recordUsage(item: EmojiItem) {
        val existing = statDao.find(item.char)
        if (existing != null) {
            statDao.upsert(
                existing.copy(
                    useCount = existing.useCount + 1,
                    lastUsedAt = System.currentTimeMillis()
                )
            )
        } else {
            statDao.upsert(
                EmojiStatEntity(
                    emoji = item.char,
                    name = item.name,
                    category = item.category,
                    isFavorite = false,
                    useCount = 1
                )
            )
        }
    }

    suspend fun toggleFavorite(item: EmojiItem) {
        val existing = statDao.find(item.char)
        if (existing != null) {
            statDao.upsert(existing.copy(isFavorite = !existing.isFavorite))
        } else {
            statDao.upsert(
                EmojiStatEntity(
                    emoji = item.char,
                    name = item.name,
                    category = item.category,
                    isFavorite = true,
                    useCount = 1
                )
            )
        }
    }

    suspend fun clearRecent() = statDao.clearRecent()
}
