package com.example.core.model

import kotlin.math.abs

enum class ViralEffectTab(
    val label: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
) {
    TRENDING("Trending", 0xFF00E5FF, 0xFF8B5CF6),
    NIGHTCLUB("Nightclub", 0xFFFF2E93, 0xFF5B21B6),
    LENS("Lens", 0xFF38BDF8, 0xFF0F172A),
    RETRO("Retro", 0xFFF59E0B, 0xFF78350F),
    GLITCH("Glitch", 0xFF22D3EE, 0xFFEF4444),
    LIGHT("Light", 0xFFFDE047, 0xFFF97316),
    ANIME_AMV("Anime / AMV", 0xFFA855F7, 0xFFEC4899),
    DISTORTION("Distortion", 0xFF14B8A6, 0xFF3B82F6),
    BODY_BEAT("Body & Beat", 0xFF06B6D4, 0xFFEC4899),
    TEXTURE("Texture & Blur", 0xFF94A3B8, 0xFF334155),
    MOOD_COLOUR("Color & Mood", 0xFFFB7185, 0xFF6366F1),
    OPENING_CLOSING("Open & Close", 0xFFE2E8F0, 0xFF1E293B),
}

data class ViralEffectPreset(
    val id: String,
    val name: String,
    val tab: ViralEffectTab,
    val subTag: String,
    val badge: String? = null, // "HOT", "NEW", or null (100% free)
    val primaryType: EffectType,
    val primaryIntensity: Float,
    val paramA: Float,
    val paramB: Float,
    val secondaryType: EffectType? = null,
    val secondaryIntensity: Float = 0.45f,
    val tertiaryType: EffectType? = null,
    val tertiaryIntensity: Float = 0.35f,
    val accentColorHex: Long = tab.primaryColorHex,
    val secondaryColorHex: Long = tab.secondaryColorHex,
) {
    val searchKey: String = "${name.lowercase()} ${tab.label.lowercase()} ${subTag.lowercase()} ${primaryType.displayName.lowercase()}"

    fun toEffectNodes(): List<EffectNode> = buildList {
        add(
            EffectNode(
                type = primaryType,
                intensity = primaryIntensity.coerceIn(0.05f, 1f),
                paramA = paramA.coerceIn(0f, 1f),
                paramB = paramB.coerceIn(0f, 1f),
            )
        )
        secondaryType?.let { sec ->
            if (sec != primaryType) {
                add(
                    EffectNode(
                        type = sec,
                        intensity = secondaryIntensity.coerceIn(0.05f, 1f),
                        paramA = ((paramA + 0.15f) % 1f).coerceIn(0.1f, 0.9f),
                        paramB = ((paramB + 0.22f) % 1f).coerceIn(0.1f, 0.9f),
                    )
                )
            }
        }
        tertiaryType?.let { ter ->
            if (ter != primaryType && ter != secondaryType) {
                add(
                    EffectNode(
                        type = ter,
                        intensity = tertiaryIntensity.coerceIn(0.05f, 1f),
                        paramA = 0.5f,
                        paramB = 0.5f,
                    )
                )
            }
        }
    }
}

private data class TabArchetype(
    val coreName: String,
    val subTag: String,
    val primaryType: EffectType,
    val secondaryType: EffectType?,
    val tertiaryType: EffectType? = null,
)

/**
 * High-speed, zero-jank CapCut-style viral effects catalog with 1,000+ distinct multi-shader presets
 * backed by Kairo's 50 real-time OpenGL ES shaders.
 */
object KairoViralEffectsCatalog {

    val allEffects: List<ViralEffectPreset> by lazy { buildCatalog() }

    private val effectsById: Map<String, ViralEffectPreset> by lazy {
        allEffects.associateBy { it.id }
    }

    private val effectsByTab: Map<ViralEffectTab, List<ViralEffectPreset>> by lazy {
        allEffects.groupBy { it.tab }
    }

    val totalCount: Int
        get() = allEffects.size

    fun forTab(tab: ViralEffectTab?): List<ViralEffectPreset> =
        if (tab == null) allEffects else effectsByTab[tab].orEmpty()

    fun findById(id: String): ViralEffectPreset? = effectsById[id]

