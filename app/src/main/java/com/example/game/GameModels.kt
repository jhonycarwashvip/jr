package com.example.game

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class ScreenMode {
    MENU,
    PLAYING,
    VICTORY,
    GAME_OVER
}

enum class Difficulty(
    val label: String,
    val lives: Int,
    val enemyHpScale: Float,
    val enemySpeedScale: Float,
    val enemyFireScale: Float
) {
    EASY("BAJA", 5, 0.8f, 0.82f, 0.75f),
    NORMAL("MEDIA", 3, 1.0f, 1.0f, 1.0f),
    HARD("DIFÍCIL", 2, 1.32f, 1.22f, 1.3f)
}

enum class WeaponType(val label: String, val shortTag: String, val color: Color, val accent: Color) {
    NORMAL("Dardo Dorado", "STD", Color(0xFFFFD84D), Color(0xFFFFF4C4)),
    ORANGE("Bala Naranja", "NARANJA", Color(0xFFFF6D1F), Color(0xFFFFD45A)),
    BABY("Bala Bebé", "BEBÉ", Color(0xFFFF7AD9), Color(0xFF8BE9FF)),
    BLACK("Bala Negra", "NEGRA", Color(0xFF2D2735), Color(0xFFFF9833)),
    BLUE("Bala Azul", "AZUL", Color(0xFF2CE8FF), Color(0xFFFFFFFF))
}

enum class HeroStyle {
    BIPLANE,
    ROCKET,
    CHILI_JET,
    SUPER_LIME,
    SUPER_ONION,
    SUPER_PIG,
    CLASSIC_PLANE,
    PROPELLER_CAP,
    SATURN_EGG,
    CAPE_SEAL,
    UFO_ALIEN,
    RAINBOW_JETPACK
}

data class HeroPilot(
    val id: String,
    val name: String,
    val craftName: String,
    val perkText: String,
    @DrawableRes val drawableRes: Int,
    val accentColor: Color,
    val auraColor: Color,
    val style: HeroStyle,
    val isClassic: Boolean = false,
    val speedMultiplier: Float = 1.0f,
    val fireRateMultiplier: Float = 1.0f,
    val superGainMultiplier: Float = 1.0f,
    val dashCooldownMultiplier: Float = 1.0f,
    val bonusLives: Int = 0,
    val startWeapon: WeaponType = WeaponType.NORMAL
)

enum class BossPattern {
    FIRE_FAN,
    BOMBS_DROP,
    STAR_CHASE,
    SPIRAL_MAGIC,
    SONIC_PUSH,
    GEAR_BOUNCE,
    BAT_SONIC,
    BUBBLE_STREAM,
    MARACA_WAVE,
    MORTAR_BOMBS,
    SYRINGE_DARTS,
    STINGER_FAN,
    SPINNING_TIRES,
    RUSTY_BLADES,
    MUD_SLINGSHOT,
    ACID_SPRAY
}

enum class BiomeTheme {
    CARNIVAL_SUNSET,
    GOLDEN_CANYON,
    TWILIGHT_BAYOU,
    HONEY_CITADEL,
    STORM_JUNKYARD,
    CRIMSON_ALLEY,
    VIOLET_CAVERN,
    TOXIC_LAB
}

enum class MinionTheme {
    DRAGON_WHELP,
    GRYPHON_CHICK,
    FAIRY_SPRITE,
    WIZARD_HAT,
    GHOST_IMP,
    MECHA_BIRD,
    VAMPIRE_BAT,
    SEA_SERPENT,
    MARACA_DANCER,
    CANNON_WORM,
    MINI_MOSQUITO,
    HORNET_SOLDIER,
    ARMORED_BEETLE,
    NINJA_ROACH,
    SPRING_WORM,
    TOXIC_FLY
}

const val LEVEL_DURATION_SEC = 300f // ~5 minutes per full level
const val ACT1_MINION_PHASE_SEC = 68f // ~1:08 themed helper buildup before main boss arrives

