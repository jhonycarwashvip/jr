package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val MinionInk = Color(0xFF1A120E)
private val GloveCream = Color(0xFFFFF8E8)

/**
 * Draws a bespoke Cuphead rubber-hose helper minion matched to its Final Boss!
 * All 16 bosses have a cohesive, articulated mini-cohort with moving arms, legs, wings & props.
 */
fun DrawScope.drawThemedMinion(enemy: MinionEnemy, time: Float) {
    val t = time * (if (enemy.isElite) 1.25f else 1f) + enemy.phase
    val scaleFactor = if (enemy.isElite) 1.38f else 1.0f
    val flash = enemy.flashTimer > 0f
    val squashX = 1f + sin(t * 9f) * 0.07f
    val squashY = 1f - sin(t * 9f) * 0.07f
    val swing = enemy.attackSwing.coerceIn(0f, 1f)
    val tilt = sin(t * 4.5f) * 6f - swing * 12f

    translate(enemy.x, enemy.y) {
        // Elite captain glowing halo
        if (enemy.isElite) {
            val pulse = 44f + sin(time * 12f) * 6f
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFFFFD84D).copy(alpha = 0.5f),
                    1f to Color.Transparent
                ),
                radius = pulse,
                center = Offset.Zero
            )
        }

        rotate(tilt) {
            scale(scaleFactor * squashX, scaleFactor * squashY) {
                when (enemy.theme) {
                    MinionTheme.DRAGON_WHELP -> drawDragonWhelp(t, flash, swing)
                    MinionTheme.GRYPHON_CHICK -> drawGryphonChick(t, flash, swing)
                    MinionTheme.FAIRY_SPRITE -> drawFairySprite(t, flash, swing)
                    MinionTheme.WIZARD_HAT -> drawWizardHatSprite(t, flash, swing)
                    MinionTheme.GHOST_IMP -> drawGhostImp(t, flash, swing)
                    MinionTheme.MECHA_BIRD -> drawMechaBird(t, flash, swing)
                    MinionTheme.VAMPIRE_BAT -> drawVampireBat(t, flash, swing)
                    MinionTheme.SEA_SERPENT -> drawSeaSerpent(t, flash, swing)
                    MinionTheme.MARACA_DANCER -> drawMaracaDancer(t, flash, swing)
                    MinionTheme.CANNON_WORM -> drawCannonWorm(t, flash, swing)
                    MinionTheme.MINI_MOSQUITO -> drawMiniMosquito(t, flash, swing)
                    MinionTheme.HORNET_SOLDIER -> drawHornetSoldier(t, flash, swing)
                    MinionTheme.ARMORED_BEETLE -> drawArmoredBeetle(t, flash, swing)
                    MinionTheme.NINJA_ROACH -> drawNinjaRoach(t, flash, swing)
                    MinionTheme.SPRING_WORM -> drawSpringWorm(t, flash, swing)
                    MinionTheme.TOXIC_FLY -> drawToxicFly(t, flash, swing)
                }

                // Golden crown for Elite Minion Captains!
                if (enemy.isElite) {
                    val crown = Path().apply {
                        moveTo(-16f, -30f)
                        lineTo(-18f, -44f)
                        lineTo(-6f, -36f)
                        lineTo(0f, -48f)
                        lineTo(6f, -36f)
                        lineTo(18f, -44f)
                        lineTo(16f, -30f)
                        close()
                    }
                    drawPath(crown, Color(0xFFFFD84D))
                    drawPath(crown, MinionInk, style = Stroke(2.8f, join = StrokeJoin.Round))
                    drawCircle(Color(0xFFFF4655), 3f, Offset(0f, -39f))
                }
            }
        }
    }
}

/** Shared helper: draws a classic bent rubber-hose arm ending in a white Cuphead glove. */
private fun DrawScope.drawHoseArm(
    shoulder: Offset,
    elbow: Offset,
    hand: Offset,
    armColor: Color,
    gloveColor: Color = GloveCream,
    strokeW: Float = 5.5f,
    handR: Float = 7f
) {
    val p = Path().apply {
        moveTo(shoulder.x, shoulder.y)
        quadraticTo(elbow.x, elbow.y, hand.x, hand.y)
    }
    drawPath(p, MinionInk, style = Stroke(strokeW + 4f, cap = StrokeCap.Round))
    drawPath(p, armColor, style = Stroke(strokeW, cap = StrokeCap.Round))
    drawCircle(gloveColor, radius = handR, center = hand)
    drawCircle(MinionInk, radius = handR, center = hand, style = Stroke(2.6f))
}

/** Shared helper: draws a swinging rubber-hose leg ending in a cute cartoon boot/foot. */
private fun DrawScope.drawHoseLeg(
    hip: Offset,
    knee: Offset,
    foot: Offset,
    legColor: Color,
    shoeColor: Color
) {
    val p = Path().apply {
        moveTo(hip.x, hip.y)
        quadraticTo(knee.x, knee.y, foot.x, foot.y)
    }
    drawPath(p, MinionInk, style = Stroke(9f, cap = StrokeCap.Round))
    drawPath(p, legColor, style = Stroke(5f, cap = StrokeCap.Round))
    drawOval(shoeColor, Offset(foot.x - 11f, foot.y - 4f), Size(16f, 10f))
    drawOval(MinionInk, Offset(foot.x - 11f, foot.y - 4f), Size(16f, 10f), style = Stroke(2.6f))
}

