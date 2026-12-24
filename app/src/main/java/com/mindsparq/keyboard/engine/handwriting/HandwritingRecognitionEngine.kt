package com.mindsparq.keyboard.engine.handwriting

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class HandwritingPenStyle(val label: String) {
    FOUNTAIN("S-Pen Calligraphy"),
    BALLPOINT("Precision Pen"),
    BRUSH("Marker Brush")
}

enum class HandwritingGuideMode(val label: String) {
    LINED("Ruled Lines"),
    GRID("Grid"),
    BLANK("Clean Pad")
}

enum class HandwritingScriptMode(val label: String) {
    AUTO_MIXED("Auto (EN + ने + 123)"),
    ENGLISH_NUMBERS("English & 123"),
    NEPALI_DEVANAGARI("नेपाली (Devanagari)")
}

data class HandwritingPoint(
    val x: Float,
    val y: Float,
    val t: Long = 0L,
    val pressure: Float = 0.55f
)

data class HandwritingStroke(
    val points: List<HandwritingPoint>,
    val colorArgb: Long = 0xFF0B7A75,
    val baseWidthDp: Float = 4.2f,
    val penStyle: HandwritingPenStyle = HandwritingPenStyle.FOUNTAIN
)

data class InkCandidate(
    val text: String,
    val score: Float,
    val scriptHint: String
)

sealed interface InkGesture {
    data object Backspace : InkGesture
    data object Space : InkGesture
}

/**
 * Zero-dependency offline S-Pen & finger handwriting recognition engine.
 * Normalizes multi-stroke digital ink into 6x6 spatial density + geometric
 * topology features (stroke count, loops/closure, shirorekha top-bar, aspect ratio,
 * start/end vectors) to classify English letters, digits, punctuation, and core
 * Nepali Devanagari characters offline with instant multi-candidate chips.
 */
object HandwritingRecognitionEngine {

    private const val GRID_SIZE = 6
    private const val RESAMPLE_COUNT = 20

    private data class GlyphFeatures(
        val grid: FloatArray,
        val strokeCount: Int,
        val aspectRatio: Float,
        val hasTopBar: Boolean,
        val hasRightStem: Boolean,
        val closureRatio: Float,
        val avgDx: Float,
        val avgDy: Float
    )

    private data class GlyphPrototype(
        val label: String,
        val scriptHint: String,
        val isNepali: Boolean,
        val strokeRange: IntRange,
        val grid: FloatArray,
        val prefersTopBar: Boolean = false,
        val minAspect: Float = 0.08f,
        val maxAspect: Float = 3.0f
    )

    fun detectQuickGesture(strokes: List<HandwritingStroke>): InkGesture? {
        if (strokes.size != 1) return null
        val pts = strokes.first().points
        if (pts.size < 4) return null
        val minX = pts.minOf { it.x }
        val maxX = pts.maxOf { it.x }
        val minY = pts.minOf { it.y }
        val maxY = pts.maxOf { it.y }
        val width = maxX - minX
        val height = maxY - minY
        if (width < 110f || height > width * 0.24f) return null
        val dx = pts.last().x - pts.first().x
        return when {
            dx <= -100f -> InkGesture.Backspace
            dx >= 140f -> InkGesture.Space
            else -> null
        }
    }

