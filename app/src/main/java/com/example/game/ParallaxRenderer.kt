package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val InkLine = Color(0xFF1E1410)

/**
 * Renders 6 distinct, non-repetitive parallax layers with 1930s hand-inked
 * Cuphead / rubber-hose cartoon style, unique landmarks per biome, and subtle film grain.
 */
fun DrawScope.drawCupheadBackground(
    episode: EpisodeData,
    scrollTime: Float,
    bossPhase: Int,
    superActive: Boolean
) {
    val w = WORLD_W
    val h = WORLD_H

    // 1) Multi-stop painted vintage sky (shifts warmer/more dramatic in Boss Phase 2 or Super!)
    val topColor = if (bossPhase == 2) lerpColor(episode.skyTop, Color(0xFF420A12), 0.32f) else episode.skyTop
    val midColor = if (superActive) lerpColor(episode.skyMid, Color(0xFF1A6FA8), 0.45f) else episode.skyMid
    drawRect(
        brush = Brush.verticalGradient(
            0f to topColor,
            0.55f to midColor,
            1f to episode.skyHorizon
        ),
        size = Size(w, h)
    )

    // 2) Slowly rotating retro sunburst rays from horizon
    val sunCenter = Offset(w * 0.72f, h * 0.68f)
    val rayCount = 14
    val baseAngle = scrollTime * 4.5f
    val rayColor = episode.skyHorizon.copy(alpha = 0.14f)
    for (i in 0 until rayCount) {
        val a1 = ((baseAngle + i * (360f / rayCount)) * PI / 180.0).toFloat()
        val a2 = ((baseAngle + i * (360f / rayCount) + 12f) * PI / 180.0).toFloat()
        val path = Path().apply {
            moveTo(sunCenter.x, sunCenter.y)
            lineTo(sunCenter.x + cos(a1) * 1400f, sunCenter.y + sin(a1) * 1400f)
            lineTo(sunCenter.x + cos(a2) * 1400f, sunCenter.y + sin(a2) * 1400f)
            close()
        }
        drawPath(path, color = rayColor)
    }

    // Vintage blinking/smiling sun or crescent moon in the sky
    val orbX = w * 0.74f + sin(scrollTime * 0.18f) * 28f
    val orbY = h * 0.24f + cos(scrollTime * 0.25f) * 10f
    drawCircle(
        color = episode.accentColor.copy(alpha = 0.22f),
        radius = 108f + sin(scrollTime * 2f) * 8f,
        center = Offset(orbX, orbY)
    )
    drawCircle(color = episode.cloudColor, radius = 64f, center = Offset(orbX, orbY))
    drawCircle(color = InkLine, radius = 64f, center = Offset(orbX, orbY), style = Stroke(width = 4.5f))
    // Cute pie-cut retro eyes on sun/moon
    val blink = (sin(scrollTime * 0.9f) > 0.97f)
    if (!blink) {
        drawOval(InkLine, topLeft = Offset(orbX - 24f, orbY - 14f), size = Size(12f, 20f))
        drawOval(InkLine, topLeft = Offset(orbX + 10f, orbY - 14f), size = Size(12f, 20f))
        drawCircle(episode.cloudColor, radius = 3.5f, center = Offset(orbX - 16f, orbY - 9f))
        drawCircle(episode.cloudColor, radius = 3.5f, center = Offset(orbX + 18f, orbY - 9f))
    } else {
        drawLine(InkLine, Offset(orbX - 26f, orbY - 4f), Offset(orbX - 10f, orbY - 4f), strokeWidth = 4f)
        drawLine(InkLine, Offset(orbX + 8f, orbY - 4f), Offset(orbX + 24f, orbY - 4f), strokeWidth = 4f)
    }
    // Retro smile arc
    val smilePath = Path().apply {
        moveTo(orbX - 18f, orbY + 14f)
        quadraticTo(orbX, orbY + 28f, orbX + 18f, orbY + 14f)
    }
    drawPath(smilePath, color = InkLine, style = Stroke(width = 4f))

    // 3) Distant puffy clouds with varied heights, shapes, and ink outlines (non-repeating spacing)
    drawParallaxClouds(
        scroll = scrollTime * 34f,
        tint = episode.cloudColor.copy(alpha = 0.72f),
        outlineAlpha = 0.45f,
        seed = episode.index * 17 + 3,
        yMin = 70f,
        yMax = 290f,
        scaleBase = 0.78f,
        count = 6
    )

    // 4) Passing unique biome landmark (zeppelins, gears, ferris wheel, cactus mesas, lab domes)
    drawBiomeLandmarks(episode, scrollTime)

    // 5) Far mountain / mesa / cityscape ridge (organic seeded harmonic curve — never boxy/repetitive!)
    drawOrganicRidge(
        scroll = scrollTime * 52f,
        baseY = h * 0.76f,
        amplitude1 = 58f,
        amplitude2 = 34f,
        amplitude3 = 18f,
        freq = 0.0046f,
        fillColor = episode.ridgeFar,
        seed = episode.index * 3.1f,
        drawOutlines = true
    )

    // Optional lightning flash in Storm Junkyard & Crimson Alley
    if (episode.biome == BiomeTheme.STORM_JUNKYARD || episode.biome == BiomeTheme.CRIMSON_ALLEY) {
        val boltPulse = sin(scrollTime * 2.1f) * sin(scrollTime * 5.7f)
        if (boltPulse > 0.88f) {
            drawRect(Color.White.copy(alpha = 0.18f), size = Size(w, h))
            val bx = w * (0.28f + ((scrollTime.toInt() * 37) % 50) / 100f)
            val bolt = Path().apply {
                moveTo(bx, 0f)
                lineTo(bx - 26f, 150f)
                lineTo(bx + 18f, 165f)
                lineTo(bx - 34f, 360f)
                lineTo(bx + 10f, 375f)
                lineTo(bx - 28f, 520f)
            }
            drawPath(bolt, color = Color(0xFFFFF7B2), style = Stroke(width = 7f))
        }
    }

    // 6) Mid-ground fast clouds & drifting biome particles (spores / embers / petals / bubbles)
    drawParallaxClouds(
        scroll = scrollTime * 78f,
        tint = episode.cloudColor.copy(alpha = 0.92f),
        outlineAlpha = 0.75f,
        seed = episode.index * 29 + 11,
        yMin = 420f,
        yMax = 560f,
        scaleBase = 1.05f,
        count = 5
    )

    // 7) Near ridge silhouette with trees / chimneys / crystals / cacti / barrels
    drawOrganicRidge(
        scroll = scrollTime * 128f,
        baseY = h * 0.89f,
        amplitude1 = 36f,
        amplitude2 = 24f,
        amplitude3 = 14f,
        freq = 0.0072f,
        fillColor = episode.ridgeNear,
        seed = episode.index * 7.7f + 2f,
        drawOutlines = true
    )

    // 8) Biome-specific floating props (confetti, spores, toxic bubbles, sparks, stars)
    drawFloatingAmbientProps(episode, scrollTime)

    // 9) High-speed foreground wind streaks for exhilarating Cuphead plane motion
    val streakColor = Color.White.copy(alpha = if (superActive) 0.38f else 0.16f)
    for (i in 0 until 8) {
        val speed = 640f + (i % 3) * 260f
        val sx = w - ((scrollTime * speed + i * 243f) % (w + 380f)) + 160f
        val sy = (65f + (i * 91f + sin(i * 4.2f) * 35f)) % (h - 90f)
        val len = 65f + (i % 4) * 38f
        drawLine(
            color = streakColor,
            start = Offset(sx, sy),
            end = Offset(sx + len, sy),
            strokeWidth = if (superActive) 3.5f else 2f
        )
    }
}