/** Shared helper: expressive Cuphead grumpy/mischievous eyes facing left toward the hero. */
private fun DrawScope.drawCartoonEye(cx: Float, cy: Float, r: Float, angry: Boolean = true, pupilColor: Color = MinionInk) {
    drawCircle(Color.White, r, Offset(cx, cy))
    drawCircle(MinionInk, r, Offset(cx, cy), style = Stroke(2.6f))
    drawCircle(pupilColor, r * 0.44f, Offset(cx - r * 0.22f, cy))
    drawCircle(Color.White, r * 0.16f, Offset(cx - r * 0.34f, cy - r * 0.18f))
    if (angry) {
        drawLine(MinionInk, Offset(cx - r * 0.9f, cy - r * 1.15f), Offset(cx + r * 0.7f, cy - r * 0.55f), 3.6f, StrokeCap.Round)
    }
}

private fun DrawScope.drawBatWing(pivot: Offset, flapAngle: Float, fill: Color, scaleVal: Float = 1f) {
    translate(pivot.x, pivot.y) {
        rotate(flapAngle, pivot = Offset.Zero) {
            scale(scaleVal, scaleVal, pivot = Offset.Zero) {
                val p = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(14f, -26f)
                    lineTo(30f, -18f)
                    quadraticTo(22f, -6f, 26f, 4f)
                    quadraticTo(14f, -2f, 12f, 8f)
                    quadraticTo(4f, 0f, 0f, 0f)
                    close()
                }
                drawPath(p, fill)
                drawPath(p, MinionInk, style = Stroke(2.8f, join = StrokeJoin.Round))
            }
        }
    }
}

private fun DrawScope.drawBugWing(pivot: Offset, flapAngle: Float, tint: Color = Color(0xFFEAF7FF), w: Float = 28f, h: Float = 15f) {
    translate(pivot.x, pivot.y) {
        rotate(flapAngle, pivot = Offset.Zero) {
            drawOval(tint.copy(alpha = 0.85f), Offset(-4f, -h), Size(w, h))
            drawOval(MinionInk, Offset(-4f, -h), Size(w, h), style = Stroke(2.4f))
        }
    }
}

// 1) Dragóncito de Brasa (matches Dragón Rey de Fuego)
private fun DrawScope.drawDragonWhelp(t: Float, flash: Boolean, swing: Float) {
    val body = if (flash) Color.White else Color(0xFFD93829)
    val belly = if (flash) Color.White else Color(0xFFFFB74D)
    val wingFlap = sin(t * 16f) * 32f
    val legKick = sin(t * 10f) * 10f

    // Flaming whip tail
    val tail = Path().apply {
        moveTo(18f, 8f)
        quadraticTo(36f, 14f + sin(t * 8f) * 8f, 46f, -2f + sin(t * 10f) * 6f)
    }
    drawPath(tail, MinionInk, style = Stroke(10f, cap = StrokeCap.Round))
    drawPath(tail, body, style = Stroke(6f, cap = StrokeCap.Round))
    drawCircle(Color(0xFFFFD84D), 8f, Offset(47f, -4f + sin(t * 10f) * 6f))
    drawCircle(Color(0xFFFF6B2D), 5f, Offset(47f, -4f + sin(t * 10f) * 6f))

    drawBatWing(Offset(2f, -12f), -wingFlap - 18f, Color(0xFF9C1E14), 0.9f)
    drawHoseLeg(Offset(-4f, 16f), Offset(-12f, 24f), Offset(-14f + legKick, 32f), body, Color(0xFFFFB74D))
    drawHoseLeg(Offset(10f, 16f), Offset(6f, 24f), Offset(10f - legKick, 32f), body, Color(0xFFFFB74D))

    // Back arm
    drawHoseArm(Offset(-12f, -2f), Offset(-24f, -8f), Offset(-32f - swing * 10f, -2f + sin(t * 9f) * 6f), body, Color(0xFFFFB74D))

    // Dragon body & head
    drawOval(body, Offset(-24f, -22f), Size(48f, 42f))
    drawOval(belly, Offset(-20f, -2f), Size(24f, 20f))
    drawOval(MinionInk, Offset(-24f, -22f), Size(48f, 42f), style = Stroke(3.6f))
    // Golden crest horns
    val horn = Path().apply {
        moveTo(-6f, -20f); lineTo(2f, -34f); lineTo(8f, -19f); close()
    }
    drawPath(horn, Color(0xFFFFD84D))
    drawPath(horn, MinionInk, style = Stroke(2.5f))
    // Snout
    drawOval(body, Offset(-34f, -6f), Size(18f, 14f))
    drawOval(MinionInk, Offset(-34f, -6f), Size(18f, 14f), style = Stroke(3f))
    drawBatWing(Offset(10f, -12f), wingFlap - 8f, Color(0xFFFF6B2D), 1.0f)
    drawCartoonEye(-10f, -8f, 8.5f)
    // Front claw arm punching forward
    drawHoseArm(Offset(2f, 6f), Offset(-14f, 16f), Offset(-28f - swing * 12f, 12f - sin(t * 9f) * 6f), body, Color(0xFFFFD84D))
}

