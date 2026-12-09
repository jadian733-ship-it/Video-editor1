package com.example.core.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class AspectRatioPreset(
    val label: String,
    val widthRatio: Int,
    val heightRatio: Int,
) {
    RATIO_16_9("16:9", 16, 9),
    RATIO_9_16("9:16", 9, 16),
    RATIO_1_1("1:1", 1, 1),
    RATIO_4_5("4:5", 4, 5),
    RATIO_21_9("21:9", 21, 9),
}

@Serializable
enum class WorkspaceDensityMode(
    val label: String,
    val description: String,
) {
    BEGINNER("Easy", "1-tap CapCut essentials & guided presets"),
    STANDARD("Normal", "Full CapCut editing rails & multi-track timeline"),
    EXPERT("Advanced", "Pro NLE quick dock, Bezier curves, 5-band EQ & layers"),
}

@Serializable
enum class StudioWorkspace(val label: String) {
    EDIT("Edit"),
    COMPOSITION("Composition"),
    EFFECTS("Effects"),
    MOTION("Motion"),
    AUDIO("Audio"),
    COLOUR("Colour"),
    EXPORT("Export"),
}

@Serializable
enum class TrackType(val label: String) {
    VIDEO("Video"),
    IMAGE("Image"),
    AUDIO("Audio"),
    TEXT("Text"),
    OVERLAY("Overlay"),
    EFFECT("Effect"),
}

@Serializable
enum class BlendModeType(val label: String) {
    NORMAL("Normal"),
    MULTIPLY("Multiply"),
    SCREEN("Screen"),
    ADD("Add"),
    OVERLAY("Overlay"),
}

@Serializable
enum class InterpolationMode(val label: String) {
    LINEAR("Linear"),
    HOLD("Hold"),
    BEZIER("Bezier"),
}

@Serializable
enum class EffectCategory(val label: String) {
    BLUR("Blur"),
    GLOW_LIGHT("Glow & Light"),
    GLITCH_RGB("Glitch & RGB"),
    COLOUR_STYLIZE("Colour & Lens"),
    KEYING_MATTE("Keying & Matte"),
    ANIME_AMV("Anime & AMV"),
}