private fun DrawScope.drawParallaxClouds(
    scroll: Float,
    tint: Color,
    outlineAlpha: Float,
    seed: Int,
    yMin: Float,
    yMax: Float,
    scaleBase: Float,
    count: Int
) {
    val span = WORLD_W + 640f
    val outline = InkLine.copy(alpha = outlineAlpha)
    for (i in 0 until count) {
        val hash = ((i + seed) * 1973) % 1000
        val frac = hash / 1000f
        val rawX = ((i * (span / count) + frac * 110f) - scroll) % span
        val cx = if (rawX < -240f) rawX + span else rawX
        val cy = yMin + (((i * 73 + seed * 41) % 100) / 100f) * (yMax - yMin)
        val s = scaleBase * (0.72f + (hash % 55) / 100f)

        // Multi-lobe vintage cartoon cloud
        val puffs = listOf(
            Triple(-52f * s, 8f * s, 32f * s),
            Triple(-18f * s, -16f * s, 40f * s),
            Triple(22f * s, -10f * s, 36f * s),
            Triple(56f * s, 10f * s, 28f * s),
            Triple(0f, 16f * s, 36f * s)
        )
        // Dark ink outer pass first so interior stays clean and painted!
        puffs.forEach { (ox, oy, r) ->
            drawCircle(outline, radius = r + 3.5f, center = Offset(cx + ox, cy + oy))
        }
        puffs.forEach { (ox, oy, r) ->
            drawCircle(tint, radius = r, center = Offset(cx + ox, cy + oy))
        }
        // Subtle flat cream highlight on top lobe
        drawCircle(
            Color.White.copy(alpha = 0.35f),
            radius = 16f * s,
            center = Offset(cx - 24f * s, cy - 28f * s)
        )
    }
}