// 2) Polluelo Grifo (matches Grifo Piloto)
private fun DrawScope.drawGryphonChick(t: Float, flash: Boolean, swing: Float) {
    val body = if (flash) Color.White else Color(0xFFD69F4E)
    val wingC = if (flash) Color.White else Color(0xFFF6E9CE)
    val flap = sin(t * 18f) * 34f
    val kick = sin(t * 11f) * 11f

    drawHoseLeg(Offset(-4f, 16f), Offset(-10f, 25f), Offset(-14f + kick, 32f), body, Color(0xFFFFD23D))
    drawHoseLeg(Offset(10f, 16f), Offset(6f, 25f), Offset(10f - kick, 32f), body, Color(0xFFFFD23D))
    drawBugWing(Offset(8f, -10f), -flap - 20f, wingC, 36f, 20f)
    drawHoseArm(Offset(-10f, 4f), Offset(-22f, -4f), Offset(-30f - swing * 10f, 2f + sin(t * 10f) * 6f), body, GloveCream)

    drawOval(body, Offset(-24f, -20f), Size(48f, 38f))
    drawOval(MinionInk, Offset(-24f, -20f), Size(48f, 38f), style = Stroke(3.6f))
    // Aviator cap & goggles
    drawArc(Color(0xFF5A371A), 180f, 180f, true, Offset(-20f, -23f), Size(40f, 22f))
    drawCircle(Color(0xFF6CE5FF), 6f, Offset(-10f, -16f))
    drawCircle(MinionInk, 6f, Offset(-10f, -16f), style = Stroke(2.2f))
    // Eagle beak
    val beak = Path().apply {
        moveTo(-22f, -2f); lineTo(-38f, 3f); lineTo(-22f, 9f); close()
    }
    drawPath(beak, Color(0xFFFFD23D))
    drawPath(beak, MinionInk, style = Stroke(2.6f))
    drawBugWing(Offset(12f, -8f), flap, wingC, 34f, 18f)
    drawCartoonEye(-8f, -6f, 8f)
}

// 3) Duende de Polen (matches Hada Mariposa)
private fun DrawScope.drawFairySprite(t: Float, flash: Boolean, swing: Float) {
    val dress = if (flash) Color.White else Color(0xFFFF7AD9)
    val skin = if (flash) Color.White else Color(0xFFFFE5D9)
    val flap = sin(t * 24f) * 28f
    val kick = sin(t * 9f) * 9f

    drawBugWing(Offset(6f, -12f), flap - 22f, Color(0xFFFFD6F5), 34f, 20f)
    drawBugWing(Offset(10f, 2f), -flap + 12f, Color(0xFF8BE9FF), 26f, 16f)
    drawHoseLeg(Offset(-4f, 14f), Offset(-6f, 24f), Offset(-8f + kick, 32f), skin, Color(0xFFFF7AD9))
    drawHoseLeg(Offset(8f, 14f), Offset(6f, 24f), Offset(10f - kick, 32f), skin, Color(0xFFFF7AD9))

    // Cone fairy dress
    val skirt = Path().apply {
        moveTo(0f, -10f); lineTo(-18f, 16f); lineTo(18f, 16f); close()
    }
    drawPath(skirt, dress)
    drawPath(skirt, MinionInk, style = Stroke(3.2f, join = StrokeJoin.Round))
    drawCircle(skin, 14f, Offset(-2f, -14f))
    drawCircle(MinionInk, 14f, Offset(-2f, -14f), style = Stroke(3.2f))
    drawCartoonEye(-7f, -15f, 6.5f, angry = false, pupilColor = Color(0xFF6B21A8))

    // Waving wand arm!
    val hand = Offset(-28f - swing * 10f, -4f + sin(t * 10f) * 8f)
    drawHoseArm(Offset(-6f, -2f), Offset(-18f, 2f), hand, skin, GloveCream)
    drawLine(Color(0xFFFFD84D), hand, Offset(hand.x - 14f, hand.y - 14f), 3.5f, StrokeCap.Round)
    drawCircle(Color(0xFFFFF066), 6.5f, Offset(hand.x - 14f, hand.y - 14f))
}

