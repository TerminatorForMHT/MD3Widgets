package com.nook.widgets.design

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Material 3 type scale (15 roles). Sizes never get invented per widget.
 * [emphasized] raises weight and slightly tightens tracking, keeping the size.
 */
enum class TypeRole(
    val value: Float,
    val lineHeight: Float,
    val weight: Int,
) {
    DisplayLarge(57f, 64f, 400),
    DisplayMedium(45f, 52f, 400),
    DisplaySmall(36f, 44f, 400),
    HeadlineLarge(32f, 40f, 400),
    HeadlineMedium(28f, 36f, 400),
    HeadlineSmall(24f, 32f, 400),
    TitleLarge(22f, 28f, 400),
    TitleMedium(16f, 24f, 500),
    TitleSmall(14f, 20f, 500),
    BodyLarge(16f, 24f, 400),
    BodyMedium(14f, 20f, 400),
    BodySmall(12f, 16f, 400),
    LabelLarge(14f, 20f, 500),
    LabelMedium(12f, 16f, 500),
    LabelSmall(11f, 16f, 500);

    fun emphasizedWeight(): Int = (weight + 100).coerceAtMost(700)

    fun compose(emphasized: Boolean = false): TextStyle = TextStyle(
        fontSize = value.sp,
        lineHeight = lineHeight.sp,
        fontWeight = FontWeight(if (emphasized) emphasizedWeight() else weight),
        letterSpacing = (if (emphasized) -0.2f else 0f).sp,
    )
}

/** M3 corner scale. No ad-hoc values. */
object NookCorners {
    val none = 0
    val extraSmall = 4
    val small = 8
    val medium = 12
    val large = 16
    val largeIncreased = 20
    val extraLarge = 28
    val extraLargeIncreased = 32
    val extraExtraLarge = 48
}

/** Expressive motion tokens: spring-ish curves from the design spec. */
object NookMotion {
    const val FAST_SPATIAL = 350
    const val DEFAULT_SPATIAL = 500
    const val SLOW_SPATIAL = 650
    const val FAST_EFFECTS = 150
    const val DEFAULT_EFFECTS = 200
}

/** Spacing scale: 4dp grid. */
object NookSpacing {
    val quarter = 4
    val half = 8
    val threeQuarter = 12
    val one = 16
    val oneAndHalf = 24
    val two = 32
    val three = 48
}