@Serializable
enum class EffectType(
    val displayName: String,
    val category: EffectCategory,
    val defaultIntensity: Float = 0.6f,
    val paramALabel: String = "Radius",
    val paramBLabel: String = "Mix",
) {
    GLOW("Glow", EffectCategory.GLOW_LIGHT, 0.55f, "Threshold", "Radius"),
    BLOOM("Bloom", EffectCategory.GLOW_LIGHT, 0.5f, "Spread", "Intensity"),
    LIGHT_LEAK("Light Leak", EffectCategory.GLOW_LIGHT, 0.45f, "Warmth", "Angle"),
    LENS_FLARE("Lens Flare", EffectCategory.GLOW_LIGHT, 0.55f, "Position", "Flare Size"),
    HALATION("Halation", EffectCategory.GLOW_LIGHT, 0.50f, "Spread", "Warmth"),
    FLASH("Impact Flash", EffectCategory.GLOW_LIGHT, 0.7f, "Decay", "Peak"),
    GAUSSIAN_BLUR("Gaussian Blur", EffectCategory.BLUR, 0.4f, "Radius", "Quality"),
    DIRECTIONAL_BLUR("Directional Blur", EffectCategory.BLUR, 0.5f, "Angle", "Distance"),
    MOTION_BLUR("Motion Blur", EffectCategory.BLUR, 0.45f, "Shutter", "Samples"),
    RADIAL_BLUR("Radial Blur", EffectCategory.BLUR, 0.5f, "Center X", "Strength"),
    ZOOM_BLUR("Zoom Blur", EffectCategory.BLUR, 0.6f, "Focal", "Zoom"),
    RGB_SPLIT("RGB Split", EffectCategory.GLITCH_RGB, 0.5f, "Offset", "Angle"),
    CHROMATIC_ABERRATION("Chromatic Aberration", EffectCategory.GLITCH_RGB, 0.45f, "Dispersion", "Edge Falloff"),
    GLITCH("Digital Glitch", EffectCategory.GLITCH_RGB, 0.55f, "Block Size", "Jitter"),
    SCANLINES("CRT Scanlines", EffectCategory.GLITCH_RGB, 0.45f, "Density", "Contrast"),
    PIXEL_SORT("Pixel Sort", EffectCategory.GLITCH_RGB, 0.55f, "Threshold", "Streak"),
    GRAIN("Film Grain", EffectCategory.COLOUR_STYLIZE, 0.35f, "Size", "Roughness"),
    VIGNETTE("Vignette", EffectCategory.COLOUR_STYLIZE, 0.5f, "Radius", "Feather"),
    SHARPEN("Sharpen", EffectCategory.COLOUR_STYLIZE, 0.4f, "Amount", "Detail"),
    LENS_DISTORTION("Lens Distortion", EffectCategory.COLOUR_STYLIZE, 0.4f, "Curvature", "Scale"),
    WAVE_RIPPLE("Wave Ripple", EffectCategory.COLOUR_STYLIZE, 0.45f, "Frequency", "Speed"),
    PARTICLES("Energy Particles", EffectCategory.GLOW_LIGHT, 0.5f, "Density", "Velocity"),
    CHROMA_KEY("Chroma Key", EffectCategory.KEYING_MATTE, 0.6f, "Similarity", "Feather"),
    LUMA_KEY("Luma Key", EffectCategory.KEYING_MATTE, 0.55f, "Cutoff", "Softness"),
    MANGA_FLASH("Manga Flash", EffectCategory.ANIME_AMV, 0.75f, "Contrast", "Invert"),
    SPEED_LINES("Anime Speed Lines", EffectCategory.ANIME_AMV, 0.65f, "Density", "Focal"),
    ANIME_SHAKE("Beat Shake", EffectCategory.ANIME_AMV, 0.6f, "Amplitude", "Frequency"),
    IMPACT_FRAME("Impact Frame", EffectCategory.ANIME_AMV, 0.8f, "Threshold", "Tint"),
    ECHO_TRAIL("Echo Trail", EffectCategory.ANIME_AMV, 0.55f, "Offset", "Decay"),
    HALFTONE_MANGA("Manga Halftone", EffectCategory.ANIME_AMV, 0.65f, "Dot Scale", "Contrast"),
    ANAMORPHIC_STREAK("Anamorphic Streak", EffectCategory.GLOW_LIGHT, 0.6f, "Length", "Hue Shift"),
    GOLD_GLINT("Gold Glint", EffectCategory.GLOW_LIGHT, 0.55f, "Threshold", "Sparkle"),
    SUNSET_WARM("Sunset Warmth", EffectCategory.GLOW_LIGHT, 0.55f, "Warmth", "Horizon"),
    STROBE_PULSE("Strobe Beat Pulse", EffectCategory.GLOW_LIGHT, 0.65f, "Rate", "Depth"),
    VAPORWAVE("Vaporwave 84", EffectCategory.COLOUR_STYLIZE, 0.65f, "Neon Mix", "Haze"),
    DUOTONE("Duotone Split", EffectCategory.COLOUR_STYLIZE, 0.7f, "Palette", "Contrast"),
    THERMAL("Thermal Vision", EffectCategory.COLOUR_STYLIZE, 0.75f, "Heat Bias", "Mix"),
    NEGATIVE("Film Negative", EffectCategory.COLOUR_STYLIZE, 0.85f, "Tint", "Mix"),
    POSTERIZE("Cel Posterize", EffectCategory.COLOUR_STYLIZE, 0.6f, "Levels", "Edge"),
    OLD_CINEMA("Old Cinema 1920", EffectCategory.COLOUR_STYLIZE, 0.65f, "Sepia", "Scratches"),
    DREAMY_SOFT("Dreamy Soft Focus", EffectCategory.COLOUR_STYLIZE, 0.55f, "Orton Mix", "Spread"),
    SOLARIZE("Solarize Curve", EffectCategory.COLOUR_STYLIZE, 0.6f, "Threshold", "Mix"),
    FISHEYE_WIDE("Fisheye Lens", EffectCategory.COLOUR_STYLIZE, 0.6f, "Bulge", "Margin"),
    TILT_SHIFT("Tilt-Shift Mini", EffectCategory.COLOUR_STYLIZE, 0.6f, "Band Y", "Feather"),
    VHS_TAPE("VHS Tracking", EffectCategory.GLITCH_RGB, 0.65f, "Bleed", "Tracking"),
    PIXELATE_MOSAIC("Pixelate Mosaic", EffectCategory.GLITCH_RGB, 0.55f, "Block Size", "Mix"),
    CYBER_GRID("Cyber HUD Grid", EffectCategory.GLITCH_RGB, 0.55f, "Grid Scale", "Pulse"),
    EDGE_DETECT("Neon Edge Detect", EffectCategory.ANIME_AMV, 0.65f, "Sensitivity", "Glow"),
    PRISM_KALEIDO("Prism Kaleidoscope", EffectCategory.ANIME_AMV, 0.6f, "Segments", "Spin"),
    CROSS_HATCH("Manga Crosshatch", EffectCategory.ANIME_AMV, 0.65f, "Density", "Ink"),
}