private fun DrawScope.drawOrganicRidge(
    scroll: Float,
    baseY: Float,
    amplitude1: Float,
    amplitude2: Float,
    amplitude3: Float,
    freq: Float,
    fillColor: Color,
    seed: Float,
    drawOutlines: Boolean
) {
    val path = Path()
    val strokePath = Path()
    val step = 28f
    path.moveTo(-20f, WORLD_H + 20f)
    var x = -20f
    var first = true
    while (x <= WORLD_W + 40f) {
        val wx = x + scroll
        val hVal = baseY -
            sin(wx * freq + seed) * amplitude1 -
            sin(wx * freq * 2.13f + seed * 1.7f) * amplitude2 -
            sin(wx * freq * 3.89f - seed * 0.9f) * amplitude3
        if (first) {
            path.lineTo(x, hVal)
            strokePath.moveTo(x, hVal)
            first = false
        } else {
            path.lineTo(x, hVal)
            strokePath.lineTo(x, hVal)
        }
        x += step
    }
    path.lineTo(WORLD_W + 40f, WORLD_H + 20f)
    path.close()
    drawPath(path, fillColor)
    if (drawOutlines) {
        drawPath(strokePath, color = InkLine.copy(alpha = 0.72f), style = Stroke(width = 4.5f))
    }
}

