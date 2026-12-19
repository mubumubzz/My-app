package com.example.util

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp

object Code39Barcode {
    private val MAP = mapOf(
        '0' to "nnnwwnwnn", '1' to "wnnwnnnnw", '2' to "nnwwnnnnw", '3' to "wnwwnnnnn",
        '4' to "nnnwwnnnw", '5' to "wnnwwnnnn", '6' to "nnwwwnnnn", '7' to "nnnwnnwnw",
        '8' to "wnnwnnwnn", '9' to "nnwwnnwnn", 'A' to "wnnnnwnnw", 'B' to "nnwnnwnnw",
        'C' to "wnwnnwnnn", 'D' to "nnnnwwnnw", 'E' to "wnnnwwnnn", 'F' to "nnwnwwnnn",
        'G' to "nnnnnwwnw", 'H' to "wnnnnwwnn", 'I' to "nnwnnwwnn", 'J' to "nnnnwwwnn",
        'K' to "wnnnnnnww", 'L' to "nnwnnnnww", 'M' to "wnwnnnnwn", 'N' to "nnnnwnnww",
        'O' to "wnnnwnnwn", 'P' to "nnwnwnnwn", 'Q' to "nnnnnnwww", 'R' to "wnnnnnwwn",
        'S' to "nnwnnnwwn", 'T' to "nnnnwnwwn", 'U' to "wwnnnnnnw", 'V' to "nwwnnnnnw",
        'W' to "wwwnnnnnn", 'X' to "nwnnwnnnw", 'Y' to "wwnnwnnnn", 'Z' to "nwwnwnnnn",
        '-' to "nwnnnnwnw", '.' to "wwnnnnwnn", ' ' to "nwwnnnwnn", '*' to "nwnnwnwnn"
    )

    fun sanitize(raw: String): String {
        val clean = raw.uppercase().filter { it in MAP && it != '*' }
        return clean.ifEmpty { "890100101" }
    }

    fun computeBars(raw: String): Pair<Int, List<Pair<Int, Int>>> {
        val encoded = "*${sanitize(raw)}*"
        var x = 4
        val bars = mutableListOf<Pair<Int, Int>>()
        for (ch in encoded) {
            val pattern = MAP[ch] ?: MAP.getValue('0')
            for (j in 0 until 9) {
                val w = if (pattern[j] == 'w') 3 else 1
                if (j % 2 == 0) {
                    bars.add(x to w)
                }
                x += w
            }
            x += 1
        }
        return (x + 4) to bars
    }

    fun generateSvg(raw: String, height: Int = 34): String {
        val (totalW, bars) = computeBars(raw)
        val rects = bars.joinToString("") { (x, w) ->
            "<rect x=\"$x\" y=\"0\" width=\"$w\" height=\"$height\" fill=\"#000\"/>"
        }
        return "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 $totalW $height\" width=\"100%\" height=\"$height\" preserveAspectRatio=\"none\">$rects</svg>"
    }

    fun drawOnCanvas(
        canvas: android.graphics.Canvas,
        raw: String,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        barColor: Int = android.graphics.Color.BLACK
    ) {
        val (totalW, bars) = computeBars(raw)
        val bgPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            style = android.graphics.Paint.Style.FILL
        }
        canvas.drawRect(left, top, left + width, top + height, bgPaint)
        val paint = android.graphics.Paint().apply {
            color = barColor
            style = android.graphics.Paint.Style.FILL
            isAntiAlias = false
        }
        val unitW = width / totalW.toFloat().coerceAtLeast(1f)
        for ((x, w) in bars) {
            val l = left + x * unitW
            val r = left + (x + w) * unitW
            canvas.drawRect(l, top, r, top + height, paint)
        }
    }
}

@Composable
fun Code39BarcodeView(
    code: String,
    modifier: Modifier = Modifier
) {
    val (totalW, bars) = Code39Barcode.computeBars(code)
    Canvas(modifier = modifier) {
        drawRect(color = Color.White, size = size)
        val unitW = size.width / totalW.toFloat().coerceAtLeast(1f)
        for ((x, w) in bars) {
            drawRect(
                color = Color.Black,
                topLeft = Offset(x * unitW, 0f),
                size = Size(w * unitW, size.height)
            )
        }
    }
}