data class EpisodeData(
    val index: Int,
    val title: String,
    val bossName: String,
    val bossSubtitle: String,
    val bossPowerName: String,
    val minionName: String,
    val minionTheme: MinionTheme,
    @DrawableRes val bossDrawableRes: Int,
    val biome: BiomeTheme,
    val pattern: BossPattern,
    val skyTop: Color,
    val skyMid: Color,
    val skyHorizon: Color,
    val cloudColor: Color,
    val ridgeFar: Color,
    val ridgeNear: Color,
    val accentColor: Color,
    val bossHp: Float,
    val waveDurationSec: Float,
    val isClassic: Boolean = false,
    val bossFlipHorizontal: Boolean = false
)

// ALL 13 PLAYABLE HEROES: 7 Classic Eggdog + 6 New Mexican Food Superheroes!
val HERO_ROSTER: List<HeroPilot> = listOf(
    // --- 7 CLASSIC HEROES (from original HTML) ---
    HeroPilot(
        id = "orig_dog",
        name = "Perrito Piloto",
        craftName = "Avión azul",
        perkText = "Valiente y veloz • Vuelo estable",
        drawableRes = R.drawable.orig_hero_dog,
        accentColor = Color(0xFF3A9BDC),
        auraColor = Color(0xFF8BE9FF),
        style = HeroStyle.CLASSIC_PLANE,
        isClassic = true,
        speedMultiplier = 1.12f,
        fireRateMultiplier = 1.08f
    ),
    HeroPilot(
        id = "orig_seal",
        name = "Foquita Piloto",
        craftName = "Avión rojo",
        perkText = "Ágil y sonriente • Giros rápidos",
        drawableRes = R.drawable.orig_hero_seal,
        accentColor = Color(0xFFD93829),
        auraColor = Color(0xFFFFD84D),
        style = HeroStyle.CLASSIC_PLANE,
        isClassic = true,
        speedMultiplier = 1.14f,
        dashCooldownMultiplier = 0.85f
    ),
    HeroPilot(
        id = "orig_propeller",
        name = "Foquita Hélice",
        craftName = "Gorrita con hélice",
        perkText = "Hélice sin parar • Súper +20%",
        drawableRes = R.drawable.orig_hero_propeller,
        accentColor = Color(0xFF42C6FF),
        auraColor = Color(0xFFFFF066),
        style = HeroStyle.PROPELLER_CAP,
        isClassic = true,
        superGainMultiplier = 1.2f
    ),
    HeroPilot(
        id = "orig_egg",
        name = "Huevito Saturno",
        craftName = "Planeta amarillo",
        perkText = "Anillo giratorio • +1 Vida extra",
        drawableRes = R.drawable.orig_hero_egg,
        accentColor = Color(0xFFFFC107),
        auraColor = Color(0xFFFFF494),
        style = HeroStyle.SATURN_EGG,
        isClassic = true,
        bonusLives = 1
    ),
    HeroPilot(
        id = "orig_cape",
        name = "Súper Foquita",
        craftName = "Capa roja heroica",
        perkText = "Vuelo heroico • Empieza con Bala Azul",
        drawableRes = R.drawable.orig_hero_cape,
        accentColor = Color(0xFF2B60C7),
        auraColor = Color(0xFFFF4655),
        style = HeroStyle.CAPE_SEAL,
        isClassic = true,
        startWeapon = WeaponType.BLUE
    ),
    HeroPilot(
        id = "orig_alien",
        name = "Alien Verde",
        craftName = "OVNI E-99",
        perkText = "Luces OVNI • Empieza con Bala Bebé",
        drawableRes = R.drawable.orig_hero_alien,
        accentColor = Color(0xFF5DC458),
        auraColor = Color(0xFF9BFF7F),
        style = HeroStyle.UFO_ALIEN,
        isClassic = true,
        startWeapon = WeaponType.BABY
    ),
    HeroPilot(
        id = "orig_jetpack",
        name = "Foquita Jetpack",
        craftName = "Jetpack arcoíris",
        perkText = "Fuego vivo • Velocidad +20%",
        drawableRes = R.drawable.orig_hero_jetpack,
        accentColor = Color(0xFFFF6EB4),
        auraColor = Color(0xFFFFD84D),
        style = HeroStyle.RAINBOW_JETPACK,
        isClassic = true,
        speedMultiplier = 1.2f
    ),
    // --- 6 NEW UPLOADED SUPERHEROES ---
    HeroPilot(
        id = "limon_bolillo",
        name = "Limón y Bolillo",
        craftName = "Biplano Clásico",
        perkText = "Disparo rápido y vuelo equilibrado",
        drawableRes = R.drawable.hero_biplane_limon_bolillo,
        accentColor = Color(0xFF23969B),
        auraColor = Color(0xFFFFD84D),
        style = HeroStyle.BIPLANE,
        isClassic = false,
        speedMultiplier = 1.08f,
        fireRateMultiplier = 1.12f
    ),
    HeroPilot(
        id = "cebolla_taco",
        name = "Cebolla y Taco",
        craftName = "Cohete Espacial",
        perkText = "+22% Velocidad turbo con propulsión",
        drawableRes = R.drawable.hero_rocket_cebolla_taco,
        accentColor = Color(0xFFFF6D1F),
        auraColor = Color(0xFFFFE066),
        style = HeroStyle.ROCKET,
        isClassic = false,
        speedMultiplier = 1.22f,
        dashCooldownMultiplier = 0.85f
    ),
    HeroPilot(
        id = "chile_cohete",
        name = "Chile Cohete",
        craftName = "Triple Cañón Picante",
        perkText = "Empieza con Bala Naranja en abanico",
        drawableRes = R.drawable.hero_chile_cohete,
        accentColor = Color(0xFFD93829),
        auraColor = Color(0xFFFF9833),
        style = HeroStyle.CHILI_JET,
        isClassic = false,
        fireRateMultiplier = 1.05f,
        startWeapon = WeaponType.ORANGE
    ),
    HeroPilot(
        id = "super_limon",
        name = "Súper Limón",
        craftName = "Capa Cítrica",
        perkText = "Giro rápido -30% recarga + agilidad",
        drawableRes = R.drawable.hero_super_limon,
        accentColor = Color(0xFF78C832),
        auraColor = Color(0xFFFFF066),
        style = HeroStyle.SUPER_LIME,
        isClassic = false,
        speedMultiplier = 1.15f,
        dashCooldownMultiplier = 0.70f
    ),
    HeroPilot(
        id = "super_cebolla",
        name = "Súper Cebolla",
        craftName = "Guardia Morada",
        perkText = "+1 Corazón extra al comenzar",
        drawableRes = R.drawable.hero_super_cebolla,
        accentColor = Color(0xFF9B4AB3),
        auraColor = Color(0xFF8BE9FF),
        style = HeroStyle.SUPER_ONION,
        isClassic = false,
        bonusLives = 1
    ),
    HeroPilot(
        id = "super_puerquito",
        name = "Súper Puerquito",
        craftName = "Capitán Cucharón",
        perkText = "+35% carga del Súper Poder",
        drawableRes = R.drawable.hero_super_puerquito,
        accentColor = Color(0xFFE03E36),
        auraColor = Color(0xFFFFD23D),
        style = HeroStyle.SUPER_PIG,
        isClassic = false,
        superGainMultiplier = 1.35f,
        fireRateMultiplier = 1.08f
    )
)