// 4) Mini-Hechicero (matches Mago en Nube)
private fun DrawScope.drawWizardHatSprite(t: Float, flash: Boolean, swing: Float) {
    val robe = if (flash) Color.White else Color(0xFF6E4AC9)
    val kick = sin(t * 8f) * 10f

    // Floating cloud base
    drawOval(Color(0xFFF0E6FF), Offset(-26f, 12f), Size(52f, 18f))
    drawOval(MinionInk, Offset(-26f, 12f), Size(52f, 18f), style = Stroke(3f))
    drawHoseLeg(Offset(-6f, 12f), Offset(-10f, 22f), Offset(-12f + kick, 29f), robe, Color(0xFFFFD84D))
    drawHoseLeg(Offset(8f, 12f), Offset(6f, 22f), Offset(10f - kick, 29f), robe, Color(0xFFFFD84D))

    // Starry cloak
    val body = Path().apply {
        moveTo(0f, -12f); lineTo(-22f, 16f); lineTo(22f, 16f); close()
    }
    drawPath(body, robe)
    drawPath(body, MinionInk, style = Stroke(3.4f, join = StrokeJoin.Round))
    drawCircle(Color(0xFFFFD84D), 3f, Offset(0f, 4f))

    // Pointed hat
    val hat = Path().apply {
        moveTo(-22f, -10f); lineTo(12f, -38f); lineTo(20f, -10f); close()
    }
    drawPath(hat, Color(0xFF423078))
    drawPath(hat, MinionInk, style = Stroke(3.2f, join = StrokeJoin.Round))
    drawCartoonEye(-8f, -4f, 7.5f, pupilColor = Color(0xFF2CE8FF))

    // Two floating spell-casting arms!
    val spellHand = Offset(-32f - swing * 12f, -4f + sin(t * 10f) * 10f)
    drawHoseArm(Offset(-10f, 2f), Offset(-22f, -6f), spellHand, robe, GloveCream)
    drawCircle(Color(0xFF9B7BFF), 7f + sin(t * 20f) * 2f, Offset(spellHand.x - 10f, spellHand.y))
    drawHoseArm(Offset(10f, 2f), Offset(22f, -4f), Offset(28f, -12f + cos(t * 9f) * 8f), robe, GloveCream)
}

// 5) Espectro Bromista (matches Fantasma)
private fun DrawScope.drawGhostImp(t: Float, flash: Boolean, swing: Float) {
    val body = if (flash) Color.White else Color(0xFFD9F7FF)
    val wave = sin(t * 11f) * 8f

    val sheet = Path().apply {
        moveTo(-22f, 0f)
        quadraticTo(-22f, -28f, 0f, -28f)
        quadraticTo(22f, -28f, 22f, 0f)
        lineTo(24f, 24f + wave * 0.4f)
        lineTo(12f, 16f)
        lineTo(0f, 26f - wave * 0.5f)
        lineTo(-12f, 16f)
        lineTo(-22f, 24f + wave * 0.4f)
        close()
    }
    drawPath(sheet, body.copy(alpha = 0.92f))
    drawPath(sheet, MinionInk, style = Stroke(3.4f, join = StrokeJoin.Round))

    // Big expressive waving ghost arms with white gloves!
    drawHoseArm(Offset(-16f, -2f), Offset(-28f, -12f), Offset(-36f - swing * 12f, -4f + sin(t * 12f) * 12f), body, GloveCream)
    drawHoseArm(Offset(16f, -2f), Offset(26f, -12f), Offset(32f, -2f - sin(t * 12f) * 12f), body, GloveCream)
    drawCartoonEye(-9f, -10f, 8f, pupilColor = Color(0xFF0E7490))
    drawCartoonEye(4f, -10f, 6.5f, pupilColor = Color(0xFF0E7490))
    // Cheeky mouth
    drawOval(MinionInk, Offset(-12f, 2f), Size(14f, 9f))
    drawOval(Color(0xFFFF4655), Offset(-9f, 6f), Size(8f, 4f))
}

// 6) Pajarito Mecánico (matches Pájaro Mecánico)
private fun DrawScope.drawMechaBird(t: Float, flash: Boolean, swing: Float) {
    val body = if (flash) Color.White else Color(0xFF217A62)
    val flap = sin(t * 20f) * 30f
    val kick = sin(t * 12f) * 9f

    // Spinning wind-up key on tail!
    translate(26f, 0f) {
        rotate(t * 240f, pivot = Offset.Zero) {
            drawOval(Color(0xFFFFD84D), Offset(-4f, -14f), Size(8f, 28f))
            drawOval(MinionInk, Offset(-4f, -14f), Size(8f, 28f), style = Stroke(2.4f))
        }
    }
    drawHoseLeg(Offset(-4f, 16f), Offset(-10f, 25f), Offset(-12f + kick, 32f), Color(0xFF8E9AAF), Color(0xFFFFD84D))
    drawHoseLeg(Offset(10f, 16f), Offset(6f, 25f), Offset(10f - kick, 32f), Color(0xFF8E9AAF), Color(0xFFFFD84D))

    drawRoundRect(body, Offset(-24f, -18f), Size(48f, 36f), CornerRadius(14f, 14f))
    drawRoundRect(MinionInk, Offset(-24f, -18f), Size(48f, 36f), CornerRadius(14f, 14f), style = Stroke(3.6f))
    drawBugWing(Offset(8f, -6f), flap, Color(0xFF5EEA7A), 30f, 16f)
    // Brass beak
    val beak = Path().apply {
        moveTo(-24f, -6f); lineTo(-38f, 2f); lineTo(-24f, 10f); close()
    }
    drawPath(beak, Color(0xFFFFD84D))
    drawPath(beak, MinionInk, style = Stroke(2.8f))
    // Glowing sensor lens eye
    drawCircle(Color(0xFFFF6D1F), 7.5f, Offset(-10f, -5f))
    drawCircle(Color(0xFFFFF066), 3.5f, Offset(-12f, -6f))
    drawCircle(MinionInk, 7.5f, Offset(-10f, -5f), style = Stroke(2.6f))
    drawHoseArm(Offset(-6f, 8f), Offset(-20f, 16f), Offset(-30f - swing * 12f, 10f + sin(t * 10f) * 5f), Color(0xFF8E9AAF), Color(0xFFFFD84D))
}