object UaeDirhamSymbol {
    // Official UAE Dirham symbol (U+20C3 / CBUAE): solid geometric 'D' with two parallel horizontal bars.
    // ViewBox: 0 0 24 24. Filled with even-odd rule for crisp edges at every scale (print & screen).
    const val OUTER_D_PATH =
        "M3.9 2.6H11.5C16.95 2.6 20.65 6.45 20.65 12C20.65 17.55 16.95 21.4 11.5 21.4H3.9V19.65H5.25V4.35H3.9Z"
    const val INNER_D_HOLE =
        "M8.65 5.25V18.75H11.25C15.15 18.75 17.35 16.05 17.35 12C17.35 7.95 15.15 5.25 11.25 5.25Z"
    const val TOP_BAR_PATH =
        "M1.5 8.55H22.15L21.65 10.65H1.95Z"
    const val BOT_BAR_PATH =
        "M1.5 13.35H22.15L21.65 15.45H1.95Z"

    fun svgMarkup(
        sizeCss: String = "0.88em",
        colorHex: String = "currentColor",
        marginEndCss: String = "0px"
    ): String {
        val mr = if (marginEndCss != "0px") "margin-right:$marginEndCss;" else ""
        return "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 24 24\" " +
            "style=\"width:$sizeCss;height:$sizeCss;display:inline-block;vertical-align:-0.08em;flex-shrink:0;$mr\" " +
            "fill=\"$colorHex\" role=\"img\" aria-label=\"Dirhams\">" +
            "<path fill-rule=\"evenodd\" d=\"$OUTER_D_PATH $INNER_D_HOLE\"/>" +
            "<path d=\"$TOP_BAR_PATH\"/>" +
            "<path d=\"$BOT_BAR_PATH\"/>" +
            "</svg>"
    }

    /** Formats an amount strictly per UAE Dirham guidelines: symbol left, 1/3-height gap, no 'AED'. */
    fun htmlAmount(
        amountText: String,
        sizeCss: String = "0.88em",
        colorHex: String = "currentColor"
    ): String =
        "<span style=\"display:inline-flex;align-items:baseline;white-space:nowrap;font-variant-numeric:tabular-nums;\">" +
            svgMarkup(sizeCss = sizeCss, colorHex = colorHex, marginEndCss = "0.28em") +
            "<span>$amountText</span>" +
            "</span>"

    fun htmlMoney(
        value: Double,
        sizeCss: String = "0.88em",
        colorHex: String = "currentColor"
    ): String = htmlAmount(String.format(java.util.Locale.US, "%,.2f", value), sizeCss, colorHex)

    fun buildComposePath(width: Float, height: Float): Path {
        val sx = width / 24f
        val sy = height / 24f
        return Path().apply {
            fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
            // Outer serif-proportioned 'D'
            moveTo(3.9f * sx, 2.6f * sy)
            lineTo(11.5f * sx, 2.6f * sy)
            cubicTo(16.95f * sx, 2.6f * sy, 20.65f * sx, 6.45f * sy, 20.65f * sx, 12.0f * sy)
            cubicTo(20.65f * sx, 17.55f * sy, 16.95f * sx, 21.4f * sy, 11.5f * sx, 21.4f * sy)
            lineTo(3.9f * sx, 21.4f * sy)
            lineTo(3.9f * sx, 19.65f * sy)
            lineTo(5.25f * sx, 19.65f * sy)
            lineTo(5.25f * sx, 4.35f * sy)
            lineTo(3.9f * sx, 4.35f * sy)
            close()
            // Inner counter cutout
            moveTo(8.65f * sx, 5.25f * sy)
            lineTo(8.65f * sx, 18.75f * sy)
            lineTo(11.25f * sx, 18.75f * sy)
            cubicTo(15.15f * sx, 18.75f * sy, 17.35f * sx, 16.05f * sy, 17.35f * sx, 12.0f * sy)
            cubicTo(17.35f * sx, 7.95f * sy, 15.15f * sx, 5.25f * sy, 11.25f * sx, 5.25f * sy)
            close()
        }
    }

    fun buildComposeBarsPath(width: Float, height: Float): Path {
        val sx = width / 24f
        val sy = height / 24f
        return Path().apply {
            // Top bar
            moveTo(1.5f * sx, 8.55f * sy)
            lineTo(22.15f * sx, 8.55f * sy)
            lineTo(21.65f * sx, 10.65f * sy)
            lineTo(1.95f * sx, 10.65f * sy)
            close()
            // Bottom bar
            moveTo(1.5f * sx, 13.35f * sy)
            lineTo(22.15f * sx, 13.35f * sy)
            lineTo(21.65f * sx, 15.45f * sy)
            lineTo(1.95f * sx, 15.45f * sy)
            close()
        }
    }

