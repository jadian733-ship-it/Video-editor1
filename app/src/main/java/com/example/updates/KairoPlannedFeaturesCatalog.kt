package com.example.updates

enum class PlannedFeatureCategory(
    val label: String,
    val accentHex: Long,
) {
    TIMELINE("Timeline & NLE", 0xFF3B82F6),
    AI_MAGIC("AI & Auto-Edit", 0xFFA855F7),
    VFX_3D("3D, Shaders & VFX", 0xFFFF2A6D),
    FEED_SOCIAL("TikTok Feed & Followers", 0xFF22C55E),
    AMV_VELOCITY("AMV & Velocity", 0xFF00E5FF),
    AUDIO_SFX("Audio & Stems", 0xFFEC4899),
    TEXT_TYPO("Text & Captions", 0xFFFFFFFF),
    COLOUR("Colour & Scopes", 0xFF34D399),
    PERFORMANCE("32/64-Bit Speed & Export", 0xFF60A5FA),
    CREATOR_FUN("Collabs, Plugins & Embeds", 0xFFC084FC),
}

enum class PlannedFeatureStage(val label: String) {
    NEXT_DROP("Next Drop"),
    IN_PROGRESS("Building Now"),
    QUEUED("Queued"),
    COMMUNITY_VOTE("Community Pick"),
}

data class PlannedFeatureItem(
    val id: String,
    val number: Int,
    val title: String,
    val description: String,
    val category: PlannedFeatureCategory,
    val stage: PlannedFeatureStage,
    val baseHypeVotes: Int,
)

object KairoPlannedFeaturesCatalog {