// 7) Murciélago Vampiro (matches Murciélago Vampiro)
private fun DrawScope.drawVampireBat(t: Float, flash: Boolean, swing: Float) {
    val body = if (flash) Color.White else Color(0xFF471535)
    val flap = sin(t * 17f) * 34f
    val kick = sin(t * 11f) * 8f

    drawBatWing(Offset(-2f, -8f), -flap - 16f, Color(0xFF7B2050), 1.05f)
    drawHoseLeg(Offset(-4f, 16f), Offset(-8f, 24f), Offset(-10f + kick, 32f), body, Color(0xFFFF3D81))
    drawHoseLeg(Offset(8f, 16f), Offset(6f, 24f), Offset(10f - kick, 32f), body, Color(0xFFFF3D81))

    drawOval(body, Offset(-22f, -20f), Size(44f, 38f))
    drawOval(MinionInk, Offset(-22f, -20f), Size(44f, 38f), style = Stroke(3.6f))
    // Pointy ears
    val e1 = Path().apply { moveTo(-14f, -16f); lineTo(-18f, -32f); lineTo(-4f, -19f); close() }
    val e2 = Path().apply { moveTo(2f, -19f); lineTo(12f, -32f); lineTo(16f, -15f); close() }
    drawPath(e1, body); drawPath(e1, MinionInk, style = Stroke(2.8f))
    drawPath(e2, body); drawPath(e2, MinionInk, style = Stroke(2.8f))
    // Red vampire bow tie & fangs
    drawOval(Color(0xFFFF3D81), Offset(-12f, 10f), Size(14f, 8f))
    drawPath(Path().apply { moveTo(-14f, 2f); lineTo(-11f, 9f); lineTo(-8f, 2f); close() }, Color.White)
    drawBatWing(Offset(8f, -6f), flap - 4f, Color(0xFFFF3D81), 1.05f)
    drawCartoonEye(-9f, -6f, 8f, pupilColor = Color(0xFFFF3D81))
    drawHoseArm(Offset(-10f, 4f), Offset(-24f, 12f), Offset(-32f - swing * 12f, 4f + sin(t * 11f) * 8f), body, GloveCream)
}

// 8) Dragón Marino (matches Dragón Marino Pirata)
private fun DrawScope.drawSeaSerpent(t: Float, flash: Boolean, swing: Float) {
    val body = if (flash) Color.White else Color(0xFF1F7A9E)
    val kick = sin(t * 10f) * 10f

    // Undulating finned tail
    val tail = Path().apply {
        moveTo(16f, 6f)
        quadraticTo(34f, -6f + sin(t * 10f) * 10f, 44f, 10f + sin(t * 10f) * 12f)
    }
    drawPath(tail, MinionInk, style = Stroke(12f, cap = StrokeCap.Round))
    drawPath(tail, body, style = Stroke(7f, cap = StrokeCap.Round))
    drawHoseLeg(Offset(-4f, 15f), Offset(-10f, 25f), Offset(-12f + kick, 32f), body, Color(0xFF5CE6FF))
    drawHoseLeg(Offset(8f, 15f), Offset(6f, 25f), Offset(10f - kick, 32f), body, Color(0xFF5CE6FF))

    drawOval(body, Offset(-24f, -20f), Size(48f, 38f))
    drawOval(Color(0xFF8BE9FF), Offset(-18f, -2f), Size(22f, 18f))
    drawOval(MinionInk, Offset(-24f, -20f), Size(48f, 38f), style = Stroke(3.6f))
    // Pirate bandana!
    drawArc(Color(0xFFD93829), 180f, 180f, true, Offset(-22f, -22f), Size(44f, 22f))
    drawArc(MinionInk, 180f, 180f, false, Offset(-22f, -22f), Size(44f, 22f), style = Stroke(3f))
    drawCartoonEye(-9f, -6f, 8f)
    drawHoseArm(Offset(-10f, 6f), Offset(-24f, 12f), Offset(-32f - swing * 12f, 6f + sin(t * 10f) * 8f), body, GloveCream)
}