// ALL 16 EPISODES: 8 Classic Eggdog Episodes + 8 New Villain Bug Episodes! (~5 min each, 3 Boss Phases + themed helpers)
val EPISODE_LIST: List<EpisodeData> = listOf(
    // --- 8 CLASSIC LEVELS (from original HTML) ---
    EpisodeData(
        index = 0,
        title = "Sky High Spire",
        bossName = "Dragón Rey de Fuego",
        bossSubtitle = "CLÁSICO • NIVEL 1",
        bossPowerName = "Fuego en abanico",
        minionName = "Dragóncitos de Brasa",
        minionTheme = MinionTheme.DRAGON_WHELP,
        bossDrawableRes = R.drawable.orig_boss_dragon,
        biome = BiomeTheme.CARNIVAL_SUNSET,
        pattern = BossPattern.FIRE_FAN,
        skyTop = Color(0xFF47183B),
        skyMid = Color(0xFFD14B2F),
        skyHorizon = Color(0xFFFFB74D),
        cloudColor = Color(0xFFFFE6B8),
        ridgeFar = Color(0xFF7D2E35),
        ridgeNear = Color(0xFF3E1820),
        accentColor = Color(0xFFFF6B2D),
        bossHp = 8800f,
        waveDurationSec = 65f,
        isClassic = true,
        bossFlipHorizontal = true
    ),
    EpisodeData(
        index = 1,
        title = "Goblin Galleon Gale",
        bossName = "Grifo Piloto",
        bossSubtitle = "CLÁSICO • NIVEL 2",
        bossPowerName = "Bombas que caen",
        minionName = "Polluelos Grifo",
        minionTheme = MinionTheme.GRYPHON_CHICK,
        bossDrawableRes = R.drawable.orig_boss_gryphon,
        biome = BiomeTheme.GOLDEN_CANYON,
        pattern = BossPattern.BOMBS_DROP,
        skyTop = Color(0xFF285F8A),
        skyMid = Color(0xFF6AB1B0),
        skyHorizon = Color(0xFFF6D58E),
        cloudColor = Color(0xFFFFF4DC),
        ridgeFar = Color(0xFF9C6639),
        ridgeNear = Color(0xFF5A371A),
        accentColor = Color(0xFFFFD23D),
        bossHp = 9400f,
        waveDurationSec = 66f,
        isClassic = true
    ),
    EpisodeData(
        index = 2,
        title = "Crystal Cavern Canopy",
        bossName = "Hada Mariposa",
        bossSubtitle = "CLÁSICO • NIVEL 3",
        bossPowerName = "Polvo de estrellas",
        minionName = "Duendes de Polen",
        minionTheme = MinionTheme.FAIRY_SPRITE,
        bossDrawableRes = R.drawable.orig_boss_fairy,
        biome = BiomeTheme.VIOLET_CAVERN,
        pattern = BossPattern.STAR_CHASE,
        skyTop = Color(0xFF2F1854),
        skyMid = Color(0xFF753B8B),
        skyHorizon = Color(0xFFFFA5E5),
        cloudColor = Color(0xFFF8D8F5),
        ridgeFar = Color(0xFF472060),
        ridgeNear = Color(0xFF250F38),
        accentColor = Color(0xFFFF7AD9),
        bossHp = 10000f,
        waveDurationSec = 66f,
        isClassic = true
    ),
    EpisodeData(
        index = 3,
        title = "Sweet Tooth Stratosphere",
        bossName = "Mago en Nube",
        bossSubtitle = "CLÁSICO • NIVEL 4",
        bossPowerName = "Rayos en espiral",
        minionName = "Mini-Hechiceros",
        minionTheme = MinionTheme.WIZARD_HAT,
        bossDrawableRes = R.drawable.orig_boss_wizard,
        biome = BiomeTheme.HONEY_CITADEL,
        pattern = BossPattern.SPIRAL_MAGIC,
        skyTop = Color(0xFF2C2366),
        skyMid = Color(0xFF5E4BA8),
        skyHorizon = Color(0xFFC29FFF),
        cloudColor = Color(0xFFF0E6FF),
        ridgeFar = Color(0xFF423078),
        ridgeNear = Color(0xFF211740),
        accentColor = Color(0xFF9B7BFF),
        bossHp = 10600f,
        waveDurationSec = 68f,
        isClassic = true
    ),
    EpisodeData(
        index = 4,
        title = "Starlit Sorcery Summit",
        bossName = "Fantasma",
        bossSubtitle = "CLÁSICO • NIVEL 5",
        bossPowerName = "Ondas espectrales",
        minionName = "Espectros Bromistas",
        minionTheme = MinionTheme.GHOST_IMP,
        bossDrawableRes = R.drawable.orig_boss_ghost,
        biome = BiomeTheme.TWILIGHT_BAYOU,
        pattern = BossPattern.SONIC_PUSH,
        skyTop = Color(0xFF0D1D33),
        skyMid = Color(0xFF214E6E),
        skyHorizon = Color(0xFF8BE9FF),
        cloudColor = Color(0xFFD9F7FF),
        ridgeFar = Color(0xFF1A3A54),
        ridgeNear = Color(0xFF0B1C2B),
        accentColor = Color(0xFF8BE9FF),
        bossHp = 11200f,
        waveDurationSec = 68f,
        isClassic = true
    ),
    EpisodeData(
        index = 5,
        title = "Sunken Sky Lagoon",
        bossName = "Pájaro Mecánico",
        bossSubtitle = "CLÁSICO • NIVEL 6",
        bossPowerName = "Engranajes que rebotan",
        minionName = "Pajaritos Mecánicos",
        minionTheme = MinionTheme.MECHA_BIRD,
        bossDrawableRes = R.drawable.orig_boss_gryphon,
        biome = BiomeTheme.TOXIC_LAB,
        pattern = BossPattern.GEAR_BOUNCE,
        skyTop = Color(0xFF0E3330),
        skyMid = Color(0xFF217A62),
        skyHorizon = Color(0xFF8CE8A6),
        cloudColor = Color(0xFFD8FFE4),
        ridgeFar = Color(0xFF164C40),
        ridgeNear = Color(0xFF082620),
        accentColor = Color(0xFF5EEA7A),
        bossHp = 11800f,
        waveDurationSec = 70f,
        isClassic = true
    ),
    EpisodeData(
        index = 6,
        title = "Clockwork Chrono-Cloud",
        bossName = "Murciélago Vampiro",
        bossSubtitle = "CLÁSICO • NIVEL 7",
        bossPowerName = "Ondas sónicas",
        minionName = "Murciélagos Vampiro",
        minionTheme = MinionTheme.VAMPIRE_BAT,
        bossDrawableRes = R.drawable.orig_boss_bat_sea,
        biome = BiomeTheme.CRIMSON_ALLEY,
        pattern = BossPattern.BAT_SONIC,
        skyTop = Color(0xFF2D0F27),
        skyMid = Color(0xFF7B2050),
        skyHorizon = Color(0xFFFF7AA2),
        cloudColor = Color(0xFFFFD6E3),
        ridgeFar = Color(0xFF471535),
        ridgeNear = Color(0xFF1F0817),
        accentColor = Color(0xFFFF3D81),
        bossHp = 12500f,
        waveDurationSec = 70f,
        isClassic = true
    ),
    EpisodeData(
        index = 7,
        title = "Infernal Inkwell Abyss",
        bossName = "Dragón Marino Pirata",
        bossSubtitle = "CLÁSICO • NIVEL 8",
        bossPowerName = "Burbujas y chorro",
        minionName = "Dragones Marinos",
        minionTheme = MinionTheme.SEA_SERPENT,
        bossDrawableRes = R.drawable.orig_boss_bat_sea,
        biome = BiomeTheme.STORM_JUNKYARD,
        pattern = BossPattern.BUBBLE_STREAM,
        skyTop = Color(0xFF102438),
        skyMid = Color(0xFF1F5D7A),
        skyHorizon = Color(0xFF5CE6FF),
        cloudColor = Color(0xFFCDEEFF),
        ridgeFar = Color(0xFF183852),
        ridgeNear = Color(0xFF0A1B29),
        accentColor = Color(0xFF22D3EE),
        bossHp = 13500f,
        waveDurationSec = 72f,
        isClassic = true
    ),
    // --- 8 NEW VILLAIN BUG EPISODES (from uploaded PNGs) ---
    EpisodeData(
        index = 8,
        title = "Feria de Maracas",
        bossName = "Hermanos Maraca",
        bossSubtitle = "DÚO DEL RITMO LOCO",
        bossPowerName = "Ondas musicales saltarinas",
        minionName = "Maracas Bailarinas",
        minionTheme = MinionTheme.MARACA_DANCER,
        bossDrawableRes = R.drawable.boss_maraca_twins,
        biome = BiomeTheme.CARNIVAL_SUNSET,
        pattern = BossPattern.MARACA_WAVE,
        skyTop = Color(0xFF3E1E5C),
        skyMid = Color(0xFFC94B4B),
        skyHorizon = Color(0xFFFFB74D),
        cloudColor = Color(0xFFFFE6B8),
        ridgeFar = Color(0xFF6B2D5C),
        ridgeNear = Color(0xFF3B1A3B),
        accentColor = Color(0xFFFFB74D),
        bossHp = 9000f,
        waveDurationSec = 65f
    ),
    EpisodeData(
        index = 9,
        title = "Cañón de Pólvora",
        bossName = "El Gusano Cañón",
        bossSubtitle = "ARTILLERO PIRATA",
        bossPowerName = "Morteros con mecha encendida",
        minionName = "Gusanitos Artilleros",
        minionTheme = MinionTheme.CANNON_WORM,
        bossDrawableRes = R.drawable.boss_worm_cannon,
        biome = BiomeTheme.GOLDEN_CANYON,
        pattern = BossPattern.MORTAR_BOMBS,
        skyTop = Color(0xFF2B6F8C),
        skyMid = Color(0xFF72B5A4),
        skyHorizon = Color(0xFFF6D58E),
        cloudColor = Color(0xFFFFF4DC),
        ridgeFar = Color(0xFFAD5D3B),
        ridgeNear = Color(0xFF6B3220),
        accentColor = Color(0xFFFF8A33),
        bossHp = 9600f,
        waveDurationSec = 66f
    ),
    EpisodeData(
        index = 10,
        title = "Pantano Zumbador",
        bossName = "El Mosquito",
        bossSubtitle = "INYECTADOR SOMBRÍO",
        bossPowerName = "Dardos aguja teledirigidos",
        minionName = "Mosquitas Zumbadoras",
        minionTheme = MinionTheme.MINI_MOSQUITO,
        bossDrawableRes = R.drawable.boss_mosquito,
        biome = BiomeTheme.TWILIGHT_BAYOU,
        pattern = BossPattern.SYRINGE_DARTS,
        skyTop = Color(0xFF102A3A),
        skyMid = Color(0xFF235D63),
        skyHorizon = Color(0xFF91C79D),
        cloudColor = Color(0xFFD5EBD3),
        ridgeFar = Color(0xFF1E443B),
        ridgeNear = Color(0xFF0E2620),
        accentColor = Color(0xFF6EF2B6),
        bossHp = 10200f,
        waveDurationSec = 67f
    ),
    EpisodeData(
        index = 11,
        title = "Colmena de Oro",
        bossName = "El Avispón",
        bossSubtitle = "FURIA DEL PANAL",
        bossPowerName = "Abanico de aguijones y humo",
        minionName = "Avispas Soldado",
        minionTheme = MinionTheme.HORNET_SOLDIER,
        bossDrawableRes = R.drawable.boss_hornet,
        biome = BiomeTheme.HONEY_CITADEL,
        pattern = BossPattern.STINGER_FAN,
        skyTop = Color(0xFF5D2E0A),
        skyMid = Color(0xFFD98218),
        skyHorizon = Color(0xFFFFE57F),
        cloudColor = Color(0xFFFFF3C4),
        ridgeFar = Color(0xFF8C4A0C),
        ridgeNear = Color(0xFF472306),
        accentColor = Color(0xFFFFD84D),
        bossHp = 10800f,
        waveDurationSec = 68f
    ),
    EpisodeData(
        index = 12,
        title = "Arena de Chatarra",
        bossName = "Escarabajo Titán",
        bossSubtitle = "GUARDIÁN BLINDADO",
        bossPowerName = "Llantas con púas que rebotan",
        minionName = "Escarabajos Blindados",
        minionTheme = MinionTheme.ARMORED_BEETLE,
        bossDrawableRes = R.drawable.boss_beetle,
        biome = BiomeTheme.STORM_JUNKYARD,
        pattern = BossPattern.SPINNING_TIRES,
        skyTop = Color(0xFF1E2633),
        skyMid = Color(0xFF3E4C63),
        skyHorizon = Color(0xFFA0B3C6),
        cloudColor = Color(0xFFCFDCE8),
        ridgeFar = Color(0xFF283344),
        ridgeNear = Color(0xFF141A24),
        accentColor = Color(0xFF6CE5FF),
        bossHp = 11500f,
        waveDurationSec = 70f
    ),
    EpisodeData(
        index = 13,
        title = "Callejón Calavera",
        bossName = "La Cucaracha Punk",
        bossSubtitle = "HOJA OXIDADA",
        bossPowerName = "Cuchillas giratorias con clavos",
        minionName = "Cucarachas Punk",
        minionTheme = MinionTheme.NINJA_ROACH,
        bossDrawableRes = R.drawable.boss_cockroach,
        biome = BiomeTheme.CRIMSON_ALLEY,
        pattern = BossPattern.RUSTY_BLADES,
        skyTop = Color(0xFF2B0E1D),
        skyMid = Color(0xFF7B1F3A),
        skyHorizon = Color(0xFFFF7A59),
        cloudColor = Color(0xFFFFD0BD),
        ridgeFar = Color(0xFF441226),
        ridgeNear = Color(0xFF1F0710),
        accentColor = Color(0xFFFF4F79),
        bossHp = 12200f,
        waveDurationSec = 70f
    ),
    EpisodeData(
        index = 14,
        title = "Cueva de Barro",
        bossName = "Lombriz Resortera",
        bossSubtitle = "BANDIDA DEL SUBSUELO",
        bossPowerName = "Bolitas de lodo pegajoso",
        minionName = "Oruguitas Resorte",
        minionTheme = MinionTheme.SPRING_WORM,
        bossDrawableRes = R.drawable.boss_worm_slingshot,
        biome = BiomeTheme.VIOLET_CAVERN,
        pattern = BossPattern.MUD_SLINGSHOT,
        skyTop = Color(0xFF1F1638),
        skyMid = Color(0xFF4B306E),
        skyHorizon = Color(0xFFC492D4),
        cloudColor = Color(0xFFECD6F5),
        ridgeFar = Color(0xFF331F4F),
        ridgeNear = Color(0xFF1B102B),
        accentColor = Color(0xFFDA8BFF),
        bossHp = 13000f,
        waveDurationSec = 71f
    ),
    EpisodeData(
        index = 15,
        title = "Laboratorio Tóxico",
        bossName = "La Mosca Tóxica",
        bossSubtitle = "REINA DEL ÁCIDO",
        bossPowerName = "Rociador verde y burbujas",
        minionName = "Moscas Ácidas",
        minionTheme = MinionTheme.TOXIC_FLY,
        bossDrawableRes = R.drawable.boss_toxic_fly,
        biome = BiomeTheme.TOXIC_LAB,
        pattern = BossPattern.ACID_SPRAY,
        skyTop = Color(0xFF0A241E),
        skyMid = Color(0xFF165B43),
        skyHorizon = Color(0xFF8EF57B),
        cloudColor = Color(0xFFD5FFCC),
        ridgeFar = Color(0xFF10382B),
        ridgeNear = Color(0xFF061B15),
        accentColor = Color(0xFF7BFF4F),
        bossHp = 14000f,
        waveDurationSec = 72f
    )
)

