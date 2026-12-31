package com.example.ui

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.EpisodeData
import com.example.game.GameEngine
import com.example.game.HeroPilot
import com.example.game.HudSnapshot
import com.example.game.WORLD_H
import com.example.game.WORLD_W
import com.example.game.drawBoss
import com.example.game.drawBossMuzzleFlash
import com.example.game.drawCupheadBackground
import com.example.game.drawEffects
import com.example.game.drawEnemyBullets
import com.example.game.drawPickupCrates
import com.example.game.drawPlayerBullets
import com.example.game.drawPlayerHero
import com.example.game.drawSuperBeamOverlay
import com.example.game.drawThemedMinion
import com.example.game.drawVintageFilmOverlay
import com.example.ui.theme.AeroTeal
import com.example.ui.theme.DeepStage
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MarqueeYellow
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.RetroCrimson
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VintageGold
import com.example.ui.theme.WarmSepia
import kotlin.math.hypot
import kotlin.random.Random

@Composable
fun PlayScreen(
    engine: GameEngine,
    hero: HeroPilot,
    episode: EpisodeData,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val context = LocalContext.current

    // Decode hero & boss sprites once asynchronously/cached per selection
    val heroBitmap: ImageBitmap? = remember(hero.drawableRes) {
        runCatching { BitmapFactory.decodeResource(context.resources, hero.drawableRes)?.asImageBitmap() }.getOrNull()
    }
    val bossBitmap: ImageBitmap? = remember(episode.bossDrawableRes) {
        runCatching { BitmapFactory.decodeResource(context.resources, episode.bossDrawableRes)?.asImageBitmap() }.getOrNull()
    }
    val bulletBitmaps = remember {
        mapOf(
            com.example.game.WeaponType.ORANGE to com.example.R.drawable.orig_minion_0,
            com.example.game.WeaponType.BABY to com.example.R.drawable.orig_minion_1,
            com.example.game.WeaponType.BLACK to com.example.R.drawable.orig_minion_2,
            com.example.game.WeaponType.BLUE to com.example.R.drawable.orig_minion_3
        ).mapNotNull { (type, resId) ->
            runCatching { BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap() }.getOrNull()?.let { type to it }
        }.toMap()
    }
    val medkitBitmap: ImageBitmap? = remember {
        runCatching { BitmapFactory.decodeResource(context.resources, com.example.R.drawable.orig_pickup_med)?.asImageBitmap() }.getOrNull()
    }

    var frameTick by remember { mutableIntStateOf(0) }
    var hud by remember { mutableStateOf(engine.snapshot()) }
    var joyOffset by remember { mutableStateOf(Offset.Zero) }
    var autoFire by remember { mutableStateOf(engine.autoFire) }

    BackHandler {
        if (engine.isPaused) {
            engine.isPaused = false
            hud = engine.snapshot()
        } else {
            engine.isPaused = true
            hud = engine.snapshot()
        }
    }

    // Smooth 60fps simulation loop
    LaunchedEffect(engine, episode.index, hero.id) {
        var lastNanos = withFrameNanos { it }
        var uiAccum = 0f
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now
            engine.step(dt)
            frameTick++
            uiAccum += dt
            if (uiAccum >= 0.06f) {
                uiAccum = 0f
                hud = engine.snapshot()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(InkBlack)) {
        // 1) Main 60fps Cuphead Cartoon Canvas (also supports direct mouse / finger drag!)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val sx = size.width.toFloat() / WORLD_W
                        val sy = size.height.toFloat() / WORLD_H
                        val scaleFactor = maxOf(sx, sy).coerceAtLeast(0.1f)
                        engine.player.x = (engine.player.x + dragAmount.x / scaleFactor).coerceIn(85f, WORLD_W * 0.66f)
                        engine.player.y = (engine.player.y + dragAmount.y / scaleFactor).coerceIn(82f, WORLD_H - 84f)
                        engine.player.vx = (dragAmount.x / scaleFactor) * 18f
                        engine.player.vy = (dragAmount.y / scaleFactor) * 18f
                    }
                }
        ) {
            // Read frameTick so Compose redraws every simulation tick
            @Suppress("UNUSED_VARIABLE")
            val t = frameTick

            val sx = size.width / WORLD_W
            val sy = size.height / WORLD_H
            val s = maxOf(sx, sy)
            val offsetX = (size.width - WORLD_W * s) * 0.5f
            val offsetY = (size.height - WORLD_H * s) * 0.5f

            val shakeX = if (engine.screenShake > 0f) (Random.nextFloat() * 2f - 1f) * engine.screenShake else 0f
            val shakeY = if (engine.screenShake > 0f) (Random.nextFloat() * 2f - 1f) * engine.screenShake else 0f

            translate(offsetX + shakeX * s, offsetY + shakeY * s) {
                scale(s, s, pivot = Offset.Zero) {
                    drawCupheadBackground(
                        episode = engine.episode,
                        scrollTime = engine.scrollTime,
                        bossPhase = engine.boss.phase,
                        superActive = engine.player.superActiveTimer > 0f
                    )
                    drawPickupCrates(engine.crates, bulletBitmaps, medkitBitmap, engine.scrollTime)
                    drawSuperBeamOverlay(engine.player, bulletBitmaps[com.example.game.WeaponType.BLUE], engine.scrollTime)
                    drawPlayerBullets(engine.playerBullets, bulletBitmaps, engine.scrollTime)
                    engine.minions.forEach { drawThemedMinion(it, engine.scrollTime) }
                    drawBoss(engine.boss, engine.episode, bossBitmap, engine.scrollTime)
                    drawBossMuzzleFlash(engine.boss, engine.scrollTime)
                    drawPlayerHero(engine.player, engine.hero, heroBitmap, engine.scrollTime)
                    drawEnemyBullets(engine.enemyBullets, engine.scrollTime)
                    drawEffects(engine.particles, engine.shockwaves, engine.comicPops, engine.scrollTime)
                    drawVintageFilmOverlay(engine.scrollTime)
                }
            }
        }

        // 2) Single ultra-compact Top HUD bar pinned flush to the very top edge!
        val mins = hud.elapsedSec / 60
        val secs = hud.elapsedSec % 60
        val clockText = "%02d:%02d/05:00".format(mins, secs)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Compact Hearts + Super Bar + Weapon Chip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InkBlack.copy(alpha = 0.72f),
                border = BorderStroke(2.dp, VintageGold)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(hud.maxLives) { i ->
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = if (i < hud.lives) Color(0xFFFF4655) else Color(0xFF4A3D39),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InkBlack.copy(alpha = 0.72f),
                border = BorderStroke(1.8.dp, if (hud.superCharge >= 100) ElectricCyan else VintageGold)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = if (hud.superCharge >= 100) ElectricCyan else MarqueeYellow,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    LinearProgressIndicator(
                        progress = { hud.superCharge / 100f },
                        modifier = Modifier
                            .width(48.dp)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (hud.superCharge >= 100) ElectricCyan else MarqueeYellow,
                        trackColor = Color(0xFF3A3035)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = hud.weapon.color.copy(alpha = 0.92f),
                border = BorderStroke(1.8.dp, InkBlack)
            ) {
                Text(
                    text = if (hud.weaponSecondsLeft > 0) "${hud.weapon.shortTag} ${hud.weaponSecondsLeft}s" else hud.weapon.shortTag,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = InkBlack,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }

            // Center: Inline Boss HP Bar (3 Phases!) OR Act 1 Minion Progress + Clock — ALL on the SAME top row!
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InkBlack.copy(alpha = 0.78f),
                border = BorderStroke(
                    2.dp,
                    if (hud.bossActive) {
                        when (hud.bossPhase) {
                            3 -> Color(0xFFFF1E38)
                            2 -> Color(0xFFFF8826)
                            else -> VintageGold
                        }
                    } else VintageGold.copy(alpha = 0.8f)
                ),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (hud.bossActive) {
                                when (hud.bossPhase) {
                                    3 -> "🔥 ${hud.bossName.uppercase()} F3"
                                    2 -> "⚡ ${hud.bossName.uppercase()} F2"
                                    else -> "★ ${hud.bossName.uppercase()}"
                                }
                            } else {
                                "A1 • ${hud.minionName.uppercase()}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (hud.bossActive) {
                                when (hud.bossPhase) {
                                    3 -> Color(0xFFFF5A6E)
                                    2 -> Color(0xFFFFB74D)
                                    else -> MarqueeYellow
                                }
                            } else MarqueeYellow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = clockText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = ParchmentCream.copy(alpha = 0.92f),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    LinearProgressIndicator(
                        progress = { if (hud.bossActive) hud.bossHpFraction else hud.waveProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (hud.bossActive) {
                            when (hud.bossPhase) {
                                3 -> Color(0xFFFF1E38)
                                2 -> Color(0xFFFF8826)
                                else -> Color(0xFFFFB74D)
                            }
                        } else MarqueeYellow,
                        trackColor = Color(0xFF3A2024)
                    )
                }
            }

            // Right: Compact Score/Combo + Sound + Pause (48dp touch targets preserved cleanly)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InkBlack.copy(alpha = 0.72f),
                border = BorderStroke(2.dp, VintageGold)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${hud.score}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MarqueeYellow,
                        maxLines = 1
                    )
                    if (hud.combo > 1) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "x${hud.combo}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = SuccessGreen,
                            maxLines = 1
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleSound,
                modifier = Modifier.testTag("hud_sound_button")
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (soundEnabled) AeroTeal else RetroCrimson,
                    border = BorderStroke(2.dp, InkBlack)
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Silenciar o activar audio",
                        tint = ParchmentCream,
                        modifier = Modifier.padding(6.dp).size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = {
                    engine.isPaused = !engine.isPaused
                    hud = engine.snapshot()
                },
                modifier = Modifier.testTag("hud_pause_button")
            ) {
                Surface(
                    shape = CircleShape,
                    color = VintageGold,
                    border = BorderStroke(2.dp, InkBlack)
                ) {
                    Icon(
                        imageVector = if (hud.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = "Pausar juego",
                        tint = InkBlack,
                        modifier = Modifier.padding(6.dp).size(18.dp)
                    )
                }
            }
        }

        // 3) Dramatic Cuphead Title / Boss Alert / Phase / Knockout Center Banners
        AnimatedVisibility(
            visible = hud.introBanner != null || hud.bossAlertBanner || hud.knockedOutBanner || hud.phaseBanner != null,
            enter = fadeIn() + scaleIn(initialScale = 0.65f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val (bannerText, bannerColor) = when {
                hud.knockedOutBanner -> "¡NOQUEADO!" to MarqueeYellow
                hud.bossAlertBanner -> "¡JEFE FINAL!" to Color(0xFFFF4655)
                hud.phaseBanner != null -> (hud.phaseBanner ?: "") to Color(0xFFFFB74D)
                else -> (hud.introBanner ?: "¡ACCIÓN!") to MarqueeYellow
            }
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = InkBlack.copy(alpha = 0.82f),
                border = BorderStroke(4.dp, bannerColor)
            ) {
                Text(
                    text = bannerText,
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = if (hud.phaseBanner != null && !hud.knockedOutBanner && !hud.bossAlertBanner) 30.sp else 46.sp),
                    color = bannerColor,
                    modifier = Modifier.padding(horizontal = 30.dp, vertical = 14.dp)
                )
            }
        }

        // 4) Ergonomic Landscape Touch Controls (Bottom-Left Joystick + Bottom-Right Action Buttons)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Left: Smooth Floating Virtual Joystick
            val joyRadius = 46f
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(InkBlack.copy(alpha = 0.36f))
                    .border(3.dp, ParchmentCream.copy(alpha = 0.45f), CircleShape)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                joyOffset = Offset.Zero
                                engine.moveX = 0f
                                engine.moveY = 0f
                            },
                            onDragCancel = {
                                joyOffset = Offset.Zero
                                engine.moveX = 0f
                                engine.moveY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val next = joyOffset + dragAmount
                                val dist = hypot(next.x, next.y)
                                val clamped = if (dist > joyRadius * 1.4f) {
                                    next * ((joyRadius * 1.4f) / dist)
                                } else next
                                joyOffset = clamped
                                engine.moveX = (clamped.x / (joyRadius * 1.4f)).coerceIn(-1f, 1f)
                                engine.moveY = (clamped.y / (joyRadius * 1.4f)).coerceIn(-1f, 1f)
                            }
                        )
                    }
                    .testTag("virtual_joystick"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(joyOffset.x.toInt(), joyOffset.y.toInt()) }
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(VintageGold.copy(alpha = 0.85f))
                        .border(3.dp, InkBlack, CircleShape)
                )
            }

            // Right: Tactile Action Buttons (Dash, Auto-Fire toggle, SUPER BEAM!)
            Row(
                modifier = Modifier.align(Alignment.BottomEnd),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // DASH / GIRO
                Surface(
                    onClick = { engine.triggerDash() },
                    shape = CircleShape,
                    color = if (hud.dashReady) AeroTeal else Color(0xFF3E4A4E),
                    border = BorderStroke(3.dp, InkBlack),
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("btn_dash")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.Speed, contentDescription = "Giro rápido", tint = ParchmentCream, modifier = Modifier.size(22.dp))
                        Text("GIRO", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = ParchmentCream)
                    }
                }

                // AUTO-FIRE TOGGLE
                Surface(
                    onClick = {
                        autoFire = !autoFire
                        engine.autoFire = autoFire
                    },
                    shape = CircleShape,
                    color = if (autoFire) Color(0xFFFF6D1F) else DeepStage.copy(alpha = 0.8f),
                    border = BorderStroke(3.dp, InkBlack),
                    modifier = Modifier
                        .size(68.dp)
                        .testTag("btn_fire")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            if (autoFire) "AUTO" else "FUEGO",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = InkBlack
                        )
                        Text(
                            if (autoFire) "ON" else "ESPACIO",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = ParchmentCream
                        )
                    }
                }

                // SUPER RAYO BUTTON
                val superReady = hud.superCharge >= 100
                Surface(
                    onClick = { engine.triggerSuper() },
                    shape = CircleShape,
                    color = if (superReady) ElectricCyan else DeepStage.copy(alpha = 0.8f),
                    border = BorderStroke(3.5.dp, if (superReady) MarqueeYellow else InkBlack),
                    modifier = Modifier
                        .size(78.dp)
                        .testTag("btn_super")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Filled.Bolt,
                            contentDescription = "Activar Súper Poder",
                            tint = if (superReady) InkBlack else MarqueeYellow,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = if (superReady) "¡SÚPER!" else "${hud.superCharge}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = if (superReady) InkBlack else ParchmentCream
                        )
                    }
                }
            }

            // Bottom center subtle PC keyboard controls legend
            Surface(
                shape = RoundedCornerShape(50),
                color = InkBlack.copy(alpha = 0.5f),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Text(
                    text = "PC: WASD/Flechas o Arrastrar • ESPACIO disparar • SHIFT giro • Q súper • P pausa",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = ParchmentCream.copy(alpha = 0.85f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // 5) Pause Modal Overlay
        if (hud.paused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(InkBlack.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = DeepStage,
                    border = BorderStroke(4.dp, VintageGold),
                    modifier = Modifier.width(340.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "PAUSA",
                            style = MaterialTheme.typography.displayMedium,
                            color = MarqueeYellow
                        )
                        Text(
                            text = "${episode.title} • ${hud.score} pts",
                            style = MaterialTheme.typography.bodyLarge,
                            color = WarmSepia
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                engine.isPaused = false
                                hud = engine.snapshot()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MarqueeYellow, contentColor = InkBlack),
                            border = BorderStroke(2.5.dp, InkBlack),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SEGUIR VOLANDO", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onRestart,
                            border = BorderStroke(2.dp, ParchmentCream),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_restart_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = ParchmentCream)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("REINTENTAR", color = ParchmentCream)
                        }
                        OutlinedButton(
                            onClick = onExitToMenu,
                            border = BorderStroke(2.dp, WarmSepia),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_menu_button")
                        ) {
                            Icon(Icons.Filled.Home, contentDescription = null, tint = WarmSepia)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("MENÚ PRINCIPAL", color = WarmSepia)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OutcomeOverlayScreen(
    isVictory: Boolean,
    episode: EpisodeData,
    score: Int,
    kills: Int,
    rank: String,
    hasNextEpisode: Boolean,
    onNextEpisode: () -> Unit,
    onRestart: () -> Unit,
    onMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to episode.skyTop,
                    1f to InkBlack
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = DeepStage,
            border = BorderStroke(4.dp, if (isVictory) MarqueeYellow else RetroCrimson),
            modifier = Modifier
                .width(440.dp)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(episode.bossDrawableRes),
                        contentDescription = episode.bossName,
                        modifier = Modifier.size(86.dp),
                        contentScale = ContentScale.Fit
                    )
                    Column {
                        Text(
                            text = if (isVictory) "¡VICTORIA!" else "FIN DEL VUELO",
                            style = MaterialTheme.typography.displayMedium,
                            color = if (isVictory) MarqueeYellow else Color(0xFFFF6E6E)
                        )
                        Text(
                            text = if (isVictory) "Venciste a ${episode.bossName}" else "${episode.bossName} te detuvo",
                            style = MaterialTheme.typography.bodyLarge,
                            color = ParchmentCream
                        )
                        if (isVictory) {
                            Text(
                                text = "RANGO: $rank  •  $score PTS  •  $kills bajas",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = SuccessGreen
                            )
                        } else {
                            Text(
                                text = "Puntuación: $score PTS  •  $kills bajas",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = WarmSepia,
                                textAlign = TextAlign.Start
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isVictory && hasNextEpisode) {
                        Button(
                            onClick = onNextEpisode,
                            colors = ButtonDefaults.buttonColors(containerColor = MarqueeYellow, contentColor = InkBlack),
                            border = BorderStroke(2.5.dp, InkBlack),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            modifier = Modifier.weight(1f).height(50.dp).testTag("next_episode_button")
                        ) {
                            Text("SIGUIENTE →", style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp))
                        }
                    }
                    Button(
                        onClick = onRestart,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isVictory && hasNextEpisode) AeroTeal else MarqueeYellow,
                            contentColor = if (isVictory && hasNextEpisode) ParchmentCream else InkBlack
                        ),
                        border = BorderStroke(2.5.dp, InkBlack),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("retry_button")
                    ) {
                        Text("REINTENTAR", style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp))
                    }
                }

                OutlinedButton(
                    onClick = onMenu,
                    border = BorderStroke(2.dp, WarmSepia),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("outcome_menu_button")
                ) {
                    Text("MENÚ PRINCIPAL", color = WarmSepia)
                }
            }
        }
    }
}