// 9) Maraca Bailarina (matches Hermanos Maraca)
private fun DrawScope.drawMaracaDancer(t: Float, flash: Boolean, swing: Float) {
    val head = if (flash) Color.White else Color(0xFFFFB74D)
    val kick = sin(t * 14f) * 12f
    val shake = sin(t * 24f) * 8f

    drawHoseLeg(Offset(-6f, 18f), Offset(-12f, 26f), Offset(-14f + kick, 34f), MinionInk, Color(0xFFD93829))
    drawHoseLeg(Offset(8f, 18f), Offset(12f, 26f), Offset(12f - kick, 34f), MinionInk, Color(0xFFD93829))

    // Dancing arms shaking mini maracas!
    val lh = Offset(-32f - swing * 8f, -6f + shake)
    val rh = Offset(30f, -6f - shake)
    drawHoseArm(Offset(-14f, 2f), Offset(-24f, 0f), lh, MinionInk, GloveCream)
    drawHoseArm(Offset(14f, 2f), Offset(24f, 0f), rh, MinionInk, GloveCream)
    drawCircle(Color(0xFF2CE8FF), 6.5f, Offset(lh.x - 4f, lh.y - 6f))
    drawCircle(Color(0xFFFF4655), 6.5f, Offset(rh.x + 4f, rh.y - 6f))

    // Painted maraca body
    drawOval(head, Offset(-20f, -20f), Size(40f, 38f))
    drawOval(Color(0xFFE03E36), Offset(-20f, -6f), Size(40f, 11f))
    drawOval(MinionInk, Offset(-20f, -20f), Size(40f, 38f), style = Stroke(3.6f))
    // Mini fiesta sombrero
    drawOval(Color(0xFF23969B), Offset(-26f, -24f), Size(52f, 10f))
    drawOval(MinionInk, Offset(-26f, -24f), Size(52f, 10f), style = Stroke(2.8f))
    drawArc(Color(0xFFFFD84D), 180f, 180f, true, Offset(-12f, -34f), Size(24f, 20f))
    drawCartoonEye(-8f, -8f, 7f)
}

// 10) Gusanito Artillero (matches El Gusano Cañón)
private fun DrawScope.drawCannonWorm(t: Float, flash: Boolean, swing: Float) {
    val body = if (flash) Color.White else Color(0xFF6B8E23)
    val kick = sin(t * 10f) * 9f

    // Segmented armored worm tail!
    drawCircle(body, 14f, Offset(24f, 6f + sin(t * 8f) * 4f))
    drawCircle(MinionInk, 14f, Offset(24f, 6f + sin(t * 8f) * 4f), style = Stroke(3f))
    drawCircle(body, 16f, Offset(10f, 4f + cos(t * 8f) * 4f))
    drawCircle(MinionInk, 16f, Offset(10f, 4f + cos(t * 8f) * 4f), style = Stroke(3f))

    drawHoseLeg(Offset(-12f, 16f), Offset(-14f, 25f), Offset(-16f + kick, 32f), body, Color(0xFF3E352F))
    drawHoseLeg(Offset(8f, 16f), Offset(10f, 25f), Offset(10f - kick, 32f), body, Color(0xFF3E352F))

    // Head with iron cannon helmet
    drawCircle(body, 20f, Offset(-8f, -2f))
    drawCircle(MinionInk, 20f, Offset(-8f, -2f), style = Stroke(3.6f))
    drawArc(Color(0xFF31353D), 180f, 180f, true, Offset(-26f, -26f), Size(38f, 24f))
    drawArc(MinionInk, 180f, 180f, false, Offset(-26f, -26f), Size(38f, 24f), style = Stroke(3f))
    // Sizzling fuse spark
    drawCircle(Color(0xFFFFD84D), 6f + sin(t * 24f) * 2f, Offset(-6f, -30f))
    drawCartoonEye(-14f, -4f, 8f)
    drawHoseArm(Offset(-12f, 8f), Offset(-26f, 14f), Offset(-34f - swing * 12f, 8f + sin(t * 10f) * 6f), body, GloveCream)
}

// 11) Mosquita Zumbadora (matches El Mosquito)
private fun DrawScope.drawMiniMosquito(t: Float, flash: Boolean, swing: Float) {
    val body = if (flash) Color.White else Color(0xFF3B666B)
    val buzz = sin(t * 42f) * 32f
    val legWave = sin(t * 14f) * 8f

    drawBugWing(Offset(6f, -14f), buzz - 20f, Color(0xFFCFFFE0), 34f, 14f)
    drawBugWing(Offset(14f, -10f), -buzz, Color(0xFFCFFFE0), 28f, 12f)
    // Dangling skinny legs
    drawHoseLeg(Offset(-4f, 14f), Offset(-14f, 24f), Offset(-18f + legWave, 34f), MinionInk, MinionInk)
    drawHoseLeg(Offset(8f, 14f), Offset(4f, 26f), Offset(10f - legWave, 34f), MinionInk, MinionInk)

    // Striped mosquito abdomen
    drawOval(body, Offset(-20f, -16f), Size(48f, 30f))
    drawLine(Color(0xFF91C79D), Offset(2f, -14f), Offset(2f, 12f), 5f)
    drawLine(Color(0xFF91C79D), Offset(14f, -12f), Offset(14f, 10f), 5f)
    drawOval(MinionInk, Offset(-20f, -16f), Size(48f, 30f), style = Stroke(3.4f))
    // Long syringe needle snout
    drawLine(Color(0xFFC5E86C), Offset(-18f, 0f), Offset(-42f - swing * 10f, 6f), 5f, StrokeCap.Round)
    drawLine(MinionInk, Offset(-18f, 0f), Offset(-42f - swing * 10f, 6f), 2f, StrokeCap.Round)
    drawCartoonEye(-10f, -6f, 8.5f, pupilColor = Color(0xFFD93829))
    drawHoseArm(Offset(-10f, 6f), Offset(-22f, 12f), Offset(-30f - swing * 10f, 6f), body, GloveCream)
}