const val WORLD_W = 1280f
const val WORLD_H = 720f

data class PlayerEntity(
    var x: Float = 200f,
    var y: Float = WORLD_H * 0.5f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var lives: Int = 3,
    var maxLives: Int = 5,
    var invulnTimer: Float = 0f,
    var flashTimer: Float = 0f,
    var fireCooldown: Float = 0f,
    var weapon: WeaponType = WeaponType.NORMAL,
    var weaponTimer: Float = 0f,
    var superCharge: Float = 35f,
    var superActiveTimer: Float = 0f,
    var dashTimer: Float = 0f,
    var dashCooldown: Float = 0f,
    var muzzleFlashTimer: Float = 0f,
    var squashX: Float = 1f,
    var squashY: Float = 1f,
    var recoilX: Float = 0f,
    val afterimages: MutableList<AfterimageGhost> = mutableListOf()
)

data class AfterimageGhost(
    var x: Float,
    var y: Float,
    var tilt: Float,
    var alpha: Float
)

data class PlayerBullet(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var damage: Float,
    var type: WeaponType,
    var isSuper: Boolean = false,
    var pierce: Int = 1,
    var age: Float = 0f,
    var maxAge: Float = 3.2f,
    val trail: MutableList<Pair<Float, Float>> = mutableListOf()
)

