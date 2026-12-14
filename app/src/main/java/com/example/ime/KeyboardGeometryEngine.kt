package com.example.ime

import com.example.core.data.KeyboardConfigState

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
    val keyRowHeightDp: Float,
    val keyGridHeightDp: Float,
    val horizontalSpacingDp: Float,
    val verticalSpacingDp: Float,
    val rowSideInsetDp: Float,
    val keyWidthScale: Float,
    val alphabetFontSizeSp: Float,
    val actionLabelFontSizeSp: Float,
    val subLabelFontSizeSp: Float,
    val actionIconSizeDp: Float,
    val rowCount: Int
)

/**
 * Single source of truth for MindSparQ Keyboard dimensions across both the in-app
 * live preview and the system Android InputMethodService.
 *
 * Replaces the fixed 5-row divisor formula so Number Row ON/OFF, Keyboard Height,
 * Key Height, Key Width scaling, and Alphabet / Sub-Label / Action icon sizing all
 * respond cleanly and predictably without clipping or overlap.
 */
object KeyboardGeometryEngine {

    const val PREDICTION_STRIP_HEIGHT_DP = 34f
    const val GRID_VERTICAL_PADDING_DP = 8f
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

        val widthFraction = if (config.oneHandedMode != com.example.core.data.OneHandedMode.OFF) {
            geom.keyboardWidthPercent.coerceIn(0.65f, 0.84f)
        } else {
            geom.keyboardWidthPercent.coerceIn(0.65f, 1.0f)
        }

        val boardMargin = geom.keyboardPaddingDp.coerceIn(0f, 24f)
        val boardWidthDp = ((availableWindowWidthDp * widthFraction) - (boardMargin * 2f)).coerceAtLeast(200f)

        val hSpacing = geom.horizontalSpacingDp.coerceIn(1f, 10f)
        val vSpacing = geom.verticalSpacingDp.coerceIn(1f, 10f)
        val toolbarHeight = config.toolbarHeightDp.coerceIn(36f, 68f)
        val chromeHeight = toolbarHeight + PREDICTION_STRIP_HEIGHT_DP + extraQuickStripDp + GRID_VERTICAL_PADDING_DP
        val totalGapsHeight = vSpacing * (safeRows - 1).coerceAtLeast(0)

        // Respect keyHeightDp directly; only cap if explicit window constraint is very tight (e.g. landscape)
        val maxWindowCapRowH = if (availableWindowHeightDp > 120f) {
            ((availableWindowHeightDp - chromeHeight - totalGapsHeight) / safeRows).coerceIn(MIN_ROW_HEIGHT_DP, MAX_ROW_HEIGHT_DP)
        } else {
            MAX_ROW_HEIGHT_DP
        }
        val keyRowHeight = geom.keyHeightDp.coerceIn(MIN_ROW_HEIGHT_DP, MAX_ROW_HEIGHT_DP)
            .coerceAtMost(maxWindowCapRowH)

        val gridHeight = (keyRowHeight * safeRows) + totalGapsHeight + GRID_VERTICAL_PADDING_DP
        val naturalBoardHeight = (chromeHeight + gridHeight).coerceIn(MIN_BOARD_HEIGHT_DP, MAX_BOARD_HEIGHT_DP)

        // When keyboardHeightDp is customized larger than naturalBoardHeight, expand cleanly
        val totalBoardHeight = maxOf(
            naturalBoardHeight,
            geom.keyboardHeightDp.coerceIn(MIN_BOARD_HEIGHT_DP, MAX_BOARD_HEIGHT_DP)
        ).let { target ->
            if (availableWindowHeightDp > 120f) target.coerceAtMost(availableWindowHeightDp) else target
        }

        // Individual key width scaling: <1f narrows keycaps inside rows cleanly; >1f widens keys via tighter side padding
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

        val maxFontForRow = (keyRowHeight * 0.56f).coerceIn(14f, 34f)
        val alphabetFontSp = geom.alphabetFontSizeSp.coerceIn(13f, 34f).coerceAtMost(maxFontForRow)
        val actionLabelFontSp = (alphabetFontSp * 0.60f).coerceIn(11f, 17f)
        val subLabelFontSp = geom.subLabelFontSizeSp.coerceIn(7f, 14f).coerceAtMost((keyRowHeight * 0.25f).coerceAtLeast(7f))
        val actionIconSizeDp = geom.actionIconSizeDp.coerceIn(16f, 30f).coerceAtMost((keyRowHeight * 0.58f).coerceAtLeast(16f))

        return ResolvedKeyboardGeometry(
            boardWidthDp = boardWidthDp,
            totalBoardHeightDp = totalBoardHeight,
            toolbarHeightDp = toolbarHeight,
            predictionStripHeightDp = PREDICTION_STRIP_HEIGHT_DP,
            keyRowHeightDp = keyRowHeight,
            keyGridHeightDp = gridHeight,
            horizontalSpacingDp = effectiveHSpacing,
            verticalSpacingDp = vSpacing,
            rowSideInsetDp = rowSideInsetDp,
            keyWidthScale = widthScale,
            alphabetFontSizeSp = alphabetFontSp,
            actionLabelFontSizeSp = actionLabelFontSp,
            subLabelFontSizeSp = subLabelFontSp,
            actionIconSizeDp = actionIconSizeDp,
            rowCount = safeRows
        )
    }

    /**
     * Synchronizes keyboardHeightDp and keyHeightDp when the user drags the Overall Keyboard Height slider.
     */
    fun applyKeyboardHeightChange(
        current: KeyboardConfigState,
        newKeyboardHeightDp: Float,
        activeRowCount: Int
    ): KeyboardConfigState {
        val safeRows = activeRowCount.coerceAtLeast(4)
        val clampedBoardH = newKeyboardHeightDp.coerceIn(MIN_BOARD_HEIGHT_DP, 460f)
        val chrome = current.toolbarHeightDp + PREDICTION_STRIP_HEIGHT_DP + GRID_VERTICAL_PADDING_DP
        val gaps = current.verticalSpacingDp * (safeRows - 1)
        val derivedKeyH = ((clampedBoardH - chrome - gaps) / safeRows).coerceIn(MIN_ROW_HEIGHT_DP, MAX_ROW_HEIGHT_DP)
        return current.copy(
            keyboardHeightDp = clampedBoardH,
            keyHeightDp = derivedKeyH
        )
    }

    /**
     * Synchronizes keyHeightDp and keyboardHeightDp when the user drags the Key Height slider.
     */
    fun applyKeyHeightChange(
        current: KeyboardConfigState,
        newKeyHeightDp: Float,
        activeRowCount: Int
    ): KeyboardConfigState {
        val safeRows = activeRowCount.coerceAtLeast(4)
        val clampedKeyH = newKeyHeightDp.coerceIn(MIN_ROW_HEIGHT_DP, MAX_ROW_HEIGHT_DP)
        val chrome = current.toolbarHeightDp + PREDICTION_STRIP_HEIGHT_DP + GRID_VERTICAL_PADDING_DP
        val gaps = current.verticalSpacingDp * (safeRows - 1)
        val derivedBoardH = (chrome + (clampedKeyH * safeRows) + gaps).coerceIn(MIN_BOARD_HEIGHT_DP, 460f)
        return current.copy(
            keyHeightDp = clampedKeyH,
            keyboardHeightDp = derivedBoardH
        )
    }
}
