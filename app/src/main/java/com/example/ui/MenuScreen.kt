package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.Difficulty
import com.example.game.EPISODE_LIST
import com.example.game.EpisodeData
import com.example.game.HERO_ROSTER
import com.example.game.HeroPilot
import com.example.game.WORLD_H
import com.example.game.WORLD_W
import com.example.game.drawCupheadBackground
import com.example.game.drawVintageFilmOverlay
import com.example.ui.theme.AeroTeal
import com.example.ui.theme.DeepStage
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MarqueeYellow
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.RetroCrimson
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VintageGold
import com.example.ui.theme.WarmSepia

@Composable
fun MenuScreen(
    selectedHero: HeroPilot,
    selectedEpisodeIndex: Int,
    classicUnlocked: Int,
    bugUnlocked: Int,
    bestScores: Map<Int, Int>,
    difficulty: Difficulty,
    soundEnabled: Boolean,
    onSelectHero: (HeroPilot) -> Unit,
    onSelectEpisode: (Int) -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onToggleSound: () -> Unit,
    onPlay: () -> Unit
) {
    val activeEpisode = EPISODE_LIST.getOrElse(selectedEpisodeIndex) { EPISODE_LIST[0] }
    var bgTime by remember { mutableFloatStateOf(0f) }
    var heroFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Classic, 2=New
    var epFilter by remember { mutableIntStateOf(0) }   // 0=All, 1=Classic, 2=Bichos
    var lockedNotice by remember { mutableStateOf<String?>(null) }

    fun isEpisodeLocked(index: Int): Boolean {
        return if (index < 8) index >= classicUnlocked else (index - 8) >= bugUnlocked
    }
    val totalUnlocked = classicUnlocked + bugUnlocked

    val visibleHeroes = remember(heroFilter) {
        when (heroFilter) {
            1 -> HERO_ROSTER.filter { it.isClassic }
            2 -> HERO_ROSTER.filter { !it.isClassic }
            else -> HERO_ROSTER
        }
    }
    val visibleEpisodes = remember(epFilter) {
        when (epFilter) {
            1 -> EPISODE_LIST.filter { it.isClassic }
            2 -> EPISODE_LIST.filter { !it.isClassic }
            else -> EPISODE_LIST
        }
    }

    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            bgTime += ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = now
        }
    }

    val bobTransition = rememberInfiniteTransition(label = "hero_bob")
    val bobOffset by bobTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob_y"
    )
    val tiltDeg by bobTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Live animated 1930s Cuphead parallax sky behind the entire menu!
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sx = size.width / WORLD_W
            val sy = size.height / WORLD_H
            val scaleFactor = maxOf(sx, sy)
            scale(scaleFactor, scaleFactor, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                drawCupheadBackground(
                    episode = activeEpisode,
                    scrollTime = bgTime * 0.72f,
                    bossPhase = 1,
                    superActive = false
                )
                drawVintageFilmOverlay(bgTime)
            }
        }

        // Subtle scrim for crisp menu contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to InkBlack.copy(alpha = 0.25f),
                        1f to InkBlack.copy(alpha = 0.56f)
                    )
                )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1) Vintage Theater Top Header Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(VintageGold)
                                .border(3.dp, InkBlack, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(selectedHero.drawableRes),
                                contentDescription = "Piloto activo",
                                modifier = Modifier.size(38.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "EGGDOG CUP",
                                style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
                                color = MarqueeYellow,
                                maxLines = 1
                            )
                            Text(
                                text = "13 HÉROES • 16 EPISODIOS • PC Y MÓVIL",
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentCream
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Difficulty pills
                        Difficulty.entries.forEach { d ->
                            val selected = d == difficulty
                            Surface(
                                onClick = { onSelectDifficulty(d) },
                                shape = RoundedCornerShape(50),
                                color = if (selected) VintageGold else DeepStage.copy(alpha = 0.85f),
                                border = BorderStroke(2.5.dp, InkBlack),
                                modifier = Modifier
                                    .testTag("diff_${d.name.lowercase()}")
                            ) {
                                Text(
                                    text = d.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) InkBlack else ParchmentCream,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }

                        // Audio Toggle (48dp touch target)
                        Surface(
                            shape = CircleShape,
                            color = if (soundEnabled) AeroTeal else RetroCrimson,
                            border = BorderStroke(2.5.dp, InkBlack),
                            modifier = Modifier.testTag("menu_sound_toggle")
                        ) {
                            IconButton(onClick = onToggleSound) {
                                Icon(
                                    imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                    contentDescription = "Activar o silenciar audio",
                                    tint = ParchmentCream
                                )
                            }
                        }
                    }
                }
            }

            // 2) Hero Showcase Banner + Primary PLAY CTA
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = InkBlack.copy(alpha = 0.56f),
                    border = BorderStroke(3.5.dp, VintageGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Animated floating Hero Sprite
                        Box(
                            modifier = Modifier
                                .width(155.dp)
                                .height(108.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(CircleShape)
                                    .background(selectedHero.auraColor.copy(alpha = 0.25f))
                            )
                            Image(
                                painter = painterResource(selectedHero.drawableRes),
                                contentDescription = selectedHero.name,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .offset(y = bobOffset.dp)
                                    .rotate(tiltDeg),
                                contentScale = ContentScale.Fit
                            )
                        }

                        // Center Info
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = "PILOTO: ${selectedHero.name.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = selectedHero.auraColor
                            )
                            Text(
                                text = "Ep. ${activeEpisode.index + 1}: ${activeEpisode.title}",
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp),
                                color = ParchmentCream,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Jefe: ${activeEpisode.bossName} • Ayudantes: ${activeEpisode.minionName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmSepia,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "⏱ ~5 MIN • 3 Fases • ${activeEpisode.bossPowerName}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = MarqueeYellow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Right Boss Preview + Chunky PLAY Button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(activeEpisode.bossDrawableRes),
                                contentDescription = activeEpisode.bossName,
                                modifier = Modifier
                                    .size(76.dp)
                                    .offset(y = (-bobOffset * 0.6f).dp),
                                contentScale = ContentScale.Fit
                            )
                            Button(
                                onClick = onPlay,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MarqueeYellow,
                                    contentColor = InkBlack
                                ),
                                border = BorderStroke(3.5.dp, InkBlack),
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
                                modifier = Modifier
                                    .height(58.dp)
                                    .testTag("play_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "¡A VOLAR!",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 20.sp)
                                )
                            }
                        }
                    }
                }
            }

            // 3) Superhero Pilots Carousel (ALL 13 heroes: 7 Classic + 6 New!)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "1. ELIGE TU HÉROE (${visibleHeroes.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MarqueeYellow,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "TODOS (13)", 1 to "CLÁSICOS (7)", 2 to "NUEVOS (6)").forEach { (id, label) ->
                            val active = heroFilter == id
                            Surface(
                                onClick = { heroFilter = id },
                                shape = RoundedCornerShape(50),
                                color = if (active) MarqueeYellow else DeepStage.copy(alpha = 0.8f),
                                border = BorderStroke(1.5.dp, InkBlack)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (active) InkBlack else ParchmentCream,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 12.dp)
                ) {
                    items(visibleHeroes, key = { it.id }) { hero ->
                        val isSelected = hero.id == selectedHero.id
                        HeroCard(
                            hero = hero,
                            isSelected = isSelected,
                            onClick = { onSelectHero(hero) }
                        )
                    }
                }
            }

            // 4) ALL 16 Episodes Grid (clearly shows unlocked & LOCKED levels!)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "2. NIVELES Y JEFES ($totalUnlocked/16 DESBLOQUEADOS)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MarqueeYellow,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "TODOS (16)", 1 to "CLÁSICOS ($classicUnlocked/8)", 2 to "BICHOS ($bugUnlocked/8)").forEach { (id, label) ->
                            val active = epFilter == id
                            Surface(
                                onClick = { epFilter = id },
                                shape = RoundedCornerShape(50),
                                color = if (active) MarqueeYellow else DeepStage.copy(alpha = 0.8f),
                                border = BorderStroke(1.5.dp, InkBlack)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (active) InkBlack else ParchmentCream,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                if (lockedNotice != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RetroCrimson.copy(alpha = 0.9f),
                        border = BorderStroke(2.dp, InkBlack),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lockedNotice ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = ParchmentCream,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    visibleEpisodes.chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { ep ->
                                val locked = isEpisodeLocked(ep.index)
                                val selected = ep.index == selectedEpisodeIndex
                                EpisodeCard(
                                    episode = ep,
                                    isSelected = selected,
                                    isLocked = locked,
                                    bestScore = bestScores[ep.index] ?: 0,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (!locked) {
                                            lockedNotice = null
                                            onSelectEpisode(ep.index)
                                        } else {
                                            val prevEp = EPISODE_LIST.getOrNull(ep.index - 1)
                                            lockedNotice = "🔒 NIVEL ${ep.index + 1} BLOQUEADO: ¡Vence primero a ${prevEp?.bossName ?: "el jefe anterior"}!"
                                        }
                                    }
                                )
                            }
                            repeat(4 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }
}

