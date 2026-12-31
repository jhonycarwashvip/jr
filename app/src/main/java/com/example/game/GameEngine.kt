package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.audio.RetroAudioEngine
import com.example.audio.SfxType
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin real-time game simulation engine for Eggdog Cup.
 * Manages player flight physics, 5 weapon types, Super Beam, Dash invulnerability,
 * minion waves, 8 distinct uploaded bug bosses with 2 phases each, pickups, hitstop & shake.
 */
class GameEngine(
    private val audio: RetroAudioEngine,
    private val onVictory: (score: Int, kills: Int, rank: String) -> Unit,
    private val onGameOver: (score: Int, kills: Int) -> Unit
) {
    var episode: EpisodeData = EPISODE_LIST[0]
        private set
    var hero: HeroPilot = HERO_ROSTER[0]
        private set
    var difficulty: Difficulty = Difficulty.NORMAL
        private set

    val player = PlayerEntity()
    val boss = BossEntity()
    val playerBullets = mutableListOf<PlayerBullet>()
    val enemyBullets = mutableListOf<EnemyBullet>()
    val minions = mutableListOf<MinionEnemy>()
    val crates = mutableListOf<PickupCrate>()
    val particles = mutableListOf<Particle>()
    val shockwaves = mutableListOf<Shockwave>()
    val comicPops = mutableListOf<ComicPop>()

    var scrollTime = 0f
        private set
    var screenShake = 0f
        private set
    var score = 0
        private set
    var kills = 0
        private set
    var combo = 1
        private set
    var isPaused = false

    // Live input state (updated by PC keyboard, floating joystick, or direct mouse drag)
    var moveX = 0f
    var moveY = 0f
    var keyLeft = false
    var keyRight = false
    var keyUp = false
    var keyDown = false
    var keyFireHeld = false
    var autoFire = false
    var manualFireHeld = false

    private var waveTimer = 0f
    private var elapsedTimer = 0f
    private var spawnTimer = 0.6f
    private var eliteCaptainSpawned = false
    private var weaponCrateTimer = 7.5f
    private var healthCrateTimer = 22f
    private var comboTimer = 0f
    private var introTimer = 0f
    private var bossAlertTimer = 0f
    private var phaseBannerTimer = 0f
    private var phaseBannerText = ""
    private var hitstopTimer = 0f
    private var smokeTick = 0f
    private var outcomeFired = false
    private var bestScoreSnapshot = 0

    fun startEpisode(episodeData: EpisodeData, heroPilot: HeroPilot, diff: Difficulty, bestScore: Int) {
        episode = episodeData
        hero = heroPilot
        difficulty = diff
        bestScoreSnapshot = bestScore
        outcomeFired = false
        isPaused = false

        playerBullets.clear()
        enemyBullets.clear()
        minions.clear()
        crates.clear()
        particles.clear()
        shockwaves.clear()
        comicPops.clear()

        val startingLives = (diff.lives + heroPilot.bonusLives).coerceAtMost(5)
        player.apply {
            x = 180f
            y = WORLD_H * 0.5f
            vx = 0f
            vy = 0f
            lives = startingLives
            maxLives = 5
            invulnTimer = 1.4f
            flashTimer = 0f
            fireCooldown = 0f
            weapon = heroPilot.startWeapon
            weaponTimer = if (heroPilot.startWeapon != WeaponType.NORMAL) 14f else 0f
            superCharge = 35f
            superActiveTimer = 0f
            dashTimer = 0f
            dashCooldown = 0f
            muzzleFlashTimer = 0f
            squashX = 1f
            squashY = 1f
            recoilX = 0f
            afterimages.clear()
        }

        boss.apply {
            active = false
            x = WORLD_W + 260f
            y = WORLD_H * 0.5f
            targetX = WORLD_W * 0.77f
            hp = episodeData.bossHp * diff.enemyHpScale
            maxHp = hp
            phase = 1
            animTime = 0f
            attackTimer = 1.25f
            windupTimer = 0f
            attackPunchTimer = 0f
            muzzleFlashTimer = 0f
            lastShotX = WORLD_W * 0.72f
            lastShotY = WORLD_H * 0.5f
            lastShotColor = episodeData.accentColor
            pendingAttack = false
            flashTimer = 0f
            defeatedTimer = 0f
            isDefeated = false
            squashX = 1f
            squashY = 1f
            burstCounter = 0
        }

        scrollTime = 0f
        screenShake = 0f
        score = 0
        kills = 0
        combo = 1
        comboTimer = 0f
        waveTimer = 0f
        elapsedTimer = 0f
        eliteCaptainSpawned = false
        spawnTimer = 0.75f
        weaponCrateTimer = 4.5f
        healthCrateTimer = 22f
        introTimer = 1.85f
        bossAlertTimer = 0f
        phaseBannerTimer = 0f
        phaseBannerText = ""
        hitstopTimer = 0f
        smokeTick = 0f
        audio.setGameplayActive(true)
        audio.play(SfxType.BOSS_ALERT, pitchScale = 1.15f)
    }

    fun triggerDash() {
        if (isPaused || outcomeFired || player.dashCooldown > 0f) return
        player.dashTimer = 0.24f
        player.dashCooldown = 1.75f * hero.dashCooldownMultiplier
        player.invulnTimer = player.invulnTimer.coerceAtLeast(0.32f)
        player.squashX = 1.38f
        player.squashY = 0.68f
        screenShake = screenShake.coerceAtLeast(5f)
        audio.play(SfxType.DASH)
        spawnShockwave(player.x, player.y, 95f, hero.auraColor)
        spawnComicPop(player.x, player.y - 45f, "¡FUUUSH!", hero.auraColor, 0.75f)
    }

    fun triggerSuper() {
        if (isPaused || outcomeFired || player.superCharge < 100f || player.superActiveTimer > 0f) return
        player.superCharge = 0f
        player.superActiveTimer = 1.18f
        player.invulnTimer = player.invulnTimer.coerceAtLeast(1.25f)
        player.squashX = 0.74f
        player.squashY = 1.34f
        screenShake = 20f
        audio.play(SfxType.SUPER_BEAM)
        spawnShockwave(player.x + 30f, player.y, 240f, Color(0xFF3CE0FF))
        spawnComicPop(player.x + 120f, player.y - 68f, "¡SÚPER RAYO!", Color(0xFFFFF066), 1.35f)

        // Fire 3 giant homing energy comets alongside the continuous screen-crossing beam!
        for (i in -1..1) {
            playerBullets.add(
                PlayerBullet(
                    x = player.x + 65f,
                    y = player.y + i * 32f,
                    vx = 980f,
                    vy = i * 110f,
                    radius = 28f,
                    damage = 28f,
                    type = WeaponType.BLUE,
                    isSuper = true,
                    pierce = 8
                )
            )
        }
    }

    fun step(rawDt: Float) {
        if (isPaused) return
        val dt = rawDt.coerceIn(0f, 0.05f)
        scrollTime += dt

        // Screen shake decay
        screenShake = (screenShake - dt * 42f).coerceAtLeast(0f)

        // Hitstop freeze frame for juicy Cuphead impact punch!
        if (hitstopTimer > 0f) {
            hitstopTimer = (hitstopTimer - dt).coerceAtLeast(0f)
            updateEffects(dt * 0.35f)
            return
        }

        if (introTimer > 0f) introTimer -= dt
        if (bossAlertTimer > 0f) bossAlertTimer -= dt
        if (phaseBannerTimer > 0f) phaseBannerTimer -= dt
        if (!boss.isDefeated && !outcomeFired) elapsedTimer += dt

        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) combo = 1
        }

        updatePlayer(dt)
        updateCrates(dt)
        updateWavesAndBoss(dt)
        updatePlayerBullets(dt)
        updateMinions(dt)
        updateEnemyBullets(dt)
        updateEffects(dt)
    }

    private fun updatePlayer(dt: Float) {
        // Recover elastic squash/stretch & recoil smoothly
        player.squashX += (1f - player.squashX) * (dt * 12f).coerceAtMost(1f)
        player.squashY += (1f - player.squashY) * (dt * 12f).coerceAtMost(1f)
        player.recoilX += (0f - player.recoilX) * (dt * 18f).coerceAtMost(1f)

        if (player.invulnTimer > 0f) player.invulnTimer = (player.invulnTimer - dt).coerceAtLeast(0f)
        if (player.flashTimer > 0f) player.flashTimer = (player.flashTimer - dt).coerceAtLeast(0f)
        if (player.muzzleFlashTimer > 0f) player.muzzleFlashTimer = (player.muzzleFlashTimer - dt).coerceAtLeast(0f)
        if (player.dashCooldown > 0f) player.dashCooldown = (player.dashCooldown - dt).coerceAtLeast(0f)

        // Weapon crate countdown
        if (player.weapon != WeaponType.NORMAL && player.weaponTimer > 0f) {
            player.weaponTimer -= dt
            if (player.weaponTimer <= 0f) {
                player.weapon = WeaponType.NORMAL
                player.weaponTimer = 0f
            }
        }

        // Dash boost + afterimage ghosts
        val speed = (if (player.dashTimer > 0f) 940f else 480f) * hero.speedMultiplier
        if (player.dashTimer > 0f) {
            player.dashTimer = (player.dashTimer - dt).coerceAtLeast(0f)
            if (player.afterimages.size < 6) {
                player.afterimages.add(
                    AfterimageGhost(
                        x = player.x,
                        y = player.y,
                        tilt = (player.vy / 540f).coerceIn(-1f, 1f) * 14f,
                        alpha = 0.85f
                    )
                )
            }
        }
        player.afterimages.forEach { it.alpha -= dt * 4.2f }
        player.afterimages.removeAll { it.alpha <= 0f }

        val kbX = (if (keyRight) 1f else 0f) - (if (keyLeft) 1f else 0f)
        val kbY = (if (keyDown) 1f else 0f) - (if (keyUp) 1f else 0f)
        val inputX = if (kbX != 0f) kbX else moveX
        val inputY = if (kbY != 0f) kbY else moveY

        val mag = hypot(inputX, inputY)
        val nx = if (mag > 1f) inputX / mag else inputX
        val ny = if (mag > 1f) inputY / mag else inputY
        val targetVx = nx * speed
        val targetVy = ny * speed
        player.vx += (targetVx - player.vx) * (dt * 18f).coerceAtMost(1f)
        player.vy += (targetVy - player.vy) * (dt * 18f).coerceAtMost(1f)

        // Snap cleanly to zero when user stops pressing so the hero never drifts on its own!
        if (inputX == 0f && kotlin.math.abs(player.vx) < 12f) player.vx = 0f
        if (inputY == 0f && kotlin.math.abs(player.vy) < 12f) player.vy = 0f

        player.x = (player.x + player.vx * dt).coerceIn(85f, WORLD_W * 0.66f)
        player.y = (player.y + player.vy * dt).coerceIn(82f, WORLD_H - 84f)

        // Exhaust smoke puffs behind the craft
        smokeTick += dt
        if (smokeTick >= 0.065f) {
            smokeTick = 0f
            particles.add(
                Particle(
                    x = player.x - 68f,
                    y = player.y + Random.nextFloat() * 14f - 7f,
                    vx = -180f - Random.nextFloat() * 90f,
                    vy = Random.nextFloat() * 44f - 22f,
                    size = 11f + Random.nextFloat() * 8f,
                    color = if (player.superActiveTimer > 0f) Color(0xFF9DF2FF) else Color(0xFFF6E9CE),
                    life = 0.45f,
                    maxLife = 0.45f,
                    isSmoke = true
                )
            )
        }

        // Continuous Super Beam damage sweep!
        if (player.superActiveTimer > 0f) {
            player.superActiveTimer = (player.superActiveTimer - dt).coerceAtLeast(0f)
            screenShake = screenShake.coerceAtLeast(6f)
            val beamHalfH = 78f
            minions.forEach { m ->
                if (m.x > player.x && kotlin.math.abs(m.y - player.y) < beamHalfH + m.radius) {
                    damageMinion(m, 230f * dt)
                }
            }
            if (boss.active && !boss.isDefeated && boss.x > player.x && kotlin.math.abs(boss.y - player.y) < beamHalfH + boss.radius) {
                damageBoss(165f * dt, playHitSound = false)
            }
        }

        // Firing logic (manual SPACE / hold button, OR optional AUTO toggle!)
        player.fireCooldown -= dt
        val shouldShoot = (autoFire || manualFireHeld || keyFireHeld) && !outcomeFired && introTimer < 1.2f
        if (shouldShoot && player.fireCooldown <= 0f) {
            fireWeapon()
        }
    }

    private fun fireWeapon() {
        val rateMult = hero.fireRateMultiplier
        player.muzzleFlashTimer = 0.11f
        player.recoilX = -8.5f
        player.squashX = 0.90f
        player.squashY = 1.11f

        val gx = player.x + 74f
        val gy = player.y + 4f

        // Crisp flying barrel sparks & smoke puff!
        repeat(3) {
            particles.add(
                Particle(
                    x = gx,
                    y = gy + (Random.nextFloat() * 14f - 7f),
                    vx = 180f + Random.nextFloat() * 190f,
                    vy = Random.nextFloat() * 180f - 90f,
                    size = 4f + Random.nextFloat() * 5f,
                    color = if (it == 0) Color.White else player.weapon.color,
                    life = 0.14f + Random.nextFloat() * 0.1f,
                    maxLife = 0.24f,
                    isStar = it == 0
                )
            )
        }

        when (player.weapon) {
            WeaponType.NORMAL -> {
                player.fireCooldown = 0.145f / rateMult
                playerBullets.add(PlayerBullet(gx, gy, 1080f, Random.nextFloat() * 26f - 13f, 11f, 11f, WeaponType.NORMAL))
                audio.play(SfxType.SHOT_NORMAL, 0.94f + Random.nextFloat() * 0.16f)
            }
            WeaponType.ORANGE -> {
                player.fireCooldown = 0.21f / rateMult
                for (angle in listOf(-14f, 0f, 14f)) {
                    val rad = angle * (PI / 180.0).toFloat()
                    playerBullets.add(
                        PlayerBullet(gx, gy, cos(rad) * 960f, sin(rad) * 960f, 14f, 12.5f, WeaponType.ORANGE)
                    )
                }
                audio.play(SfxType.SHOT_ORANGE, 0.92f + Random.nextFloat() * 0.18f)
            }
            WeaponType.BABY -> {
                player.fireCooldown = 0.24f / rateMult
                playerBullets.add(PlayerBullet(gx, gy - 12f, 640f, -150f, 15f, 15f, WeaponType.BABY))
                playerBullets.add(PlayerBullet(gx, gy + 12f, 640f, 150f, 15f, 15f, WeaponType.BABY))
                audio.play(SfxType.SHOT_BABY, 0.95f + Random.nextFloat() * 0.2f)
            }
            WeaponType.BLACK -> {
                player.fireCooldown = 0.34f / rateMult
                playerBullets.add(
                    PlayerBullet(gx, gy, 800f, 0f, 22f, 34f, WeaponType.BLACK, pierce = 4)
                )
                screenShake = screenShake.coerceAtLeast(3.5f)
                audio.play(SfxType.SHOT_BLACK, 0.9f + Random.nextFloat() * 0.15f)
            }
            WeaponType.BLUE -> {
                player.fireCooldown = 0.135f / rateMult
                playerBullets.add(PlayerBullet(gx, gy - 16f, 1280f, 0f, 11f, 9.5f, WeaponType.BLUE, pierce = 2))
                playerBullets.add(PlayerBullet(gx, gy + 16f, 1280f, 0f, 11f, 9.5f, WeaponType.BLUE, pierce = 2))
                audio.play(SfxType.SHOT_BLUE, 0.96f + Random.nextFloat() * 0.15f)
            }
        }
    }

    private fun updateCrates(dt: Float) {
        weaponCrateTimer -= dt
        if (weaponCrateTimer <= 0f) {
            // Original HTML cadence (6.5–9.5s) so players constantly swap between the 4 classic weapons!
            weaponCrateTimer = 6.8f + Random.nextFloat() * 3.0f
            val r = Random.nextFloat()
            val weaponPick = when {
                r < 0.28f -> PickupKind.WEAPON_ORANGE
                r < 0.56f -> PickupKind.WEAPON_BABY
                r < 0.84f -> PickupKind.WEAPON_BLACK
                else -> PickupKind.WEAPON_BLUE
            }
            val y = 135f + Random.nextFloat() * (WORLD_H - 270f)
            crates.add(PickupCrate(WORLD_W + 60f, y, y, weaponPick, Random.nextFloat() * 6f))
        }

        healthCrateTimer -= dt
        if (healthCrateTimer <= 0f) {
            healthCrateTimer = 21f + Random.nextFloat() * 7f
            val y = 160f + Random.nextFloat() * (WORLD_H - 320f)
            crates.add(PickupCrate(WORLD_W + 60f, y, y, PickupKind.HEALTH, Random.nextFloat() * 6f))
        }

        val it = crates.iterator()
        while (it.hasNext()) {
            val c = it.next()
            c.age += dt
            c.x -= 165f * dt
            c.y = c.baseY + sin(c.age * 3.8f + c.phase) * 32f
            if (hypot(c.x - player.x, c.y - player.y) < 76f) {
                when (c.kind) {
                    PickupKind.WEAPON_ORANGE -> activateWeapon(WeaponType.ORANGE)
                    PickupKind.WEAPON_BABY -> activateWeapon(WeaponType.BABY)
                    PickupKind.WEAPON_BLACK -> activateWeapon(WeaponType.BLACK)
                    PickupKind.WEAPON_BLUE -> activateWeapon(WeaponType.BLUE)
                    PickupKind.HEALTH -> {
                        if (player.lives < player.maxLives) player.lives++
                        score += 200
                        audio.play(SfxType.HEALTH)
                        spawnComicPop(c.x, c.y - 28f, "+1 VIDA!", Color(0xFF4CE06F), 1.1f)
                        spawnBurst(c.x, c.y, Color(0xFFFF4655), 14, isStar = true)
                    }
                }
                it.remove()
            } else if (c.x < -80f) {
                it.remove()
            }
        }
    }

    private fun activateWeapon(weapon: WeaponType) {
        player.weapon = weapon
        player.weaponTimer = 14f
        score += 150
        audio.play(SfxType.PICKUP)
        spawnShockwave(player.x, player.y, 120f, weapon.color)
        spawnComicPop(player.x, player.y - 54f, "¡${weapon.label.uppercase()}!", weapon.color, 1.0f)
        spawnBurst(player.x, player.y, weapon.color, 16, isStar = true)
    }

    private fun updateWavesAndBoss(dt: Float) {
        if (!boss.active) {
            waveTimer += dt
            spawnTimer -= dt
            // Spawn themed helper captain (Elite) halfway through Act I (~35s)!
            if (!eliteCaptainSpawned && waveTimer >= episode.waveDurationSec * 0.52f) {
                eliteCaptainSpawned = true
                spawnMinionWave(single = true, forceElite = true)
                phaseBannerText = "¡CAPITÁN ${episode.minionName.uppercase()}!"
                phaseBannerTimer = 2.0f
                audio.play(SfxType.BOSS_ALERT, 1.25f)
            }
            if (spawnTimer <= 0f) {
                val interval = (2.15f / difficulty.enemySpeedScale) - (waveTimer * 0.012f)
                spawnTimer = interval.coerceIn(1.15f, 2.25f)
                val eliteChance = waveTimer > episode.waveDurationSec * 0.65f && Random.nextFloat() < 0.25f
                spawnMinionWave(single = false, forceElite = eliteChance)
            }
            // Main Boss arrives at the end of Act I (~1:05–1:12 for a full ~5 min level!)
            if (waveTimer >= episode.waveDurationSec) {
                boss.active = true
                boss.x = WORLD_W + 250f
                boss.y = WORLD_H * 0.5f
                bossAlertTimer = 2.6f
                spawnTimer = 4.5f
                screenShake = 14f
                audio.play(SfxType.BOSS_ALERT)
                spawnComicPop(WORLD_W * 0.5f, 200f, "¡JEFE FINAL!", Color(0xFFFFD84D), 1.65f)
            }
            return
        }

        // Boss active behavior!
        boss.animTime += dt
        boss.squashX += (1f - boss.squashX) * (dt * 10f).coerceAtMost(1f)
        boss.squashY += (1f - boss.squashY) * (dt * 10f).coerceAtMost(1f)
        if (boss.flashTimer > 0f) boss.flashTimer = (boss.flashTimer - dt).coerceAtLeast(0f)
        if (boss.attackPunchTimer > 0f) boss.attackPunchTimer = (boss.attackPunchTimer - dt).coerceAtLeast(0f)
        if (boss.muzzleFlashTimer > 0f) boss.muzzleFlashTimer = (boss.muzzleFlashTimer - dt).coerceAtLeast(0f)

        if (boss.isDefeated) {
            boss.defeatedTimer += dt
            if (Random.nextFloat() < dt * 16f) {
                val ex = boss.x + (Random.nextFloat() * 180f - 90f)
                val ey = boss.y + (Random.nextFloat() * 180f - 90f)
                spawnBurst(ex, ey, listOf(Color(0xFFFFD84D), Color(0xFFFF6D1F), Color.White).random(), 10, isStar = true)
                spawnShockwave(ex, ey, 95f, Color(0xFFFFD84D))
                audio.play(SfxType.EXPLOSION, 0.85f + Random.nextFloat() * 0.35f)
            }
            if (boss.defeatedTimer >= 1.85f && !outcomeFired) {
                outcomeFired = true
                audio.setGameplayActive(false)
                audio.play(SfxType.VICTORY)
                val rank = when {
                    player.lives >= 4 -> "S"
                    player.lives >= 2 -> "A"
                    else -> "B"
                }
                onVictory(score, kills, rank)
            }
            return
        }

        // Smooth entrance + figure-eight floating flight path
        boss.x += (boss.targetX - boss.x) * (dt * 2.8f).coerceAtMost(1f)
        val speedFactor = when (boss.phase) {
            3 -> 1.72f
            2 -> 1.32f
            else -> 1.0f
        }
        val targetY = WORLD_H * 0.5f + sin(boss.animTime * 1.5f * speedFactor) * 185f
        boss.y += (targetY - boss.y) * (dt * 4.5f).coerceAtMost(1f)

        // Phase 2 trigger at 66% HP (Act III — Oleada Élite)
        if (boss.phase == 1 && boss.hp <= boss.maxHp * 0.66f) {
            boss.phase = 2
            boss.squashX = 1.38f
            boss.squashY = 0.68f
            screenShake = 18f
            hitstopTimer = 0.08f
            phaseBannerText = "FASE 2: ¡OLEADA ÉLITE!"
            phaseBannerTimer = 2.2f
            spawnShockwave(boss.x, boss.y, 260f, Color(0xFFFF8826))
            spawnComicPop(boss.x - 40f, boss.y - 120f, "¡AYUDANTES!", Color(0xFFFFD84D), 1.55f)
            spawnMinionWave(single = false, forceElite = true)
            audio.play(SfxType.BOSS_ALERT, 0.9f)
        }
        // Phase 3 Rage trigger at 33% HP (Act IV — Furia Final)
        if (boss.phase == 2 && boss.hp <= boss.maxHp * 0.33f) {
            boss.phase = 3
            boss.squashX = 1.48f
            boss.squashY = 0.62f
            screenShake = 22f
            hitstopTimer = 0.1f
            phaseBannerText = "FASE 3: ¡FURIA FINAL!"
            phaseBannerTimer = 2.4f
            spawnShockwave(boss.x, boss.y, 310f, Color(0xFFFF1E38))
            spawnComicPop(boss.x - 40f, boss.y - 120f, "¡FURIA FINAL!", Color(0xFFFF4655), 1.65f)
            spawnMinionWave(single = false, forceElite = true)
            audio.play(SfxType.BOSS_ALERT, 0.78f)
        }

        // Boss continuously summons its matching helper minions across all 3 phases!
        val maxHelpers = when (boss.phase) {
            3 -> 4
            2 -> 3
            else -> 2
        }
        if (minions.size < maxHelpers) {
            spawnTimer -= dt
            if (spawnTimer <= 0f) {
                spawnTimer = when (boss.phase) {
                    3 -> 4.6f
                    2 -> 5.8f
                    else -> 7.2f
                } / difficulty.enemyFireScale
                val makeElite = (boss.phase >= 2 && Random.nextFloat() < 0.38f) || (boss.phase == 3 && Random.nextFloat() < 0.5f)
                spawnMinionWave(single = boss.phase == 1, forceElite = makeElite)
            }
        }

        // Telegraph wind-up -> punch arm forward -> unleash boss signature attack!
        if (boss.pendingAttack) {
            boss.windupTimer -= dt
            if (boss.windupTimer <= 0f) {
                boss.pendingAttack = false
                boss.attackPunchTimer = 0.28f
                boss.squashX = 0.78f
                boss.squashY = 1.28f
                performBossAttack()
            }
        } else {
            boss.attackTimer -= dt
            if (boss.attackTimer <= 0f) {
                boss.pendingAttack = true
                boss.windupTimer = when (boss.phase) {
                    3 -> 0.28f
                    2 -> 0.36f
                    else -> 0.48f
                }
                val baseInterval = when (boss.phase) {
                    3 -> 1.18f
                    2 -> 1.48f
                    else -> 1.92f
                }
                boss.attackTimer = baseInterval / difficulty.enemyFireScale
            }
        }
    }

    private fun performBossAttack() {
        val bx = boss.x - 104f
        val by = boss.y + 4f
        val aimAngle = atan2(player.y - by, player.x - bx)
        val spd = (if (boss.phase == 2) 450f else 365f) * difficulty.enemySpeedScale
        boss.burstCounter++
        boss.muzzleFlashTimer = 0.24f
        boss.lastShotX = bx
        boss.lastShotY = by
        boss.lastShotColor = if (boss.phase >= 3) Color(0xFFFF384C) else episode.accentColor
        spawnShockwave(bx, by, 108f, boss.lastShotColor)
        spawnBurst(bx, by, Color(0xFFFFF066), 8, isStar = true)
        repeat(4) {
            particles.add(
                Particle(
                    x = bx,
                    y = by + (Random.nextFloat() * 24f - 12f),
                    vx = -90f - Random.nextFloat() * 140f,
                    vy = Random.nextFloat() * 120f - 60f,
                    size = 16f + Random.nextFloat() * 10f,
                    color = Color(0xFFF6E9CE),
                    life = 0.35f,
                    maxLife = 0.35f,
                    isSmoke = true
                )
            )
        }

        when (episode.pattern) {
            BossPattern.FIRE_FAN, BossPattern.STINGER_FAN -> {
                val count = if (boss.phase == 2) 7 else 5
                val isFire = episode.pattern == BossPattern.FIRE_FAN
                for (i in 0 until count) {
                    val a = aimAngle + (i - count / 2) * 0.19f
                    enemyBullets.add(
                        EnemyBullet(
                            bx, by,
                            cos(a) * (spd * 1.08f), sin(a) * (spd * 1.08f),
                            if (isFire) 18f else 14f,
                            if (isFire) EnemyBulletKind.BOMB else EnemyBulletKind.STINGER,
                            rotation = (a * 180f / PI.toFloat()) + 180f,
                            color = if (isFire) Color(0xFFFF6B2D) else Color(0xFFFFD84D)
                        )
                    )
                }
            }
            BossPattern.BOMBS_DROP, BossPattern.MORTAR_BOMBS -> {
                val count = if (boss.phase == 2) 4 else 3
                for (i in 0 until count) {
                    enemyBullets.add(
                        EnemyBullet(
                            bx, by - 25f,
                            -260f - i * 85f,
                            -360f - Random.nextFloat() * 110f,
                            20f, EnemyBulletKind.BOMB,
                            gravity = 560f, bounceGround = true,
                            color = Color(0xFFFF6D1F)
                        )
                    )
                }
            }
            BossPattern.STAR_CHASE, BossPattern.MARACA_WAVE -> {
                val count = if (boss.phase == 2) 5 else 3
                for (i in 0 until count) {
                    val offset = (i - count / 2) * 0.24f
                    val a = aimAngle + offset
                    enemyBullets.add(
                        EnemyBullet(
                            bx, by, cos(a) * spd, sin(a) * spd, 18f,
                            EnemyBulletKind.NOTE,
                            color = if (i % 2 == 0) Color(0xFFFFD84D) else Color(0xFFFF7AD9)
                        )
                    )
                }
            }
            BossPattern.SPIRAL_MAGIC, BossPattern.BAT_SONIC, BossPattern.SONIC_PUSH -> {
                val count = if (boss.phase == 2) 8 else 6
                val spinOffset = boss.burstCounter * 0.45f
                for (i in 0 until count) {
                    val a = spinOffset + i * (2f * PI.toFloat() / count)
                    enemyBullets.add(
                        EnemyBullet(
                            bx, by, cos(a) * (spd * 0.85f), sin(a) * (spd * 0.85f),
                            16f, EnemyBulletKind.NOTE,
                            color = episode.accentColor
                        )
                    )
                }
            }
            BossPattern.GEAR_BOUNCE, BossPattern.SPINNING_TIRES -> {
                val count = if (boss.phase == 2) 3 else 2
                for (i in 0 until count) {
                    enemyBullets.add(
                        EnemyBullet(
                            bx, by,
                            -360f - i * 65f,
                            if (i % 2 == 0) -240f else 180f,
                            23f, EnemyBulletKind.TIRE,
                            gravity = 460f, bounceGround = true,
                            spinSpeed = 520f,
                            color = episode.accentColor
                        )
                    )
                }
            }
            BossPattern.BUBBLE_STREAM, BossPattern.ACID_SPRAY -> {
                val count = if (boss.phase == 2) 8 else 5
                val sweep = sin(boss.burstCounter * 1.1f) * 0.28f
                for (i in 0 until count) {
                    val a = PI.toFloat() + sweep + (i - count / 2) * 0.16f
                    enemyBullets.add(
                        EnemyBullet(
                            bx, by + 20f,
                            cos(a) * (spd * 1.05f), sin(a) * (spd * 1.05f),
                            17f, EnemyBulletKind.ACID,
                            color = if (episode.pattern == BossPattern.BUBBLE_STREAM) Color(0xFF22D3EE) else Color(0xFF7BFF4F)
                        )
                    )
                }
            }
            BossPattern.SYRINGE_DARTS -> {
                val count = if (boss.phase == 2) 4 else 2
                for (i in 0 until count) {
                    val a = aimAngle + (i - (count - 1) / 2f) * 0.18f
                    enemyBullets.add(
                        EnemyBullet(
                            bx, by + (i - 1) * 18f,
                            cos(a) * (spd * 1.25f), sin(a) * (spd * 1.25f),
                            15f, EnemyBulletKind.NEEDLE,
                            rotation = (a * 180f / PI.toFloat()) + 180f,
                            color = Color(0xFFC5E86C)
                        )
                    )
                }
            }
            BossPattern.RUSTY_BLADES -> {
                val count = if (boss.phase == 2) 5 else 3
                for (i in 0 until count) {
                    val a = aimAngle + (i - count / 2) * 0.25f
                    enemyBullets.add(
                        EnemyBullet(
                            bx, by,
                            cos(a) * spd, sin(a) * spd,
                            21f, EnemyBulletKind.BLADE,
                            spinSpeed = 720f,
                            color = Color(0xFFFF4F79)
                        )
                    )
                }
            }
            BossPattern.MUD_SLINGSHOT -> {
                val count = if (boss.phase == 2) 4 else 3
                for (i in 0 until count) {
                    val a = aimAngle + (i - count / 2) * 0.22f
                    enemyBullets.add(
                        EnemyBullet(
                            bx, by,
                            cos(a) * (spd * 0.94f), sin(a) * (spd * 0.94f),
                            20f, EnemyBulletKind.MUD,
                            gravity = 160f,
                            color = Color(0xFFA06B3B)
                        )
                    )
                }
            }
        }
        audio.play(SfxType.SHOT_BLACK, 1.18f)
    }

    private fun spawnMinionWave(single: Boolean = false, forceElite: Boolean = false) {
        val count = if (single) 1 else if (difficulty == Difficulty.HARD) 3 else 2
        val baseY = 140f + Random.nextFloat() * (WORLD_H - 280f)
        val kind = EnemyKind.entries.random()
        for (i in 0 until count) {
            val isElite = forceElite && i == 0
            val y = (baseY + i * 82f - (count - 1) * 41f).coerceIn(115f, WORLD_H - 115f)
            val baseHp = when (kind) {
                EnemyKind.BOMB_BEETLE -> 68f
                EnemyKind.DIVE_WASP -> 48f
                else -> 42f
            }
            val hp = baseHp * (if (isElite) 2.9f else 1f) * difficulty.enemyHpScale
            minions.add(
                MinionEnemy(
                    x = WORLD_W + 75f + i * 92f,
                    y = y,
                    baseY = y,
                    vx = (if (isElite) 140f else 168f + Random.nextFloat() * 68f) * difficulty.enemySpeedScale,
                    vy = 0f,
                    hp = hp,
                    maxHp = hp,
                    radius = if (isElite) 44f else if (kind == EnemyKind.BOMB_BEETLE) 34f else 30f,
                    kind = kind,
                    theme = episode.minionTheme,
                    isElite = isElite,
                    phase = Random.nextFloat() * 6.28f,
                    fireTimer = if (isElite) 1.0f else 1.3f + Random.nextFloat() * 1.1f
                )
            )
        }
    }

    private fun updatePlayerBullets(dt: Float) {
        val it = playerBullets.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b.age += dt
            b.trail.add(b.x to b.y)
            if (b.trail.size > (if (b.isSuper) 9 else 5)) b.trail.removeAt(0)

            // Homing bubbles curve gracefully toward closest enemy/boss!
            if (b.type == WeaponType.BABY && !b.isSuper) {
                var targetX: Float? = null
                var targetY: Float? = null
                var bestDist = 760f
                minions.forEach { m ->
                    val d = hypot(m.x - b.x, m.y - b.y)
                    if (d < bestDist) {
                        bestDist = d; targetX = m.x; targetY = m.y
                    }
                }
                if (boss.active && !boss.isDefeated) {
                    val d = hypot(boss.x - b.x, boss.y - b.y)
                    if (d < bestDist) { targetX = boss.x; targetY = boss.y }
                }
                if (targetX != null && targetY != null) {
                    val desiredAngle = atan2(targetY - b.y, targetX - b.x)
                    val curSpeed = 670f
                    b.vx += (cos(desiredAngle) * curSpeed - b.vx) * (dt * 7.5f).coerceAtMost(1f)
                    b.vy += (sin(desiredAngle) * curSpeed - b.vy) * (dt * 7.5f).coerceAtMost(1f)
                }
            }

            b.x += b.vx * dt
            b.y += b.vy * dt

            // Hit minions
            var removed = false
            val mIt = minions.iterator()
            while (mIt.hasNext() && !removed) {
                val m = mIt.next()
                if (hypot(b.x - m.x, b.y - m.y) < b.radius + m.radius) {
                    damageMinion(m, b.damage)
                    spawnBurst(b.x, b.y, b.type.color, 6, isStar = b.isSuper)
                    b.pierce--
                    if (b.pierce <= 0) removed = true
                }
            }

            // Hit Boss
            if (!removed && boss.active && !boss.isDefeated) {
                if (hypot(b.x - boss.x, b.y - boss.y) < b.radius + boss.radius * 0.85f) {
                    damageBoss(b.damage, playHitSound = true)
                    spawnBurst(b.x, b.y, b.type.color, if (b.isSuper) 12 else 5, isStar = true)
                    b.pierce--
                    if (b.pierce <= 0) removed = true
                }
            }

            if (removed || b.x > WORLD_W + 90f || b.y < -90f || b.y > WORLD_H + 90f || b.age >= b.maxAge) {
                it.remove()
            }
        }
    }

    private fun damageMinion(m: MinionEnemy, dmg: Float) {
        m.hp -= dmg
        m.flashTimer = 0.08f
        if (m.hp <= 0f) {
            kills++
            combo = (combo + 1).coerceAtMost(8)
            comboTimer = 2.6f
            score += 100 * combo
            player.superCharge = (player.superCharge + 8.5f * hero.superGainMultiplier).coerceAtMost(100f)
            screenShake = screenShake.coerceAtLeast(4.5f)
            audio.play(SfxType.EXPLOSION, 1.05f + Random.nextFloat() * 0.2f)
            spawnShockwave(m.x, m.y, 76f, Color(0xFFFFD84D))
            spawnBurst(m.x, m.y, Color(0xFFFF9833), 14, isStar = true)
            val word = listOf("¡POW!", "¡PAF!", "¡ZAP!", "¡BUM!").random()
            spawnComicPop(m.x, m.y - 16f, word, Color(0xFFFFD84D), 0.9f)
        }
    }

    private fun damageBoss(dmg: Float, playHitSound: Boolean) {
        if (boss.isDefeated) return
        boss.hp -= dmg
        boss.flashTimer = 0.06f
        boss.squashX = 1.08f
        boss.squashY = 0.93f
        score += 12
        player.superCharge = (player.superCharge + dmg * 0.16f * hero.superGainMultiplier).coerceAtMost(100f)
        if (playHitSound && Random.nextFloat() < 0.35f) {
            audio.play(SfxType.HIT_ENEMY, 0.92f + Random.nextFloat() * 0.2f)
        }
        if (boss.hp <= 0f) {
            boss.hp = 0f
            boss.isDefeated = true
            boss.defeatedTimer = 0f
            enemyBullets.clear()
            minions.clear()
            score += 2000 + player.lives * 500
            hitstopTimer = 0.16f
            screenShake = 26f
            spawnShockwave(boss.x, boss.y, 340f, Color(0xFFFFD84D))
            spawnComicPop(WORLD_W * 0.5f, WORLD_H * 0.42f, "¡NOQUEADO!", Color(0xFFFFD84D), 2.1f)
            audio.play(SfxType.EXPLOSION, 0.72f)
        }
    }

    private fun updateMinions(dt: Float) {
        val it = minions.iterator()
        while (it.hasNext()) {
            val m = it.next()
            if (m.hp <= 0f) {
                it.remove()
                continue
            }
            m.animTime += dt
            if (m.flashTimer > 0f) m.flashTimer = (m.flashTimer - dt).coerceAtLeast(0f)
            if (m.attackSwing > 0f) m.attackSwing = (m.attackSwing - dt * 4f).coerceAtLeast(0f)
            m.x -= m.vx * dt
            m.y = when (m.kind) {
                EnemyKind.SCOUT_BUG -> m.baseY + sin(m.animTime * 4.5f + m.phase) * 52f
                EnemyKind.DIVE_WASP -> m.baseY + sin(m.animTime * 6.5f + m.phase) * 78f
                EnemyKind.ZIGZAG_FLY -> m.baseY + sin(m.animTime * 8.5f + m.phase) * 34f
                EnemyKind.BOMB_BEETLE -> m.baseY + sin(m.animTime * 2.5f + m.phase) * 26f
            }

            // Minions shoot themed warning projectiles (Elites shoot a 3-way fan!)
            m.fireTimer -= dt
            if (m.fireTimer <= 0f && m.x < WORLD_W - 80f && m.x > player.x + 120f) {
                m.fireTimer = (if (m.isElite) 1.75f else 2.25f + Random.nextFloat() * 1.2f) / difficulty.enemyFireScale
                m.attackSwing = 1.0f
                val a = atan2(player.y - m.y, player.x - m.x)
                val shots = if (m.isElite) listOf(-0.22f, 0f, 0.22f) else listOf(0f)
                shots.forEach { offset ->
                    val ang = a + offset
                    enemyBullets.add(
                        EnemyBullet(
                            m.x - 22f, m.y,
                            cos(ang) * (if (m.isElite) 340f else 305f),
                            sin(ang) * (if (m.isElite) 340f else 305f),
                            if (m.isElite) 14f else 11.5f,
                            EnemyBulletKind.NOTE,
                            color = episode.accentColor
                        )
                    )
                }
            }

            // Collide with player
            if (hypot(m.x - player.x, m.y - player.y) < m.radius + 36f) {
                hurtPlayer()
                m.hp = 0f
                spawnBurst(m.x, m.y, episode.accentColor, 12)
                it.remove()
                continue
            }

            if (m.x < -90f) it.remove()
        }
    }

    private fun updateEnemyBullets(dt: Float) {
        val it = enemyBullets.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b.age += dt
            b.trail.add(b.x to b.y)
            if (b.trail.size > 5) b.trail.removeAt(0)
            b.vy += b.gravity * dt
            b.x += b.vx * dt
            b.y += b.vy * dt
            b.rotation += b.spinSpeed * dt

            if (b.bounceGround && b.y > WORLD_H - 42f) {
                b.y = WORLD_H - 42f
                b.vy = -kotlin.math.abs(b.vy) * 0.78f
            }

            if (hypot(b.x - player.x, b.y - player.y) < b.radius + 24f) {
                hurtPlayer()
                it.remove()
                continue
            }

            if (b.x < -90f || b.x > WORLD_W + 140f || b.y < -160f || b.y > WORLD_H + 120f) {
                it.remove()
            }
        }
    }

    private fun hurtPlayer() {
        if (player.invulnTimer > 0f || outcomeFired) return
        player.lives--
        player.invulnTimer = 1.65f
        player.flashTimer = 0.2f
        player.squashX = 0.68f
        player.squashY = 1.35f
        combo = 1
        screenShake = 18f
        hitstopTimer = 0.08f
        audio.play(SfxType.PLAYER_HURT)
        spawnShockwave(player.x, player.y, 130f, Color(0xFFFF4655))
        spawnBurst(player.x, player.y, Color(0xFFFF4655), 16, isStar = true)
        spawnComicPop(player.x, player.y - 52f, "¡AY!", Color(0xFFFF4655), 1.25f)

        if (player.lives <= 0 && !outcomeFired) {
            outcomeFired = true
            audio.setGameplayActive(false)
            audio.play(SfxType.GAME_OVER)
            onGameOver(score, kills)
        }
    }

    private fun updateEffects(dt: Float) {
        particles.forEach { p ->
            p.life -= dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.rotation += p.spin * dt
        }
        particles.removeAll { it.life <= 0f }

        shockwaves.forEach { s ->
            s.life -= dt
            val prog = 1f - (s.life / s.maxLife).coerceIn(0f, 1f)
            s.radius = s.maxRadius * prog
        }
        shockwaves.removeAll { it.life <= 0f }

        comicPops.forEach { c ->
            c.life -= dt
            c.y -= 44f * dt
        }
        comicPops.removeAll { it.life <= 0f }
    }

    private fun spawnBurst(x: Float, y: Float, color: Color, count: Int, isStar: Boolean = false) {
        repeat(count) {
            val a = Random.nextFloat() * 6.28f
            val spd = 90f + Random.nextFloat() * 290f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(a) * spd,
                    vy = sin(a) * spd,
                    size = 6f + Random.nextFloat() * 10f,
                    color = color,
                    life = 0.28f + Random.nextFloat() * 0.28f,
                    maxLife = 0.56f,
                    isStar = isStar,
                    rotation = Random.nextFloat() * 360f,
                    spin = Random.nextFloat() * 360f - 180f
                )
            )
        }
    }

    private fun spawnShockwave(x: Float, y: Float, maxRadius: Float, color: Color) {
        shockwaves.add(Shockwave(x, y, 10f, maxRadius, color, 0.34f, 0.34f))
    }

    private fun spawnComicPop(x: Float, y: Float, text: String, color: Color, scale: Float) {
        comicPops.add(
            ComicPop(
                x = x,
                y = y,
                text = text,
                color = color,
                life = 0.72f,
                maxLife = 0.72f,
                scale = scale,
                tilt = Random.nextFloat() * 16f - 8f
            )
        )
    }

    fun snapshot(): HudSnapshot = HudSnapshot(
        score = score,
        bestScore = maxOf(score, bestScoreSnapshot),
        kills = kills,
        combo = combo,
        lives = player.lives,
        maxLives = player.maxLives,
        superCharge = player.superCharge.toInt(),
        superActive = player.superActiveTimer > 0f,
        weapon = player.weapon,
        weaponSecondsLeft = kotlin.math.ceil(player.weaponTimer.toDouble()).toInt().coerceAtLeast(0),
        dashReady = player.dashCooldown <= 0f,
        waveProgress = (waveTimer / episode.waveDurationSec).coerceIn(0f, 1f),
        elapsedSec = elapsedTimer.toInt(),
        targetDurationSec = LEVEL_DURATION_SEC.toInt(),
        actNumber = if (!boss.active) 1 else (boss.phase + 1).coerceIn(2, 4),
        bossActive = boss.active,
        bossName = episode.bossName,
        minionName = episode.minionName,
        bossHpFraction = if (boss.maxHp > 0f) (boss.hp / boss.maxHp).coerceIn(0f, 1f) else 0f,
        bossPhase = boss.phase,
        introBanner = if (introTimer > 0f) {
            if (introTimer > 0.75f) "¡LISTO..." else "¡ACCIÓN!"
        } else null,
        phaseBanner = if (phaseBannerTimer > 0f) phaseBannerText else null,
        bossAlertBanner = bossAlertTimer > 0f && !boss.isDefeated,
        knockedOutBanner = boss.isDefeated,
        episodeIndex = episode.index,
        paused = isPaused
    )
}
