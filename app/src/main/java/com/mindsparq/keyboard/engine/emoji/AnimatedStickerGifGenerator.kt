package com.mindsparq.keyboard.engine.emoji

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.sin

data class TrendingGifPreset(
    val id: String,
    val title: String,
    val emoji: String,
    val subtitle: String,
    val fallbackText: String,
    val startColor: Int,
    val endColor: Int
)

/**
 * Generates real multi-frame looping animated GIF89a reaction stickers locally on-device
 * and exposes them via FileProvider for InputConnectionCompat.commitContent (WhatsApp,
 * Messages, Telegram, etc.), with zero external broken links or API keys.
 */
object AnimatedStickerGifGenerator {

    val trendingPresets: List<TrendingGifPreset> = listOf(
        TrendingGifPreset("namaste", "Namaste", "🙏", "नमस्ते!", "🙏 नमस्ते! ✨", 0xFF0B7A75.toInt(), 0xFF063A3D.toInt()),
        TrendingGifPreset("fire", "Trending Fire", "🔥", "LIT!", "🔥 सो लिट! 🔥", 0xFFEA580C.toInt(), 0xFF9A3412.toInt()),
        TrendingGifPreset("love", "Dil Se", "❤️", "LOVE", "❤️ माया छ है ❤️", 0xFFE11D48.toInt(), 0xFF881337.toInt()),
        TrendingGifPreset("congrats", "Congrats", "🎉", "बधाई छ!", "🎉 हार्दिक बधाई छ! 🎊", 0xFF7C3AED.toInt(), 0xFF4C1D95.toInt()),
        TrendingGifPreset("lol", "Haha LOL", "😂", "HAHA!", "😂😂 हाँस्दा हाँस्दै!", 0xFFD97706.toInt(), 0xFF92400E.toInt()),
        TrendingGifPreset("nepal", "Nepal Pride", "🇳🇵", "नेपाल", "🇳🇵 मेरो प्यारो नेपाल 🏔️", 0xFF1D4ED8.toInt(), 0xFFBE123C.toInt()),
        TrendingGifPreset("ok", "Awesome OK", "👍", "DONE!", "👍 पक्का भयो! ✅", 0xFF15803D.toInt(), 0xFF14532D.toInt()),
        TrendingGifPreset("morning", "Subha Prabhat", "☀️", "शुभ बिहानी", "☀️ शुभ बिहानी! 🌸", 0xFF0284C7.toInt(), 0xFF0369A1.toInt()),
        TrendingGifPreset("spark", "MindSparQ", "⚡", "PRO", "⚡ MindSparQ AI", 0xFF084759.toInt(), 0xFF0EA5E9.toInt()),
        TrendingGifPreset("birthday", "Happy Bday", "🎂", "HAPPY BDAY", "🎂 जन्मदिनको शुभकामना! 🎈", 0xFFDB2777.toInt(), 0xFF701A75.toInt())
    )

    suspend fun getOrCreateGifUri(context: Context, preset: TrendingGifPreset): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "gifs").apply { mkdirs() }
        val file = File(dir, "mindsparq_${preset.id}_v1.gif")
        if (!file.exists() || file.length() < 128L) {
            writeAnimatedGif(file, preset)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun writeAnimatedGif(file: File, preset: TrendingGifPreset) {
        val width = 220
        val height = 140
        val frameCount = 6
        val baos = ByteArrayOutputStream()
        val encoder = SimpleAnimatedGifEncoder(baos, width, height, delayCs = 12)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x33FFFFFF
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        for (f in 0 until frameCount) {
            val phase = (f.toFloat() / frameCount) * (2f * PI.toFloat())
            val bounce = sin(phase) * 7f

            canvas.drawColor(0x00000000)
            bgPaint.shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                preset.startColor, preset.endColor, Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(RectF(4f, 4f, width - 4f, height - 4f), 26f, 26f, bgPaint)

            // Pulsing glow pill behind emoji
            val pillRadius = 36f + sin(phase) * 4f
            canvas.drawCircle(width / 2f, 54f + bounce * 0.4f, pillRadius, badgePaint)

            textPaint.textSize = 44f
            canvas.drawText(preset.emoji, width / 2f, 68f + bounce, textPaint)

            textPaint.textSize = 22f
            canvas.drawText(preset.subtitle, width / 2f, 118f, textPaint)

            encoder.addFrame(bmp)
        }
        bmp.recycle()
        encoder.finish()

        FileOutputStream(file).use { it.write(baos.toByteArray()) }
    }
}

/**
 * Compact pure-Kotlin GIF89a animated LZW encoder (no native libraries required).
 * Uses a clean 6-6-6 quantized RGB palette (216 colors) for fast deterministic GIF frames.
 */