    fun recognizeCandidates(
        strokes: List<HandwritingStroke>,
        scriptMode: HandwritingScriptMode = HandwritingScriptMode.AUTO_MIXED,
        limit: Int = 5
    ): List<InkCandidate> {
        val validStrokes = strokes.filter { it.points.isNotEmpty() }
        if (validStrokes.isEmpty()) return emptyList()

        val features = extractFeatures(validStrokes)

        // Single vertical-ish thin glyph -> likely 'I', 'l', '1', or '|'
        if (features.aspectRatio < 0.22f && validStrokes.size == 1 && features.avgDy > 0.45f) {
            return when (scriptMode) {
                HandwritingScriptMode.NEPALI_DEVANAGARI -> listOf(
                    InkCandidate("।", 0.95f, "Nepali"),
                    InkCandidate("१", 0.82f, "Nepali"),
                    InkCandidate("I", 0.72f, "EN"),
                    InkCandidate("1", 0.70f, "123")
                )
                else -> listOf(
                    InkCandidate("I", 0.94f, "EN"),
                    InkCandidate("1", 0.91f, "123"),
                    InkCandidate("l", 0.88f, "EN"),
                    InkCandidate("!", 0.65f, "Sym")
                )
            }.take(limit)
        }

        // Tiny dot -> period
        val rawPts = validStrokes.flatMap { it.points }
        val rawSpan = max(
            (rawPts.maxOf { it.x } - rawPts.minOf { it.x }),
            (rawPts.maxOf { it.y } - rawPts.minOf { it.y })
        )
        if (rawSpan < 16f && validStrokes.size == 1) {
            return listOf(
                InkCandidate(".", 0.96f, "Sym"),
                InkCandidate(",", 0.80f, "Sym"),
                InkCandidate("।", 0.75f, "Nepali")
            ).take(limit)
        }

        val candidates = PROTOTYPES.asSequence()
            .filter { proto ->
                when (scriptMode) {
                    HandwritingScriptMode.ENGLISH_NUMBERS -> !proto.isNepali
                    HandwritingScriptMode.NEPALI_DEVANAGARI -> proto.isNepali || proto.label in setOf("।", ".", ",", "?")
                    HandwritingScriptMode.AUTO_MIXED -> true
                }
            }
            .map { proto ->
                val gridSim = cosineSimilarity(features.grid, proto.grid)
                var bonus = 0f
                if (features.strokeCount in proto.strokeRange) bonus += 0.14f else bonus -= 0.08f
                if (features.aspectRatio in proto.minAspect..proto.maxAspect) bonus += 0.05f else bonus -= 0.10f
                if (proto.prefersTopBar && features.hasTopBar) bonus += 0.14f
                if (proto.prefersTopBar && !features.hasTopBar && scriptMode == HandwritingScriptMode.AUTO_MIXED) bonus -= 0.07f
                if (!proto.isNepali && features.hasTopBar && features.strokeCount >= 2 && proto.label !in setOf("T", "I", "E", "F", "Z", "7", "5")) {
                    bonus -= 0.05f
                }
                if (proto.label in setOf("O", "0", "०") && features.closureRatio > 0.72f) bonus += 0.12f
                val total = (gridSim + bonus).coerceIn(0f, 1.4f)
                InkCandidate(proto.label, total, proto.scriptHint)
            }
            .sortedByDescending { it.score }
            .distinctBy { it.text }
            .take(limit)
            .toList()

        return candidates
    }

