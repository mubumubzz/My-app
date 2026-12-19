package com.example.util

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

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
    const val D_PATH =
        "M5.6 5.2C5.6 4.2 6.4 3.5 7.3 3.5H11.2C15.8 3.5 19.2 7.2 19.2 12C19.2 16.8 15.8 20.5 11.2 20.5H7.3C6.4 20.5 5.6 19.8 5.6 18.8Z"
    const val TOP_BAR_Y = 9.5f
    const val BOT_BAR_Y = 14.5f
    const val BAR_START_X = 2.4f
    const val BAR_END_X = 21.6f
    const val STROKE_W = 2.2f

    fun svgMarkup(sizeCss: String = "1.05em", colorHex: String = "currentColor"): String =
        "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 24 24\" " +
            "style=\"width:$sizeCss;height:$sizeCss;display:inline-block;vertical-align:-0.15em;flex-shrink:0;\" " +
            "fill=\"none\" aria-label=\"AED\">" +
            "<path d=\"$D_PATH\" stroke=\"$colorHex\" stroke-width=\"$STROKE_W\" stroke-linecap=\"round\" stroke-linejoin=\"round\"/>" +
            "<path d=\"M$BAR_START_X $TOP_BAR_Y H$BAR_END_X\" stroke=\"$colorHex\" stroke-width=\"$STROKE_W\" stroke-linecap=\"round\"/>" +
            "<path d=\"M$BAR_START_X $BOT_BAR_Y H$BAR_END_X\" stroke=\"$colorHex\" stroke-width=\"$STROKE_W\" stroke-linecap=\"round\"/>" +
            "</svg>"
}

@Composable
fun UaeDirhamSymbolIcon(
    modifier: Modifier = Modifier,
    color: Color = Color.Black
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val stroke = Stroke(
            width = UaeDirhamSymbol.STROKE_W * minOf(sx, sy),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val dPath = Path().apply {
            moveTo(5.6f * sx, 5.2f * sy)
            cubicTo(5.6f * sx, 4.2f * sy, 6.4f * sx, 3.5f * sy, 7.3f * sx, 3.5f * sy)
            lineTo(11.2f * sx, 3.5f * sy)
            cubicTo(15.8f * sx, 3.5f * sy, 19.2f * sx, 7.2f * sy, 19.2f * sx, 12.0f * sy)
            cubicTo(19.2f * sx, 16.8f * sy, 15.8f * sx, 20.5f * sy, 11.2f * sx, 20.5f * sy)
            lineTo(7.3f * sx, 20.5f * sy)
            cubicTo(6.4f * sx, 20.5f * sy, 5.6f * sx, 19.8f * sy, 5.6f * sx, 18.8f * sy)
            close()
        }
        drawPath(path = dPath, color = color, style = stroke)
        drawLine(
            color = color,
            start = Offset(UaeDirhamSymbol.BAR_START_X * sx, UaeDirhamSymbol.TOP_BAR_Y * sy),
            end = Offset(UaeDirhamSymbol.BAR_END_X * sx, UaeDirhamSymbol.TOP_BAR_Y * sy),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(UaeDirhamSymbol.BAR_START_X * sx, UaeDirhamSymbol.BOT_BAR_Y * sy),
            end = Offset(UaeDirhamSymbol.BAR_END_X * sx, UaeDirhamSymbol.BOT_BAR_Y * sy),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )
    }
}