private class SimpleAnimatedGifEncoder(
    private val out: ByteArrayOutputStream,
    private val width: Int,
    private val height: Int,
    private val delayCs: Int
) {
    private var headerWritten = false

    private fun writeHeaderAndPalette() {
        if (headerWritten) return
        headerWritten = true
        // Header
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        // Logical Screen Descriptor (256-color global palette: bit 7=1, color res=7, sort=0, size=7 -> 0xF7)
        writeShort(width)
        writeShort(height)
        out.write(0xF7)
        out.write(0)
        out.write(0)

        // 256-entry Global Color Table (6x6x6 cube + 40 greys)
        for (r in 0 until 6) {
            for (g in 0 until 6) {
                for (b in 0 until 6) {
                    out.write(r * 51)
                    out.write(g * 51)
                    out.write(b * 51)
                }
            }
        }
        for (i in 216 until 256) {
            val v = ((i - 216) * 255) / 39
            out.write(v)
            out.write(v)
            out.write(v)
        }

        // Netscape Looping Application Extension
        out.write(0x21)
        out.write(0xFF)
        out.write(11)
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(3)
        out.write(1)
        writeShort(0) // infinite loop
        out.write(0)
    }

    fun addFrame(bmp: Bitmap) {
        writeHeaderAndPalette()
        // Graphic Control Extension
        out.write(0x21)
        out.write(0xF9)
        out.write(4)
        out.write(0x04) // disposal=1 (do not dispose), no transparency
        writeShort(delayCs)
        out.write(0)
        out.write(0)

        // Image Descriptor
        out.write(0x2C)
        writeShort(0)
        writeShort(0)
        writeShort(width)
        writeShort(height)
        out.write(0) // use global color table

        val pixels = IntArray(width * height)
        bmp.getPixels(pixels, 0, width, 0, 0, width, height)
        val indexed = ByteArray(pixels.size) { idx ->
            val p = pixels[idx]
            val r = (((p ushr 16) and 0xFF) * 5 + 127) / 255
            val g = (((p ushr 8) and 0xFF) * 5 + 127) / 255
            val b = ((p and 0xFF) * 5 + 127) / 255
            (r * 36 + g * 6 + b).toByte()
        }
        encodeLzw(indexed)
    }

    private fun encodeLzw(indices: ByteArray) {
        val minCodeSize = 8
        out.write(minCodeSize)
        val clearCode = 1 shl minCodeSize
        val eofCode = clearCode + 1

        val bitBuf = BitChunkWriter(out)
        var codeSize = minCodeSize + 1
        var nextCode = eofCode + 1
        val table = HashMap<Int, Int>(4096)

        bitBuf.write(clearCode, codeSize)

        var prefix = indices[0].toInt() and 0xFF
        for (i in 1 until indices.size) {
            val k = indices[i].toInt() and 0xFF
            val key = (prefix shl 8) or k
            val existing = table[key]
            if (existing != null) {
                prefix = existing
            } else {
                bitBuf.write(prefix, codeSize)
                if (nextCode < 4096) {
                    table[key] = nextCode++
                    if (nextCode > (1 shl codeSize) && codeSize < 12) {
                        codeSize++
                    }
                } else {
                    bitBuf.write(clearCode, codeSize)
                    table.clear()
                    codeSize = minCodeSize + 1
                    nextCode = eofCode + 1
                }
                prefix = k
            }
        }
        bitBuf.write(prefix, codeSize)
        bitBuf.write(eofCode, codeSize)
        bitBuf.flush()
        out.write(0) // Block terminator
    }

    fun finish() {
        writeHeaderAndPalette()
        out.write(0x3B) // GIF Trailer
    }

    private fun writeShort(v: Int) {
        out.write(v and 0xFF)
        out.write((v ushr 8) and 0xFF)
    }

    private class BitChunkWriter(private val out: ByteArrayOutputStream) {
        private var acc = 0
        private var bits = 0
        private val chunk = ByteArray(255)
        private var chunkLen = 0

        fun write(code: Int, size: Int) {
            acc = acc or (code shl bits)
            bits += size
            while (bits >= 8) {
                emitByte(acc and 0xFF)
                acc = acc ushr 8
                bits -= 8
            }
        }

        private fun emitByte(b: Int) {
            chunk[chunkLen++] = b.toByte()
            if (chunkLen == 255) flushChunk()
        }

        private fun flushChunk() {
            if (chunkLen > 0) {
                out.write(chunkLen)
                out.write(chunk, 0, chunkLen)
                chunkLen = 0
            }
        }

        fun flush() {
            if (bits > 0) emitByte(acc and 0xFF)
            flushChunk()
        }
    }
}