enum class EnemyKind {
    SCOUT_BUG,
    BOMB_BEETLE,
    DIVE_WASP,
    ZIGZAG_FLY
}

data class MinionEnemy(
    var x: Float,
    var y: Float,
    var baseY: Float,
    var vx: Float,
    var vy: Float,
    var hp: Float,
    var maxHp: Float,
    var radius: Float,
    var kind: EnemyKind,
    var theme: MinionTheme = MinionTheme.DRAGON_WHELP,
    var isElite: Boolean = false,
    var phase: Float,
    var flashTimer: Float = 0f,
    var fireTimer: Float = 1.6f,
    var animTime: Float = 0f,
    var attackSwing: Float = 0f
)

enum class EnemyBulletKind {
    NOTE,
    BOMB,
    NEEDLE,
    STINGER,
    TIRE,
    BLADE,
    MUD,
    ACID
}

data class EnemyBullet(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var kind: EnemyBulletKind,
    var gravity: Float = 0f,
    var bounceGround: Boolean = false,
    var rotation: Float = 0f,
    var spinSpeed: Float = 0f,
    var age: Float = 0f,
    var color: Color = Color(0xFFFF4655),
    val trail: MutableList<Pair<Float, Float>> = mutableListOf()
)

data class BossEntity(
    var active: Boolean = false,
    var x: Float = WORLD_W + 260f,
    var y: Float = WORLD_H * 0.5f,
    var targetX: Float = WORLD_W * 0.77f,
    var hp: Float = 400f,
    var maxHp: Float = 400f,
    var phase: Int = 1,
    var animTime: Float = 0f,
    var attackTimer: Float = 1.5f,
    var windupTimer: Float = 0f,
    var attackPunchTimer: Float = 0f,
    var muzzleFlashTimer: Float = 0f,
    var lastShotX: Float = WORLD_W * 0.7f,
    var lastShotY: Float = WORLD_H * 0.5f,
    var lastShotColor: Color = Color(0xFFFFD84D),
    var pendingAttack: Boolean = false,
    var flashTimer: Float = 0f,
    var defeatedTimer: Float = 0f,
    var isDefeated: Boolean = false,
    var radius: Float = 112f,
    var squashX: Float = 1f,
    var squashY: Float = 1f,
    var burstCounter: Int = 0
)