    private val corePlannedByCategory: Map<PlannedFeatureCategory, List<Pair<String, String>>> = mapOf(
        PlannedFeatureCategory.TIMELINE to listOf(
            "Magnetic Ripple Folder Groups" to "Group multi-track AMV stacks into collapsible colored compound clips.",
            "Dual-Timeline Compare Split" to "Scrub original source beside your edited cut in real time.",
            "3-Point & 4-Point Insert/Overwrite" to "Mark In/Out points in source viewer and drop directly into playhead.",
            "Beat-Snap Slip & Slide Tool" to "Slip clip in-points while locked onto nearby audio beat markers.",
            "Auto Gap Closer & Ripple Lock" to "Sweep silent timeline gaps across selected tracks in one tap.",
            "Nested Sub-Sequence Cache" to "Pre-cache heavy nested compositions as zero-drop intermediate frames.",
            "Smart Proxy Auto-Switch" to "Automatically switch 4K clips to 540p proxies on 32-bit/low-RAM phones.",
            "Multi-Clip Keyframe Copy/Paste" to "Transfer transform, opacity, and velocity graphs across 20+ clips.",
            "Razor Slice All Tracks (Shortcut)" to "Single-tap vertical slice with optional ease-out audio crossfade.",
            "Timeline Color Label Filter" to "Show or solo only pink, green, blue, or purple labeled clips.",
        ),
        PlannedFeatureCategory.AI_MAGIC to listOf(
            "AI Optical Flow 120fps Twixtor" to "Generate silky smooth slow-motion intermediate frames on-device.",
            "AI 1-Tap Viral Hook Re-Cutter" to "Reorder the first 3 seconds of your footage for higher watch retention.",
            "Puter Multi-Model Critique Coach" to "Ask Puter/Claude/GPT to score pacing and suggest transition hits.",
            "Auto Subject Lock Tracking" to "Keep drifting cars, faces, or anime characters dead-center all clip long.",
            "AI Smart Silence & Breath Remover" to "Trim dead air out of talking-head TikToks automatically.",
            "Prompt-to-Keyframes Motion Builder" to "Type 'whip zoom left then slam drop' to write exact Bezier curves.",
            "AI Scene Cut Detector" to "Auto-split long anime episodes or raw screen recordings into clean clips.",
            "Face Privacy Blur Auto-Track" to "Keep moving bystanders blurred across crowded street videos.",
            "AI Thumbnail Frame Picker" to "Rank the highest-contrast sharpest frames for your TikTok cover.",
            "Offline Prompt Cache & Templates" to "Save AI Auto-Director scripts so you can reuse them with zero internet.",
        ),
        PlannedFeatureCategory.VFX_3D to listOf(
            "True 3D Z-Space Camera Nulls" to "Orbit virtual cameras around layered 2D cards with depth-of-field.",
            "Reactive Saber / Neon Outline Glow" to "Draw glowing outlines around cutouts that pulse to kick drums.",
            "Directional Motion Tile Mirror" to "Seamless edge-mirrored motion tile for aggressive whip pans.",
            "Real-Time Liquid Chrome Shader" to "Reflective metallic displacement pass tuned for AMVs and intros.",
            "Volumetric God-Ray Light Leaks" to "Rotatable flare cones that bleed through bright highlights.",
            "CRT Trinitron Scanline & Phosphor" to "Authentic retro monitor curvature and RGB phosphor dot mask.",
            "Glass Prism Dispersion Wipe" to "Refractive diagonal glass slide transitions between beat cuts.",
            "3D Cloth & Flag Wave Warp" to "GPU vertex-wave banner animation for overlays and watermarks.",
            "Particle Ember & Sakura Emitter" to "Custom PNG/SVG particle bursts synced to snare & drop markers.",
            "Chromatic Shockwave Ripple" to "Expanding beat-triggered shockwave lens distortion ring.",
        ),
        PlannedFeatureCategory.FEED_SOCIAL to listOf(
            "Live TikTok Duet & Split-React" to "Record or stitch your reaction right beside any For You post.",
            "Creator Follower Notification Bell" to "Get notified when @creators you follow drop a new cut or remix.",
            "Verified Creator Showcase Badges" to "Earn custom colored badges by posting 5+ remixable edits.",
            "For You Sound Trend Charts" to "See which Artist Music tracks are blowing up across KAIRO edits today.",
            "Comment Video Replies" to "Reply directly to a follower comment with a brand-new 15s short.",
            "Follower-Only Collab Challenges" to "Launch weekend edit battles exclusive to your followers.",
            "Live Pinned Presets in Feed" to "Tap a comment pin to download the exact colour grade or shake.",
            "Custom Feed Algorithm Sliders" to "Tune how much Phonk, AMV, Gaming, or Tutorials appear on For You.",
            "Profile Highlight Playlists" to "Group your best short cuts into pinned collections on your page.",
            "Cross-Post Export Watermark Free" to "One-tap export formatted for TikTok, Reels & YouTube Shorts.",
        ),
        PlannedFeatureCategory.AMV_VELOCITY to listOf(
            "Spectral Sub-Bass & Snare Split" to "Separate red kick markers from cyan hi-hat pins on waveform.",
            "Graph Editor Custom Cubic Handles" to "Drag quadratic & cubic speed handles directly on the velocity curve.",
            "Auto Flash-Frame Strobing" to "Drop 1-frame white/inverted flashes cleanly on quarter-note beats.",
            "R34Drift One-Tap Pack" to "Preset bundle mixing zoom blur, camera tilt, and red tail-light glow.",
            "Multi-Track Beat Quantizer" to "Snap 50 sliced clips onto the nearest 1/8th-note beat grid at once.",
            "Reverse-Swoosh Lead-In Generator" to "Auto-create a reversed build-up tail before every beat drop.",
            "Manga Panel Split-Screen Maker" to "Dynamic diagonal comic panels that slide in on snare hits.",
            "Live Tap-BPM Tempo Pad" to "Tap the screen 4 times while listening to lock exact project BPM.",
            "Hitstop Impact Freeze-Frame" to "Auto-hold impact frames for 3 frames with micro camera tremor.",
            "Time-Remap Loop Seamless Stitch" to "Loop short 2-second drift clips infinitely with cross-blended frames.",
        ),
        PlannedFeatureCategory.AUDIO_SFX to listOf(
            "On-Device 4-Stem Vocal Separator" to "Mute vocals or extract pure drums/acapella inside the studio.",
            "Sidechain Auto-Ducking Compressor" to "Automatically dip background phonk when your voiceover speaks.",
            "Podcast & Mic Studio De-Reverb" to "Clean up bedroom phone recordings to crisp broadcast vocals.",
            "Pitch-Preserving Nightcore Slider" to "Speed up tracks 1.25x for AMVs or slow/reverb with crystal clarity.",
            "Sub-Harmonic 808 Enhancer" to "Boost deep bass weight safely without clipping mobile speakers.",
            "Real-Time Auto-Tune Key Locker" to "Playful melodic pitch correction for songs and voiceovers.",
            "Integrated SFX Pack Downloader" to "Browse free Anime, Car Exhaust, UI, and Whoosh sound packs.",
            "Stereo Haas Widener & Panning" to "Keyframe left/right headphone sweeps synced to car pass-bys.",
            "Vinyl Slow-Down End Effect" to "Natural platter spin-down stop at the end of any clip.",
            "True-Peak -14 LUFS Normalizer" to "Keep TikTok & Reels loudness consistent so platforms never crush audio.",
        ),
        PlannedFeatureCategory.TEXT_TYPO to listOf(
            "3D Extruded Chrome Text Layers" to "Cast shadows and beveled shine onto bold Syne & Outfit titles.",
            "Phonetic Word-Pop TikTok Captions" to "Highlight each spoken word with bouncy pink/green pop animations.",
            "Kinetic Typewriter + Terminal Cursor" to "Retro terminal overlays using JetBrains Mono metrics.",
            "Text-Along-Path Bezier Curves" to "Bend titles along circles, drift arcs, and wavy banners.",
            "Per-Character Randomize Jitter" to "Offset character rotation and scale smoothly over time.",
            "Neon Tube Sign Flicker Preset" to "Flickering gas-discharge glow effect for custom watermarks.",
            "Dual-Language Auto Subtitle Track" to "Show English + Japanese/Spanish stacked subtitles together.",
            "Gradient Stroke & Glassmorphism Box" to "Frosted pill backgrounds behind hooks with custom blur.",
            "Sticker Bounce Physics Engine" to "Drop icons & text badges with gravity bounce on impact.",
            "Font Vault Custom TTF Importer" to "Drop your own local .ttf/.otf fonts safely into KAIRO.",
        ),
        PlannedFeatureCategory.COLOUR to listOf(
            "ACEScct Filmic Tone Mapping" to "Protect blown-out headlights and neon signs with natural roll-off.",
            "HSL Selective 8-Band Picker" to "Boost only neon green & hot pink while keeping skin tones clean.",
            "Dual-Tone Split Toning Shadows" to "Push deep shadows blue/purple while keeping highlights crisp white.",
            "16-Bit Halation & Bloom Curve" to "True red film halation around bright night streetlamps.",
            "Skin-Tone Vectorscope Line Lock" to "Check portrait warmth on an authentic vectorscope reticle.",
            "35mm Kodak/CineStill Film Emulation" to "Authentic organic grain size, gate weave, and tonal response.",
            ".CUBE 3D LUT File Importer" to "Load community .cube color grades directly into any project.",
            "Auto White-Balance Eyedropper" to "Tap any white wall or shirt to fix indoor yellow lighting.",
            "Thermal Predator & Infrared Look" to "False-color heat map grading for sci-fi & hyperpop edits.",
            "Preset Grade Before/After Wipe" to "Drag a split bar across the preview to inspect colour tweaks.",
        ),
        PlannedFeatureCategory.PERFORMANCE to listOf(
            "Zero-Copy Vulkan Surface Blit" to "Bypass CPU bitmap copies for cooler battery during 60fps scrub.",
            "32-Bit Low-RAM Tile Renderer" to "Render 1080p/4K shaders in smart tiles so 2GB RAM phones never crash.",
            "Hardware HEVC 10-Bit Fast Export" to "Double export speed using device MediaCodec hardware encoders.",
            "Background Notification Render Queue" to "Finish exporting long AMVs cleanly even if you switch apps.",
            "Smart Disk Cache Auto-Pruner" to "Auto-clean old thumbnails & wave caches while protecting saves.",
            "Adaptive 30/60/120fps Scrubbing" to "Drop scrub overhead gracefully when battery falls below 15%.",
            "Thermal Throttle Shield Mode" to "Keep shader passes light when phone skin temperature rises.",
            "Instant Frame Seek Keyframe Index" to "Pre-index MP4 sync tables so dragging playhead never stalls.",
            "Incremental .kairobackup Delta Sync" to "Back up only changed edits so project snapshots save in 200ms.",
            "Multi-ABI Apk Slimmer Engine" to "Small fast updates for both 32-bit Android 14 and 64-bit devices.",
        ),
        PlannedFeatureCategory.CREATOR_FUN to listOf(
            "Multiplayer Co-Editing Rooms" to "See your friend's colored cursor live on the same timeline.",
            "MEP 4-Slot Split Project Hand-off" to "Claim Part 1–4 of a Velvet & Midnight group AMV with synced audio.",
            "Plugin Marketplace Sandboxed Store" to "Install community GLSL shaders verified by Anti-Virus Shield.",
            "Velvet & Midnight Weekly Edit Cup" to "Official Discord weekly theme tournament with in-app voting.",
            "Universal Video Embed & Link Cards" to "Rich chapter markers and instant timestamps inside shared video embeds.",
            "Deep-Link Jump Timestamps" to "Share kairo://video links that jump directly to your favorite beat drop.",
            "One-Tap KAIRO-RMX QR Posters" to "Share scannable Neon QR cards on Instagram Stories & Discord.",
            "Artist Music Royalty Credit Auto-Tag" to "Automatically paste song credit in your TikTok caption when exported.",
            "Custom Theme Color Accent Switcher" to "Pick Green, Purple, Pink, Blue, or Pure White primary HUD vibes.",
            "Interactive Timeline Markers Sync" to "Share beat and comment markers cleanly across team exports.",
        ),
    )