@Serializable
enum class KeyframeProperty(val label: String, val unit: String) {
    POS_X("Position X", "norm"),
    POS_Y("Position Y", "norm"),
    SCALE("Scale", "x"),
    ROTATION("Rotation", "deg"),
    OPACITY("Opacity", "%"),
    VOLUME("Audio Gain", "dB"),
    EFFECT_INTENSITY("Effect Mix", "%"),
}

@Serializable
data class KeyframePoint(
    val id: String = UUID.randomUUID().toString(),
    val property: KeyframeProperty,
    val timeOffsetMs: Long,
    val value: Float,
    val interpolation: InterpolationMode = InterpolationMode.BEZIER,
    val handleInX: Float = 0.25f,
    val handleInY: Float = 0.1f,
    val handleOutX: Float = 0.75f,
    val handleOutY: Float = 0.9f,
)

@Serializable
data class SpeedRampPoint(
    val timeFraction: Float, // 0f..1f along clip
    val speedMultiplier: Float, // 0.2f..4.0f
)

@Serializable
data class ClipTransform(
    val posX: Float = 0f,
    val posY: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 0f,
    val cropBottom: Float = 0f,
    val flipHorizontal: Boolean = false,
    val blendMode: BlendModeType = BlendModeType.NORMAL,
    val parentClipId: String? = null,
)

@Serializable
data class MaskConfig(
    val enabled: Boolean = false,
    val shape: String = "RECTANGLE", // RECTANGLE, ELLIPSE, POLYGON
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    val width: Float = 0.75f,
    val height: Float = 0.75f,
    val feather: Float = 0.12f,
    val inverted: Boolean = false,
    val trackMotionPlanar: Boolean = false,
)

@Serializable
data class ColourGradeConfig(
    val exposure: Float = 0f,       // -1f..1f
    val contrast: Float = 1f,       // 0.5f..1.8f
    val highlights: Float = 0f,     // -1f..1f
    val shadows: Float = 0f,        // -1f..1f
    val saturation: Float = 1f,     // 0f..2f
    val vibrance: Float = 0f,       // -1f..1f
    val temperature: Float = 0f,    // -1f..1f
    val tint: Float = 0f,           // -1f..1f
    val liftR: Float = 0f,
    val gammaG: Float = 0f,
    val gainB: Float = 0f,
    val lutName: String = "None",
)

@Serializable
data class AudioMixConfig(
    val volume: Float = 1f, // 0f..2f
    val pan: Float = 0f,    // -1f..1f
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val muted: Boolean = false,
    val duckingTargetTrackId: String? = null,
    val duckingAttenuationDb: Float = -8f,
    val noiseGateThreshold: Float = 0.02f,
    val eq60HzDb: Float = 0f,
    val eq250HzDb: Float = 0f,
    val eq1kHzDb: Float = 0f,
    val eq4kHzDb: Float = 0f,
    val eq12kHzDb: Float = 0f,
    val delayMix: Float = 0f,
    val reverbMix: Float = 0f,
    val limiterEnabled: Boolean = true,
    val voiceIsolated: Boolean = false,
    val voiceEffectName: String = "Original",
)

