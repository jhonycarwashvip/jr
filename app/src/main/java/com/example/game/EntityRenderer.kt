package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val InkBlackDraw = Color(0xFF1A120E)

/**
 * Draws the animated superhero pilot with articulated rubber-hose arms, legs, fluttering cape,
 * banking pitch tilt, dash ghost trail, exhaust flames, sparkles & muzzle bursts.
 */
fun DrawScope.drawPlayerHero(
    player: PlayerEntity,
    hero: HeroPilot,
    bitmap: ImageBitmap?,
    time: Float
) {
    val tilt = (player.vy / 540f).coerceIn(-1f, 1f) * 14f

    // 1) Dash ghost afterimage silhouettes
    player.afterimages.forEach { ghost ->
        rotate(ghost.tilt, pivot = Offset(ghost.x, ghost.y)) {
            drawCircle(
                color = hero.auraColor.copy(alpha = ghost.alpha * 0.45f),
                radius = 52f,
                center = Offset(ghost.x, ghost.y)
            )
            if (bitmap != null) {
                drawSpriteCentered(
                    bitmap = bitmap,
                    cx = ghost.x,
                    cy = ghost.y,
                    targetWidth = 148f,
                    targetHeight = 122f,
                    alpha = ghost.alpha * 0.55f,
                    colorFilter = ColorFilter.tint(hero.auraColor)
                )
            }
        }
    }

    // Blink smoothly when invulnerable after taking a hit
    val blinkAlpha = if (player.invulnTimer > 0f && player.dashTimer <= 0f) {
        if ((time * 18f).toInt() % 2 == 0) 0.45f else 1f
    } else 1f

    val drawX = player.x + player.recoilX
    val bobY = sin(time * 5.2f) * 2.5f
    val drawY = player.y + bobY
    val breatheX = player.squashX * (1f + sin(time * 5.2f) * 0.022f)
    val breatheY = player.squashY * (1f - sin(time * 5.2f) * 0.022f)
    val moveIntensity = (kotlin.math.hypot(player.vx, player.vy) / 480f).coerceIn(0.25f, 1.8f)
    val limbPhase = time * (7.5f + moveIntensity * 4.5f)
    val isVehicle = hero.style == HeroStyle.BIPLANE || hero.style == HeroStyle.ROCKET ||
        hero.style == HeroStyle.CLASSIC_PLANE || hero.style == HeroStyle.UFO_ALIEN
    val shootKick = if (player.muzzleFlashTimer > 0f) 10f else 0f

    translate(drawX, drawY) {
        rotate(tilt) {
            scale(breatheX, breatheY) {
                // Roaring 3-layer thruster / rocket flame + wind embers!
                val flameFlicker = 0.78f + sin(time * 44f) * 0.28f
                val boost = if (player.dashTimer > 0f) 1.85f else 1.0f + (moveIntensity - 0.25f) * 0.3f
                val flameLen = (58f * boost) * flameFlicker
                val flameOuter = when {
                    player.superActiveTimer > 0f -> Color(0xFF2CE8FF)
                    player.dashTimer > 0f -> Color(0xFFFFD84D)
                    hero.style == HeroStyle.RAINBOW_JETPACK -> Color(0xFFFF6EB4)
                    else -> Color(0xFFFF5A1F)
                }
                val flameMid = when {
                    player.superActiveTimer > 0f -> Color(0xFF9DF2FF)
                    hero.style == HeroStyle.RAINBOW_JETPACK -> Color(0xFFFFE066)
                    else -> Color(0xFFFFC107)
                }
                val tipY = sin(time * 52f) * 8f
                drawPath(Path().apply {
                    moveTo(-58f, -18f)
                    lineTo(-58f - flameLen * 1.05f, tipY)
                    lineTo(-58f, 18f)
                    close()
                }, flameOuter.copy(alpha = 0.9f * blinkAlpha))
                drawPath(Path().apply {
                    moveTo(-58f, -12f)
                    lineTo(-58f - flameLen * 0.75f, -tipY * 0.4f)
                    lineTo(-58f, 12f)
                    close()
                }, flameMid.copy(alpha = 0.94f * blinkAlpha))
                drawPath(Path().apply {
                    moveTo(-58f, -6f)
                    lineTo(-58f - flameLen * 0.45f, 0f)
                    lineTo(-58f, 6f)
                    close()
                }, Color.White.copy(alpha = 0.96f * blinkAlpha))
                // Flying incandescent embers popping off thruster
                for (i in 0 until 3) {
                    val ep = ((time * 9f + i * 0.33f) % 1f)
                    val ex = -64f - ep * flameLen * 1.35f
                    val ey = sin(time * 30f + i * 2.1f) * 18f * ep
                    drawCircle(
                        color = (if (i % 2 == 0) Color(0xFFFFF066) else flameOuter).copy(alpha = (1f - ep) * blinkAlpha),
                        radius = (5.5f - ep * 3.5f).coerceAtLeast(1.5f),
                        center = Offset(ex, ey)
                    )
                }

                // Soft glowing aura halo when Super or Weapon Crate is active
                if (player.superActiveTimer > 0f || player.weapon != WeaponType.NORMAL || player.superCharge >= 100f) {
                    val haloColor = when {
                        player.superActiveTimer > 0f -> Color(0xFF3CE0FF)
                        player.superCharge >= 100f -> Color(0xFFFFD84D)
                        else -> player.weapon.color
                    }
                    val pulseR = 72f + sin(time * 12f) * 9f
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to haloColor.copy(alpha = 0.34f),
                            1f to Color.Transparent
                        ),
                        radius = pulseR,
                        center = Offset.Zero
                    )
                }

                // Hero sprite renders cleanly with no extra limbs, capes, or scarves attached.

                // Draw the uploaded or classic Hero Sprite!
                if (bitmap != null) {
                    val filter = if (player.flashTimer > 0f) {
                        ColorFilter.tint(Color.White)
                    } else null
                    val targetW = when (hero.style) {
                        HeroStyle.BIPLANE, HeroStyle.ROCKET, HeroStyle.CLASSIC_PLANE -> 168f
                        HeroStyle.CHILI_JET -> 132f
                        else -> 128f
                    }
                    val targetH = when (hero.style) {
                        HeroStyle.BIPLANE, HeroStyle.ROCKET, HeroStyle.CLASSIC_PLANE -> 126f
                        else -> 132f
                    }
                    drawSpriteCentered(
                        bitmap = bitmap,
                        cx = 0f,
                        cy = 0f,
                        targetWidth = targetW,
                        targetHeight = targetH,
                        alpha = blinkAlpha,
                        colorFilter = filter
                    )
                } else {
                    drawCircle(hero.accentColor, radius = 42f)
                }


                // Multi-blade spinning cartoon propeller + brass spinner hub + air vortex arcs!
                if (hero.style == HeroStyle.BIPLANE || hero.style == HeroStyle.CLASSIC_PLANE) {
                    val spin1 = sin(time * 52f)
                    val spin2 = cos(time * 52f)
                    // Translucent spinning blur disc
                    drawOval(
                        color = Color(0xFFEAF7FF).copy(alpha = 0.34f * blinkAlpha),
                        topLeft = Offset(61f, -40f),
                        size = Size(16f, 80f)
                    )
                    // Twin animated swept propeller blades
                    for (s in listOf(spin1, spin2)) {
                        val bh = 38f * kotlin.math.abs(s).coerceAtLeast(0.18f)
                        drawOval(
                            color = Color(0xFFF6F9FF).copy(alpha = 0.88f * blinkAlpha),
                            topLeft = Offset(65f, -bh),
                            size = Size(9f, bh * 2f)
                        )
                        drawOval(
                            color = InkBlackDraw.copy(alpha = 0.7f * blinkAlpha),
                            topLeft = Offset(65f, -bh),
                            size = Size(9f, bh * 2f),
                            style = Stroke(2.2f)
                        )
                    }
                    // Brass spinner nosecone
                    drawCircle(Color(0xFFFFD84D).copy(alpha = blinkAlpha), radius = 8f, center = Offset(69f, 0f))
                    drawCircle(InkBlackDraw.copy(alpha = blinkAlpha), radius = 8f, center = Offset(69f, 0f), style = Stroke(2.4f))
                    // Swirling wind streak lines around propeller
                    for (i in -1..1) {
                        val arcOffset = ((time * 18f + i * 0.4f) % 1f)
                        drawLine(
                            color = Color.White.copy(alpha = (1f - arcOffset) * 0.55f * blinkAlpha),
                            start = Offset(62f - arcOffset * 38f, i * 26f),
                            end = Offset(44f - arcOffset * 46f, i * 26f),
                            strokeWidth = 2.5f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Spinning top propeller cap for Foquita Hélice
                if (hero.style == HeroStyle.PROPELLER_CAP) {
                    val wSpin = (14f + kotlin.math.abs(sin(time * 48f)) * 42f)
                    drawOval(
                        color = Color(0xFFFFF8E8).copy(alpha = 0.45f * blinkAlpha),
                        topLeft = Offset(10f - 28f, -68f),
                        size = Size(56f, 11f)
                    )
                    drawOval(
                        color = Color(0xFFFFD84D).copy(alpha = blinkAlpha),
                        topLeft = Offset(10f - wSpin * 0.5f, -66f),
                        size = Size(wSpin, 8f)
                    )
                    drawOval(
                        color = InkBlackDraw.copy(alpha = blinkAlpha),
                        topLeft = Offset(10f - wSpin * 0.5f, -66f),
                        size = Size(wSpin, 8f),
                        style = Stroke(2f)
                    )
                }

                // Blinking UFO lights for Alien Verde
                if (hero.style == HeroStyle.UFO_ALIEN) {
                    val blinkOn = (time * 9f).toInt() % 3
                    for (i in -1..1) {
                        val active = (i + 1) == blinkOn
                        drawCircle(
                            color = if (active) Color(0xFFFFF066) else Color(0xFF2CE8FF).copy(alpha = 0.5f),
                            radius = if (active) 7f else 5f,
                            center = Offset(i * 26f, 28f)
                        )
                    }
                }

                // Orbiting sparkle stars around Super heroes & Saturn Egg
                if (hero.style == HeroStyle.SUPER_LIME || hero.style == HeroStyle.SUPER_ONION ||
                    hero.style == HeroStyle.SUPER_PIG || hero.style == HeroStyle.CAPE_SEAL ||
                    hero.style == HeroStyle.SATURN_EGG
                ) {
                    for (i in 0 until 3) {
                        val a = time * 4.2f + i * (2f * PI.toFloat() / 3f)
                        val sx = cos(a) * 66f
                        val sy = sin(a) * 44f
                        drawStarBurst(sx, sy, 9f + sin(time * 12f + i) * 3f, hero.auraColor.copy(alpha = 0.9f), time * 3f)
                    }
                }

                // Explosive Cuphead Muzzle Firing Blast + shock ring + smoke puff + forward flare!
                if (player.muzzleFlashTimer > 0f) {
                    val f = (player.muzzleFlashTimer / 0.11f).coerceIn(0f, 1f)
                    val mx = 80f
                    val my = 4f
                    // Expanding barrel shock-ring
                    drawCircle(
                        color = Color.White.copy(alpha = f * 0.78f),
                        radius = (1f - f) * 44f + 12f,
                        center = Offset(mx, my),
                        style = Stroke(width = 4.5f * f + 1f)
                    )
                    // Forward plasma cone flare
                    drawPath(Path().apply {
                        moveTo(mx - 6f, my - 12f * f)
                        lineTo(mx + 62f * f + 18f, my)
                        lineTo(mx - 6f, my + 12f * f)
                        close()
                    }, player.weapon.color.copy(alpha = 0.85f * f))
                    drawStarBurst(mx, my, 42f * f + 14f, player.weapon.color, time * 24f)
                    drawStarBurst(mx, my, 24f * f + 8f, Color.White, -time * 28f)
                    // Cute puff of white gun smoke
                    drawCircle(Color(0xFFF6E9CE).copy(alpha = f * 0.55f), radius = 14f * (1.3f - f * 0.4f), center = Offset(mx - 4f, my - 10f))
                }
            }
        }
    }
}


/**
 * Draws the Episode Final Boss with articulated rubber-hose arms, legs, flapping wings,
 * attack wind-up anticipation, punch follow-through, 3-phase rage aura, and crisp hit flash.
 */
fun DrawScope.drawBoss(
    boss: BossEntity,
    episode: EpisodeData,
    bitmap: ImageBitmap?,
    time: Float
) {
    if (!boss.active) return

    val phaseRage = boss.phase >= 2
    val phaseFinal = boss.phase >= 3
    val speedMult = when (boss.phase) {
        3 -> 1.9f
        2 -> 1.45f
        else -> 1.0f
    }
    val swayRot = sin(boss.animTime * 3.2f * speedMult) * (if (phaseFinal) 11f else if (phaseRage) 8f else 5.5f)
    val windupScaleX = if (boss.windupTimer > 0f) 1.18f else 1f
    val windupScaleY = if (boss.windupTimer > 0f) 0.84f else 1f
    val sx = boss.squashX * windupScaleX * (if (episode.bossFlipHorizontal) -1f else 1f)
    val sy = boss.squashY * windupScaleY
    val shakeX = if (boss.isDefeated) sin(time * 75f) * 14f else if (boss.windupTimer > 0f || phaseFinal) sin(time * 55f) * (if (boss.windupTimer > 0f) 6f else 2.2f) else 0f
    val shakeY = if (boss.isDefeated) cos(time * 62f) * 10f else 0f
    val limbAlpha = if (boss.isDefeated) (1f - boss.defeatedTimer / 1.8f).coerceIn(0.25f, 1f) else 1f
    val windBack = if (boss.windupTimer > 0f) 34f else 0f
    val punchFwd = (boss.attackPunchTimer / 0.25f).coerceIn(0f, 1f) * 48f
    val limbT = time * (4.5f * speedMult)

    translate(boss.x + shakeX, boss.y + shakeY) {
        // Dramatic radial aura behind Boss (shifts orange in Phase 2, blazing crimson in Phase 3!)
        val auraColor = when (boss.phase) {
            3 -> Color(0xFFFF1E38)
            2 -> Color(0xFFFF6D1F)
            else -> episode.accentColor
        }
        val auraPulse = 152f + sin(time * (6f * speedMult)) * 20f
        drawCircle(
            brush = Brush.radialGradient(
                0f to auraColor.copy(alpha = if (phaseFinal) 0.52f else if (phaseRage) 0.36f else 0.25f),
                0.7f to auraColor.copy(alpha = 0.08f),
                1f to Color.Transparent
            ),
            radius = auraPulse,
            center = Offset.Zero
        )

        // Telegraph warning ring during wind-up anticipation!
        if (boss.windupTimer > 0f) {
            val r = 104f + boss.windupTimer * 185f
            drawCircle(
                color = Color(0xFFFFD84D).copy(alpha = 0.78f),
                radius = r,
                center = Offset.Zero,
                style = Stroke(width = 6.5f)
            )
        }

        // Animated Cuphead motion arcs around the hovering boss
        for (i in 0 until 2) {
            val arcR = 132f + i * 18f
            val start = 140f + sin(time * 6f * speedMult + i) * 20f
            drawArc(
                color = InkBlackDraw.copy(alpha = 0.28f),
                startAngle = start,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = Offset(-arcR, -arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )
        }

        // Boss sprite renders cleanly with no extra arms, legs, or wing overlays attached.

        rotate(swayRot) {
            scale(sx, sy) {
                if (bitmap != null) {
                    val filter = when {
                        boss.flashTimer > 0f -> ColorFilter.tint(Color.White)
                        phaseFinal && (time * 14f).toInt() % 2 == 0 -> ColorFilter.tint(Color(0xFFFF3040).copy(alpha = 0.34f))
                        phaseRage && (time * 10f).toInt() % 3 == 0 -> ColorFilter.tint(Color(0xFFFF9833).copy(alpha = 0.25f))
                        else -> null
                    }
                    drawSpriteCentered(
                        bitmap = bitmap,
                        cx = 0f,
                        cy = 0f,
                        targetWidth = 256f,
                        targetHeight = 256f,
                        alpha = limbAlpha,
                        colorFilter = filter
                    )
                } else {
                    drawCircle(episode.accentColor, radius = 92f)
                    drawCircle(InkBlackDraw, radius = 92f, style = Stroke(6f))
                }
            }
        }
    }
}

/**
 * Draws glowing player projectiles with curved ribbon trails, bubbles, heavy cannonballs & Super Beam!
 */
fun DrawScope.drawPlayerBullets(
    bullets: List<PlayerBullet>,
    bulletBitmaps: Map<WeaponType, ImageBitmap>,
    time: Float
) {
    bullets.forEach { b ->
        // Ribbon trail
        if (b.trail.size >= 2) {
            val trailPath = Path().apply {
                moveTo(b.trail.first().first, b.trail.first().second)
                for (i in 1 until b.trail.size) {
                    lineTo(b.trail[i].first, b.trail[i].second)
                }
            }
            drawPath(
                trailPath,
                color = b.type.color.copy(alpha = if (b.isSuper) 0.78f else 0.42f),
                style = Stroke(width = b.radius * (if (b.isSuper) 1.55f else 0.9f), cap = StrokeCap.Round)
            )
        }

        val customSprite = bulletBitmaps[b.type]
        when {
            b.isSuper -> {
                // Epic Cuphead Mega Energy Comet + Original Blue Flaming Bullet!
                val pulse = 1f + sin(time * 32f) * 0.14f
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to Color.White,
                        0.45f to Color(0xFF3CE0FF),
                        1f to Color.Transparent
                    ),
                    radius = b.radius * 2.2f * pulse,
                    center = Offset(b.x, b.y)
                )
                if (customSprite != null) {
                    drawSpriteCentered(customSprite, b.x, b.y, 108f * pulse, 72f * pulse)
                } else {
                    drawCircle(Color(0xFF3CE0FF), radius = b.radius * pulse, center = Offset(b.x, b.y))
                    drawCircle(InkBlackDraw, radius = b.radius * pulse, center = Offset(b.x, b.y), style = Stroke(5f))
                }
                drawStarBurst(b.x - 18f, b.y, b.radius * 0.9f, Color(0xFFFFF494), time * 14f)
            }
            customSprite != null && b.type != WeaponType.NORMAL -> {
                val targetW = when (b.type) {
                    WeaponType.BLACK -> 58f
                    WeaponType.BLUE -> 62f
                    WeaponType.ORANGE -> 54f
                    WeaponType.BABY -> 50f
                    else -> 44f
                }
                drawSpriteCentered(customSprite, b.x, b.y, targetW, targetW * 0.72f)
            }
            b.type == WeaponType.NORMAL -> {
                // Crisp tapered Cuphead dart
                translate(b.x, b.y) {
                    drawOval(Color(0xFFFFD84D), topLeft = Offset(-20f, -7f), size = Size(40f, 14f))
                    drawOval(InkBlackDraw, topLeft = Offset(-20f, -7f), size = Size(40f, 14f), style = Stroke(3f))
                    drawOval(Color.White, topLeft = Offset(-6f, -3.5f), size = Size(18f, 6f))
                }
            }
            else -> {
                drawCircle(b.type.color, radius = b.radius, center = Offset(b.x, b.y))
                drawCircle(InkBlackDraw, radius = b.radius, center = Offset(b.x, b.y), style = Stroke(3f))
            }
        }
    }
}