    private fun extractFeatures(strokes: List<HandwritingStroke>): GlyphFeatures {
        val allPts = strokes.flatMap { it.points }
        val minX = allPts.minOf { it.x }
        val maxX = allPts.maxOf { it.x }
        val minY = allPts.minOf { it.y }
        val maxY = allPts.maxOf { it.y }
        val w = max(maxX - minX, 1f)
        val h = max(maxY - minY, 1f)
        val span = max(w, h)
        val xPad = (span - w) / 2f
        val yPad = (span - h) / 2f

        val grid = FloatArray(GRID_SIZE * GRID_SIZE)
        var topBarDetected = false
        var rightStemDetected = false
        var dxAccum = 0f
        var dyAccum = 0f
        var closureBest = 0f

        for (stroke in strokes) {
            val normPts = resampleStroke(stroke.points, RESAMPLE_COUNT).map { p ->
                val nx = ((p.x - minX + xPad) / span).coerceIn(0f, 0.999f)
                val ny = ((p.y - minY + yPad) / span).coerceIn(0f, 0.999f)
                nx to ny
            }
            for ((nx, ny) in normPts) {
                val gx = (nx * GRID_SIZE).toInt().coerceIn(0, GRID_SIZE - 1)
                val gy = (ny * GRID_SIZE).toInt().coerceIn(0, GRID_SIZE - 1)
                grid[gy * GRID_SIZE + gx] += 1f
            }

            if (normPts.size >= 2) {
                val sx = normPts.first().first
                val sy = normPts.first().second
                val ex = normPts.last().first
                val ey = normPts.last().second
                val dx = ex - sx
                val dy = ey - sy
                dxAccum += dx
                dyAccum += dy

                // Horizontal bar near top (Shirorekha or T/E/7)
                val ySpread = normPts.maxOf { it.second } - normPts.minOf { it.second }
                val xSpread = normPts.maxOf { it.first } - normPts.minOf { it.first }
                val avgY = normPts.map { it.second }.average().toFloat()
                if (xSpread > 0.45f && ySpread < 0.24f && avgY < 0.34f) {
                    topBarDetected = true
                }
                // Right vertical stem
                val avgX = normPts.map { it.first }.average().toFloat()
                if (ySpread > 0.48f && xSpread < 0.24f && avgX > 0.55f) {
                    rightStemDetected = true
                }
                val startEndDist = hypot(dx, dy)
                val pathLen = normPts.zipWithNext { a, b -> hypot(b.first - a.first, b.second - a.second) }.sum()
                if (pathLen > 1.2f) {
                    closureBest = max(closureBest, 1f - (startEndDist / 1.414f))
                }
            }
        }

        // Smooth 3x3 lightly so slightly shifted strokes match reliably
        val smoothed = FloatArray(grid.size)
        for (y in 0 until GRID_SIZE) {
            for (x in 0 until GRID_SIZE) {
                var sum = 0f
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        val xx = x + dx
                        val yy = y + dy
                        if (xx in 0 until GRID_SIZE && yy in 0 until GRID_SIZE) {
                            val weight = if (dx == 0 && dy == 0) 1f else 0.35f
                            sum += grid[yy * GRID_SIZE + xx] * weight
                        }
                    }
                }
                smoothed[y * GRID_SIZE + x] = sum
            }
        }

        val count = strokes.size.coerceAtLeast(1)
        return GlyphFeatures(
            grid = smoothed,
            strokeCount = strokes.size,
            aspectRatio = w / h,
            hasTopBar = topBarDetected,
            hasRightStem = rightStemDetected,
            closureRatio = closureBest,
            avgDx = dxAccum / count,
            avgDy = dyAccum / count
        )
    }

    private fun resampleStroke(pts: List<HandwritingPoint>, count: Int): List<HandwritingPoint> {
        if (pts.size <= 1) return pts
        val res = mutableListOf<HandwritingPoint>()
        for (i in 0 until count) {
            val t = (i.toFloat() / (count - 1).coerceAtLeast(1)) * (pts.size - 1)
            val idx = t.toInt().coerceIn(0, pts.size - 2)
            val frac = t - idx
            val a = pts[idx]
            val b = pts[idx + 1]
            res.add(
                HandwritingPoint(
                    x = a.x + (b.x - a.x) * frac,
                    y = a.y + (b.y - a.y) * frac,
                    t = a.t,
                    pressure = a.pressure
                )
            )
        }
        return res
    }

    private fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        var dot = 0f
        var magA = 0f
        var magB = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            magA += a[i] * a[i]
            magB += b[i] * b[i]
        }
        val denom = sqrt(magA) * sqrt(magB)
        return if (denom <= 1e-6f) 0f else dot / denom
    }

    private fun rasterize(vararg strokes: List<Pair<Float, Float>>): FloatArray {
        val grid = FloatArray(GRID_SIZE * GRID_SIZE)
        for (stroke in strokes) {
            val pts = stroke.map { HandwritingPoint(it.first, it.second) }
            val sampled = resampleStroke(pts, 18)
            for (p in sampled) {
                val gx = (p.x.coerceIn(0f, 0.999f) * GRID_SIZE).toInt()
                val gy = (p.y.coerceIn(0f, 0.999f) * GRID_SIZE).toInt()
                grid[gy * GRID_SIZE + gx] += 1f
            }
        }
        val smoothed = FloatArray(grid.size)
        for (y in 0 until GRID_SIZE) {
            for (x in 0 until GRID_SIZE) {
                var sum = 0f
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        val xx = x + dx
                        val yy = y + dy
                        if (xx in 0 until GRID_SIZE && yy in 0 until GRID_SIZE) {
                            sum += grid[yy * GRID_SIZE + xx] * (if (dx == 0 && dy == 0) 1f else 0.35f)
                        }
                    }
                }
                smoothed[y * GRID_SIZE + x] = sum
            }
        }
        return smoothed
    }

    private fun p(label: String, script: String, isNepali: Boolean, strokesRange: IntRange, topBar: Boolean = false, minAspect: Float = 0.1f, maxAspect: Float = 2.6f, vararg segs: List<Pair<Float, Float>>) =
        GlyphPrototype(
            label = label,
            scriptHint = script,
            isNepali = isNepali,
            strokeRange = strokesRange,
            grid = rasterize(*segs),
            prefersTopBar = topBar,
            minAspect = minAspect,
            maxAspect = maxAspect
        )

    private val PROTOTYPES: List<GlyphPrototype> by lazy {
        listOf(
            // English Uppercase & Lowercase core strokes
            p("A", "EN", false, 2..3, false, 0.35f, 1.6f, listOf(0.5f to 0.05f, 0.1f to 0.95f), listOf(0.5f to 0.05f, 0.9f to 0.95f), listOf(0.25f to 0.6f, 0.75f to 0.6f)),
            p("B", "EN", false, 1..3, false, 0.3f, 1.3f, listOf(0.2f to 0.05f, 0.2f to 0.95f), listOf(0.2f to 0.05f, 0.8f to 0.25f, 0.2f to 0.5f, 0.85f to 0.75f, 0.2f to 0.95f)),
            p("C", "EN", false, 1..1, false, 0.35f, 1.6f, listOf(0.85f to 0.2f, 0.45f to 0.05f, 0.12f to 0.5f, 0.45f to 0.95f, 0.85f to 0.8f)),
            p("D", "EN", false, 1..2, false, 0.35f, 1.5f, listOf(0.2f to 0.05f, 0.2f to 0.95f), listOf(0.2f to 0.05f, 0.8f to 0.25f, 0.85f to 0.7f, 0.2f to 0.95f)),
            p("E", "EN", false, 2..4, true, 0.3f, 1.4f, listOf(0.2f to 0.05f, 0.2f to 0.95f), listOf(0.2f to 0.05f, 0.85f to 0.05f), listOf(0.2f to 0.5f, 0.75f to 0.5f), listOf(0.2f to 0.95f, 0.85f to 0.95f)),
            p("F", "EN", false, 2..3, true, 0.25f, 1.3f, listOf(0.2f to 0.05f, 0.2f to 0.95f), listOf(0.2f to 0.05f, 0.85f to 0.05f), listOf(0.2f to 0.5f, 0.75f to 0.5f)),
            p("G", "EN", false, 1..2, false, 0.4f, 1.6f, listOf(0.85f to 0.2f, 0.45f to 0.05f, 0.12f to 0.5f, 0.48f to 0.95f, 0.85f to 0.65f, 0.55f to 0.55f)),
            p("H", "EN", false, 2..3, false, 0.35f, 1.6f, listOf(0.2f to 0.05f, 0.2f to 0.95f), listOf(0.8f to 0.05f, 0.8f to 0.95f), listOf(0.2f to 0.5f, 0.8f to 0.5f)),
            p("J", "EN", false, 1..2, false, 0.2f, 1.2f, listOf(0.75f to 0.05f, 0.75f to 0.75f, 0.45f to 0.95f, 0.15f to 0.75f)),
            p("K", "EN", false, 2..3, false, 0.35f, 1.5f, listOf(0.2f to 0.05f, 0.2f to 0.95f), listOf(0.8f to 0.05f, 0.2f to 0.5f, 0.85f to 0.95f)),
            p("L", "EN", false, 1..2, false, 0.3f, 1.6f, listOf(0.2f to 0.05f, 0.2f to 0.9f, 0.85f to 0.9f)),
            p("M", "EN", false, 1..4, false, 0.5f, 2.0f, listOf(0.1f to 0.95f, 0.15f to 0.1f, 0.5f to 0.6f, 0.85f to 0.1f, 0.9f to 0.95f)),
            p("N", "EN", false, 1..3, false, 0.35f, 1.6f, listOf(0.18f to 0.95f, 0.18f to 0.08f, 0.82f to 0.95f, 0.82f to 0.08f)),
            p("O", "EN", false, 1..1, false, 0.45f, 1.7f, listOf(0.5f to 0.05f, 0.12f to 0.5f, 0.5f to 0.95f, 0.88f to 0.5f, 0.5f to 0.05f)),
            p("P", "EN", false, 1..2, false, 0.3f, 1.3f, listOf(0.2f to 0.05f, 0.2f to 0.95f), listOf(0.2f to 0.05f, 0.85f to 0.25f, 0.2f to 0.52f)),
            p("Q", "EN", false, 2..2, false, 0.45f, 1.7f, listOf(0.5f to 0.05f, 0.12f to 0.5f, 0.5f to 0.9f, 0.88f to 0.5f, 0.5f to 0.05f), listOf(0.55f to 0.65f, 0.92f to 0.95f)),
            p("R", "EN", false, 2..3, false, 0.35f, 1.4f, listOf(0.2f to 0.05f, 0.2f to 0.95f), listOf(0.2f to 0.05f, 0.82f to 0.25f, 0.2f to 0.5f, 0.85f to 0.95f)),
            p("S", "EN", false, 1..1, false, 0.3f, 1.4f, listOf(0.82f to 0.15f, 0.42f to 0.05f, 0.2f to 0.3f, 0.8f to 0.68f, 0.45f to 0.95f, 0.15f to 0.82f)),
            p("T", "EN", false, 2..2, true, 0.35f, 1.7f, listOf(0.1f to 0.08f, 0.9f to 0.08f), listOf(0.5f to 0.08f, 0.5f to 0.95f)),
            p("U", "EN", false, 1..1, false, 0.35f, 1.6f, listOf(0.15f to 0.08f, 0.2f to 0.8f, 0.5f to 0.95f, 0.8f to 0.8f, 0.85f to 0.08f)),
            p("V", "EN", false, 1..2, false, 0.35f, 1.7f, listOf(0.12f to 0.08f, 0.5f to 0.92f, 0.88f to 0.08f)),
            p("W", "EN", false, 1..4, false, 0.55f, 2.2f, listOf(0.08f to 0.1f, 0.28f to 0.92f, 0.5f to 0.45f, 0.72f to 0.92f, 0.92f to 0.1f)),
            p("X", "EN", false, 2..2, false, 0.4f, 1.7f, listOf(0.12f to 0.08f, 0.88f to 0.92f), listOf(0.88f to 0.08f, 0.12f to 0.92f)),
            p("Y", "EN", false, 2..3, false, 0.35f, 1.5f, listOf(0.15f to 0.08f, 0.5f to 0.5f, 0.85f to 0.08f), listOf(0.5f to 0.5f, 0.5f to 0.95f)),
            p("Z", "EN", false, 1..3, true, 0.4f, 1.7f, listOf(0.12f to 0.08f, 0.88f to 0.08f, 0.12f to 0.92f, 0.88f to 0.92f)),

            // Lowercase distinct shapes
            p("a", "EN", false, 1..2, false, 0.45f, 1.6f, listOf(0.75f to 0.3f, 0.3f to 0.25f, 0.15f to 0.6f, 0.45f to 0.9f, 0.78f to 0.55f, 0.82f to 0.92f)),
            p("e", "EN", false, 1..1, false, 0.45f, 1.6f, listOf(0.2f to 0.55f, 0.82f to 0.5f, 0.65f to 0.2f, 0.22f to 0.45f, 0.35f to 0.9f, 0.82f to 0.85f)),
            p("i", "EN", false, 2..2, false, 0.1f, 0.7f, listOf(0.5f to 0.12f, 0.5f to 0.16f), listOf(0.5f to 0.35f, 0.5f to 0.95f)),
            p("m", "EN", false, 1..2, false, 0.65f, 2.5f, listOf(0.1f to 0.9f, 0.15f to 0.35f, 0.45f to 0.4f, 0.5f to 0.9f, 0.75f to 0.35f, 0.9f to 0.9f)),
            p("n", "EN", false, 1..1, false, 0.4f, 1.7f, listOf(0.2f to 0.92f, 0.22f to 0.32f, 0.55f to 0.25f, 0.82f to 0.45f, 0.82f to 0.92f)),
            p("r", "EN", false, 1..2, false, 0.3f, 1.3f, listOf(0.25f to 0.92f, 0.25f to 0.3f, 0.55f to 0.2f, 0.82f to 0.32f)),

            // Digits 0-9
            p("0", "123", false, 1..1, false, 0.35f, 1.3f, listOf(0.5f to 0.05f, 0.15f to 0.5f, 0.5f to 0.95f, 0.85f to 0.5f, 0.5f to 0.05f)),
            p("1", "123", false, 1..2, false, 0.1f, 0.85f, listOf(0.3f to 0.25f, 0.55f to 0.06f, 0.55f to 0.95f)),
            p("2", "123", false, 1..2, false, 0.35f, 1.5f, listOf(0.2f to 0.25f, 0.55f to 0.06f, 0.82f to 0.32f, 0.18f to 0.92f, 0.88f to 0.92f)),
            p("3", "123", false, 1..1, false, 0.3f, 1.3f, listOf(0.2f to 0.15f, 0.78f to 0.22f, 0.42f to 0.48f, 0.82f to 0.74f, 0.22f to 0.9f)),
            p("4", "123", false, 1..2, false, 0.35f, 1.5f, listOf(0.68f to 0.08f, 0.15f to 0.62f, 0.88f to 0.62f), listOf(0.68f to 0.08f, 0.68f to 0.95f)),
            p("5", "123", false, 1..2, true, 0.35f, 1.4f, listOf(0.8f to 0.08f, 0.25f to 0.08f, 0.25f to 0.45f, 0.8f to 0.65f, 0.25f to 0.92f)),
            p("6", "123", false, 1..1, false, 0.35f, 1.3f, listOf(0.75f to 0.1f, 0.22f to 0.55f, 0.5f to 0.94f, 0.82f to 0.7f, 0.32f to 0.58f)),
            p("7", "123", false, 1..2, true, 0.35f, 1.4f, listOf(0.15f to 0.08f, 0.85f to 0.08f, 0.38f to 0.95f)),
            p("8", "123", false, 1..2, false, 0.3f, 1.2f, listOf(0.5f to 0.06f, 0.22f to 0.28f, 0.78f to 0.72f, 0.5f to 0.94f, 0.22f to 0.72f, 0.78f to 0.28f, 0.5f to 0.06f)),
            p("9", "123", false, 1..2, false, 0.3f, 1.3f, listOf(0.75f to 0.35f, 0.42f to 0.06f, 0.2f to 0.32f, 0.75f to 0.38f, 0.72f to 0.95f)),
            p("?", "Sym", false, 2..2, false, 0.25f, 1.1f, listOf(0.25f to 0.22f, 0.55f to 0.06f, 0.8f to 0.32f, 0.5f to 0.65f), listOf(0.5f to 0.88f, 0.5f to 0.94f)),
            p("+", "Sym", false, 2..2, false, 0.5f, 1.8f, listOf(0.5f to 0.15f, 0.5f to 0.85f), listOf(0.15f to 0.5f, 0.85f to 0.5f)),

            // Core Nepali Devanagari Letters & Numerals (Shirorekha + distinctive shapes)
            p("क", "नेपाली", true, 2..4, true, 0.45f, 1.8f, listOf(0.08f to 0.12f, 0.92f to 0.12f), listOf(0.5f to 0.12f, 0.5f to 0.92f), listOf(0.5f to 0.45f, 0.15f to 0.38f, 0.15f to 0.72f, 0.5f to 0.55f, 0.88f to 0.45f, 0.82f to 0.78f)),
            p("ख", "नेपाली", true, 2..4, true, 0.45f, 1.8f, listOf(0.08f to 0.12f, 0.92f to 0.12f), listOf(0.22f to 0.22f, 0.4f to 0.48f, 0.18f to 0.7f, 0.78f to 0.88f), listOf(0.8f to 0.12f, 0.8f to 0.92f)),
            p("ग", "नेपाली", true, 2..4, true, 0.45f, 1.7f, listOf(0.08f to 0.12f, 0.92f to 0.12f), listOf(0.35f to 0.15f, 0.35f to 0.65f, 0.15f to 0.55f), listOf(0.75f to 0.12f, 0.75f to 0.92f)),
            p("च", "नेपाली", true, 2..4, true, 0.45f, 1.8f, listOf(0.08f to 0.12f, 0.92f to 0.12f), listOf(0.15f to 0.48f, 0.5f to 0.48f, 0.35f to 0.75f, 0.78f to 0.68f), listOf(0.78f to 0.12f, 0.78f to 0.92f)),
            p("ज", "नेपाली", true, 2..4, true, 0.45f, 1.8f, listOf(0.08f to 0.12f, 0.92f to 0.12f), listOf(0.15f to 0.55f, 0.32f to 0.82f, 0.55f to 0.52f, 0.78f to 0.52f), listOf(0.78f to 0.12f, 0.78f to 0.92f)),
            p("त", "नेपाली", true, 2..3, true, 0.45f, 1.7f, listOf(0.08f to 0.12f, 0.92f to 0.12f), listOf(0.75f to 0.12f, 0.75f to 0.92f), listOf(0.75f to 0.48f, 0.22f to 0.52f, 0.24f to 0.88f)),
            p("न", "नेपाली", true, 2..3, true, 0.45f, 1.7f, listOf(0.08f to 0.12f, 0.92f to 0.12f), listOf(0.78f to 0.12f, 0.78f to 0.92f), listOf(0.78f to 0.48f, 0.2f to 0.48f, 0.25f to 0.68f)),
            p("प", "नेपाली", true, 2..3, true, 0.45f, 1.7f, listOf(0.08f to 0.12f, 0.92f to 0.12f), listOf(0.25f to 0.15f, 0.25f to 0.62f, 0.78f to 0.62f), listOf(0.78f to 0.12f, 0.78f to 0.92f)),
            p("म", "नेपाली", true, 2..4, true, 0.45f, 1.8f, listOf(0.08f to 0.12f, 0.92f to 0.12f), listOf(0.28f to 0.15f, 0.28f to 0.65f, 0.18f to 0.58f, 0.78f to 0.58f), listOf(0.78f to 0.12f, 0.78f to 0.92f)),
            p("य", "नेपाली", true, 2..3, true, 0.45f, 1.7f, listOf(0.08f to 0.12f, 0.92f to 0.12f), listOf(0.28f to 0.15f, 0.45f to 0.45f, 0.22f to 0.72f, 0.78f to 0.72f), listOf(0.78f to 0.12f, 0.78f to 0.92f)),
            p("र", "नेपाली", true, 2..2, true, 0.35f, 1.5f, listOf(0.12f to 0.12f, 0.88f to 0.12f), listOf(0.55f to 0.14f, 0.62f to 0.45f, 0.25f to 0.55f, 0.75f to 0.92f)),
            p("ल", "नेपाली", true, 2..4, true, 0.45f, 1.8f, listOf(0.08f to 0.12f, 0.92f to 0.12f), listOf(0.78f to 0.12f, 0.78f to 0.92f), listOf(0.22f to 0.82f, 0.18f to 0.48f, 0.48f to 0.58f, 0.78f to 0.48f)),
            p("व", "नेपाली", true, 2..3, true, 0.45f, 1.7f, listOf(0.08f to 0.12f, 0.92f to 0.12f), listOf(0.75f to 0.12f, 0.75f to 0.92f), listOf(0.75f to 0.4f, 0.25f to 0.48f, 0.25f to 0.72f, 0.75f to 0.72f)),
            p("स", "नेपाली", true, 3..5, true, 0.45f, 1.9f, listOf(0.08f to 0.12f, 0.92f to 0.12f), listOf(0.25f to 0.15f, 0.35f to 0.48f, 0.15f to 0.55f, 0.42f to 0.9f), listOf(0.42f to 0.55f, 0.78f to 0.55f), listOf(0.78f to 0.12f, 0.78f to 0.92f)),
            p("ह", "नेपाली", true, 2..3, true, 0.4f, 1.6f, listOf(0.1f to 0.12f, 0.9f to 0.12f), listOf(0.55f to 0.14f, 0.55f to 0.32f, 0.25f to 0.45f, 0.7f to 0.58f, 0.25f to 0.72f, 0.65f to 0.94f)),
            p("अ", "नेपाली", true, 2..5, true, 0.5f, 2.0f, listOf(0.45f to 0.12f, 0.92f to 0.12f), listOf(0.22f to 0.28f, 0.52f to 0.45f, 0.2f to 0.65f, 0.52f to 0.88f), listOf(0.5f to 0.55f, 0.8f to 0.55f), listOf(0.8f to 0.12f, 0.8f to 0.92f)),
            p("१", "नेपाली", true, 1..2, false, 0.2f, 1.2f, listOf(0.62f to 0.22f, 0.32f to 0.12f, 0.25f to 0.42f, 0.62f to 0.35f, 0.65f to 0.92f)),
            p("२", "नेपाली", true, 1..2, false, 0.35f, 1.5f, listOf(0.25f to 0.25f, 0.58f to 0.1f, 0.78f to 0.42f, 0.25f to 0.58f, 0.78f to 0.92f)),
            p("०", "नेपाली", true, 1..1, false, 0.5f, 1.5f, listOf(0.5f to 0.15f, 0.18f to 0.5f, 0.5f to 0.85f, 0.82f to 0.5f, 0.5f to 0.15f))
        )
    }
}