@Serializable
data class TextLayerConfig(
    val text: String = "KAIRO TITLE",
    val fontName: String = "Space Grotesk",
    val fontSizeSp: Float = 36f,
    val letterSpacingEm: Float = 0.04f,
    val textColorHex: Long = 0xFFF1F5F9,
    val accentColorHex: Long = 0xFF8B5CF6,
    val outlineWidth: Float = 2f,
    val shadowRadius: Float = 6f,
    val useGradient: Boolean = true,
    val pseudo3dDepth: Float = 0.25f,
    val animationPreset: String = "Slide Up",
    val wordByWordCaptions: Boolean = false,
    val verticalPosition: String = "BOTTOM", // TOP, CENTER, LOWER_THIRD, BOTTOM
    val alignment: String = "CENTER", // LEFT, CENTER, RIGHT
)

@Serializable
data class EffectNode(
    val id: String = UUID.randomUUID().toString(),
    val type: EffectType,
    val enabled: Boolean = true,
    val intensity: Float = type.defaultIntensity,
    val paramA: Float = 0.5f,
    val paramB: Float = 0.5f,
    val pluginSourceId: String? = null,
)

@Serializable
data class TimelineClip(
    val id: String = UUID.randomUUID().toString(),
    val trackId: String,
    val title: String,
    val mediaUri: String? = null,
    val mediaType: TrackType = TrackType.VIDEO,
    val nestedSequenceId: String? = null,
    val startTimeMs: Long,
    val durationMs: Long,
    val sourceTrimStartMs: Long = 0L,
    val sourceTotalDurationMs: Long = durationMs,
    val speed: Float = 1f,
    val reversed: Boolean = false,
    val freezeFrameAtMs: Long? = null,
    val transitionInName: String = "None",
    val transitionInMs: Long = 0L,
    val transform: ClipTransform = ClipTransform(),
    val mask: MaskConfig = MaskConfig(),
    val colourGrade: ColourGradeConfig = ColourGradeConfig(),
    val audioMix: AudioMixConfig = AudioMixConfig(),
    val textConfig: TextLayerConfig? = null,
    val effects: List<EffectNode> = emptyList(),
    val effectsBypassed: Boolean = false,
    val keyframes: List<KeyframePoint> = emptyList(),
    val speedRamp: List<SpeedRampPoint> = emptyList(),
    val groupId: String? = null,
)

@Serializable
data class TimelineTrack(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: TrackType,
    val orderIndex: Int,
    val locked: Boolean = false,
    val hidden: Boolean = false,
    val muted: Boolean = false,
    val solo: Boolean = false,
)

@Serializable
data class TimelineMarker(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long,
    val label: String,
    val isBeatMarker: Boolean = false,
    val accentColorHex: Long = 0xFF38BDF8,
)

@Serializable
data class NestedSequence(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val clipIds: List<String> = emptyList(),
    val durationMs: Long = 0L,
)

