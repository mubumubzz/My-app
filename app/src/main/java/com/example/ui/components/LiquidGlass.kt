package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite

/**
 * Steel-blue / ice-slate atmospheric backdrop brush inspired by true Liquid Glass refractions.
 * Gives frosted translucent cards and bright white specular rims strong visual depth & contrast.
 */
fun liquidGlassBackdropBrush(isDark: Boolean): Brush = if (isDark) {
    Brush.linearGradient(
        colors = listOf(
            Color(0xFF040914),
            Color(0xFF0C182C),
            Color(0xFF071020),
            Color(0xFF10203A),
            Color(0xFF030710)
        ),
        start = Offset.Zero,
        end = Offset(1100f, 2200f)
    )
} else {
    Brush.linearGradient(
        colors = listOf(
            Color(0xFFA6B8CE),
            Color(0xFFBECFE2),
            Color(0xFF93A8C3),
            Color(0xFFB7C7DB),
            Color(0xFF8196B3)
        ),
        start = Offset.Zero,
        end = Offset(1100f, 2200f)
    )
}

/**
 * Diagonal frosted mist gradient fill for Liquid Glass cards/panels.
 */
fun liquidGlassCardFillBrush(isDark: Boolean): Brush = if (isDark) {
    Brush.linearGradient(
        colors = listOf(
            Color(0x36BFD6F6),
            Color(0x164E6D99),
            Color(0x249CBCE8)
        ),
        start = Offset.Zero,
        end = Offset(900f, 900f)
    )
} else {
    Brush.linearGradient(
        colors = listOf(
            Color(0xB8FFFFFF),
            Color(0x7AE8F1FB),
            Color(0x9CFFFFFF)
        ),
        start = Offset.Zero,
        end = Offset(900f, 900f)
    )
}

/**
 * Renders the crisp Liquid Glass specular border and glowing light glints on the
 * top-left edge, left edge, and bottom-right edge (matching the user's reference panels).
 */