    fun drawOnCanvas(
        canvas: android.graphics.Canvas,
        left: Float,
        top: Float,
        size: Float,
        colorInt: Int
    ) {
        val sx = size / 24f
        val sy = size / 24f
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            style = android.graphics.Paint.Style.FILL
        }
        val dPath = android.graphics.Path().apply {
            fillType = android.graphics.Path.FillType.EVEN_ODD
            moveTo(left + 3.9f * sx, top + 2.6f * sy)
            lineTo(left + 11.5f * sx, top + 2.6f * sy)
            cubicTo(left + 16.95f * sx, top + 2.6f * sy, left + 20.65f * sx, top + 6.45f * sy, left + 20.65f * sx, top + 12.0f * sy)
            cubicTo(left + 20.65f * sx, top + 17.55f * sy, left + 16.95f * sx, top + 21.4f * sy, left + 11.5f * sx, top + 21.4f * sy)
            lineTo(left + 3.9f * sx, top + 21.4f * sy)
            lineTo(left + 3.9f * sx, top + 19.65f * sy)
            lineTo(left + 5.25f * sx, top + 19.65f * sy)
            lineTo(left + 5.25f * sx, top + 4.35f * sy)
            lineTo(left + 3.9f * sx, top + 4.35f * sy)
            close()
            moveTo(left + 8.65f * sx, top + 5.25f * sy)
            lineTo(left + 8.65f * sx, top + 18.75f * sy)
            lineTo(left + 11.25f * sx, top + 18.75f * sy)
            cubicTo(left + 15.15f * sx, top + 18.75f * sy, left + 17.35f * sx, top + 16.05f * sy, left + 17.35f * sx, top + 12.0f * sy)
            cubicTo(left + 17.35f * sx, top + 7.95f * sy, left + 15.15f * sx, top + 5.25f * sy, left + 11.25f * sx, top + 5.25f * sy)
            close()
        }
        val barsPath = android.graphics.Path().apply {
            moveTo(left + 1.5f * sx, top + 8.55f * sy)
            lineTo(left + 22.15f * sx, top + 8.55f * sy)
            lineTo(left + 21.65f * sx, top + 10.65f * sy)
            lineTo(left + 1.95f * sx, top + 10.65f * sy)
            close()
            moveTo(left + 1.5f * sx, top + 13.35f * sy)
            lineTo(left + 22.15f * sx, top + 13.35f * sy)
            lineTo(left + 21.65f * sx, top + 15.45f * sy)
            lineTo(left + 1.95f * sx, top + 15.45f * sy)
            close()
        }
        canvas.drawPath(dPath, paint)
        canvas.drawPath(barsPath, paint)
    }
}

@Composable
fun UaeDirhamSymbolIcon(
    modifier: Modifier = Modifier,
    color: Color = Color.Black
) {
    Canvas(modifier = modifier) {
        drawPath(path = UaeDirhamSymbol.buildComposePath(size.width, size.height), color = color)
        drawPath(path = UaeDirhamSymbol.buildComposeBarsPath(size.width, size.height), color = color)
    }
}

@Composable
fun UaeDirhamAmountText(
    amount: Double,
    color: Color = Color.Black,
    fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    fontWeight: androidx.compose.ui.text.font.FontWeight? = null,
    fontFamily: androidx.compose.ui.text.font.FontFamily? = null,
    prefix: String = "",
    suffix: String = "",
    modifier: Modifier = Modifier
) {
    val iconSize = with(androidx.compose.ui.platform.LocalDensity.current) {
        val sp = if (fontSize != androidx.compose.ui.unit.TextUnit.Unspecified) fontSize else androidx.compose.ui.unit.TextUnit(12f, androidx.compose.ui.unit.TextUnitType.Sp)
        (sp.toDp() * 0.96f).coerceAtLeast(10.dp)
    }
    val gap = iconSize * 0.25f
    androidx.compose.foundation.layout.Row(
        modifier = modifier,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        if (prefix.isNotEmpty()) {
            androidx.compose.material3.Text(
                text = prefix,
                color = color,
                fontSize = fontSize,
                fontWeight = fontWeight,
                fontFamily = fontFamily
            )
        }
        UaeDirhamSymbolIcon(
            color = color,
            modifier = Modifier.size(iconSize)
        )
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(gap))
        androidx.compose.material3.Text(
            text = String.format(java.util.Locale.US, "%,.2f", amount) + suffix,
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            fontFamily = fontFamily
        )
    }
}


