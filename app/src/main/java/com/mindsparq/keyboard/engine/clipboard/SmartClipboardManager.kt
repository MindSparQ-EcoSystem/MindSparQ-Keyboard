package com.mindsparq.keyboard.engine.clipboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import com.mindsparq.keyboard.core.data.ClipboardDao
import com.mindsparq.keyboard.core.data.ClipboardEntryEntity
import com.mindsparq.keyboard.core.data.SnippetDao
import com.mindsparq.keyboard.core.data.TextSnippetEntity
import com.mindsparq.keyboard.core.security.KeystoreCryptoManager
import com.mindsparq.keyboard.core.security.PrivacyGuard
import com.mindsparq.keyboard.engine.nepali.NepaliUnicodeUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DecryptedClipItem(
    val id: Long,
    val text: String,
    val category: String,
    val isPinned: Boolean,
    val isFavorite: Boolean,
    val createdAt: Long,
    val expiresAt: Long?
)

class SmartClipboardManager(
    private val context: Context,
    private val clipboardDao: ClipboardDao,
    private val snippetDao: SnippetDao,
    private val cryptoManager: KeystoreCryptoManager
) {

    val clipsFlow: Flow<List<DecryptedClipItem>> = clipboardDao.observeAll().map { entries ->
        entries.mapNotNull { entity ->
            val plain = cryptoManager.decrypt(entity.encryptedText)
            if (plain.isEmpty()) null
            else DecryptedClipItem(
                id = entity.id,
                text = plain,
                category = entity.category,
                isPinned = entity.isPinned,
                isFavorite = entity.isFavorite,
                createdAt = entity.createdAt,
                expiresAt = entity.expiresAt
            )
        }.sortedWith(
            compareByDescending<DecryptedClipItem> { it.isPinned }
                .thenByDescending { it.createdAt }
        )
    }

    val snippetsFlow: Flow<List<TextSnippetEntity>> = snippetDao.observeAll()

    suspend fun captureSystemClipboardIfAllowed(
        autoCaptureEnabled: Boolean,
        incognitoMode: Boolean,
        retentionHours: Int
    ) {
        if (!autoCaptureEnabled || incognitoMode) return
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        if (!cm.hasPrimaryClip()) return
        val clip = cm.primaryClip ?: return
        val desc = clip.description

        // Respect Android 13+ EXTRA_IS_SENSITIVE flag for passwords/OTPs
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val isSensitive = desc?.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) ?: false
            if (isSensitive) return
        }

        if (clip.itemCount == 0) return
        val rawText = clip.getItemAt(0).coerceToText(context)?.toString()?.trim().orEmpty()
        if (rawText.isEmpty() || PrivacyGuard.isSensitiveClipboardText(rawText)) {
            clipboardDao.purgeExpired(System.currentTimeMillis())
            return
        }

        saveClip(rawText, retentionHours)
    }

    suspend fun purgeExpired() {
        clipboardDao.purgeExpired(System.currentTimeMillis())
    }

    suspend fun saveClip(text: String, retentionHours: Int = 72) {
        val clean = text.trim()
        if (clean.isEmpty() || PrivacyGuard.isSensitiveClipboardText(clean)) return

        val hash = sha256(clean)
        val existing = clipboardDao.findByHash(hash)
        val now = System.currentTimeMillis()
        val expiresAt = if (retentionHours > 0) now + retentionHours * 3600_000L else null

        if (existing != null) {
            clipboardDao.update(existing.copy(createdAt = now, expiresAt = expiresAt))
        } else {
            clipboardDao.insert(
                ClipboardEntryEntity(
                    encryptedText = cryptoManager.encrypt(clean),
                    contentHash = hash,
                    category = detectCategory(clean),
                    createdAt = now,
                    expiresAt = expiresAt
                )
            )
        }
        clipboardDao.purgeExpired(now)
    }

    suspend fun togglePin(item: DecryptedClipItem) {
        val hash = sha256(item.text)
        val entity = clipboardDao.findByHash(hash) ?: return
        clipboardDao.update(entity.copy(isPinned = !entity.isPinned))
    }

    suspend fun toggleFavorite(item: DecryptedClipItem) {
        val hash = sha256(item.text)
        val entity = clipboardDao.findByHash(hash) ?: return
        clipboardDao.update(entity.copy(isFavorite = !entity.isFavorite))
    }

    suspend fun deleteClip(id: Long) = clipboardDao.deleteById(id)

    suspend fun clearAllClips() = clipboardDao.deleteAll()

    fun copyToSystemClipboard(text: String, sensitive: Boolean = false) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = ClipData.newPlainText("MindSparQ", text)
        if (sensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = android.os.PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        cm.setPrimaryClip(clip)
    }

    suspend fun expandSnippetIfMatched(shortcut: String): String? {
        val clean = shortcut.trim()
        if (!clean.startsWith("/")) return null
        val snippet = snippetDao.findByShortcut(clean) ?: return null
        return resolveTemplateVariables(snippet.content)
    }

    suspend fun upsertSnippet(shortcut: String, title: String, content: String, category: String) {
        val normalizedShortcut = if (shortcut.startsWith("/")) shortcut.trim() else "/${shortcut.trim()}"
        val normalizedCategory = category.trim().ifEmpty { "Personal" }
        val existing = snippetDao.findByShortcut(normalizedShortcut)
        snippetDao.upsert(
            TextSnippetEntity(
                id = existing?.id ?: 0,
                shortcut = normalizedShortcut,
                title = title.trim().ifEmpty { normalizedShortcut },
                content = content,
                category = normalizedCategory
            )
        )
    }

    suspend fun deleteSnippet(id: Long) = snippetDao.deleteById(id)

    fun resolveTemplateVariables(template: String): String {
        val now = Date()
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
        val timeStr = SimpleDateFormat("HH:mm", Locale.US).format(now)
        val (bsNp, bsEn) = NepaliUnicodeUtils.toBikramSambat()
        return template
            .replace("{{date}}", dateStr)
            .replace("{{time}}", timeStr)
            .replace("{{bs_date}}", "$bsNp ($bsEn)")
    }

    fun detectCategory(text: String): String {
        return when {
            Regex("^https?://\\S+$", RegexOption.IGNORE_CASE).matches(text) -> "URL"
            Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$").matches(text) -> "EMAIL"
            Regex("^[+]?[0-9\\s()-]{7,18}$").matches(text) -> "PHONE"
            text.contains("{") && text.contains("}") || text.contains("fun ") || text.contains("val ") -> "CODE"
            else -> "TEXT"
        }
    }

    private fun sha256(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        val CLIP_FILTER_CATEGORIES: List<String> = listOf(
            "ALL", "PINNED", "TEXT", "URL", "EMAIL", "PHONE", "CODE"
        )

        val SNIPPET_CATEGORIES: List<String> = listOf(
            "Business", "Nepali", "Personal", "Coding", "Greeting"
        )

        fun filterAndSortClips(
            clips: List<DecryptedClipItem>,
            query: String = "",
            category: String = "ALL"
        ): List<DecryptedClipItem> {
            val cleanQuery = query.trim()
            return clips
                .asSequence()
                .filter { item ->
                    when (category) {
                        "ALL" -> true
                        "PINNED" -> item.isPinned
                        else -> item.category.equals(category, ignoreCase = true)
                    }
                }
                .filter { item ->
                    cleanQuery.isEmpty() || item.text.contains(cleanQuery, ignoreCase = true)
                }
                .sortedWith(
                    compareByDescending<DecryptedClipItem> { it.isPinned }
                        .thenByDescending { it.createdAt }
                )
                .toList()
        }

        fun filterSnippets(
            snippets: List<TextSnippetEntity>,
            category: String = "All",
            query: String = ""
        ): List<TextSnippetEntity> {
            val cleanQuery = query.trim()
            return snippets
                .asSequence()
                .filter { snippet ->
                    category.equals("All", ignoreCase = true) ||
                        snippet.category.equals(category, ignoreCase = true)
                }
                .filter { snippet ->
                    cleanQuery.isEmpty() ||
                        snippet.shortcut.contains(cleanQuery, ignoreCase = true) ||
                        snippet.title.contains(cleanQuery, ignoreCase = true) ||
                        snippet.content.contains(cleanQuery, ignoreCase = true)
                }
                .toList()
        }
    }
}