// 12) Avispa Soldado (matches El Avispón)
private fun DrawScope.drawHornetSoldier(t: Float, flash: Boolean, swing: Float) {
    val body = if (flash) Color.White else Color(0xFFFFC107)
    val buzz = sin(t * 38f) * 34f
    val punch = sin(t * 14f) * 9f

    drawBugWing(Offset(8f, -14f), buzz - 18f, Color(0xFFFFF8D6), 34f, 16f)
    drawHoseLeg(Offset(-4f, 16f), Offset(-10f, 24f), Offset(-14f + punch, 32f), MinionInk, Color(0xFFFFC107))
    drawHoseLeg(Offset(10f, 16f), Offset(6f, 24f), Offset(12f - punch, 32f), MinionInk, Color(0xFFFFC107))
    // Sharp stinger tail
    val stinger = Path().apply { moveTo(22f, -4f); lineTo(42f, 4f); lineTo(22f, 10f); close() }
    drawPath(stinger, MinionInk)

    drawOval(body, Offset(-24f, -18f), Size(48f, 36f))
    drawLine(MinionInk, Offset(0f, -16f), Offset(0f, 16f), 6.5f)
    drawLine(MinionInk, Offset(12f, -14f), Offset(12f, 14f), 6.5f)
    drawOval(MinionInk, Offset(-24f, -18f), Size(48f, 36f), style = Stroke(3.6f))
    drawCartoonEye(-10f, -6f, 8.5f)
    // Boxing glove arm punching forward!
    drawHoseArm(Offset(-10f, 6f), Offset(-22f, 10f), Offset(-34f - swing * 14f + punch * 0.6f, 6f), MinionInk, Color(0xFFD93829), handR = 8f)
}

// 13) Escarabajo Blindado (matches Escarabajo Titán)
private fun DrawScope.drawArmoredBeetle(t: Float, flash: Boolean, swing: Float) {
    val body = if (flash) Color.White else Color(0xFF3E4C63)
    val scuttle = sin(t * 16f) * 8f

    // 3 articulated scuttling legs on side!
    for (i in 0 until 3) {
        val sx = -12f + i * 13f
        val dir = if (i % 2 == 0) scuttle else -scuttle
        drawHoseLeg(Offset(sx, 14f), Offset(sx - 4f, 24f), Offset(sx - 6f + dir, 32f), MinionInk, Color(0xFF6CE5FF))
    }

    // Thick armored glossy shell
    drawOval(body, Offset(-25f, -20f), Size(50f, 38f))
    drawArc(Color(0xFF6CE5FF).copy(alpha = 0.55f), 200f, 100f, false, Offset(-18f, -14f), Size(32f, 20f), style = Stroke(4.5f, cap = StrokeCap.Round))
    drawOval(MinionInk, Offset(-25f, -20f), Size(50f, 38f), style = Stroke(4f))

    // Curved rhino horn!
    val horn = Path().apply {
        moveTo(-20f, -8f); quadraticTo(-38f, -12f, -34f, -30f); lineTo(-24f, -14f); close()
    }
    drawPath(horn, Color(0xFFCFDCE8))
    drawPath(horn, MinionInk, style = Stroke(3f, join = StrokeJoin.Round))
    drawCartoonEye(-10f, -4f, 8f, pupilColor = Color(0xFF6CE5FF))
    drawHoseArm(Offset(-10f, 8f), Offset(-24f, 14f), Offset(-34f - swing * 12f, 8f), body, Color(0xFFCFDCE8))
}