private fun DrawScope.drawBiomeLandmarks(episode: EpisodeData, scrollTime: Float) {
    val span = WORLD_W + 680f
    when (episode.biome) {
        BiomeTheme.CARNIVAL_SUNSET -> {
            // Passing vintage ferris wheel & carnival tent silhouettes
            val fx = wrapX(WORLD_W * 0.85f - scrollTime * 42f, span, -260f)
            val fy = 450f
            drawCircle(episode.ridgeFar, radius = 115f, center = Offset(fx, fy), style = Stroke(width = 10f))
            drawCircle(InkLine.copy(alpha = 0.5f), radius = 115f, center = Offset(fx, fy), style = Stroke(width = 3f))
            for (i in 0 until 8) {
                val a = (scrollTime * 22f + i * 45f) * (PI / 180.0).toFloat()
                val px = fx + cos(a) * 112f
                val py = fy + sin(a) * 112f
                drawLine(episode.ridgeFar, Offset(fx, fy), Offset(px, py), strokeWidth = 4f)
                drawCircle(episode.accentColor, radius = 10f, center = Offset(px, py))
                drawCircle(InkLine, radius = 10f, center = Offset(px, py), style = Stroke(width = 2.5f))
            }
            // Retro circus zeppelin
            drawZeppelin(
                x = wrapX(WORLD_W * 0.35f - scrollTime * 28f, span, -220f),
                y = 190f + sin(scrollTime * 1.4f) * 14f,
                bodyColor = Color(0xFFD94A38),
                stripeColor = episode.accentColor,
                scale = 0.9f
            )
        }
        BiomeTheme.GOLDEN_CANYON -> {
            // Distant desert mesas + floating balloon
            val zx = wrapX(WORLD_W * 0.6f - scrollTime * 32f, span, -220f)
            drawZeppelin(zx, 180f + sin(scrollTime * 1.1f) * 12f, Color(0xFFE6A13C), Color(0xFF8C3B1E), 0.95f)
            for (i in 0 until 3) {
                val cx = wrapX(i * 580f + 200f - scrollTime * 68f, span, -200f)
                drawCactusSilhouette(cx, 540f, episode.ridgeNear, 0.85f + (i % 2) * 0.3f)
            }
        }
        BiomeTheme.HONEY_CITADEL -> {
            // Giant rotating golden honeycomb gears
            for (i in 0 until 3) {
                val gx = wrapX(i * 520f + 320f - scrollTime * 46f, span, -220f)
                val gy = 390f + (i % 2) * 90f
                drawVintageGear(gx, gy, 72f + (i % 2) * 28f, scrollTime * (if (i % 2 == 0) 20f else -16f), Color(0xFF9C5610).copy(alpha = 0.55f))
            }
        }
        BiomeTheme.STORM_JUNKYARD -> {
            // Massive industrial clockwork gears & smokestacks
            for (i in 0 until 3) {
                val gx = wrapX(i * 540f + 220f - scrollTime * 48f, span, -220f)
                val gy = 380f + (i % 2) * 110f
                drawVintageGear(gx, gy, 88f - (i % 2) * 22f, scrollTime * (if (i % 2 == 0) 28f else -22f), Color(0xFF202A3A).copy(alpha = 0.72f))
            }
        }
        BiomeTheme.TWILIGHT_BAYOU, BiomeTheme.VIOLET_CAVERN -> {
            // Hanging cave stalactites / dangling vines from ceiling
            for (i in 0 until 7) {
                val sx = wrapX(i * 270f + 120f - scrollTime * 54f, span, -160f)
                val len = 65f + ((i * 47) % 85)
                val spike = Path().apply {
                    moveTo(sx - 34f, -10f)
                    lineTo(sx, len)
                    lineTo(sx + 34f, -10f)
                    close()
                }
                drawPath(spike, color = episode.ridgeFar.copy(alpha = 0.78f))
                drawPath(spike, color = InkLine.copy(alpha = 0.45f), style = Stroke(width = 3f))
            }
        }
        BiomeTheme.CRIMSON_ALLEY -> {
            // Vintage jagged skyline buildings scrolling past
            for (i in 0 until 7) {
                val bx = wrapX(i * 260f - scrollTime * 58f, span, -220f)
                val bh = 180f + ((i * 63) % 140)
                val bw = 110f + ((i * 29) % 45)
                drawRect(episode.ridgeFar.copy(alpha = 0.85f), topLeft = Offset(bx, WORLD_H - bh - 90f), size = Size(bw, bh + 120f))
                // Lit retro yellow windows
                for (wy in 0 until 4) {
                    val lit = ((i + wy) % 2 == 0)
                    if (lit) {
                        drawRect(
                            episode.accentColor.copy(alpha = 0.42f),
                            topLeft = Offset(bx + 18f, WORLD_H - bh - 65f + wy * 34f),
                            size = Size(20f, 18f)
                        )
                        drawRect(
                            episode.accentColor.copy(alpha = 0.42f),
                            topLeft = Offset(bx + bw - 38f, WORLD_H - bh - 65f + wy * 34f),
                            size = Size(20f, 18f)
                        )
                    }
                }
            }
        }
        BiomeTheme.TOXIC_LAB -> {
            // Giant glowing bubbling flasks in background
            for (i in 0 until 4) {
                val lx = wrapX(i * 440f + 160f - scrollTime * 50f, span, -220f)
                val baseY = WORLD_H - 125f
                drawRoundRect(
                    color = episode.ridgeFar.copy(alpha = 0.65f),
                    topLeft = Offset(lx - 42f, baseY - 190f),
                    size = Size(84f, 200f),
                    cornerRadius = CornerRadius(32f, 32f)
                )
                drawRoundRect(
                    color = episode.accentColor.copy(alpha = 0.28f),
                    topLeft = Offset(lx - 34f, baseY - 110f + sin(scrollTime * 2f + i) * 10f),
                    size = Size(68f, 100f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                drawCircle(
                    episode.accentColor.copy(alpha = 0.55f),
                    radius = 12f,
                    center = Offset(lx + sin(scrollTime * 3f + i) * 14f, baseY - 140f - ((scrollTime * 55f + i * 40f) % 90f))
                )
            }
        }
    }
}

private fun DrawScope.drawFloatingAmbientProps(episode: EpisodeData, scrollTime: Float) {
    val count = 14
    for (i in 0 until count) {
        val x = wrapX(i * 127f - scrollTime * (85f + (i % 4) * 35f), WORLD_W + 140f, -60f)
        val y = (90f + ((i * 173) % 520)) + sin(scrollTime * 2.2f + i) * 18f
        val r = 4f + (i % 3) * 3f
        val alpha = 0.28f + (sin(scrollTime * 3.1f + i * 1.4f) * 0.14f)
        drawCircle(episode.accentColor.copy(alpha = alpha), radius = r, center = Offset(x, y))
        if (i % 3 == 0) {
            drawCircle(Color.White.copy(alpha = alpha * 0.8f), radius = r * 0.4f, center = Offset(x - 1.5f, y - 1.5f))
        }
    }
}

private fun DrawScope.drawZeppelin(x: Float, y: Float, bodyColor: Color, stripeColor: Color, scale: Float) {
    translate(x, y) {
        drawOval(bodyColor.copy(alpha = 0.82f), topLeft = Offset(-72f * scale, -28f * scale), size = Size(144f * scale, 56f * scale))
        drawOval(InkLine.copy(alpha = 0.65f), topLeft = Offset(-72f * scale, -28f * scale), size = Size(144f * scale, 56f * scale), style = Stroke(3.5f))
        drawLine(stripeColor.copy(alpha = 0.85f), Offset(-64f * scale, 0f), Offset(64f * scale, 0f), strokeWidth = 8f * scale)
        drawRect(InkLine.copy(alpha = 0.72f), topLeft = Offset(-16f * scale, 30f * scale), size = Size(32f * scale, 14f * scale))
    }
}

private fun DrawScope.drawCactusSilhouette(x: Float, y: Float, color: Color, scale: Float) {
    translate(x, y) {
        drawRoundRect(color, Offset(-12f * scale, -110f * scale), Size(24f * scale, 140f * scale), CornerRadius(12f, 12f))
        drawRoundRect(color, Offset(-42f * scale, -72f * scale), Size(34f * scale, 18f * scale), CornerRadius(9f, 9f))
        drawRoundRect(color, Offset(-42f * scale, -96f * scale), Size(18f * scale, 40f * scale), CornerRadius(9f, 9f))
        drawRoundRect(color, Offset(12f * scale, -62f * scale), Size(30f * scale, 18f * scale), CornerRadius(9f, 9f))
        drawRoundRect(color, Offset(24f * scale, -88f * scale), Size(18f * scale, 42f * scale), CornerRadius(9f, 9f))
    }
}

private fun DrawScope.drawVintageGear(cx: Float, cy: Float, radius: Float, angleDeg: Float, color: Color) {
    rotate(angleDeg, pivot = Offset(cx, cy)) {
        val teeth = 10
        for (i in 0 until teeth) {
            rotate(i * (360f / teeth), pivot = Offset(cx, cy)) {
                drawRect(
                    color = color,
                    topLeft = Offset(cx - radius * 0.16f, cy - radius * 1.18f),
                    size = Size(radius * 0.32f, radius * 0.32f)
                )
            }
        }
        drawCircle(color, radius = radius, center = Offset(cx, cy))
        drawCircle(InkLine.copy(alpha = 0.25f), radius = radius, center = Offset(cx, cy), style = Stroke(3.5f))
        drawCircle(color.copy(alpha = 0.15f), radius = radius * 0.42f, center = Offset(cx, cy))
    }
}

/**
 * Authentic 1930s Cuphead film grain, subtle vintage vignette, and faint moving scratches!
 */
fun DrawScope.drawVintageFilmOverlay(time: Float) {
    // Soft warm sepia radial vignette around viewport edges
    drawRect(
        brush = Brush.radialGradient(
            0.52f to Color.Transparent,
            1.0f to Color(0xFF140B07).copy(alpha = 0.46f),
            center = Offset(WORLD_W * 0.5f, WORLD_H * 0.5f),
            radius = WORLD_W * 0.64f
        ),
        size = Size(WORLD_W, WORLD_H)
    )

    // Animated film grain specks (deterministic per 12fps vintage cadence!)
    val frame = (time * 12f).toInt()
    val grainColor = Color(0xFFFFF1D6).copy(alpha = 0.08f)
    val darkSpeck = Color(0xFF180F09).copy(alpha = 0.09f)
    for (i in 0 until 22) {
        val h1 = ((frame * 7919 + i * 3571) and 0x7FFF) / 32767f
        val h2 = ((frame * 4999 + i * 6133) and 0x7FFF) / 32767f
        val x = h1 * WORLD_W
        val y = h2 * WORLD_H
        drawCircle(if (i % 2 == 0) grainColor else darkSpeck, radius = 1.6f + (i % 2), center = Offset(x, y))
    }

    // Occasional faint vertical projector scratch line
    if ((frame % 17) == 0 || (frame % 29) == 0) {
        val sx = (((frame * 193) % 100) / 100f) * WORLD_W
        drawLine(
            Color(0xFFFFF1D6).copy(alpha = 0.12f),
            Offset(sx, 0f),
            Offset(sx + 6f, WORLD_H),
            strokeWidth = 1.4f
        )
    }

    // Subtle rounded dark projector frame rim
    drawRoundRect(
        color = Color(0xFF140C08).copy(alpha = 0.5f),
        topLeft = Offset(0f, 0f),
        size = Size(WORLD_W, WORLD_H),
        cornerRadius = CornerRadius(24f, 24f),
        style = Stroke(width = 12f)
    )
}

private fun wrapX(value: Float, span: Float, minX: Float): Float {
    var v = (value - minX) % span
    if (v < 0f) v += span
    return v + minX
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val c = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * c,
        green = a.green + (b.green - a.green) * c,
        blue = a.blue + (b.blue - a.blue) * c,
        alpha = a.alpha + (b.alpha - a.alpha) * c
    )
}