@Composable
private fun HeroCard(
    hero: HeroPilot,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) Color(0xFF33263E) else DeepStage.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (isSelected) 3.5.dp else 2.dp,
            color = if (isSelected) MarqueeYellow else InkBlack
        ),
        modifier = Modifier
            .width(168.dp)
            .testTag("hero_card_${hero.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(hero.accentColor.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(hero.drawableRes),
                    contentDescription = hero.name,
                    modifier = Modifier.fillMaxHeight().padding(4.dp),
                    contentScale = ContentScale.Fit
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (hero.isClassic) AeroTeal else RetroCrimson,
                    modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
                ) {
                    Text(
                        text = if (hero.isClassic) "CLÁS" else "NUEVO",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = ParchmentCream,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(SuccessGreen)
                            .border(2.dp, InkBlack, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = InkBlack, modifier = Modifier.size(14.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = hero.name,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                color = ParchmentCream,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = hero.perkText,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                color = if (isSelected) MarqueeYellow else WarmSepia,
                textAlign = TextAlign.Center,
                maxLines = 2,
                lineHeight = 13.sp,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EpisodeCard(
    episode: EpisodeData,
    isSelected: Boolean,
    isLocked: Boolean,
    bestScore: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) InkBlack.copy(alpha = 0.94f) else if (isLocked) Color(0xFF1E1A22).copy(alpha = 0.92f) else DeepStage.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (isSelected) 3.5.dp else 2.dp,
            color = if (isSelected) MarqueeYellow else if (isLocked) Color(0xFF6B6570) else episode.accentColor
        ),
        modifier = modifier.testTag("episode_card_${episode.index}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to episode.skyTop.copy(alpha = if (isLocked) 0.45f else 1f),
                            0.6f to episode.skyMid.copy(alpha = if (isLocked) 0.45f else 1f),
                            1f to episode.skyHorizon.copy(alpha = if (isLocked) 0.45f else 1f)
                        )
                    )
            ) {
                Image(
                    painter = painterResource(episode.bossDrawableRes),
                    contentDescription = episode.bossName,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .padding(6.dp),
                    contentScale = ContentScale.Fit,
                    alpha = if (isLocked) 0.32f else 1f
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (episode.isClassic) AeroTeal.copy(alpha = 0.9f) else RetroCrimson.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = if (episode.isClassic) "CLÁS ${episode.index + 1}" else "BICHO ${episode.index - 7}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = ParchmentCream,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (bestScore > 0 && !isLocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(InkBlack.copy(alpha = 0.78f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = MarqueeYellow, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "$bestScore",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = ParchmentCream
                        )
                    }
                } else if (!isLocked) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = InkBlack.copy(alpha = 0.72f),
                        modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                    ) {
                        Text(
                            text = "~5 MIN",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MarqueeYellow,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (isLocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(InkBlack.copy(alpha = 0.58f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Bloqueado",
                                tint = MarqueeYellow,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "BLOQUEADO",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MarqueeYellow
                            )
                        }
                    }
                }
            }
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = episode.bossName,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                    color = if (isLocked) WarmSepia.copy(alpha = 0.75f) else ParchmentCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isLocked) "Vence Ep. ${episode.index}" else "Ayud: ${episode.minionName}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp),
                    color = if (isLocked) Color(0xFF9E97A6) else episode.accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