/**
 * Draws dramatic explosive muzzle burst whenever the Final Boss fires!
 */
fun DrawScope.drawBossMuzzleFlash(boss: BossEntity, time: Float) {
    if (!boss.active || boss.muzzleFlashTimer <= 0f) return
    val f = (boss.muzzleFlashTimer / 0.24f).coerceIn(0f, 1f)
    val mx = boss.lastShotX
    val my = boss.lastShotY

    drawCircle(
        brush = Brush.radialGradient(
            0f to Color.White.copy(alpha = f * 0.9f),
            0.45f to boss.lastShotColor.copy(alpha = f * 0.65f),
            1f to Color.Transparent
        ),
        radius = 110f * (1.15f - f * 0.35f),
        center = Offset(mx, my)
    )
    // Shock ring expanding outward toward player
    drawCircle(
        color = Color(0xFFFFF066).copy(alpha = f * 0.85f),
        radius = (1f - f) * 86f + 16f,
        center = Offset(mx, my),
        style = Stroke(width = 7f * f + 2f)
    )
    // Directional firing blast cone toward the left
    drawPath(Path().apply {
        moveTo(mx + 8f, my - 28f * f)
        lineTo(mx - 108f * f - 24f, my)
        lineTo(mx + 8f, my + 28f * f)
        close()
    }, boss.lastShotColor.copy(alpha = 0.8f * f))
    drawStarBurst(mx, my, 64f * f + 18f, boss.lastShotColor, time * 26f)
    drawStarBurst(mx, my, 36f * f + 10f, Color.White, -time * 32f)
}