    private val componentScopes = listOf(
        "Keyframe Curve",
        "GLSL Shader Pass",
        "Beat Anchor",
        "Mask Feather",
        "Proxy Pipeline",
        "Audio Sidechain",
        "Text Animator",
        "LUT Node",
        "Short Feed Card",
        "Collab Lock",
    )

    private val modifiers = listOf(
        "Auto-Quantized",
        "Hardware-Accelerated",
        "Beat-Synced",
        "Low-RAM 32-Bit",
        "Zero-Latency",
        "Gesture-Controlled",
        "Multi-Track",
        "GPU-Tiled",
        "Custom-Preset",
        "Community-Verified",
    )

    private val benefits = listOf(
        "with instant undo/redo snapshots",
        "tuned for smoother 60fps scrubbing",
        "compatible with KAIRO-RMX remix sharing",
        "protected by Zero-DCL Anti-Virus checks",
        "supporting Green, Purple, Pink & Blue accents",
        "with offline-first local JSON persistence",
        "for 9:16 TikTok, 16:9 AMV & 1:1 square cuts",
        "usable inside Easy, Normal & Advanced modes",
        "zero subscriptions or paywalls ever",
    )

    val allFeatures: List<PlannedFeatureItem> by lazy {
        buildCatalog()
    }

    val totalCount: Int
        get() = allFeatures.size