fun Modifier.liquidGlassRim(
    cornerRadius: Dp = 22.dp,
    isDark: Boolean = false,
    goldAccent: Boolean = false,
    strokeWidth: Dp = 1.4.dp
): Modifier = this.drawWithContent {
    drawContent()

    val r = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
    val sw = strokeWidth.toPx()
    val half = sw / 2f
    val rectSize = Size(size.width - sw, size.height - sw)
    val topLeft = Offset(half, half)

    // 1. Subtle outer luminous rim
    val rimColors = when {
        goldAccent -> listOf(
            Color(0xFFFDF0CA).copy(alpha = 0.95f),
            BurnishedGold.copy(alpha = 0.65f),
            Color.White.copy(alpha = if (isDark) 0.25f else 0.45f),
            BurnishedGold.copy(alpha = 0.72f),
            Color(0xFFFDF0CA).copy(alpha = 0.92f)
        )
        isDark -> listOf(
            Color.White.copy(alpha = 0.85f),
            Color(0xFFB6D2F5).copy(alpha = 0.30f),
            Color.White.copy(alpha = 0.14f),
            Color(0xFFC8DFFF).copy(alpha = 0.34f),
            Color.White.copy(alpha = 0.78f)
        )
        else -> listOf(
            Color.White.copy(alpha = 0.98f),
            Color.White.copy(alpha = 0.52f),
            Color(0xFF9EB5D4).copy(alpha = 0.42f),
            Color.White.copy(alpha = 0.68f),
            Color.White.copy(alpha = 0.96f)
        )
    }

    drawRoundRect(
        brush = Brush.linearGradient(
            colors = rimColors,
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        ),
        topLeft = topLeft,
        size = rectSize,
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = sw)
    )

    // 2. Inner delicate bevel hairline for physical glass thickness
    val innerInset = sw + 1.2.dp.toPx()
    if (size.width > innerInset * 2.5f && size.height > innerInset * 2.5f) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.18f else 0.48f),
                    Color.Transparent,
                    Color.White.copy(alpha = if (isDark) 0.10f else 0.26f)
                )
            ),
            topLeft = Offset(innerInset, innerInset),
            size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
            cornerRadius = CornerRadius((r - innerInset).coerceAtLeast(2f)),
            style = Stroke(width = 0.8.dp.toPx())
        )
    }

    // 3. Top-left signature glowing specular glint streak
    val topGlintWidth = (size.width * 0.28f).coerceIn(28.dp.toPx(), 110.dp.toPx())
    val topGlintStartX = (r * 0.9f).coerceAtMost(size.width * 0.25f)
    val topGlintEndX = (topGlintStartX + topGlintWidth).coerceAtMost(size.width - r * 0.7f)
    if (topGlintEndX > topGlintStartX) {
        // Soft bloom
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = if (isDark) 0.55f else 0.72f), Color.Transparent),
                startX = topGlintStartX,
                endX = topGlintEndX
            ),
            start = Offset(topGlintStartX, half + 0.5f),
            end = Offset(topGlintEndX, half + 0.5f),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Sharp core glint
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.98f), Color.Transparent),
                startX = topGlintStartX,
                endX = topGlintEndX
            ),
            start = Offset(topGlintStartX, half),
            end = Offset(topGlintEndX, half),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // 4. Bottom-right signature glowing specular glint streak
    val botGlintWidth = (size.width * 0.26f).coerceIn(26.dp.toPx(), 105.dp.toPx())
    val botGlintEndX = (size.width - r * 0.9f).coerceAtLeast(size.width * 0.75f)
    val botGlintStartX = (botGlintEndX - botGlintWidth).coerceAtLeast(r * 0.7f)
    if (botGlintEndX > botGlintStartX) {
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = if (isDark) 0.48f else 0.68f), Color.Transparent),
                startX = botGlintStartX,
                endX = botGlintEndX
            ),
            start = Offset(botGlintStartX, size.height - half - 0.5f),
            end = Offset(botGlintEndX, size.height - half - 0.5f),
            strokeWidth = 3.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.96f), Color.Transparent),
                startX = botGlintStartX,
                endX = botGlintEndX
            ),
            start = Offset(botGlintStartX, size.height - half),
            end = Offset(botGlintEndX, size.height - half),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // 5. Left vertical glint on taller glass panels
    if (size.height >= 72.dp.toPx()) {
        val leftStartY = (r * 1.15f).coerceAtMost(size.height * 0.35f)
        val leftEndY = (leftStartY + size.height * 0.26f).coerceAtMost(size.height - r * 1.0f)
        if (leftEndY > leftStartY) {
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = if (isDark) 0.62f else 0.85f), Color.Transparent),
                    startY = leftStartY,
                    endY = leftEndY
                ),
                start = Offset(half, leftStartY),
                end = Offset(half, leftEndY),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Ambient luminous bokeh orbs placed behind the transparent Scaffold in Liquid Glass mode
 * so every frosted card, top bar, and curved bottom bar visibly refracts soft light.
 */
@Composable
fun LiquidGlassAmbientOrbs(isDark: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) listOf(Color(0x553B82F6), Color.Transparent)
                else listOf(Color(0x78FFFFFF), Color.Transparent),
                center = Offset(w * 0.14f, h * 0.12f),
                radius = w * 0.58f
            ),
            center = Offset(w * 0.14f, h * 0.12f),
            radius = w * 0.58f
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) listOf(Color(0x45C5A059), Color.Transparent)
                else listOf(Color(0x55E7CFA0), Color.Transparent),
                center = Offset(w * 0.90f, h * 0.26f),
                radius = w * 0.52f
            ),
            center = Offset(w * 0.90f, h * 0.26f),
            radius = w * 0.52f
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) listOf(Color(0x4838BDF8), Color.Transparent)
                else listOf(Color(0x60DCEBFF), Color.Transparent),
                center = Offset(w * 0.22f, h * 0.78f),
                radius = w * 0.60f
            ),
            center = Offset(w * 0.22f, h * 0.78f),
            radius = w * 0.60f
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) listOf(Color(0x386366F1), Color.Transparent)
                else listOf(Color(0x4594A3B8), Color.Transparent),
                center = Offset(w * 0.85f, h * 0.92f),
                radius = w * 0.50f
            ),
            center = Offset(w * 0.85f, h * 0.92f),
            radius = w * 0.50f
        )
    }
}

data class GlassNavItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
    val selected: Boolean = false,
    val testTag: String = "",
    val onClick: () -> Unit
)

/**
 * Modern rounded/curved floating bottom menu bar with a smooth center cradle notch
 * and a raised circular QR Code Scanner button in the center.
 * Supports both Liquid Glass (with glowing specular rims & glints) and Classic Solid modes.
 */