/**
 * Draws the giant screen-crossing Super Laser beam overlay + giant original Flaming Blue Bullet!
 */
fun DrawScope.drawSuperBeamOverlay(player: PlayerEntity, blueBulletBitmap: ImageBitmap?, time: Float) {
    if (player.superActiveTimer <= 0f) return
    val beamH = (74f + sin(time * 48f) * 18f) * (player.superActiveTimer / 1.15f).coerceIn(0.2f, 1f)
    val startX = player.x + 65f
    val cy = player.y

    drawRect(
        brush = Brush.verticalGradient(
            0f to Color.Transparent,
            0.2f to Color(0xFF2CE8FF).copy(alpha = 0.65f),
            0.5f to Color.White,
            0.8f to Color(0xFF2CE8FF).copy(alpha = 0.65f),
            1f to Color.Transparent,
            startY = cy - beamH * 1.1f,
            endY = cy + beamH * 1.1f
        ),
        topLeft = Offset(startX, cy - beamH * 1.1f),
        size = Size(WORLD_W - startX + 40f, beamH * 2.2f)
    )
    // Crackling outer lightning arcs along beam
    val arc = Path().apply {
        moveTo(startX, cy)
        var x = startX
        while (x < WORLD_W + 20f) {
            x += 55f
            val dy = sin(x * 0.08f + time * 55f) * beamH * 0.85f
            lineTo(x, cy + dy)
        }
    }
    drawPath(arc, color = Color(0xFFFFF066), style = Stroke(width = 5f, cap = StrokeCap.Round))
    drawStarBurst(startX, cy, beamH * 1.15f, Color(0xFFFFF066), time * 20f)
    drawStarBurst(startX, cy, beamH * 0.68f, Color.White, -time * 24f)

    // Iconic giant original Blue Flaming Bullet streaking across the beam!
    if (blueBulletBitmap != null) {
        val prog = (1f - (player.superActiveTimer / 1.18f)).coerceIn(0f, 1f)
        val bx = startX + 30f + prog * (WORLD_W - startX)
        drawSpriteCentered(blueBulletBitmap, bx, cy, 240f, 155f)
    }
}