enum class PickupKind {
    WEAPON_ORANGE,
    WEAPON_BABY,
    WEAPON_BLACK,
    WEAPON_BLUE,
    HEALTH
}

data class PickupCrate(
    var x: Float,
    var y: Float,
    var baseY: Float,
    var kind: PickupKind,
    var phase: Float = 0f,
    var age: Float = 0f
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var color: Color,
    var life: Float,
    var maxLife: Float,
    var isStar: Boolean = false,
    var isSmoke: Boolean = false,
    var rotation: Float = 0f,
    var spin: Float = 0f
)

data class Shockwave(
    var x: Float,
    var y: Float,
    var radius: Float,
    var maxRadius: Float,
    var color: Color,
    var life: Float,
    var maxLife: Float
)

data class ComicPop(
    var x: Float,
    var y: Float,
    var text: String,
    var color: Color,
    var life: Float,
    var maxLife: Float,
    var scale: Float = 1f,
    var tilt: Float = 0f
)

data class HudSnapshot(
    val score: Int = 0,
    val bestScore: Int = 0,
    val kills: Int = 0,
    val combo: Int = 1,
    val lives: Int = 3,
    val maxLives: Int = 5,
    val superCharge: Int = 35,
    val superActive: Boolean = false,
    val weapon: WeaponType = WeaponType.NORMAL,
    val weaponSecondsLeft: Int = 0,
    val dashReady: Boolean = true,
    val waveProgress: Float = 0f,
    val elapsedSec: Int = 0,
    val targetDurationSec: Int = LEVEL_DURATION_SEC.toInt(),
    val actNumber: Int = 1,
    val bossActive: Boolean = false,
    val bossName: String = "",
    val minionName: String = "",
    val bossHpFraction: Float = 1f,
    val bossPhase: Int = 1,
    val introBanner: String? = null,
    val phaseBanner: String? = null,
    val bossAlertBanner: Boolean = false,
    val knockedOutBanner: Boolean = false,
    val episodeIndex: Int = 0,
    val starRank: String = "A",
    val paused: Boolean = false
)
