/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.firmwareversion

import android.graphics.Path
import androidx.core.graphics.PathParser

/** The letters and the outline of the Synkaeon logo, to draw them in the colors of a page. */
internal object SynkaeonWordmark {
    const val LEFT = 38.8f
    const val TOP = 15f
    const val WIDTH = 739.8f
    const val HEIGHT = 100f

    val outline: Path by lazy { parse(OUTLINE) }
    val synk: Path by lazy { parse(SYNK) }
    val aeon: Path by lazy { parse(AEON) }

    private fun parse(data: String): Path =
        PathParser.createPathFromPathData(data).apply { fillType = Path.FillType.EVEN_ODD }

    private const val OUTLINE =
        "M66.8 69.3L0 130L132 130L164 104.8L157.3 130L763.3 130L798.2 0L541.4 0L523.6 14.1" +
        "L513.2 0L102.4 0L73.9 23.2L63 64.2ZM130.6 126L171 94.2L162.5 126L760.3 126L793 4" +
        "L542.8 4L522.8 19.8L511.2 4L103.8 4L77.5 25.3L67.4 63.3L72.2 69.9L10.4 126Z"
    private const val SYNK =
        "M107.6 15L87.3 31L79.3 61L91 77L125 77L121.3 91L65.3 91L38.8 115L126.8 115" +
        "L147.1 99L155.2 69L143.4 53L109.4 53L113.2 39L161.2 39L175.7 25.8L166.3 61" +
        "L178 77L187 77L176.8 115L204.8 115L215 77L224 77L244.3 61L256.6 15L228.6 15" +
        "L218.7 52L196.7 52L206.6 15L187.6 15L178.6 15ZM266.8 115L279.7 67L291.8 115" +
        "L318.8 115L345.6 15L317.6 15L304.8 63L292.6 15L265.6 15L238.8 115ZM355.8 115" +
        "L366 77L375.8 115L409.8 115L395.5 64L436.6 15L402.6 15L373 51L382.6 15" +
        "L354.6 15L327.8 115Z"
    private const val AEON =
        "M416.8 115L444.8 115L450.7 93L472.7 93L466.8 115L494.8 115L517.3 31L505.6 15" +
        "L463.6 15L438.3 35ZM479.2 69L457.2 69L465.2 39L487.2 39ZM503.8 115L573.8 115" +
        "L586.3 91L538.3 91L542 77L572 77L584.4 53L548.4 53L552.2 39L594.2 39L606.6 15" +
        "L546.6 15L526.3 31ZM589.1 99L600.8 115L646.8 115L667.1 99L685.3 31L673.6 15" +
        "L627.6 15L607.3 31ZM641.3 91L619.3 91L633.2 39L655.2 39ZM699.8 115L712.7 67" +
        "L724.8 115L751.8 115L778.6 15L750.6 15L737.8 63L725.6 15L698.6 15L671.8 115Z"
}