@Composable
fun FloatingCurvedBottomNavBar(
    leftItems: List<GlassNavItem>,
    rightItems: List<GlassNavItem>,
    isGlassStyle: Boolean,
    isDarkTheme: Boolean,
    onQrClick: () -> Unit,
    centerIcon: ImageVector = Icons.Default.Dialpad,
    centerContentDescription: String = "Customer Number Lookup",
    centerTestTag: String = "bottom_nav_customer_lookup_btn",
    modifier: Modifier = Modifier
) {
    val barHeight = 66.dp
    val qrButtonSize = 58.dp
    val cornerRadius = 32.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp, top = 16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Curved pill background with center Bezier cradle notch
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .shadow(
                    elevation = if (isGlassStyle) 14.dp else 10.dp,
                    shape = RoundedCornerShape(cornerRadius),
                    ambientColor = Color.Black.copy(alpha = if (isDarkTheme) 0.55f else 0.28f),
                    spotColor = Color.Black.copy(alpha = if (isDarkTheme) 0.65f else 0.30f)
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val r = cornerRadius.toPx().coerceAtMost(h / 2f)
                val cx = w / 2f
                val notchHalfWidth = 44.dp.toPx()
                val notchDepth = 22.dp.toPx()

                val path = Path().apply {
                    moveTo(r, 0f)
                    lineTo(cx - notchHalfWidth, 0f)
                    // Smooth downward curve cradle for raised center QR button
                    cubicTo(
                        cx - notchHalfWidth * 0.58f, 0f,
                        cx - notchHalfWidth * 0.55f, notchDepth,
                        cx, notchDepth
                    )
                    cubicTo(
                        cx + notchHalfWidth * 0.55f, notchDepth,
                        cx + notchHalfWidth * 0.58f, 0f,
                        cx + notchHalfWidth, 0f
                    )
                    lineTo(w - r, 0f)
                    quadraticTo(w, 0f, w, r)
                    lineTo(w, h - r)
                    quadraticTo(w, h, w - r, h)
                    lineTo(r, h)
                    quadraticTo(0f, h, 0f, h - r)
                    lineTo(0f, r)
                    quadraticTo(0f, 0f, r, 0f)
                    close()
                }

                // Fill
                if (isGlassStyle) {
                    val fillBrush = if (isDarkTheme) {
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xF5122038),
                                Color(0xF00B1426),
                                Color(0xF5101D33)
                            ),
                            start = Offset.Zero,
                            end = Offset(w, h)
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xF5FFFFFF),
                                Color(0xECE2ECF7),
                                Color(0xF2F4F8FE)
                            ),
                            start = Offset.Zero,
                            end = Offset(w, h)
                        )
                    }
                    drawPath(path = path, brush = fillBrush)
                } else {
                    drawPath(path = path, color = NavyObsidian)
                }

                // Specular border stroke tracing the curved notch silhouette
                val borderBrush = if (isGlassStyle) {
                    Brush.linearGradient(
                        colors = if (isDarkTheme) {
                            listOf(
                                Color.White.copy(alpha = 0.88f),
                                Color(0xFFB6D2F5).copy(alpha = 0.34f),
                                Color.White.copy(alpha = 0.65f),
                                Color(0xFFB6D2F5).copy(alpha = 0.32f),
                                Color.White.copy(alpha = 0.82f)
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.98f),
                                Color.White.copy(alpha = 0.56f),
                                Color(0xFF9EB5D4).copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.88f),
                                Color.White.copy(alpha = 0.98f)
                            )
                        },
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                } else {
                    Brush.horizontalGradient(
                        colors = listOf(
                            BurnishedGold.copy(alpha = 0.55f),
                            BurnishedGold.copy(alpha = 0.95f),
                            BurnishedGold.copy(alpha = 0.55f)
                        )
                    )
                }
                drawPath(path = path, brush = borderBrush, style = Stroke(width = 1.6.dp.toPx()))

                // Specular glint streaks on glass top-left and bottom-right rims
                if (isGlassStyle) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.98f), Color.Transparent),
                            startX = r * 0.9f,
                            endX = (cx - notchHalfWidth).coerceAtLeast(r + 24.dp.toPx())
                        ),
                        start = Offset(r * 0.9f, 0.8f),
                        end = Offset((cx - notchHalfWidth).coerceAtLeast(r + 24.dp.toPx()), 0.8f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.92f), Color.Transparent),
                            startX = cx + 26.dp.toPx(),
                            endX = w - r * 0.9f
                        ),
                        start = Offset(cx + 26.dp.toPx(), h - 0.8f),
                        end = Offset(w - r * 0.9f, h - 0.8f),
                        strokeWidth = 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Left & right navigation item rows flanking the center cradle
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    leftItems.forEach { item ->
                        FloatingNavTabButton(
                            item = item,
                            isGlassStyle = isGlassStyle,
                            isDarkTheme = isDarkTheme,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Spacer matching the curved center notch for the floating QR button
                Spacer(modifier = Modifier.width(74.dp))

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rightItems.forEach { item ->
                        FloatingNavTabButton(
                            item = item,
                            isGlassStyle = isGlassStyle,
                            isDarkTheme = isDarkTheme,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Raised circular QR Code Scanner button nestled into the center curved notch
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-14).dp)
                .minimumInteractiveComponentSize()
                .size(qrButtonSize)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = if (isGlassStyle) Color(0xFF38BDF8).copy(alpha = 0.55f) else BurnishedGold.copy(alpha = 0.55f),
                    spotColor = if (isGlassStyle) Color(0xFF1D4ED8).copy(alpha = 0.65f) else BurnishedGold.copy(alpha = 0.65f)
                )
                .clip(CircleShape)
                .background(
                    if (isGlassStyle) {
                        Brush.linearGradient(
                            colors = if (isDarkTheme) {
                                listOf(Color(0xFF2563EB), Color(0xFF0F254A), Color(0xFF1D4ED8))
                            } else {
                                listOf(Color(0xFF1E3A5F), Color(0xFF0F172A), Color(0xFF1E40AF))
                            },
                            start = Offset.Zero,
                            end = Offset(120f, 120f)
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(GoldLight, BurnishedGold, GoldDark),
                            start = Offset.Zero,
                            end = Offset(120f, 120f)
                        )
                    }
                )
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.98f),
                            if (isGlassStyle) Color(0xFFBFDBFE).copy(alpha = 0.72f) else GoldLight,
                            Color.White.copy(alpha = 0.88f)
                        )
                    ),
                    shape = CircleShape
                )
                .clickable(onClick = onQrClick)
                .testTag(centerTestTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = centerIcon,
                contentDescription = centerContentDescription,
                tint = if (isGlassStyle) PureWhite else NavyObsidian,
                modifier = Modifier.size(27.dp)
            )
        }
    }
}