@Serializable
data class TimelineProjectDocument(
    val projectId: String = UUID.randomUUID().toString(),
    val title: String = "Untitled Cut",
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.RATIO_16_9,
    val targetFps: Int = 30,
    val targetWidth: Int = 1920,
    val targetHeight: Int = 1080,
    val isAmvProject: Boolean = false,
    val bpm: Float = 128f,
    val snapEnabled: Boolean = true,
    val rippleModeEnabled: Boolean = true,
    val sideBySideCompare: Boolean = false,
    val compareSplitFraction: Float = 0.5f,
    val loopEnabled: Boolean = false,
    val loopStartMs: Long = 0L,
    val loopEndMs: Long = 0L,
    val soloEffectId: String? = null,
    val canvasStyleName: String = "Obsidian",
    val canvasColorHex: Long = 0xFF14161B,
    val tracks: List<TimelineTrack> = defaultTracks(),
    val clips: List<TimelineClip> = emptyList(),
    val markers: List<TimelineMarker> = emptyList(),
    val nestedSequences: List<NestedSequence> = emptyList(),
    val revision: Long = 1L,
) {
    val totalDurationMs: Long
        get() = (clips.maxOfOrNull { it.startTimeMs + it.durationMs } ?: 0L).coerceAtLeast(5_000L)

    companion object {
        fun defaultTracks(): List<TimelineTrack> = listOf(
            TimelineTrack(id = "track_fx", name = "FX 1", type = TrackType.EFFECT, orderIndex = 0),
            TimelineTrack(id = "track_text", name = "Titles", type = TrackType.TEXT, orderIndex = 1),
            TimelineTrack(id = "track_overlay", name = "Overlay", type = TrackType.OVERLAY, orderIndex = 2),
            TimelineTrack(id = "track_v1", name = "Video 1", type = TrackType.VIDEO, orderIndex = 3),
            TimelineTrack(id = "track_a1", name = "Audio 1", type = TrackType.AUDIO, orderIndex = 4),
            TimelineTrack(id = "track_vo", name = "Voiceover", type = TrackType.AUDIO, orderIndex = 5),
        )
    }
}

@Serializable
enum class ExportCodec(val label: String, val mimeType: String) {
    H264("H.264 (AVC)", "video/avc"),
    HEVC("H.265 (HEVC)", "video/hevc"),
}

@Serializable
enum class ExportResolution(val label: String, val shortEdge: Int) {
    SD_480("480p", 480),
    HD_720("720p", 720),
    FHD_1080("1080p", 1080),
    UHD_4K("4K", 2160),
}

@Serializable
data class ExportSettings(
    val resolution: ExportResolution = ExportResolution.FHD_1080,
    val fps: Int = 30,
    val bitrateMbps: Float = 12f,
    val codec: ExportCodec = ExportCodec.H264,
    val audioBitrateKbps: Int = 192,
    val outputFormat: String = "MP4",
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.RATIO_16_9,
    val includeHardwareAcceleration: Boolean = true,
)

enum class ExportStatus(val label: String) {
    QUEUED("Queued"),
    RUNNING("Rendering"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled"),
}

enum class UpdateChannel(val label: String) {
    STABLE("Stable"),
    BETA("Beta"),
    EXPERIMENTAL("Experimental"),
}

enum class PreviewQualityTier(val label: String, val scaleFactor: Float) {
    AUTO_ADAPTIVE("Auto Adaptive", 0.75f),
    PROXY_540P("Low-Mem Proxy (540p)", 0.5f),
    HD_720P("Balanced (720p)", 0.75f),
    NATIVE("Full Native", 1.0f),
}

enum class OrientationPolicy(val label: String) {
    AUTO("Automatic Rotation"),
    PORTRAIT("Force Portrait"),
    LANDSCAPE("Force Landscape"),
}

enum class ThemeMode(val label: String) {
    DARK_GRAPHITE("Kairo Dark"),
    LIGHT_MIST("Kairo Light"),
    SYSTEM("Kairo Dual (Auto)"),
}

enum class TrackHeightTier(val label: String, val heightDp: Int) {
    COMPACT("Compact", 52),
    COMFORTABLE("Standard", 68),
    EXPANDED("Tall", 86),
}

@Serializable
data class AnimationBlueprintPayload(
    val name: String,
    val keyframes: List<KeyframePoint> = emptyList(),
    val transform: ClipTransform = ClipTransform(),
    val speedRamp: List<SpeedRampPoint> = emptyList(),
    val sourceDurationMs: Long = 3_000L,
)

enum class RenderDoctorSeverity(val label: String) {
    CRITICAL("Critical"),
    WARNING("Warning"),
    INFO("Tip"),
}

data class RenderDoctorIssue(
    val id: String,
    val title: String,
    val explanation: String,
    val impact: String,
    val severity: RenderDoctorSeverity,
    val actionLabel: String? = null,
    val actionKey: String? = null,
)

data class RenderDoctorReport(
    val scorePercent: Int,
    val statusLabel: String,
    val estimatedSizeMb: Long,
    val issues: List<RenderDoctorIssue>,
)

data class TimelineHistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val document: TimelineProjectDocument,
)
