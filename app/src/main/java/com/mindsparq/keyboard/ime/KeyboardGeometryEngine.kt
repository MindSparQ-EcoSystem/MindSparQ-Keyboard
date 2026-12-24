package com.mindsparq.keyboard.ime

import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.data.OneHandedMode

data class KeyboardGeometryConfig(
    val keyboardHeightDp: Float,
    val keyboardWidthPercent: Float,
    val keyHeightDp: Float,
    val keyWidthScale: Float,
    val alphabetFontSizeSp: Float,
    val subLabelFontSizeSp: Float,
    val actionIconSizeDp: Float,
    val horizontalSpacingDp: Float,
    val verticalSpacingDp: Float,
    val keyboardPaddingDp: Float
) {
    companion object {
        fun fromState(config: KeyboardConfigState): KeyboardGeometryConfig = KeyboardGeometryConfig(
            keyboardHeightDp = config.keyboardHeightDp,
            keyboardWidthPercent = config.keyboardWidthPercent,
            keyHeightDp = config.keyHeightDp,
            keyWidthScale = config.keyWidthScale,
            alphabetFontSizeSp = config.keyFontSizeSp,
            subLabelFontSizeSp = config.subLabelFontSizeSp,
            actionIconSizeDp = config.actionIconSizeDp,
            horizontalSpacingDp = config.keySpacingDp,
            verticalSpacingDp = config.verticalSpacingDp,
            keyboardPaddingDp = config.horizontalMarginDp
        )
    }
}

data class ResolvedKeyboardGeometry(
    val boardWidthDp: Float,
    val totalBoardHeightDp: Float,
    val toolbarHeightDp: Float,
    val predictionStripHeightDp: Float,
    val rowSlotHeightDp: Float,
    val keyRowHeightDp: Float,
    val keyGridHeightDp: Float,
    val horizontalSpacingDp: Float,
    val verticalSpacingDp: Float,
    val rowSideInsetDp: Float,
    val unitKeyWidthDp: Float,
    val nineKeyRowSideInsetDp: Float,
    val sevenKeySideActionWidthDp: Float,
    val keyWidthScale: Float,
    val alphabetFontSizeSp: Float,
    val actionLabelFontSizeSp: Float,
    val subLabelFontSizeSp: Float,
    val actionIconSizeDp: Float,
    val numericPadFontSizeSp: Float,
    val numericPadSubLabelFontSizeSp: Float,
    val rowCount: Int
)

/**
 * Single source of truth for MindSparQ Keyboard dimensions across both the in-app
 * live preview and the system Android InputMethodService.
 *
 * - Overall Keyboard Height (`keyboardHeightDp`) and Individual Key Height (`keyHeightDp`)
 *   and Key Width Scale (`keyWidthScale`) operate strictly independently so adjusting one
 *   slider never mutates another slider.
 * - Computes exact uniform `unitKeyWidthDp`, 9-key row half-key inset, and 7-key row
 *   Shift/Backspace widths so every letter keycap across Q-P, A-L, and Z-M is identical.
 */
object KeyboardGeometryEngine {

    const val PREDICTION_STRIP_HEIGHT_DP = 34f
    const val GRID_VERTICAL_PADDING_DP = 8f
    const val DEFAULT_KEY_HEIGHT_DP = 54f
    const val MIN_ROW_HEIGHT_DP = 34f
    const val MAX_ROW_HEIGHT_DP = 76f
    const val MIN_BOARD_HEIGHT_DP = 190f
    const val MAX_BOARD_HEIGHT_DP = 490f