@Composable
private fun FloatingNavTabButton(
    item: GlassNavItem,
    isGlassStyle: Boolean,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val activeBg = when {
        isGlassStyle && isDarkTheme -> Color(0x3893C5FD)
        isGlassStyle && !isDarkTheme -> Color(0xFF0F172A)
        else -> BurnishedGold
    }
    val activeContent = when {
        isGlassStyle && isDarkTheme -> PureWhite
        isGlassStyle && !isDarkTheme -> PureWhite
        else -> NavyObsidian
    }
    val inactiveContent = when {
        isGlassStyle && isDarkTheme -> Color(0xFFD6E4F8).copy(alpha = 0.78f)
        isGlassStyle && !isDarkTheme -> Color(0xFF1E293B).copy(alpha = 0.78f)
        else -> GoldLight.copy(alpha = 0.80f)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(22.dp))
            .then(
                if (item.selected) {
                    Modifier
                        .background(activeBg)
                        .then(
                            if (isGlassStyle) Modifier.liquidGlassRim(
                                cornerRadius = 22.dp,
                                isDark = isDarkTheme,
                                strokeWidth = 1.dp
                            ) else Modifier
                        )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = item.onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag(item.testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (item.badgeCount > 0) {
                BadgedBox(badge = { Badge { Text(item.badgeCount.toString(), fontSize = 9.sp) } }) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (item.selected) activeContent else inactiveContent,
                        modifier = Modifier.size(21.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = if (item.selected) activeContent else inactiveContent,
                    modifier = Modifier.size(21.dp)
                )
            }
            Text(
                text = item.label,
                fontSize = 10.sp,
                fontWeight = if (item.selected) FontWeight.Black else FontWeight.SemiBold,
                color = if (item.selected) activeContent else inactiveContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