    fun search(
        query: String,
        tab: ViralEffectTab?,
        favoritesOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
    ): List<ViralEffectPreset> {
        val pool = forTab(tab)
        val trimmed = query.trim().lowercase()
        return pool.filter { fx ->
            (!favoritesOnly || fx.id in favoriteIds) &&
                (trimmed.isEmpty() || fx.searchKey.contains(trimmed))
        }
    }

    private fun buildCatalog(): List<ViralEffectPreset> {
        val result = ArrayList<ViralEffectPreset>(1120)
        val usedNames = HashSet<String>(1200)

        fun addUnique(preset: ViralEffectPreset) {
            if (usedNames.add(preset.name.lowercase())) {
                result.add(preset)
            }
        }

        // 1. Handcrafted Viral Flagships (CapCut & R34 Phonk / AMV hits)
        val flagships = listOf(
            ViralEffectPreset(
                id = "fx_diamond_zoom",
                name = "Diamond Zoom",
                tab = ViralEffectTab.TRENDING,
                subTag = "Viral Hit",
                badge = "HOT",
                primaryType = EffectType.ZOOM_BLUR,
                primaryIntensity = 0.68f,
                paramA = 0.58f,
                paramB = 0.72f,
                secondaryType = EffectType.GLOW,
                secondaryIntensity = 0.44f,
                tertiaryType = EffectType.SHARPEN,
                tertiaryIntensity = 0.42f,
            ),
            ViralEffectPreset(
                id = "fx_r34_phonk_zoom",
                name = "R34 Radial Surge",
                tab = ViralEffectTab.TRENDING,
                subTag = "Car Edit",
                badge = "HOT",
                primaryType = EffectType.ZOOM_BLUR,
                primaryIntensity = 0.64f,
                paramA = 0.52f,
                paramB = 0.76f,
                secondaryType = EffectType.CHROMATIC_ABERRATION,
                secondaryIntensity = 0.56f,
                tertiaryType = EffectType.VIGNETTE,
                tertiaryIntensity = 0.48f,
            ),
            ViralEffectPreset(
                id = "fx_halo_blur_open",
                name = "Halo Blur",
                tab = ViralEffectTab.OPENING_CLOSING,
                subTag = "Intro",
                badge = "HOT",
                primaryType = EffectType.GAUSSIAN_BLUR,
                primaryIntensity = 0.58f,
                paramA = 0.64f,
                paramB = 0.42f,
                secondaryType = EffectType.HALATION,
                secondaryIntensity = 0.52f,
            ),
            ViralEffectPreset(
                id = "fx_shaking_lens",
                name = "Shaking Lens",
                tab = ViralEffectTab.TRENDING,
                subTag = "Beat Drop",
                badge = "HOT",
                primaryType = EffectType.ANIME_SHAKE,
                primaryIntensity = 0.66f,
                paramA = 0.72f,
                paramB = 0.65f,
                secondaryType = EffectType.MOTION_BLUR,
                secondaryIntensity = 0.48f,
            ),
            ViralEffectPreset(
                id = "fx_black_flash_drop",
                name = "Black Flash Drop",
                tab = ViralEffectTab.NIGHTCLUB,
                subTag = "Bass Drop",
                badge = "HOT",
                primaryType = EffectType.STROBE_PULSE,
                primaryIntensity = 0.78f,
                paramA = 0.74f,
                paramB = 0.62f,
                secondaryType = EffectType.VIGNETTE,
                secondaryIntensity = 0.65f,
                tertiaryType = EffectType.FLASH,
                tertiaryIntensity = 0.50f,
            ),
            ViralEffectPreset(
                id = "fx_chrom_edge_split",
                name = "Chromatic Split",
                tab = ViralEffectTab.GLITCH,
                subTag = "Phonk",
                badge = "HOT",
                primaryType = EffectType.CHROMATIC_ABERRATION,
                primaryIntensity = 0.66f,
                paramA = 0.70f,
                paramB = 0.58f,
                secondaryType = EffectType.RGB_SPLIT,
                secondaryIntensity = 0.45f,
            ),
            ViralEffectPreset(
                id = "fx_90s_camcorder",
                name = "1994 Camcorder",
                tab = ViralEffectTab.RETRO,
                subTag = "VHS",
                badge = "HOT",
                primaryType = EffectType.VHS_TAPE,
                primaryIntensity = 0.72f,
                paramA = 0.68f,
                paramB = 0.54f,
                secondaryType = EffectType.GRAIN,
                secondaryIntensity = 0.42f,
                tertiaryType = EffectType.SCANLINES,
                tertiaryIntensity = 0.32f,
            ),
            ViralEffectPreset(
                id = "fx_angel_bloom",
                name = "Angel Glow",
                tab = ViralEffectTab.LIGHT,
                subTag = "Dreamy",
                badge = "NEW",
                primaryType = EffectType.BLOOM,
                primaryIntensity = 0.68f,
                paramA = 0.62f,
                paramB = 0.70f,
                secondaryType = EffectType.DREAMY_SOFT,
                secondaryIntensity = 0.52f,
            ),
            ViralEffectPreset(
                id = "fx_manga_impact_cut",
                name = "Manga Impact",
                tab = ViralEffectTab.ANIME_AMV,
                subTag = "AMV Hit",
                badge = "HOT",
                primaryType = EffectType.IMPACT_FRAME,
                primaryIntensity = 0.82f,
                paramA = 0.68f,
                paramB = 0.74f,
                secondaryType = EffectType.SPEED_LINES,
                secondaryIntensity = 0.58f,
                tertiaryType = EffectType.MANGA_FLASH,
                tertiaryIntensity = 0.48f,
            ),
            ViralEffectPreset(
                id = "fx_35mm_halation",
                name = "35mm Halation",
                tab = ViralEffectTab.LENS,
                subTag = "Cinema",
                badge = "NEW",
                primaryType = EffectType.HALATION,
                primaryIntensity = 0.64f,
                paramA = 0.58f,
                paramB = 0.66f,
                secondaryType = EffectType.GRAIN,
                secondaryIntensity = 0.34f,
            ),
            ViralEffectPreset(
                id = "fx_fisheye_16mm",
                name = "Fisheye 16mm",
                tab = ViralEffectTab.DISTORTION,
                subTag = "Skate / Car",
                badge = "HOT",
                primaryType = EffectType.FISHEYE_WIDE,
                primaryIntensity = 0.68f,
                paramA = 0.65f,
                paramB = 0.48f,
                secondaryType = EffectType.CHROMATIC_ABERRATION,
                secondaryIntensity = 0.36f,
            ),
            ViralEffectPreset(
                id = "fx_velocity_snap_pulse",
                name = "Velocity Pulse",
                tab = ViralEffectTab.BODY_BEAT,
                subTag = "Beat Sync",
                badge = "HOT",
                primaryType = EffectType.ZOOM_BLUR,
                primaryIntensity = 0.56f,
                paramA = 0.62f,
                paramB = 0.68f,
                secondaryType = EffectType.FLASH,
                secondaryIntensity = 0.64f,
                tertiaryType = EffectType.ANIME_SHAKE,
                tertiaryIntensity = 0.46f,
            ),
            ViralEffectPreset(
                id = "fx_midnight_phonk_grade",
                name = "Midnight Phonk",
                tab = ViralEffectTab.MOOD_COLOUR,
                subTag = "Color Grade",
                badge = "HOT",
                primaryType = EffectType.VIGNETTE,
                primaryIntensity = 0.62f,
                paramA = 0.54f,
                paramB = 0.60f,
                secondaryType = EffectType.SHARPEN,
                secondaryIntensity = 0.54f,
                tertiaryType = EffectType.CHROMATIC_ABERRATION,
                tertiaryIntensity = 0.38f,
            ),
            ViralEffectPreset(
                id = "fx_frosted_mist",
                name = "Frosted Mist",
                tab = ViralEffectTab.TEXTURE,
                subTag = "Soft",
                badge = "NEW",
                primaryType = EffectType.DREAMY_SOFT,
                primaryIntensity = 0.64f,
                paramA = 0.60f,
                paramB = 0.55f,
                secondaryType = EffectType.GAUSSIAN_BLUR,
                secondaryIntensity = 0.36f,
            ),
        )
        flagships.forEach(::addUnique)

        // 2. Structured Domain Matrix across all 12 CapCut tabs (~90 per tab -> 1,080+ total unique presets)
        val tabModifiers: Map<ViralEffectTab, List<String>> = mapOf(
            ViralEffectTab.TRENDING to listOf("Hyper", "R34", "Tokyo", "Midnight", "Ultra", "Viral", "Apex", "Drift", "Nitro", "Shadow", "Chrome", "Obsidian", "Turbo", "Electric", "Phantom"),
            ViralEffectTab.NIGHTCLUB to listOf("Club", "Laser", "Bass", "Neon", "Rave", "UV", "Disco", "Midnight", "Strobe", "Sub", "Afterhours", "Redline", "VIP", "Pulse", "Techno"),
            ViralEffectTab.LENS to listOf("35mm", "Anamorphic", "Cine", "Leica", "Helios", "ProMist", "Studio", "Prime", "Cinema", "70mm", "Optic", "Macro", "Tele", "Panavision", "Crisp"),
            ViralEffectTab.RETRO to listOf("1984", "1998", "Analog", "Super8", "Betamax", "Polaroid", "Kodak", "Tape", "Arcade", "LoFi", "Vintage", "Dusty", "Hi8", "Retro", "Sepia"),
            ViralEffectTab.GLITCH to listOf("Cyber", "Data", "Signal", "Matrix", "Corrupt", "Byte", "Static", "Holo", "Quantum", "System", "Proxy", "Error", "Pixel", "Overclock", "Binary"),
            ViralEffectTab.LIGHT to listOf("Solar", "Golden", "Prism", "Aura", "Halo", "Starlight", "Sunbeam", "Amber", "Celestial", "Radiant", "Aurora", "Mirage", "Dawn", "Lumen", "Spark"),
            ViralEffectTab.ANIME_AMV to listOf("Manga", "Shonen", "Sakuga", "Katana", "Kuro", "Shinobi", "Akira", "Overdrive", "Titan", "Zenith", "Phantom", "Kage", "Ryu", "Crimson", "Sora"),
            ViralEffectTab.DISTORTION to listOf("Liquid", "Vortex", "Warp", "Mirror", "Prism", "Heat", "Shock", "Kinetic", "Gravity", "Barrel", "Fluid", "Flex", "Spiral", "Twisted", "Surge"),
            ViralEffectTab.BODY_BEAT to listOf("Beat", "Drop", "Kick", "Snare", "Tempo", "Sync", "Bounce", "Velocity", "Snap", "Flow", "Hype", "Rush", "Flash", "Heavy", "Swoosh"),
            ViralEffectTab.TEXTURE to listOf("Velvet", "Silk", "Matte", "Raw", "Emulsion", "Grain", "Frost", "Haze", "Soft", "Sharp", "Fine", "Rough", "Cloud", "Mist", "Canvas"),
            ViralEffectTab.MOOD_COLOUR to listOf("Vapor", "Noir", "Acid", "Teal", "Arctic", "Cobalt", "Velvet", "Cyber", "Emerald", "Sunset", "Monochrome", "Infrared", "Neon", "Twilight", "Dusk"),
            ViralEffectTab.OPENING_CLOSING to listOf("Intro", "Outro", "Reveal", "Curtain", "Shutter", "Wake", "Fade", "Iris", "Cinema", "Dream", "Flash", "Soft", "Horizon", "Blackout", "Portal"),
        )

        val tabArchetypes: Map<ViralEffectTab, List<TabArchetype>> = mapOf(
            ViralEffectTab.TRENDING to listOf(
                TabArchetype("Velocity Zoom", "Car Edit", EffectType.ZOOM_BLUR, EffectType.CHROMATIC_ABERRATION, EffectType.SHARPEN),
                TabArchetype("Phonk Flash", "Phonk", EffectType.FLASH, EffectType.VIGNETTE, EffectType.ANIME_SHAKE),
                TabArchetype("RGB Whip", "Beat Cut", EffectType.RGB_SPLIT, EffectType.MOTION_BLUR),
                TabArchetype("Radial Spin", "Speed", EffectType.RADIAL_BLUR, EffectType.GLOW),
                TabArchetype("Ghost Aura", "Layer", EffectType.DREAMY_SOFT, EffectType.CHROMATIC_ABERRATION),
                TabArchetype("Drop Impact", "Drop", EffectType.IMPACT_FRAME, EffectType.ZOOM_BLUR),
            ),
            ViralEffectTab.NIGHTCLUB to listOf(
                TabArchetype("Strobe Pulse", "Club", EffectType.STROBE_PULSE, EffectType.BLOOM),
                TabArchetype("Laser Streak", "Laser", EffectType.ANAMORPHIC_STREAK, EffectType.GLOW),
                TabArchetype("Bass Shake", "Bass", EffectType.ANIME_SHAKE, EffectType.FLASH),
                TabArchetype("UV Edge", "Neon", EffectType.EDGE_DETECT, EffectType.VAPORWAVE),
                TabArchetype("Kaleido Beam", "Party", EffectType.PRISM_KALEIDO, EffectType.LIGHT_LEAK),
                TabArchetype("Redline Split", "Beat", EffectType.RGB_SPLIT, EffectType.STROBE_PULSE),
            ),
            ViralEffectTab.LENS to listOf(
                TabArchetype("Halation", "Film", EffectType.HALATION, EffectType.GRAIN),
                TabArchetype("Streak Flare", "Optic", EffectType.ANAMORPHIC_STREAK, EffectType.LENS_FLARE),
                TabArchetype("Dream Soft", "Portrait", EffectType.DREAMY_SOFT, EffectType.BLOOM),
                TabArchetype("Tilt Mini", "Depth", EffectType.TILT_SHIFT, EffectType.SHARPEN),
                TabArchetype("Barrel Optic", "Wide", EffectType.LENS_DISTORTION, EffectType.VIGNETTE),
                TabArchetype("Radial Focus", "Focus", EffectType.RADIAL_BLUR, EffectType.VIGNETTE),
            ),
            ViralEffectTab.RETRO to listOf(
                TabArchetype("VHS Tracking", "VHS", EffectType.VHS_TAPE, EffectType.SCANLINES),
                TabArchetype("Old Cinema", "Film", EffectType.OLD_CINEMA, EffectType.GRAIN),
                TabArchetype("CRT Monitor", "Retro", EffectType.SCANLINES, EffectType.CHROMATIC_ABERRATION),
                TabArchetype("Tape Fade", "Analog", EffectType.DREAMY_SOFT, EffectType.LIGHT_LEAK, EffectType.GRAIN),
                TabArchetype("90s OVA", "Anime", EffectType.HALATION, EffectType.VHS_TAPE),
                TabArchetype("Warm Print", "Print", EffectType.SUNSET_WARM, EffectType.GRAIN),
            ),
            ViralEffectTab.GLITCH to listOf(
                TabArchetype("RGB Tear", "Glitch", EffectType.RGB_SPLIT, EffectType.GLITCH),
                TabArchetype("Pixel Sort", "Mosh", EffectType.PIXEL_SORT, EffectType.CHROMATIC_ABERRATION),
                TabArchetype("HUD Grid", "Sci-Fi", EffectType.CYBER_GRID, EffectType.EDGE_DETECT),
                TabArchetype("Signal Loss", "TV", EffectType.GLITCH, EffectType.SCANLINES),
                TabArchetype("Mosaic Crush", "Digital", EffectType.PIXELATE_MOSAIC, EffectType.RGB_SPLIT),
                TabArchetype("Chromatic Jitter", "Shift", EffectType.CHROMATIC_ABERRATION, EffectType.ANIME_SHAKE),
            ),
            ViralEffectTab.LIGHT to listOf(
                TabArchetype("Light Leak", "Leak", EffectType.LIGHT_LEAK, EffectType.BLOOM),
                TabArchetype("Lens Flare", "Flare", EffectType.LENS_FLARE, EffectType.GOLD_GLINT),
                TabArchetype("Bloom Halo", "Glow", EffectType.BLOOM, EffectType.GLOW),
                TabArchetype("Gold Spark", "Sparkle", EffectType.GOLD_GLINT, EffectType.PARTICLES),
                TabArchetype("Sunset Wash", "Golden", EffectType.SUNSET_WARM, EffectType.HALATION),
                TabArchetype("Energy Dust", "Particles", EffectType.PARTICLES, EffectType.GLOW),
            ),
            ViralEffectTab.ANIME_AMV to listOf(
                TabArchetype("Manga Flash", "AMV", EffectType.MANGA_FLASH, EffectType.IMPACT_FRAME),
                TabArchetype("Speed Lines", "Action", EffectType.SPEED_LINES, EffectType.ZOOM_BLUR),
                TabArchetype("Echo Ghost", "Trail", EffectType.ECHO_TRAIL, EffectType.GLOW),
                TabArchetype("Halftone Ink", "Manga", EffectType.HALFTONE_MANGA, EffectType.CROSS_HATCH),
                TabArchetype("Neon Outline", "Anime", EffectType.EDGE_DETECT, EffectType.ANIME_SHAKE),
                TabArchetype("Impact Shake", "Hit", EffectType.IMPACT_FRAME, EffectType.ANIME_SHAKE, EffectType.FLASH),
            ),
            ViralEffectTab.DISTORTION to listOf(
                TabArchetype("Water Ripple", "Wave", EffectType.WAVE_RIPPLE, EffectType.MOTION_BLUR),
                TabArchetype("Fisheye Bulge", "Wide", EffectType.FISHEYE_WIDE, EffectType.LENS_DISTORTION),
                TabArchetype("Kaleido Prism", "Mirror", EffectType.PRISM_KALEIDO, EffectType.CHROMATIC_ABERRATION),
                TabArchetype("Whip Warp", "Warp", EffectType.DIRECTIONAL_BLUR, EffectType.LENS_DISTORTION),
                TabArchetype("Radial Pull", "Vortex", EffectType.RADIAL_BLUR, EffectType.WAVE_RIPPLE),
                TabArchetype("Zoom Twist", "Snap", EffectType.ZOOM_BLUR, EffectType.FISHEYE_WIDE),
            ),
            ViralEffectTab.BODY_BEAT to listOf(
                TabArchetype("Beat Flash", "Drop", EffectType.FLASH, EffectType.ZOOM_BLUR),
                TabArchetype("Shake Pump", "Kick", EffectType.ANIME_SHAKE, EffectType.RGB_SPLIT),
                TabArchetype("Aura Glow", "Outline", EffectType.EDGE_DETECT, EffectType.BLOOM),
                TabArchetype("Echo Clone", "Ghost", EffectType.ECHO_TRAIL, EffectType.DREAMY_SOFT),
                TabArchetype("Particle Surge", "Energy", EffectType.PARTICLES, EffectType.FLASH),
                TabArchetype("Strobe Hit", "Tempo", EffectType.STROBE_PULSE, EffectType.ANIME_SHAKE),
            ),
            ViralEffectTab.TEXTURE to listOf(
                TabArchetype("Gaussian Mist", "Blur", EffectType.GAUSSIAN_BLUR, EffectType.DREAMY_SOFT),
                TabArchetype("Motion Streak", "Speed", EffectType.MOTION_BLUR, EffectType.DIRECTIONAL_BLUR),
                TabArchetype("Film Grain", "Texture", EffectType.GRAIN, EffectType.SHARPEN),
                TabArchetype("Pixel Censor", "Block", EffectType.PIXELATE_MOSAIC, EffectType.VIGNETTE),
                TabArchetype("Edge Crisp", "Detail", EffectType.SHARPEN, EffectType.VIGNETTE),
                TabArchetype("Manga Hatch", "Sketch", EffectType.CROSS_HATCH, EffectType.GRAIN),
            ),
            ViralEffectTab.MOOD_COLOUR to listOf(
                TabArchetype("Vaporwave", "Neon", EffectType.VAPORWAVE, EffectType.GLOW),
                TabArchetype("Duotone Split", "Palette", EffectType.DUOTONE, EffectType.VIGNETTE),
                TabArchetype("Thermal Heat", "Infrared", EffectType.THERMAL, EffectType.EDGE_DETECT),
                TabArchetype("Film Negative", "Invert", EffectType.NEGATIVE, EffectType.CHROMATIC_ABERRATION),
                TabArchetype("Cel Posterize", "Pop", EffectType.POSTERIZE, EffectType.SHARPEN),
                TabArchetype("Solarize", "Acid", EffectType.SOLARIZE, EffectType.DUOTONE),
            ),
            ViralEffectTab.OPENING_CLOSING to listOf(
                TabArchetype("Mist Blur", "Open", EffectType.GAUSSIAN_BLUR, EffectType.BLOOM),
                TabArchetype("Iris Vignette", "Close", EffectType.VIGNETTE, EffectType.DREAMY_SOFT),
                TabArchetype("Flash Reveal", "Intro", EffectType.FLASH, EffectType.ZOOM_BLUR),
                TabArchetype("Curtain Wipe", "Outro", EffectType.DIRECTIONAL_BLUR, EffectType.VIGNETTE),
                TabArchetype("TV Power", "Close", EffectType.SCANLINES, EffectType.GLITCH, EffectType.FLASH),
                TabArchetype("Soft Glow", "Title", EffectType.HALATION, EffectType.GAUSSIAN_BLUR),
            ),
        )

        val variants = listOf("Soft", "Pro", "Max", "X", "Drop")

        // Ensure 15 modifiers * 6 archetypes * 1 variant = 90 + extra variants = ~100 per tab -> 1,080+ unique presets
        ViralEffectTab.entries.forEach { tab ->
            val mods = tabModifiers[tab].orEmpty()
            val cores = tabArchetypes[tab].orEmpty()
            var tabIndex = 0
            mods.forEachIndexed { modIdx, mod ->
                cores.forEachIndexed { coreIdx, core ->
                    val variant = variants[(modIdx + coreIdx) % variants.size]
                    val includeVariant = (modIdx + coreIdx) % 3 == 0
                    val name = if (includeVariant) "$mod ${core.coreName} $variant" else "$mod ${core.coreName}"
                    val seed = abs((tab.ordinal + 1) * 131 + modIdx * 37 + coreIdx * 17)
                    val primaryInt = (0.38f + ((seed % 55) / 100f)).coerceIn(0.35f, 0.94f)
                    val paramA = (0.20f + (((seed * 3) % 72) / 100f)).coerceIn(0.15f, 0.92f)
                    val paramB = (0.22f + (((seed * 7) % 68) / 100f)).coerceIn(0.18f, 0.90f)
                    val secInt = (0.28f + (((seed * 5) % 45) / 100f)).coerceIn(0.25f, 0.78f)
                    val terInt = (0.24f + (((seed * 11) % 38) / 100f)).coerceIn(0.22f, 0.65f)
                    val badge = when {
                        tabIndex < 4 && modIdx < 2 -> "HOT"
                        tabIndex % 11 == 0 -> "NEW"
                        else -> null
                    }
                    val slug = "${tab.name.lowercase()}_${mod.lowercase()}_${core.coreName.lowercase().replace(" ", "_")}_${tabIndex}"
                    addUnique(
                        ViralEffectPreset(
                            id = slug,
                            name = name,
                            tab = tab,
                            subTag = core.subTag,
                            badge = badge,
                            primaryType = core.primaryType,
                            primaryIntensity = primaryInt,
                            paramA = paramA,
                            paramB = paramB,
                            secondaryType = core.secondaryType,
                            secondaryIntensity = secInt,
                            tertiaryType = core.tertiaryType,
                            tertiaryIntensity = terInt,
                        )
                    )
                    tabIndex++
                }
            }
        }

        // Extra secondary pass to guarantee strictly > 1,000 even after deduplication (targeting ~1,120)
        val extraSuffixes = listOf("II", "Ultra", "Pulse", "Edge")
        ViralEffectTab.entries.forEach { tab ->
            if (result.size >= 1120) return@forEach
            val mods = tabModifiers[tab].orEmpty()
            val cores = tabArchetypes[tab].orEmpty()
            mods.take(5).forEachIndexed { modIdx, mod ->
                cores.take(4).forEachIndexed { coreIdx, core ->
                    val suffix = extraSuffixes[(modIdx + coreIdx) % extraSuffixes.size]
                    val name = "$mod ${core.coreName} $suffix"
                    val seed = abs((tab.ordinal + 7) * 97 + modIdx * 29 + coreIdx * 13)
                    addUnique(
                        ViralEffectPreset(
                            id = "${tab.name.lowercase()}_x_${modIdx}_${coreIdx}",
                            name = name,
                            tab = tab,
                            subTag = core.subTag,
                            badge = if (modIdx == 0 && coreIdx == 0) "NEW" else null,
                            primaryType = core.primaryType,
                            primaryIntensity = (0.45f + (seed % 45) / 100f).coerceIn(0.4f, 0.9f),
                            paramA = (0.25f + ((seed * 3) % 60) / 100f).coerceIn(0.2f, 0.88f),
                            paramB = (0.25f + ((seed * 5) % 60) / 100f).coerceIn(0.2f, 0.88f),
                            secondaryType = core.secondaryType,
                            secondaryIntensity = 0.48f,
                            tertiaryType = core.tertiaryType,
                            tertiaryIntensity = 0.36f,
                        )
                    )
                }
            }
        }

        return result
    }
}