    fun resolve(
        config: KeyboardConfigState,
        rowCount: Int,
        availableWindowWidthDp: Float,
        availableWindowHeightDp: Float = 0f,
        extraQuickStripDp: Float = 0f
    ): ResolvedKeyboardGeometry {
        val geom = KeyboardGeometryConfig.fromState(config)
        val safeRows = rowCount.coerceAtLeast(1)

        val widthFraction = when {
            config.floatingModeEnabled -> geom.keyboardWidthPercent.coerceIn(0.65f, 0.88f)
            config.oneHandedMode != OneHandedMode.OFF -> geom.keyboardWidthPercent.coerceIn(0.65f, 0.84f)
            else -> geom.keyboardWidthPercent.coerceIn(0.65f, 1.0f)
        }

        val boardMargin = geom.keyboardPaddingDp.coerceIn(0f, 24f)
        val rawBoardWidth = ((availableWindowWidthDp * widthFraction) - (boardMargin * 2f)).coerceAtLeast(200f)
        val boardWidthDp = if (config.floatingModeEnabled) rawBoardWidth.coerceAtMost(372f) else rawBoardWidth

        val hSpacing = geom.horizontalSpacingDp.coerceIn(1f, 10f)
        val vSpacing = geom.verticalSpacingDp.coerceIn(1f, 10f)
        val toolbarHeight = config.toolbarHeightDp.coerceIn(36f, 68f)
        val chromeHeight = toolbarHeight + PREDICTION_STRIP_HEIGHT_DP + extraQuickStripDp + GRID_VERTICAL_PADDING_DP
        val totalGapsHeight = vSpacing * (safeRows - 1).coerceAtLeast(0)

        val requestedBoardH = geom.keyboardHeightDp.coerceIn(MIN_BOARD_HEIGHT_DP, MAX_BOARD_HEIGHT_DP)
        val boardSlotHeight = ((requestedBoardH - chromeHeight - totalGapsHeight) / safeRows)
            .coerceIn(MIN_ROW_HEIGHT_DP, MAX_ROW_HEIGHT_DP)

        // Independent keycap height relative to default keyHeightDp (54dp) without mutating keyboardHeightDp
        val keyHeightDelta = geom.keyHeightDp.coerceIn(MIN_ROW_HEIGHT_DP, MAX_ROW_HEIGHT_DP) - DEFAULT_KEY_HEIGHT_DP
        val maxWindowCapRowH = if (availableWindowHeightDp > 120f) {
            ((availableWindowHeightDp - chromeHeight - totalGapsHeight) / safeRows)
                .coerceIn(MIN_ROW_HEIGHT_DP, MAX_ROW_HEIGHT_DP)
        } else {
            MAX_ROW_HEIGHT_DP
        }

        val keyRowHeight = (boardSlotHeight + keyHeightDelta)
            .coerceIn(MIN_ROW_HEIGHT_DP, MAX_ROW_HEIGHT_DP)
            .coerceAtMost(maxWindowCapRowH)
        val rowSlotHeight = maxOf(boardSlotHeight, keyRowHeight).coerceAtMost(maxWindowCapRowH)

        val gridHeight = (rowSlotHeight * safeRows) + totalGapsHeight + GRID_VERTICAL_PADDING_DP
        val totalBoardHeight = maxOf(requestedBoardH, chromeHeight + gridHeight)
            .coerceIn(MIN_BOARD_HEIGHT_DP, MAX_BOARD_HEIGHT_DP)
            .let { target ->
                if (availableWindowHeightDp > 120f) target.coerceAtMost(availableWindowHeightDp) else target
            }

        // Independent key width scaling inside rows
        val widthScale = geom.keyWidthScale.coerceIn(0.78f, 1.18f)
        val rowSideInsetDp = if (widthScale < 1f) {
            ((boardWidthDp * (1f - widthScale)) * 0.45f).coerceIn(0f, 44f)
        } else {
            0f
        }
        val effectiveHSpacing = if (widthScale > 1f) {
            (hSpacing / widthScale).coerceAtLeast(0.8f)
        } else {
            hSpacing
        }

        val rowContentWidth = (boardWidthDp - (effectiveHSpacing * 2f) - (rowSideInsetDp * 2f)).coerceAtLeast(180f)
        val unitKeyWidthDp = ((rowContentWidth - (effectiveHSpacing * 9f)) / 10f).coerceAtLeast(16f)
        val nineKeyRowSideInsetDp = ((unitKeyWidthDp + effectiveHSpacing) / 2f).coerceAtLeast(0f)
        val sevenKeySideActionWidthDp = ((unitKeyWidthDp * 1.5f) + (effectiveHSpacing * 0.5f)).coerceAtLeast(24f)

        // Uniform typography across ALL character keys in all rows
        val maxFontForRow = (keyRowHeight * 0.56f).coerceIn(14f, 34f)
        val alphabetFontSp = geom.alphabetFontSizeSp.coerceIn(13f, 34f).coerceAtMost(maxFontForRow)
        val actionLabelFontSp = (alphabetFontSp * 0.58f).coerceIn(11f, 16f)
        val subLabelFontSp = geom.subLabelFontSizeSp.coerceIn(7f, 14f).coerceAtMost((keyRowHeight * 0.24f).coerceAtLeast(7f))
        val actionIconSizeDp = geom.actionIconSizeDp.coerceIn(16f, 30f).coerceAtMost((keyRowHeight * 0.56f).coerceAtLeast(16f))
        val numericPadMaxFont = (keyRowHeight * 0.68f).coerceIn(28f, 42f)
        val numericPadFontSp = maxOf(alphabetFontSp * 1.45f, keyRowHeight * 0.54f).coerceIn(28f, numericPadMaxFont)
        val numericPadSubLabelFontSp = (subLabelFontSp * 1.25f).coerceIn(10f, 13.5f)

        return ResolvedKeyboardGeometry(
            boardWidthDp = boardWidthDp,
            totalBoardHeightDp = totalBoardHeight,
            toolbarHeightDp = toolbarHeight,
            predictionStripHeightDp = PREDICTION_STRIP_HEIGHT_DP,
            rowSlotHeightDp = rowSlotHeight,
            keyRowHeightDp = keyRowHeight,
            keyGridHeightDp = gridHeight,
            horizontalSpacingDp = effectiveHSpacing,
            verticalSpacingDp = vSpacing,
            rowSideInsetDp = rowSideInsetDp,
            unitKeyWidthDp = unitKeyWidthDp,
            nineKeyRowSideInsetDp = nineKeyRowSideInsetDp,
            sevenKeySideActionWidthDp = sevenKeySideActionWidthDp,
            keyWidthScale = widthScale,
            alphabetFontSizeSp = alphabetFontSp,
            actionLabelFontSizeSp = actionLabelFontSp,
            subLabelFontSizeSp = subLabelFontSp,
            actionIconSizeDp = actionIconSizeDp,
            numericPadFontSizeSp = numericPadFontSp,
            numericPadSubLabelFontSizeSp = numericPadSubLabelFontSp,
            rowCount = safeRows
        )
    }
}