/**
 * Draws distinctive glowing boss projectiles with trails, sparks, stems, smoke & pulsing cores!
 */
fun DrawScope.drawEnemyBullets(bullets: List<EnemyBullet>, time: Float) {
    bullets.forEach { b ->
        if (b.trail.size >= 2) {
            val trailPath = Path().apply {
                moveTo(b.trail.first().first, b.trail.first().second)
                for (i in 1 until b.trail.size) lineTo(b.trail[i].first, b.trail[i].second)
            }
            drawPath(
                trailPath,
                color = b.color.copy(alpha = 0.42f),
                style = Stroke(width = b.radius * 1.05f, cap = StrokeCap.Round)
            )
            drawPath(
                trailPath,
                color = Color.White.copy(alpha = 0.35f),
                style = Stroke(width = b.radius * 0.4f, cap = StrokeCap.Round)
            )
        }

        // Soft glowing aura around every enemy bullet for high readability & juice
        drawCircle(
            brush = Brush.radialGradient(
                0f to b.color.copy(alpha = 0.52f),
                1f to Color.Transparent
            ),
            radius = b.radius * 1.9f,
            center = Offset(b.x, b.y)
        )

        rotate(b.rotation, pivot = Offset(b.x, b.y)) {
            when (b.kind) {
                EnemyBulletKind.NOTE -> {
                    // Glowing bouncy musical note / magic star orb!
                    drawCircle(b.color, radius = b.radius, center = Offset(b.x, b.y))
                    drawCircle(InkBlackDraw, radius = b.radius, center = Offset(b.x, b.y), style = Stroke(3.5f))
                    drawCircle(Color.White.copy(alpha = 0.85f), radius = b.radius * 0.36f, center = Offset(b.x - 4f, b.y - 4f))
                    // Little animated music stem & flag
                    drawLine(InkBlackDraw, Offset(b.x + b.radius * 0.65f, b.y), Offset(b.x + b.radius * 0.65f, b.y - b.radius * 1.55f), 4f, StrokeCap.Round)
                    drawLine(b.color, Offset(b.x + b.radius * 0.65f, b.y - b.radius * 1.5f), Offset(b.x + b.radius * 1.45f, b.y - b.radius * 1.1f), 4.5f, StrokeCap.Round)
                }
                EnemyBulletKind.BOMB -> {
                    // Flaming vintage cannonball with sizzling spark & heat core!
                    drawCircle(Color(0xFF2B2420), radius = b.radius, center = Offset(b.x, b.y))
                    drawCircle(Color(0xFFFF6D1F).copy(alpha = 0.8f + sin(time * 26f) * 0.2f), radius = b.radius * 0.55f, center = Offset(b.x, b.y))
                    drawCircle(Color(0xFFFFF066), radius = b.radius * 0.24f, center = Offset(b.x, b.y))
                    drawCircle(InkBlackDraw, radius = b.radius, center = Offset(b.x, b.y), style = Stroke(4f))
                    drawStarBurst(b.x + b.radius * 0.65f, b.y - b.radius * 0.65f, 13f + sin(time * 32f) * 3f, Color(0xFFFFD84D), time * 20f)
                }
                EnemyBulletKind.NEEDLE, EnemyBulletKind.STINGER -> {
                    // Glowing razor needle / wasp stinger with trailing energy flare!
                    val p = Path().apply {
                        moveTo(b.x - b.radius * 1.65f, b.y)
                        lineTo(b.x + b.radius * 1.0f, b.y - b.radius * 0.62f)
                        lineTo(b.x + b.radius * 0.55f, b.y)
                        lineTo(b.x + b.radius * 1.0f, b.y + b.radius * 0.62f)
                        close()
                    }
                    drawPath(p, b.color)
                    drawLine(Color.White.copy(alpha = 0.9f), Offset(b.x - b.radius * 1.3f, b.y), Offset(b.x + b.radius * 0.4f, b.y), 3f, StrokeCap.Round)
                    drawPath(p, InkBlackDraw, style = Stroke(3f))
                }
                EnemyBulletKind.TIRE -> {
                    // Heavy spinning spiked wheel with metallic sheen & flying sparks!
                    for (i in 0 until 8) {
                        val a = i * (PI / 4.0).toFloat()
                        drawLine(
                            Color(0xFFFFD84D),
                            Offset(b.x + cos(a) * b.radius * 0.72f, b.y + sin(a) * b.radius * 0.72f),
                            Offset(b.x + cos(a) * (b.radius + 11f), b.y + sin(a) * (b.radius + 11f)),
                            strokeWidth = 5f,
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(Color(0xFF31353D), radius = b.radius, center = Offset(b.x, b.y))
                    drawCircle(Color(0xFF8E9AAF), radius = b.radius * 0.48f, center = Offset(b.x, b.y))
                    drawCircle(Color.White.copy(alpha = 0.6f), radius = b.radius * 0.2f, center = Offset(b.x - 4f, b.y - 4f))
                    drawCircle(InkBlackDraw, radius = b.radius, center = Offset(b.x, b.y), style = Stroke(3.8f))
                }
                EnemyBulletKind.BLADE -> {
                    // Whirring jagged buzzsaw with gleaming blur ring!
                    drawCircle(Color.White.copy(alpha = 0.35f), radius = b.radius * 1.38f, center = Offset(b.x, b.y), style = Stroke(3f))
                    drawStarBurst(b.x, b.y, b.radius * 1.32f, Color(0xFFD0D5DC), 0f)
                    drawCircle(Color(0xFFFF4F79), radius = b.radius * 0.38f, center = Offset(b.x, b.y))
                    drawCircle(InkBlackDraw, radius = b.radius * 0.38f, center = Offset(b.x, b.y), style = Stroke(2.8f))
                }
                EnemyBulletKind.MUD -> {
                    // Chunky splattering mudball with flying mini droplets
                    drawCircle(Color(0xFF6B4423), radius = b.radius, center = Offset(b.x, b.y))
                    drawCircle(Color(0xFFA06B3B), radius = b.radius * 0.46f, center = Offset(b.x - 4f, b.y - 4f))
                    drawCircle(InkBlackDraw, radius = b.radius, center = Offset(b.x, b.y), style = Stroke(3.6f))
                    drawCircle(Color(0xFF6B4423), radius = 5f, center = Offset(b.x + b.radius + 4f, b.y - 6f))
                    drawCircle(Color(0xFF6B4423), radius = 4f, center = Offset(b.x + b.radius + 2f, b.y + 7f))
                }
                EnemyBulletKind.ACID -> {
                    // Bubbling neon toxic orb with rising vapor bubbles!
                    val pulse = 1f + sin(time * 18f) * 0.1f
                    drawCircle(Color(0xFF7BFF4F), radius = b.radius * pulse, center = Offset(b.x, b.y))
                    drawCircle(Color(0xFFE3FFD0), radius = b.radius * 0.42f, center = Offset(b.x - 4f, b.y - 4f))
                    drawCircle(InkBlackDraw, radius = b.radius * pulse, center = Offset(b.x, b.y), style = Stroke(3.4f))
                    drawCircle(Color(0xFF7BFF4F), radius = 4.5f, center = Offset(b.x + b.radius * 0.8f, b.y - b.radius * 0.7f))
                }
            }
        }
    }
}

/**
 * Draws vintage floating maletincitos/weapon crates featuring the ACTUAL original HTML weapon sprites!
 */
fun DrawScope.drawPickupCrates(
    crates: List<PickupCrate>,
    bulletBitmaps: Map<WeaponType, ImageBitmap>,
    medkitBitmap: ImageBitmap?,
    time: Float
) {
    crates.forEach { c ->
        val weaponType = when (c.kind) {
            PickupKind.WEAPON_ORANGE -> WeaponType.ORANGE
            PickupKind.WEAPON_BABY -> WeaponType.BABY
            PickupKind.WEAPON_BLACK -> WeaponType.BLACK
            PickupKind.WEAPON_BLUE -> WeaponType.BLUE
            PickupKind.HEALTH -> null
        }
        val boxColor = weaponType?.color ?: Color(0xFFFF4655)
        val tag = when (c.kind) {
            PickupKind.WEAPON_ORANGE -> "NARANJA"
            PickupKind.WEAPON_BABY -> "BEBÉ"
            PickupKind.WEAPON_BLACK -> "NEGRA"
            PickupKind.WEAPON_BLUE -> "AZUL"
            PickupKind.HEALTH -> "+1 ♥"
        }

        translate(c.x, c.y) {
            val pulse = 1f + sin(time * 9f + c.phase) * 0.08f
            // Spinning starburst halo behind maletín so players spot it right away!
            drawCircle(
                brush = Brush.radialGradient(
                    0f to boxColor.copy(alpha = 0.55f),
                    1f to Color.Transparent
                ),
                radius = 52f * pulse,
                center = Offset.Zero
            )
            drawStarBurst(0f, 0f, 44f * pulse, Color(0xFFFFF494).copy(alpha = 0.38f), time * 35f + c.phase * 10f)

            rotate(sin(time * 5f + c.phase) * 8f) {
                scale(pulse, pulse) {
                    if (c.kind == PickupKind.HEALTH && medkitBitmap != null) {
                        drawSpriteCentered(medkitBitmap, 0f, 0f, 70f, 64f)
                    } else {
                        // Vintage Maletín handle on top!
                        drawRoundRect(
                            color = InkBlackDraw,
                            topLeft = Offset(-14f, -38f),
                            size = Size(28f, 16f),
                            cornerRadius = CornerRadius(6f, 6f),
                            style = Stroke(5.5f)
                        )
                        drawRoundRect(
                            color = Color(0xFFD69F4E),
                            topLeft = Offset(-14f, -38f),
                            size = Size(28f, 16f),
                            cornerRadius = CornerRadius(6f, 6f),
                            style = Stroke(2.5f)
                        )
                        // Briefcase/Maletín cream frame & bright colored interior window
                        drawRoundRect(
                            color = Color(0xFFF6E9CE),
                            topLeft = Offset(-36f, -27f),
                            size = Size(72f, 54f),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        drawRoundRect(
                            color = boxColor.copy(alpha = 0.92f),
                            topLeft = Offset(-30f, -21f),
                            size = Size(60f, 42f),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                        // Brass latches on the top seam
                        drawRect(Color(0xFFFFD84D), Offset(-20f, -26f), Size(8f, 9f))
                        drawRect(InkBlackDraw, Offset(-20f, -26f), Size(8f, 9f), style = Stroke(2f))
                        drawRect(Color(0xFFFFD84D), Offset(12f, -26f), Size(8f, 9f))
                        drawRect(InkBlackDraw, Offset(12f, -26f), Size(8f, 9f), style = Stroke(2f))
                        drawRoundRect(
                            color = InkBlackDraw,
                            topLeft = Offset(-36f, -27f),
                            size = Size(72f, 54f),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = Stroke(4.5f)
                        )

                        // Original HTML weapon bullet sprite gleaming inside the maletín!
                        val iconBmp = weaponType?.let { bulletBitmaps[it] }
                        if (iconBmp != null) {
                            drawSpriteCentered(iconBmp, 0f, -2f, 52f, 36f)
                        }
                        // Crisp label banner across bottom rim
                        drawRoundRect(
                            color = InkBlackDraw.copy(alpha = 0.85f),
                            topLeft = Offset(-28f, 14f),
                            size = Size(56f, 16f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawContext.canvas.nativeCanvas.apply {
                            val paint = android.graphics.Paint().apply {
                                color = android.graphics.Color.parseColor("#FFE45E")
                                textAlign = android.graphics.Paint.Align.CENTER
                                textSize = 10.5f
                                isFakeBoldText = true
                                isAntiAlias = true
                            }
                            drawText(tag, 0f, 25.5f, paint)
                        }
                    }
                }
            }
        }
    }
}

fun DrawScope.drawEffects(
    particles: List<Particle>,
    shockwaves: List<Shockwave>,
    comicPops: List<ComicPop>,
    time: Float
) {
    shockwaves.forEach { s ->
        val alpha = (s.life / s.maxLife).coerceIn(0f, 1f)
        drawCircle(
            color = s.color.copy(alpha = alpha * 0.85f),
            radius = s.radius,
            center = Offset(s.x, s.y),
            style = Stroke(width = 8f * alpha + 2f)
        )
    }

    particles.forEach { p ->
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        if (p.isStar) {
            drawStarBurst(p.x, p.y, p.size * (0.4f + alpha * 0.6f), p.color.copy(alpha = alpha), p.rotation)
        } else if (p.isSmoke) {
            drawCircle(p.color.copy(alpha = alpha * 0.65f), radius = p.size * (1.25f - alpha * 0.3f), center = Offset(p.x, p.y))
            drawCircle(InkBlackDraw.copy(alpha = alpha * 0.35f), radius = p.size * (1.25f - alpha * 0.3f), center = Offset(p.x, p.y), style = Stroke(2f))
        } else {
            drawCircle(p.color.copy(alpha = alpha), radius = p.size * alpha + 1.5f, center = Offset(p.x, p.y))
        }
    }

    comicPops.forEach { pop ->
        val alpha = (pop.life / pop.maxLife).coerceIn(0f, 1f)
        val bounce = if (alpha > 0.7f) 1f + (1f - alpha) * 1.4f else alpha * 1.35f
        val sizePx = (30f * pop.scale * bounce.coerceIn(0.6f, 1.45f))
        translate(pop.x, pop.y) {
            rotate(pop.tilt) {
                drawContext.canvas.nativeCanvas.apply {
                    val strokePaint = android.graphics.Paint().apply {
                        textAlign = android.graphics.Paint.Align.CENTER
                        textSize = sizePx
                        isAntiAlias = true
                        isFakeBoldText = true
                        style = android.graphics.Paint.Style.STROKE
                        strokeWidth = 7f
                        color = android.graphics.Color.argb((alpha * 255).toInt(), 26, 18, 14)
                    }
                    val fillPaint = android.graphics.Paint().apply {
                        textAlign = android.graphics.Paint.Align.CENTER
                        textSize = sizePx
                        isAntiAlias = true
                        isFakeBoldText = true
                        color = android.graphics.Color.argb(
                            (alpha * 255).toInt(),
                            (pop.color.red * 255).toInt(),
                            (pop.color.green * 255).toInt(),
                            (pop.color.blue * 255).toInt()
                        )
                    }
                    drawText(pop.text, 0f, 0f, strokePaint)
                    drawText(pop.text, 0f, 0f, fillPaint)
                }
            }
        }
    }
}

private fun DrawScope.drawStarBurst(cx: Float, cy: Float, radius: Float, color: Color, rotationDeg: Float) {
    val points = 6
    val path = Path()
    for (i in 0 until points * 2) {
        val a = (rotationDeg * PI / 180.0) + i * (PI / points)
        val r = if (i % 2 == 0) radius else radius * 0.44f
        val px = cx + (cos(a) * r).toFloat()
        val py = cy + (sin(a) * r).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawSpriteCentered(
    bitmap: ImageBitmap,
    cx: Float,
    cy: Float,
    targetWidth: Float,
    targetHeight: Float,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null
) {
    val bw = bitmap.width.toFloat().coerceAtLeast(1f)
    val bh = bitmap.height.toFloat().coerceAtLeast(1f)
    val scale = minOf(targetWidth / bw, targetHeight / bh)
    val dw = (bw * scale).toInt().coerceAtLeast(1)
    val dh = (bh * scale).toInt().coerceAtLeast(1)
    drawImage(
        image = bitmap,
        dstOffset = IntOffset((cx - dw / 2f).toInt(), (cy - dh / 2f).toInt()),
        dstSize = IntSize(dw, dh),
        alpha = alpha,
        colorFilter = colorFilter
    )
}