    fun forCategory(category: PlannedFeatureCategory?): List<PlannedFeatureItem> =
        if (category == null) allFeatures else allFeatures.filter { it.category == category }

    fun search(query: String, category: PlannedFeatureCategory? = null): List<PlannedFeatureItem> {
        val base = forCategory(category)
        val q = query.trim().lowercase()
        if (q.isEmpty()) return base
        return base.filter {
            it.title.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.category.label.lowercase().contains(q) ||
                "#${it.number}".contains(q)
        }
    }

    private fun buildCatalog(): List<PlannedFeatureItem> {
        val out = ArrayList<PlannedFeatureItem>(1_020)
        val seenTitles = HashSet<String>(1_050)
        var counter = 1

        // 10 categories * 100 features = 1,000 planned features cleanly organized!
        PlannedFeatureCategory.entries.forEach { category ->
            val handCrafted = corePlannedByCategory[category].orEmpty()
            var catCount = 0

            handCrafted.forEachIndexed { idx, (title, desc) ->
                if (seenTitles.add(title.lowercase())) {
                    val stage = when (idx) {
                        0, 1 -> PlannedFeatureStage.NEXT_DROP
                        2, 3, 4 -> PlannedFeatureStage.IN_PROGRESS
                        5, 6 -> PlannedFeatureStage.COMMUNITY_VOTE
                        else -> PlannedFeatureStage.QUEUED
                    }
                    out.add(
                        PlannedFeatureItem(
                            id = "plan_${counter.toString().padStart(4, '0')}",
                            number = counter,
                            title = title,
                            description = desc,
                            category = category,
                            stage = stage,
                            baseHypeVotes = 420 - idx * 24,
                        ),
                    )
                    counter++
                    catCount++
                }
            }

            // Generate the remaining distinct category-tailored milestones up to 100 per category (total 1,000)
            var variantIdx = 0
            while (catCount < 100) {
                val basePair = handCrafted[variantIdx % handCrafted.size]
                val mod = modifiers[(variantIdx / handCrafted.size) % modifiers.size]
                val scope = componentScopes[(variantIdx + category.ordinal) % componentScopes.size]
                val benefit = benefits[(variantIdx * 3 + category.ordinal) % benefits.size]
                val title = "$mod ${basePair.first} • $scope"
                if (seenTitles.add(title.lowercase())) {
                    val stage = when {
                        catCount < 18 -> PlannedFeatureStage.IN_PROGRESS
                        catCount < 38 -> PlannedFeatureStage.NEXT_DROP
                        catCount < 62 -> PlannedFeatureStage.COMMUNITY_VOTE
                        else -> PlannedFeatureStage.QUEUED
                    }
                    out.add(
                        PlannedFeatureItem(
                            id = "plan_${counter.toString().padStart(4, '0')}",
                            number = counter,
                            title = title,
                            description = "${basePair.second} Enhanced as $scope $benefit.",
                            category = category,
                            stage = stage,
                            baseHypeVotes = (180 - catCount).coerceAtLeast(12),
                        ),
                    )
                    counter++
                    catCount++
                }
                variantIdx++
            }
        }
        return out
    }
}