// 14) Cucaracha Punk (matches La Cucaracha Punk)
private fun DrawScope.drawNinjaRoach(t: Float, flash: Boolean, swing: Float) {
    val body = if (flash) Color.White else Color(0xFF6E352C)
    val run = sin(t * 20f) * 11f

    // Fluttering crimson punk/ninja headband tails!
    val ribbon = Path().apply {
        moveTo(10f, -14f)
        quadraticTo(28f, -24f + sin(t * 14f) * 8f, 44f, -12f + cos(t * 14f) * 8f)
    }
    drawPath(ribbon, Color(0xFFFF4F79), style = Stroke(6f, cap = StrokeCap.Round))
    drawPath(ribbon, MinionInk, style = Stroke(2f, cap = StrokeCap.Round))

    drawHoseLeg(Offset(-6f, 16f), Offset(-14f, 24f), Offset(-18f + run, 33f), MinionInk, Color(0xFFFF4F79))
    drawHoseLeg(Offset(10f, 16f), Offset(6f, 24f), Offset(12f - run, 33f), MinionInk, Color(0xFFFF4F79))

    drawOval(body, Offset(-24f, -18f), Size(48f, 36f))
    drawOval(MinionInk, Offset(-24f, -18f), Size(48f, 36f), style = Stroke(3.6f))
    // Headband strip
    drawLine(Color(0xFFFF4F79), Offset(-22f, -12f), Offset(22f, -10f), 6f)
    drawCartoonEye(-10f, -4f, 8f, pupilColor = Color(0xFFFFD84D))

    // Waving arm holding a mini rusty blade!
    val hand = Offset(-32f - swing * 12f, 2f + sin(t * 12f) * 7f)
    drawHoseArm(Offset(-10f, 6f), Offset(-22f, 10f), hand, body, GloveCream)
    drawLine(Color(0xFFB5BAC0), hand, Offset(hand.x - 16f, hand.y - 12f), 5f, StrokeCap.Round)
    drawLine(MinionInk, hand, Offset(hand.x - 16f, hand.y - 12f), 1.8f, StrokeCap.Round)
}

// 15) Oruguita Resorte (matches Lombriz Resortera)
private fun DrawScope.drawSpringWorm(t: Float, flash: Boolean, swing: Float) {
    val body = if (flash) Color.White else Color(0xFF9B4AB3)
    val bounce = sin(t * 12f) * 8f

    // Coiled bouncing spring tail
    for (i in 0..2) {
        drawCircle(if (i % 2 == 0) body else Color(0xFFDA8BFF), 12f - i * 1.5f, Offset(8f + i * 12f, 6f + (if (i % 2 == 0) bounce else -bounce) * 0.6f))
        drawCircle(MinionInk, 12f - i * 1.5f, Offset(8f + i * 12f, 6f + (if (i % 2 == 0) bounce else -bounce) * 0.6f), style = Stroke(2.8f))
    }
    drawHoseLeg(Offset(-12f, 14f), Offset(-14f, 24f), Offset(-16f + bounce, 32f), body, Color(0xFFA06B3B))
    drawHoseLeg(Offset(4f, 14f), Offset(6f, 24f), Offset(8f - bounce, 32f), body, Color(0xFFA06B3B))

    drawCircle(body, 20f, Offset(-10f, -4f))
    drawCircle(MinionInk, 20f, Offset(-10f, -4f), style = Stroke(3.6f))
    drawCartoonEye(-16f, -6f, 8f)
    // Bandana & waving slingshot arm
    val hand = Offset(-32f - swing * 12f, -6f + sin(t * 12f) * 8f)
    drawHoseArm(Offset(-12f, 6f), Offset(-24f, 10f), hand, body, GloveCream)
    drawLine(Color(0xFFA06B3B), hand, Offset(hand.x - 10f, hand.y - 10f), 4f, StrokeCap.Round)
    drawLine(Color(0xFFA06B3B), hand, Offset(hand.x + 2f, hand.y - 12f), 4f, StrokeCap.Round)
}

// 16) Mosca Ácida (matches La Mosca Tóxica)
private fun DrawScope.drawToxicFly(t: Float, flash: Boolean, swing: Float) {
    val body = if (flash) Color.White else Color(0xFF5CE63D)
    val buzz = sin(t * 42f) * 32f
    val kick = sin(t * 12f) * 9f

    drawBugWing(Offset(6f, -14f), buzz - 20f, Color(0xFFD5FFCC), 34f, 16f)
    drawBugWing(Offset(14f, -8f), -buzz, Color(0xFF9BFF7F), 26f, 13f)
    drawHoseLeg(Offset(-4f, 16f), Offset(-10f, 25f), Offset(-12f + kick, 33f), MinionInk, Color(0xFF7BFF4F))
    drawHoseLeg(Offset(10f, 16f), Offset(6f, 25f), Offset(10f - kick, 33f), MinionInk, Color(0xFF7BFF4F))

    drawOval(body, Offset(-24f, -18f), Size(48f, 36f))
    drawOval(MinionInk, Offset(-24f, -18f), Size(48f, 36f), style = Stroke(3.6f))
    // Big toxic red compound eye!
    drawCircle(Color(0xFFFF384C), 10f, Offset(-11f, -6f))
    drawCircle(MinionInk, 10f, Offset(-11f, -6f), style = Stroke(2.8f))
    drawCircle(Color(0xFFFFE57F), 3.5f, Offset(-14f, -9f))
    // Dripping acid bubbles underneath
    drawCircle(Color(0xFF7BFF4F), 5f, Offset(-4f, 22f + sin(t * 14f) * 3f))
    drawCircle(Color(0xFFE3FFD0), 3.5f, Offset(8f, 20f + cos(t * 14f) * 3f))
    drawHoseArm(Offset(-10f, 6f), Offset(-24f, 12f), Offset(-34f - swing * 12f, 6f + sin(t * 12f) * 7f), body, Color(0xFFD5FFCC))
}
