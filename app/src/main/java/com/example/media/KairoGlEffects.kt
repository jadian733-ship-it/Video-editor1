package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.opengl.GLES20
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.OptIn
import androidx.core.content.res.ResourcesCompat
import androidx.media3.common.Effect
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Crop
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import com.example.R
import com.example.core.model.BlendModeType
import com.example.core.model.ColourGradeConfig
import com.example.core.model.EffectNode
import com.example.core.model.EffectType
import com.example.core.model.KeyframeProperty
import com.example.core.model.TextLayerConfig
import com.example.core.model.TimelineClip
import com.example.core.timeline.TimelineEngine
import kotlin.math.sin

@OptIn(UnstableApi::class)
data class KairoShaderParams(
    val exposure: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val shadows: Float = 0f,
    val highlights: Float = 0f,
    val vibrance: Float = 0f,
    val liftR: Float = 0f,
    val gammaG: Float = 0f,
    val gainB: Float = 0f,
    val opacity: Float = 1f,
    val blendModeIndex: Float = 0f, // 0 Normal, 1 Multiply, 2 Screen, 3 Add, 4 Overlay
    val glowIntensity: Float = 0f,
    val blurAmount: Float = 0f,
    val zoomBlurAmount: Float = 0f,
    val rgbSplitAmount: Float = 0f,
    val glitchAmount: Float = 0f,
    val grainAmount: Float = 0f,
    val vignetteAmount: Float = 0f,
    val sharpenAmount: Float = 0f,
    val lensDistortion: Float = 0f,
    val lightLeakAmount: Float = 0f,
    val lensFlareAmount: Float = 0f,
    val halationAmount: Float = 0f,
    val flashAmount: Float = 0f,
    val mangaFlashAmount: Float = 0f,
    val speedLinesAmount: Float = 0f,
    val echoTrailAmount: Float = 0f,
    val halftoneMangaAmount: Float = 0f,
    val scanlinesAmount: Float = 0f,
    val waveRippleAmount: Float = 0f,
    val pixelSortAmount: Float = 0f,
    val chromaKeyAmount: Float = 0f,
    val lumaKeyAmount: Float = 0f,
    // 20 new shaders packed cleanly into vec4s in GLSL
    val vaporwaveAmount: Float = 0f,
    val vhsTapeAmount: Float = 0f,
    val anamorphicAmount: Float = 0f,
    val duotoneAmount: Float = 0f,
    val thermalAmount: Float = 0f,
    val negativeAmount: Float = 0f,
    val posterizeAmount: Float = 0f,
    val edgeDetectAmount: Float = 0f,
    val kaleidoAmount: Float = 0f,
    val fisheyeWideAmount: Float = 0f,
    val oldCinemaAmount: Float = 0f,
    val goldGlintAmount: Float = 0f,
    val dreamySoftAmount: Float = 0f,
    val pixelateAmount: Float = 0f,
    val solarizeAmount: Float = 0f,
    val crossHatchAmount: Float = 0f,
    val tiltShiftAmount: Float = 0f,
    val sunsetWarmAmount: Float = 0f,
    val cyberGridAmount: Float = 0f,
    val strobePulseAmount: Float = 0f,
    val paramA: Float = 0.5f,
    val paramB: Float = 0.5f,
    val maskEnabled: Float = 0f,
    val maskEllipse: Float = 0f,
    val maskCenterX: Float = 0.5f,
    val maskCenterY: Float = 0.5f,
    val maskWidth: Float = 0.75f,
    val maskHeight: Float = 0.75f,
    val maskFeather: Float = 0.12f,
    val maskInverted: Float = 0f,
    val compareSplit: Float = -1f, // < 0 means disabled; 0..1 splits original vs graded
) {
    fun isIdentity(): Boolean {
        return kotlin.math.abs(exposure) < 0.002f &&
            kotlin.math.abs(contrast - 1f) < 0.002f &&
            kotlin.math.abs(saturation - 1f) < 0.002f &&
            kotlin.math.abs(temperature) < 0.002f &&
            kotlin.math.abs(tint) < 0.002f &&
            kotlin.math.abs(shadows) < 0.002f &&
            kotlin.math.abs(highlights) < 0.002f &&
            kotlin.math.abs(vibrance) < 0.002f &&
            kotlin.math.abs(liftR) < 0.002f &&
            kotlin.math.abs(gammaG) < 0.002f &&
            kotlin.math.abs(gainB) < 0.002f &&
            opacity >= 0.995f &&
            blendModeIndex < 0.5f &&
            glowIntensity < 0.001f &&
            blurAmount < 0.001f &&
            zoomBlurAmount < 0.001f &&
            rgbSplitAmount < 0.001f &&
            glitchAmount < 0.001f &&
            grainAmount < 0.001f &&
            vignetteAmount < 0.001f &&
            sharpenAmount < 0.001f &&
            lensDistortion < 0.001f &&
            lightLeakAmount < 0.001f &&
            lensFlareAmount < 0.001f &&
            halationAmount < 0.001f &&
            flashAmount < 0.001f &&
            mangaFlashAmount < 0.001f &&
            speedLinesAmount < 0.001f &&
            echoTrailAmount < 0.001f &&
            halftoneMangaAmount < 0.001f &&
            scanlinesAmount < 0.001f &&
            waveRippleAmount < 0.001f &&
            pixelSortAmount < 0.001f &&
            chromaKeyAmount < 0.001f &&
            lumaKeyAmount < 0.001f &&
            vaporwaveAmount < 0.001f &&
            vhsTapeAmount < 0.001f &&
            anamorphicAmount < 0.001f &&
            duotoneAmount < 0.001f &&
            thermalAmount < 0.001f &&
            negativeAmount < 0.001f &&
            posterizeAmount < 0.001f &&
            edgeDetectAmount < 0.001f &&
            kaleidoAmount < 0.001f &&
            fisheyeWideAmount < 0.001f &&
            oldCinemaAmount < 0.001f &&
            goldGlintAmount < 0.001f &&
            dreamySoftAmount < 0.001f &&
            pixelateAmount < 0.001f &&
            solarizeAmount < 0.001f &&
            crossHatchAmount < 0.001f &&
            tiltShiftAmount < 0.001f &&
            sunsetWarmAmount < 0.001f &&
            cyberGridAmount < 0.001f &&
            strobePulseAmount < 0.001f &&
            maskEnabled < 0.5f &&
            compareSplit < 0f
    }

    companion object {
        fun fromClip(
            clip: TimelineClip,
            sideBySideCompare: Boolean,
            compareSplitFraction: Float,
            soloEffectId: String? = null,
            adjustmentLayers: List<TimelineClip> = emptyList(),
        ): KairoShaderParams {
            val grade: ColourGradeConfig = clip.colourGrade
            val clipFx: List<EffectNode> = if (clip.effectsBypassed) emptyList() else clip.effects.filter { it.enabled }
            val adjFx: List<EffectNode> = adjustmentLayers.flatMap { it.effects.filter { fx -> fx.enabled } }
            val combinedFx = clipFx + adjFx
            val fx: List<EffectNode> = if (soloEffectId != null && combinedFx.any { it.id == soloEffectId }) {
                combinedFx.filter { it.id == soloEffectId }
            } else {
                combinedFx
            }
            fun fxVal(type: EffectType): Float = fx.lastOrNull { it.type == type }?.intensity ?: 0f
            val primaryFx = fx.lastOrNull()

            val blurMax = listOf(
                fxVal(EffectType.GAUSSIAN_BLUR),
                fxVal(EffectType.DIRECTIONAL_BLUR),
                fxVal(EffectType.MOTION_BLUR),
                fxVal(EffectType.RADIAL_BLUR),
            ).maxOrNull() ?: 0f

            val effectiveLutName = adjustmentLayers.lastOrNull { it.colourGrade.lutName != "None" }?.colourGrade?.lutName ?: grade.lutName
            var lutContrast = 0f
            var lutSat = 0f
            var lutTemp = 0f
            var lutTint = 0f
            var lutVibrance = 0f
            var lutShadows = 0f
            var lutHighlights = 0f
            var lutLiftR = 0f
            var lutGammaG = 0f
            var lutGainB = 0f
            when (effectiveLutName) {
                "Icy Graphite" -> { lutContrast = 0.14f; lutSat = -0.10f; lutTemp = -0.22f; lutGainB = 0.12f; lutShadows = -0.06f }
                "AMV Crimson" -> { lutContrast = 0.24f; lutSat = 0.18f; lutTemp = 0.22f; lutLiftR = 0.10f; lutHighlights = 0.10f }
                "Cyber Violet" -> { lutContrast = 0.16f; lutSat = 0.14f; lutTemp = -0.10f; lutTint = -0.18f; lutGainB = 0.16f }
                "Cyber Neon" -> { lutContrast = 0.22f; lutSat = 0.30f; lutVibrance = 0.25f; lutTint = -0.14f; lutHighlights = 0.12f }
                "Golden Film" -> { lutContrast = 0.10f; lutSat = 0.10f; lutTemp = 0.26f; lutShadows = 0.08f; lutLiftR = 0.06f }
                "Monochrome Ink" -> { lutContrast = 0.32f; lutSat = -1.0f; lutHighlights = 0.08f; lutShadows = -0.10f }
                "Teal & Orange" -> { lutContrast = 0.18f; lutVibrance = 0.22f; lutTemp = 0.14f; lutLiftR = -0.06f; lutGainB = -0.10f }
                "Noir 35mm" -> { lutContrast = 0.40f; lutSat = -0.95f; lutShadows = -0.18f; lutGammaG = -0.04f }
                "Anime Pastel" -> { lutContrast = -0.08f; lutSat = 0.16f; lutVibrance = 0.30f; lutShadows = 0.22f; lutTint = -0.06f }
                "Kodak Warm" -> { lutContrast = 0.12f; lutSat = 0.08f; lutTemp = 0.20f; lutGammaG = 0.04f; lutHighlights = -0.06f }
            }
            val adjExposure = adjustmentLayers.sumOf { it.colourGrade.exposure.toDouble() }.toFloat()
            val adjTemp = adjustmentLayers.sumOf { it.colourGrade.temperature.toDouble() }.toFloat()
            val adjContrast = adjustmentLayers.sumOf { (it.colourGrade.contrast - 1f).toDouble() }.toFloat()

            return KairoShaderParams(
                exposure = (grade.exposure + adjExposure).coerceIn(-1.5f, 1.5f),
                contrast = (grade.contrast + adjContrast + lutContrast).coerceIn(0.4f, 2.2f),
                saturation = (grade.saturation + lutSat).coerceIn(0f, 2.4f),
                temperature = (grade.temperature + adjTemp + lutTemp).coerceIn(-1f, 1f),
                tint = (grade.tint + lutTint).coerceIn(-1f, 1f),
                shadows = (grade.shadows + lutShadows).coerceIn(-1f, 1f),
                highlights = (grade.highlights + lutHighlights).coerceIn(-1f, 1f),
                vibrance = (grade.vibrance + lutVibrance).coerceIn(-1f, 1f),
                liftR = (grade.liftR + lutLiftR).coerceIn(-0.5f, 0.5f),
                gammaG = (grade.gammaG + lutGammaG).coerceIn(-0.5f, 0.5f),
                gainB = (grade.gainB + lutGainB).coerceIn(-0.5f, 0.5f),
                opacity = clip.transform.opacity.coerceIn(0.05f, 1f),
                blendModeIndex = when (clip.transform.blendMode) {
                    BlendModeType.NORMAL -> 0f
                    BlendModeType.MULTIPLY -> 1f
                    BlendModeType.SCREEN -> 2f
                    BlendModeType.ADD -> 3f
                    BlendModeType.OVERLAY -> 4f
                },
                glowIntensity = maxOf(fxVal(EffectType.GLOW), fxVal(EffectType.BLOOM), fxVal(EffectType.PARTICLES) * 0.7f),
                blurAmount = blurMax,
                zoomBlurAmount = fxVal(EffectType.ZOOM_BLUR),
                rgbSplitAmount = maxOf(fxVal(EffectType.RGB_SPLIT), fxVal(EffectType.CHROMATIC_ABERRATION)),
                glitchAmount = fxVal(EffectType.GLITCH),
                grainAmount = fxVal(EffectType.GRAIN),
                vignetteAmount = fxVal(EffectType.VIGNETTE),
                sharpenAmount = fxVal(EffectType.SHARPEN),
                lensDistortion = fxVal(EffectType.LENS_DISTORTION),
                lightLeakAmount = fxVal(EffectType.LIGHT_LEAK),
                lensFlareAmount = fxVal(EffectType.LENS_FLARE),
                halationAmount = fxVal(EffectType.HALATION),
                flashAmount = maxOf(fxVal(EffectType.FLASH), fxVal(EffectType.IMPACT_FRAME)),
                mangaFlashAmount = fxVal(EffectType.MANGA_FLASH),
                speedLinesAmount = fxVal(EffectType.SPEED_LINES),
                echoTrailAmount = fxVal(EffectType.ECHO_TRAIL),
                halftoneMangaAmount = fxVal(EffectType.HALFTONE_MANGA),
                scanlinesAmount = fxVal(EffectType.SCANLINES),
                waveRippleAmount = fxVal(EffectType.WAVE_RIPPLE),
                pixelSortAmount = fxVal(EffectType.PIXEL_SORT),
                chromaKeyAmount = fxVal(EffectType.CHROMA_KEY),
                lumaKeyAmount = fxVal(EffectType.LUMA_KEY),
                vaporwaveAmount = fxVal(EffectType.VAPORWAVE),
                vhsTapeAmount = fxVal(EffectType.VHS_TAPE),
                anamorphicAmount = fxVal(EffectType.ANAMORPHIC_STREAK),
                duotoneAmount = fxVal(EffectType.DUOTONE),
                thermalAmount = fxVal(EffectType.THERMAL),
                negativeAmount = fxVal(EffectType.NEGATIVE),
                posterizeAmount = fxVal(EffectType.POSTERIZE),
                edgeDetectAmount = fxVal(EffectType.EDGE_DETECT),
                kaleidoAmount = fxVal(EffectType.PRISM_KALEIDO),
                fisheyeWideAmount = fxVal(EffectType.FISHEYE_WIDE),
                oldCinemaAmount = fxVal(EffectType.OLD_CINEMA),
                goldGlintAmount = fxVal(EffectType.GOLD_GLINT),
                dreamySoftAmount = fxVal(EffectType.DREAMY_SOFT),
                pixelateAmount = fxVal(EffectType.PIXELATE_MOSAIC),
                solarizeAmount = fxVal(EffectType.SOLARIZE),
                crossHatchAmount = fxVal(EffectType.CROSS_HATCH),
                tiltShiftAmount = fxVal(EffectType.TILT_SHIFT),
                sunsetWarmAmount = fxVal(EffectType.SUNSET_WARM),
                cyberGridAmount = fxVal(EffectType.CYBER_GRID),
                strobePulseAmount = fxVal(EffectType.STROBE_PULSE),
                paramA = primaryFx?.paramA ?: 0.5f,
                paramB = primaryFx?.paramB ?: 0.5f,
                maskEnabled = if (clip.mask.enabled) 1f else 0f,
                maskEllipse = if (clip.mask.shape == "ELLIPSE") 1f else 0f,
                maskCenterX = clip.mask.centerX,
                maskCenterY = clip.mask.centerY,
                maskWidth = clip.mask.width,
                maskHeight = clip.mask.height,
                maskFeather = clip.mask.feather,
                maskInverted = if (clip.mask.inverted) 1f else 0f,
                compareSplit = if (sideBySideCompare) compareSplitFraction.coerceIn(0.05f, 0.95f) else -1f,
            )
        }
    }
}

@OptIn(UnstableApi::class)
class KairoCompositeGlEffect(
    private val params: KairoShaderParams,
) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return KairoShaderProgram(useHdr, params)
    }
}

@OptIn(UnstableApi::class)
private class KairoShaderProgram(
    useHdr: Boolean,
    private val params: KairoShaderParams,
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity= */ 1) {

    private var glProgram: GlProgram? = null

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        if (glProgram == null) {
            try {
                glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER).apply {
                    setBufferAttribute(
                        "aFramePosition",
                        GlUtil.getNormalizedCoordinateBounds(),
                        GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE,
                    )
                }
            } catch (e: GlUtil.GlException) {
                throw VideoFrameProcessingException(e)
            }
        }
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val program = glProgram ?: return
        val timeSec = (presentationTimeUs / 1_000_000.0).toFloat()
        try {
            program.use()
            program.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            program.setFloatUniform("uTime", timeSec)
            program.setFloatUniform("uExposure", params.exposure)
            program.setFloatUniform("uContrast", params.contrast)
            program.setFloatUniform("uSaturation", params.saturation)
            program.setFloatUniform("uTemperature", params.temperature)
            program.setFloatUniform("uTint", params.tint)
            program.setFloatUniform("uOpacity", params.opacity)
            program.setFloatUniform("uBlendMode", params.blendModeIndex)
            program.setFloatUniform("uParamA", params.paramA)
            program.setFloatUniform("uParamB", params.paramB)
            program.setFloatUniform("uGlow", params.glowIntensity)
            program.setFloatUniform("uBlur", params.blurAmount)
            program.setFloatUniform("uZoomBlur", params.zoomBlurAmount)
            program.setFloatUniform("uRgbSplit", params.rgbSplitAmount)
            program.setFloatUniform("uGlitch", params.glitchAmount)
            program.setFloatUniform("uGrain", params.grainAmount)
            program.setFloatUniform("uVignette", params.vignetteAmount)
            program.setFloatUniform("uSharpen", params.sharpenAmount)
            program.setFloatUniform("uLensDistort", params.lensDistortion)
            program.setFloatUniform("uLightLeak", params.lightLeakAmount)
            program.setFloatUniform("uLensFlare", params.lensFlareAmount)
            program.setFloatUniform("uHalation", params.halationAmount)
            program.setFloatUniform("uFlash", params.flashAmount)
            program.setFloatUniform("uMangaFlash", params.mangaFlashAmount)
            program.setFloatUniform("uSpeedLines", params.speedLinesAmount)
            program.setFloatUniform("uEchoTrail", params.echoTrailAmount)
            program.setFloatUniform("uHalftone", params.halftoneMangaAmount)
            program.setFloatUniform("uScanlines", params.scanlinesAmount)
            program.setFloatUniform("uWaveRipple", params.waveRippleAmount)
            program.setFloatUniform("uPixelSort", params.pixelSortAmount)
            program.setFloatUniform("uChromaKey", params.chromaKeyAmount)
            program.setFloatUniform("uLumaKey", params.lumaKeyAmount)
            program.setFloatUniform("uMaskEnabled", params.maskEnabled)
            program.setFloatUniform("uMaskEllipse", params.maskEllipse)
            program.setFloatsUniform("uMaskBounds", floatArrayOf(params.maskCenterX, params.maskCenterY, params.maskWidth, params.maskHeight))
            program.setFloatsUniform("uMaskOpts", floatArrayOf(params.maskFeather, params.maskInverted, params.compareSplit))
            program.setFloatsUniform("uGradeExtra", floatArrayOf(params.shadows, params.highlights, params.vibrance, 0f))
            program.setFloatsUniform("uLiftGammaGain", floatArrayOf(params.liftR, params.gammaG, params.gainB))
            program.setFloatsUniform("uFxPackA", floatArrayOf(params.vaporwaveAmount, params.vhsTapeAmount, params.anamorphicAmount, params.duotoneAmount))
            program.setFloatsUniform("uFxPackB", floatArrayOf(params.thermalAmount, params.negativeAmount, params.posterizeAmount, params.edgeDetectAmount))
            program.setFloatsUniform("uFxPackC", floatArrayOf(params.kaleidoAmount, params.fisheyeWideAmount, params.oldCinemaAmount, params.goldGlintAmount))
            program.setFloatsUniform("uFxPackD", floatArrayOf(params.dreamySoftAmount, params.pixelateAmount, params.solarizeAmount, params.crossHatchAmount))
            program.setFloatsUniform("uFxPackE", floatArrayOf(params.tiltShiftAmount, params.sunsetWarmAmount, params.cyberGridAmount, params.strobePulseAmount))
            program.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
    }

    override fun release() {
        super.release()
        try {
            glProgram?.delete()
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
        glProgram = null
    }

    companion object {
        private const val VERTEX_SHADER = """
            #version 100
            attribute vec4 aFramePosition;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_Position = aFramePosition;
                vTexSamplingCoord = vec2(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5);
            }
        """

        private const val FRAGMENT_SHADER = """
            #version 100
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform float uTime;
            uniform float uExposure;
            uniform float uContrast;
            uniform float uSaturation;
            uniform float uTemperature;
            uniform float uTint;
            uniform float uOpacity;
            uniform float uBlendMode;
            uniform float uParamA;
            uniform float uParamB;
            uniform float uGlow;
            uniform float uBlur;
            uniform float uZoomBlur;
            uniform float uRgbSplit;
            uniform float uGlitch;
            uniform float uGrain;
            uniform float uVignette;
            uniform float uSharpen;
            uniform float uLensDistort;
            uniform float uLightLeak;
            uniform float uLensFlare;
            uniform float uHalation;
            uniform float uFlash;
            uniform float uMangaFlash;
            uniform float uSpeedLines;
            uniform float uEchoTrail;
            uniform float uHalftone;
            uniform float uScanlines;
            uniform float uWaveRipple;
            uniform float uPixelSort;
            uniform float uChromaKey;
            uniform float uLumaKey;
            uniform float uMaskEnabled;
            uniform float uMaskEllipse;
            uniform vec4 uMaskBounds;
            uniform vec3 uMaskOpts;
            uniform vec4 uGradeExtra;
            uniform vec3 uLiftGammaGain;
            uniform vec4 uFxPackA;
            uniform vec4 uFxPackB;
            uniform vec4 uFxPackC;
            uniform vec4 uFxPackD;
            uniform vec4 uFxPackE;
            varying vec2 vTexSamplingCoord;

            float hash12(vec2 p) {
                vec3 p3 = fract(vec3(p.xyx) * 0.1031);
                p3 += dot(p3, p3.yzx + 33.33);
                return fract((p3.x + p3.y) * p3.z);
            }

            void main() {
                vec2 uv = vTexSamplingCoord;
                vec4 original = texture2D(uTexSampler, uv);

                if (uMaskOpts.z > 0.0 && uv.x < uMaskOpts.z) {
                    gl_FragColor = original;
                    return;
                }

                // Prism Kaleidoscope mirror fold
                if (uFxPackC.x > 0.001) {
                    vec2 kc = uv - 0.5;
                    float segs = floor(mix(4.0, 12.0, uParamA));
                    float ang = atan(kc.y, kc.x) + uTime * mix(0.2, 1.5, uParamB);
                    float r = length(kc);
                    float slice = 6.2831853 / segs;
                    ang = mod(ang, slice);
                    ang = abs(ang - slice * 0.5);
                    vec2 kUv = vec2(cos(ang), sin(ang)) * r + 0.5;
                    uv = mix(uv, kUv, uFxPackC.x);
                }

                // Fisheye Wide barrel warp
                if (uFxPackC.y > 0.001) {
                    vec2 fc = (uv - 0.5) * 2.0;
                    float r = length(fc);
                    float power = 1.0 + uFxPackC.y * mix(0.6, 1.6, uParamA);
                    float rn = pow(clamp(r, 0.0001, 1.414), power);
                    vec2 fUv = 0.5 + normalize(fc + vec2(0.0001)) * rn * 0.5;
                    uv = mix(uv, fUv, uFxPackC.y);
                }

                // Lens distortion
                if (uLensDistort > 0.001) {
                    vec2 centered = uv - 0.5;
                    float r2 = dot(centered, centered);
                    uv = 0.5 + centered * (1.0 + uLensDistort * (0.3 + uParamA * 0.4) * r2);
                }

                // Wave Ripple UV Warp
                if (uWaveRipple > 0.001) {
                    float freq = mix(10.0, 32.0, uParamA);
                    float spd = mix(3.0, 9.0, uParamB);
                    uv.x += sin(uv.y * freq + uTime * spd) * 0.025 * uWaveRipple;
                    uv.y += cos(uv.x * freq + uTime * spd * 0.8) * 0.015 * uWaveRipple;
                }

                // VHS Tape Tracking wobble
                if (uFxPackA.y > 0.001) {
                    float trackBand = smoothstep(0.08, 0.0, abs(uv.y - fract(uTime * mix(0.18, 0.55, uParamB))));
                    uv.x += sin(uv.y * 90.0 + uTime * 28.0) * 0.018 * trackBand * uFxPackA.y;
                    uv.x += (hash12(vec2(floor(uv.y * 120.0), floor(uTime * 24.0))) - 0.5) * 0.012 * uFxPackA.y;
                }

                // Pixelate Mosaic snap
                if (uFxPackD.y > 0.001) {
                    float blocks = mix(140.0, 24.0, clamp(uFxPackD.y * mix(0.5, 1.2, uParamA), 0.0, 1.0));
                    vec2 pUv = (floor(uv * blocks) + 0.5) / blocks;
                    uv = mix(uv, pUv, mix(0.5, 1.0, uParamB));
                }

                // Pixel Sort directional streak
                if (uPixelSort > 0.001) {
                    float baseLuma = dot(original.rgb, vec3(0.299, 0.587, 0.114));
                    if (baseLuma > mix(0.35, 0.72, uParamA)) {
                        uv.x += (baseLuma - 0.4) * mix(0.06, 0.22, uParamB) * uPixelSort;
                    }
                }

                // Digital glitch horizontal scanlines
                if (uGlitch > 0.001) {
                    float bandScale = mix(18.0, 44.0, uParamA);
                    float band = floor(uv.y * bandScale + uTime * 12.0);
                    float n = hash12(vec2(band, floor(uTime * 16.0)));
                    if (n > (1.0 - uGlitch * 0.45)) {
                        uv.x += (n - 0.5) * mix(0.05, 0.14, uParamB) * uGlitch;
                    }
                }

                vec2 safeUv = clamp(uv, 0.001, 0.999);
                vec4 baseSample = texture2D(uTexSampler, safeUv);
                vec3 col = baseSample.rgb;

                // Tilt-Shift selective band blur & Dreamy Orton Soft Focus
                float tsBlur = 0.0;
                if (uFxPackE.x > 0.001) {
                    float bandDist = abs(safeUv.y - mix(0.25, 0.75, uParamA));
                    tsBlur = smoothstep(0.10, mix(0.25, 0.45, uParamB), bandDist) * uFxPackE.x * 0.85;
                }
                float dreamy = uFxPackD.x;

                // Blur / Zoom blur / Glow / Edge Detect / Tilt-Shift / Dreamy tap sampling
                if (uBlur > 0.001 || uZoomBlur > 0.001 || uGlow > 0.001 || uSharpen > 0.001 || tsBlur > 0.001 || dreamy > 0.001 || uFxPackB.w > 0.001) {
                    float radiusScale = mix(0.6, 1.8, uParamA);
                    float tap = max(0.0028, 0.0045 * radiusScale * max(max(uBlur, uZoomBlur), max(max(uGlow * 0.9, tsBlur), dreamy)));
                    vec2 dirToCenter = safeUv - 0.5;
                    vec3 cR = texture2D(uTexSampler, clamp(safeUv + vec2(tap, 0.0), 0.0, 1.0)).rgb;
                    vec3 cL = texture2D(uTexSampler, clamp(safeUv - vec2(tap, 0.0), 0.0, 1.0)).rgb;
                    vec3 cU = texture2D(uTexSampler, clamp(safeUv + vec2(0.0, tap), 0.0, 1.0)).rgb;
                    vec3 cD = texture2D(uTexSampler, clamp(safeUv - vec2(0.0, tap), 0.0, 1.0)).rgb;
                    vec3 acc = (cR + cL + cU + cD) * 0.25;
                    if (uBlur > 0.001) {
                        col = mix(col, acc, clamp(uBlur, 0.0, 1.0));
                    }
                    if (tsBlur > 0.001) {
                        col = mix(col, acc, clamp(tsBlur, 0.0, 1.0));
                    }
                    if (dreamy > 0.001) {
                        vec3 orton = 1.0 - (1.0 - col) * (1.0 - acc * 0.85);
                        col = mix(col, orton, clamp(dreamy * mix(0.4, 0.9, uParamA), 0.0, 1.0));
                    }
                    if (uZoomBlur > 0.001) {
                        vec3 zb = texture2D(uTexSampler, clamp(safeUv - dirToCenter * 0.03 * radiusScale * uZoomBlur, 0.0, 1.0)).rgb;
                        col = mix(col, (col + zb) * 0.5, uZoomBlur * 0.65);
                    }
                    if (uSharpen > 0.001) {
                        col = col + (col - acc) * (uSharpen * mix(0.8, 2.2, uParamB));
                    }
                    if (uGlow > 0.001) {
                        vec3 bloom = max(acc - vec3(mix(0.6, 0.3, uParamA)), vec3(0.0));
                        col += bloom * (uGlow * mix(1.0, 2.4, uParamB));
                    }
                    if (uFxPackB.w > 0.001) {
                        float edgeMag = length(cR - cL) + length(cU - cD);
                        vec3 neonEdge = vec3(0.22, 0.74, 0.98) * smoothstep(mix(0.08, 0.35, 1.0 - uParamA), 0.65, edgeMag) * mix(1.5, 3.2, uParamB);
                        col = mix(col, col * 0.25 + neonEdge, uFxPackB.w);
                    }
                }

                // RGB Split / Chromatic aberration / VHS bleed
                float splitDrive = max(uRgbSplit, uFxPackA.y * 0.45);
                if (splitDrive > 0.001) {
                    float shift = mix(0.006, 0.024, uParamA) * splitDrive;
                    float r = texture2D(uTexSampler, clamp(safeUv + vec2(shift, 0.0), 0.0, 1.0)).r;
                    float b = texture2D(uTexSampler, clamp(safeUv - vec2(shift, 0.0), 0.0, 1.0)).b;
                    col = vec3(r, col.g, b);
                }

                // Colour Grading: Exposure, Contrast, Lift/Gamma/Gain, Shadows/Highlights, Temp/Tint, Saturation & Vibrance
                col *= exp2(uExposure);
                col += uLiftGammaGain.x * (1.0 - col) * 0.45; // Lift shadows R/tonal
                col = pow(clamp(col, 0.0001, 1.0), vec3(clamp(1.0 - uLiftGammaGain.y * 0.6, 0.5, 1.6))); // Gamma
                col *= (1.0 + uLiftGammaGain.z * 0.45); // Gain highlights
                float baseLum = dot(col, vec3(0.299, 0.587, 0.114));
                col += uGradeExtra.x * (1.0 - smoothstep(0.0, 0.55, baseLum)) * 0.32; // Shadows
                col += uGradeExtra.y * smoothstep(0.45, 1.0, baseLum) * 0.32; // Highlights
                col = (col - 0.5) * uContrast + 0.5;
                col.r += uTemperature * 0.14;
                col.b -= uTemperature * 0.14;
                col.g += uTint * 0.10;
                float luma = dot(col, vec3(0.299, 0.587, 0.114));
                float maxCh = max(col.r, max(col.g, col.b));
                float minCh = min(col.r, min(col.g, col.b));
                float satAmt = maxCh - minCh;
                float vibranceBoost = 1.0 + uGradeExtra.z * (1.0 - satAmt);
                col = mix(vec3(luma), col, uSaturation * vibranceBoost);

                // Blend Mode tonal curve styling
                if (uBlendMode > 0.5 && uBlendMode < 1.5) {
                    col = col * col; // Multiply deepen
                } else if (uBlendMode >= 1.5 && uBlendMode < 2.5) {
                    col = 1.0 - (1.0 - col) * (1.0 - col * 0.5); // Screen lift
                } else if (uBlendMode >= 2.5 && uBlendMode < 3.5) {
                    col = clamp(col * 1.25 + 0.05, 0.0, 1.0); // Add energy
                } else if (uBlendMode >= 3.5) {
                    col = mix(col, (col - 0.5) * 1.45 + 0.5, 0.65); // Overlay contrast
                }

                // Stylized Colour Shaders (Vaporwave, Duotone, Thermal, Negative, Posterize, Old Cinema, Solarize, Sunset)
                if (uFxPackA.x > 0.001) { // Vaporwave 84
                    vec3 vw = mix(vec3(0.14, 0.05, 0.32), vec3(0.98, 0.28, 0.72), smoothstep(0.15, 0.65, luma));
                    vw = mix(vw, vec3(0.22, 0.88, 0.96), smoothstep(0.60, 0.95, luma));
                    col = mix(col, vw, uFxPackA.x * mix(0.45, 0.92, uParamA));
                }
                if (uFxPackA.w > 0.001) { // Duotone
                    vec3 darkCol = mix(vec3(0.06, 0.08, 0.22), vec3(0.22, 0.04, 0.14), uParamA);
                    vec3 hiCol = mix(vec3(0.22, 0.84, 0.98), vec3(0.98, 0.65, 0.24), uParamA);
                    col = mix(col, mix(darkCol, hiCol, smoothstep(0.15, 0.88, luma)), uFxPackA.w);
                }
                if (uFxPackB.x > 0.001) { // Thermal
                    float heat = clamp(luma + (uParamA - 0.5) * 0.35, 0.0, 1.0);
                    vec3 therm = mix(vec3(0.05, 0.05, 0.45), vec3(0.85, 0.10, 0.35), smoothstep(0.0, 0.55, heat));
                    therm = mix(therm, vec3(1.0, 0.92, 0.25), smoothstep(0.55, 1.0, heat));
                    col = mix(col, therm, uFxPackB.x * mix(0.4, 1.0, uParamB));
                }
                if (uFxPackB.y > 0.001) { // Negative
                    col = mix(col, 1.0 - col, uFxPackB.y * mix(0.4, 1.0, uParamB));
                }
                if (uFxPackB.z > 0.001) { // Cel Posterize
                    float levels = floor(mix(8.0, 3.0, uParamA));
                    vec3 post = floor(col * levels + 0.5) / levels;
                    col = mix(col, post, uFxPackB.z);
                }
                if (uFxPackD.z > 0.001) { // Solarize Curve
                    float thr = mix(0.3, 0.7, uParamA);
                    vec3 sol = mix(col, 1.0 - col, step(vec3(thr), col));
                    col = mix(col, sol, uFxPackD.z * mix(0.45, 0.95, uParamB));
                }
                if (uFxPackC.z > 0.001) { // Old Cinema 1920
                    vec3 sepia = vec3(dot(col, vec3(0.393, 0.769, 0.189)), dot(col, vec3(0.349, 0.686, 0.168)), dot(col, vec3(0.272, 0.534, 0.131)));
                    float scratch = step(0.992, hash12(vec2(floor(safeUv.x * 240.0), floor(uTime * 14.0))));
                    float flicker = 0.90 + 0.10 * sin(uTime * 31.0);
                    col = mix(col, sepia * flicker + vec3(scratch * 0.28 * uParamB), uFxPackC.z);
                }
                if (uFxPackE.y > 0.001) { // Sunset Warmth
                    float horizon = smoothstep(0.0, 0.85, 1.0 - safeUv.y);
                    col = mix(col, col * vec3(1.18, 0.94, 0.78) + vec3(0.22, 0.08, 0.02) * horizon, uFxPackE.y * 0.75);
                }

                // AMV Manga Flash & Impact Flash & Strobe Pulse
                if (uMangaFlash > 0.001) {
                    float bw = step(mix(0.35, 0.65, uParamA), luma);
                    float pulse = abs(sin(uTime * 18.0));
                    vec3 manga = mix(vec3(bw), vec3(1.0 - bw), pulse * mix(0.3, 0.9, uParamB));
                    col = mix(col, manga, clamp(uMangaFlash, 0.0, 1.0));
                }
                if (uFlash > 0.001) {
                    float flashPulse = exp(-fract(uTime * 1.5) * mix(2.5, 6.5, uParamA));
                    col = mix(col, vec3(1.0, 0.97, 1.0), clamp(uFlash * flashPulse * 0.85, 0.0, 1.0));
                }
                if (uFxPackE.w > 0.001) { // Strobe Beat Pulse
                    float strobe = 0.5 + 0.5 * sin(uTime * mix(10.0, 28.0, uParamA));
                    col *= mix(1.0, mix(0.25, 1.45, strobe), uFxPackE.w * mix(0.5, 1.0, uParamB));
                }

                // Anime radial speed lines & Manga Crosshatch
                if (uSpeedLines > 0.001) {
                    vec2 d = safeUv - 0.5;
                    float ang = atan(d.y, d.x);
                    float dist = length(d);
                    float lineDensity = mix(28.0, 64.0, uParamA);
                    float streak = smoothstep(0.65, 0.98, sin(ang * lineDensity + uTime * 20.0));
                    float radialMask = smoothstep(mix(0.15, 0.35, uParamB), 0.55, dist);
                    col += vec3(0.75, 0.88, 1.0) * streak * radialMask * (uSpeedLines * 0.72);
                }
                if (uFxPackD.w > 0.001) { // Manga Crosshatch
                    float freqH = mix(80.0, 180.0, uParamA);
                    float h1 = step(0.35, fract((safeUv.x + safeUv.y) * freqH));
                    float h2 = step(0.35, fract((safeUv.x - safeUv.y) * freqH));
                    float shade = luma < 0.35 ? min(h1, h2) : (luma < 0.62 ? h1 : 1.0);
                    col = mix(col, vec3(mix(0.10, 0.96, shade)), uFxPackD.w * mix(0.5, 0.9, uParamB));
                }

                // Echo Trail ghost offset taps
                if (uEchoTrail > 0.001) {
                    float off = mix(0.012, 0.045, uParamA) * uEchoTrail;
                    vec3 echoA = texture2D(uTexSampler, clamp(safeUv - vec2(off, 0.0), 0.0, 1.0)).rgb;
                    vec3 echoB = texture2D(uTexSampler, clamp(safeUv - vec2(off * 2.0, 0.0), 0.0, 1.0)).rgb;
                    col = mix(col, max(col, mix(echoA, echoB, 0.45)), uEchoTrail * mix(0.35, 0.75, uParamB));
                }

                // Light leak, Anamorphic Streak, Gold Glint & Cyber HUD Grid
                if (uLightLeak > 0.001) {
                    float leak = smoothstep(0.85, 0.0, length(safeUv - vec2(0.15, 0.18)));
                    col += mix(vec3(0.55, 0.36, 0.96), vec3(0.98, 0.55, 0.25), uParamA) * leak * uLightLeak * 0.65;
                }
                if (uFxPackA.z > 0.001) { // Anamorphic Streak
                    float streakBand = exp(-abs(safeUv.y - 0.5) * mix(16.0, 6.0, uParamA));
                    col += mix(vec3(0.22, 0.74, 0.98), vec3(0.65, 0.35, 0.98), uParamB) * streakBand * max(luma - 0.35, 0.0) * uFxPackA.z * 1.4;
                }
                if (uFxPackC.w > 0.001) { // Gold Glint
                    float sparkle = smoothstep(mix(0.55, 0.85, uParamA), 1.0, luma);
                    float star = exp(-abs(fract(safeUv.x * 12.0) - 0.5) * 14.0) * exp(-abs(fract(safeUv.y * 12.0) - 0.5) * 14.0);
                    col += vec3(1.0, 0.82, 0.32) * (sparkle * 0.45 + star * sparkle * 1.2) * uFxPackC.w * mix(0.6, 1.3, uParamB);
                }
                if (uFxPackE.z > 0.001) { // Cyber HUD Grid
                    float scaleG = mix(10.0, 26.0, uParamA);
                    vec2 g = abs(fract(safeUv * scaleG) - 0.5);
                    float lineG = step(0.47, max(g.x, g.y));
                    col += vec3(0.22, 0.74, 0.98) * lineG * uFxPackE.z * (0.45 + 0.35 * sin(uTime * 4.0));
                }

                // Anamorphic Lens Flare
                if (uLensFlare > 0.001) {
                    vec2 sun = vec2(mix(0.2, 0.85, uParamA), 0.26);
                    float dSun = length(safeUv - sun);
                    float core = exp(-dSun * mix(9.0, 4.5, uParamB));
                    float streakH = exp(-abs(safeUv.y - sun.y) * 28.0) * exp(-abs(safeUv.x - sun.x) * 2.5);
                    col += (vec3(0.75, 0.88, 1.0) * core + vec3(0.55, 0.36, 0.98) * streakH) * uLensFlare * 0.85;
                }

                // Warm Film Halation
                if (uHalation > 0.001) {
                    float spread = mix(0.004, 0.015, uParamA);
                    vec3 haloTap = texture2D(uTexSampler, clamp(safeUv + vec2(spread, spread), 0.0, 1.0)).rgb;
                    float bright = max(dot(haloTap, vec3(0.299, 0.587, 0.114)) - 0.62, 0.0);
                    col += vec3(1.0, 0.28, 0.16) * bright * (uHalation * mix(1.0, 2.5, uParamB));
                }

                // CRT Scanlines
                if (uScanlines > 0.001) {
                    float lines = 0.5 + 0.5 * sin(safeUv.y * mix(220.0, 560.0, uParamA));
                    col *= mix(1.0, mix(0.55, 1.0, lines), uScanlines * mix(0.45, 0.95, uParamB));
                }

                // Manga Halftone Dot Screen
                if (uHalftone > 0.001) {
                    float scaleDots = mix(55.0, 130.0, uParamA);
                    vec2 grid = fract(safeUv * scaleDots) - 0.5;
                    float dotDist = length(grid);
                    float tone = step(dotDist, (1.0 - luma) * 0.58);
                    vec3 ink = mix(vec3(0.95, 0.96, 0.99), vec3(0.07, 0.08, 0.12), tone);
                    col = mix(col, ink, uHalftone * mix(0.45, 0.92, uParamB));
                }

                // Film grain
                if (uGrain > 0.001) {
                    float gn = (hash12(safeUv * mix(260.0, 520.0, uParamA) + uTime * 37.0) - 0.5) * (0.24 * uGrain);
                    col += gn;
                }

                // Vignette
                if (uVignette > 0.001) {
                    float d = distance(safeUv, vec2(0.5));
                    float vig = smoothstep(mix(0.95, 0.62, uParamA), 0.25, d);
                    col *= mix(1.0, vig, clamp(uVignette, 0.0, 1.0));
                }

                // Keying alpha / Auto Remove Background & Chroma Key matte extraction
                float alpha = baseSample.a * clamp(uOpacity, 0.05, 1.0);
                if (uChromaKey > 0.001) {
                    if (uParamB >= 0.50) {
                        // Adaptive border-sampled subject cutout + spill suppression
                        vec3 bgTopL = texture2D(uTexSampler, vec2(0.03, 0.04)).rgb;
                        vec3 bgTopR = texture2D(uTexSampler, vec2(0.97, 0.04)).rgb;
                        vec3 bgBotL = texture2D(uTexSampler, vec2(0.03, 0.94)).rgb;
                        vec3 bgBotR = texture2D(uTexSampler, vec2(0.97, 0.94)).rgb;
                        vec3 avgBorder = (bgTopL + bgTopR + bgBotL + bgBotR) * 0.25;
                        float dCorner = min(
                            min(distance(col, bgTopL), distance(col, bgTopR)),
                            min(distance(col, bgBotL), distance(col, bgBotR))
                        );
                        float dAvg = distance(col, avgBorder);
                        float distBg = min(dCorner, dAvg);
                        float centerBias = smoothstep(0.68, 0.14, length(safeUv - vec2(0.5, 0.48)));
                        float thr = mix(0.14, 0.52, clamp(uParamA, 0.05, 0.95)) * clamp(uChromaKey, 0.35, 1.2);
                        float matte = smoothstep(thr * 0.72, thr + 0.14, distBg + centerBias * 0.22);
                        col = mix(vec3(0.03, 0.04, 0.06), col, matte);
                        alpha *= matte;
                    } else {
                        float greenDist = length(col - vec3(0.05, 0.85, 0.15));
                        float blueDist = length(col - vec3(0.08, 0.25, 0.90));
                        float keyDist = min(greenDist, blueDist * 1.12);
                        float matte = smoothstep(0.22 * uParamA * uChromaKey, 0.55 * uParamA * uChromaKey + 0.08, keyDist);
                        alpha *= matte;
                    }
                }
                if (uLumaKey > 0.001) {
                    alpha *= smoothstep(uLumaKey * 0.5, uLumaKey * 0.5 + 0.15, luma);
                }

                // Mask vignette / feather cutout
                if (uMaskEnabled > 0.5) {
                    vec2 mCenter = uMaskBounds.xy;
                    vec2 mHalf = max(uMaskBounds.zw * 0.5, vec2(0.02));
                    vec2 rel = abs(safeUv - mCenter) / mHalf;
                    float distMask = uMaskEllipse > 0.5 ? length(rel) : max(rel.x, rel.y);
                    float inside = 1.0 - smoothstep(1.0 - max(uMaskOpts.x, 0.01), 1.0 + max(uMaskOpts.x, 0.01), distMask);
                    if (uMaskOpts.y > 0.5) inside = 1.0 - inside;
                    col *= inside;
                    alpha *= inside;
                }

                col *= clamp(uOpacity, 0.05, 1.0);
                gl_FragColor = vec4(clamp(col, 0.0, 1.0), alpha);
            }
        """
    }
}

@OptIn(UnstableApi::class)
object KairoVideoEffectFactory {

    fun buildEffectsForClip(
        context: Context,
        clip: TimelineClip,
        targetWidth: Int,
        targetHeight: Int,
        sideBySideCompare: Boolean,
        compareSplitFraction: Float,
        soloEffectId: String? = null,
        adjustmentLayers: List<TimelineClip> = emptyList(),
    ): List<Effect> {
        val effects = mutableListOf<Effect>()

        // Crop if set
        val tr = clip.transform
        if (tr.cropLeft > 0f || tr.cropRight > 0f || tr.cropTop > 0f || tr.cropBottom > 0f) {
            val left = (-1f + tr.cropLeft * 2f).coerceIn(-1f, 0.8f)
            val right = (1f - tr.cropRight * 2f).coerceIn(left + 0.1f, 1f)
            val bottom = (-1f + tr.cropBottom * 2f).coerceIn(-1f, 0.8f)
            val top = (1f - tr.cropTop * 2f).coerceIn(bottom + 0.1f, 1f)
            effects.add(Crop(left, right, bottom, top))
        }

        // Static / Keyframeable Matrix Transformation (pos, scale, rotation, AMV beat shake)
        val shakeIntensity = (clip.effects + adjustmentLayers.flatMap { it.effects })
            .firstOrNull { it.enabled && it.type == EffectType.ANIME_SHAKE }?.intensity ?: 0f
        if (clip.keyframes.isNotEmpty() || shakeIntensity > 0f ||
            tr.posX != 0f || tr.posY != 0f || tr.scaleX != 1f || tr.scaleY != 1f ||
            tr.rotationDeg != 0f || tr.flipHorizontal
        ) {
            effects.add(MatrixTransformation { presentationTimeUs ->
                val timeMs = presentationTimeUs / 1_000L
                val evalScale = TimelineEngine.evaluateKeyframeValue(clip.keyframes, KeyframeProperty.SCALE, timeMs, tr.scaleX)
                val evalRot = TimelineEngine.evaluateKeyframeValue(clip.keyframes, KeyframeProperty.ROTATION, timeMs, tr.rotationDeg)
                val evalPosX = TimelineEngine.evaluateKeyframeValue(clip.keyframes, KeyframeProperty.POS_X, timeMs, tr.posX)
                val evalPosY = TimelineEngine.evaluateKeyframeValue(clip.keyframes, KeyframeProperty.POS_Y, timeMs, tr.posY)

                val shakeX = if (shakeIntensity > 0f) sin(timeMs * 0.055f) * 0.045f * shakeIntensity else 0f
                val shakeY = if (shakeIntensity > 0f) sin(timeMs * 0.072f + 1.1f) * 0.045f * shakeIntensity else 0f

                Matrix().apply {
                    val flipFactor = if (tr.flipHorizontal) -1f else 1f
                    postScale(evalScale * flipFactor, evalScale * (tr.scaleY / tr.scaleX.coerceAtLeast(0.01f)))
                    postRotate(evalRot)
                    postTranslate(evalPosX + shakeX, evalPosY + shakeY)
                }
            })
        } else if (tr.rotationDeg != 0f) {
            effects.add(ScaleAndRotateTransformation.Builder().setRotationDegrees(tr.rotationDeg).build())
        }

        // Custom OpenGL ES shader pipeline (only attach when non-identity for maximum preview & export speed)
        val shaderParams = KairoShaderParams.fromClip(
            clip = clip,
            sideBySideCompare = sideBySideCompare,
            compareSplitFraction = compareSplitFraction,
            soloEffectId = soloEffectId,
            adjustmentLayers = adjustmentLayers,
        )
        if (!shaderParams.isIdentity()) {
            effects.add(KairoCompositeGlEffect(shaderParams))
        }

        // Text / Caption overlay if this clip carries text
        clip.textConfig?.let { textCfg ->
            if (textCfg.text.isNotBlank()) {
                val bmp = renderTextOverlayBitmap(context, textCfg, targetWidth, targetHeight)
                effects.add(OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(bmp))))
            }
        }

        // Normalize frame presentation dimensions
        if (targetHeight > 0) {
            effects.add(Presentation.createForHeight(targetHeight))
        }
        return effects
    }

    fun renderTextOverlayBitmap(
        context: Context,
        config: TextLayerConfig,
        width: Int,
        height: Int,
    ): Bitmap {
        val safeW = width.coerceIn(320, 1920)
        val safeH = height.coerceIn(180, 1080)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val fontRes = when (config.fontName) {
            "Inter" -> R.font.inter
            "JetBrains Mono" -> R.font.jetbrains_mono
            else -> R.font.space_grotesk
        }
        val customTypeface = runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull()
            ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = (config.fontSizeSp * (safeH / 540f)).coerceIn(20f, 160f)
            typeface = Typeface.create(customTypeface, Typeface.BOLD)
            letterSpacing = config.letterSpacingEm
            color = config.textColorHex.toInt()
            if (config.shadowRadius > 0f) {
                setShadowLayer(config.shadowRadius, 0f, 4f, Color.argb(190, 10, 12, 18))
            }
            if (config.useGradient) {
                shader = LinearGradient(
                    0f,
                    0f,
                    safeW * 0.7f,
                    0f,
                    config.textColorHex.toInt(),
                    config.accentColorHex.toInt(),
                    Shader.TileMode.CLAMP,
                )
            }
        }

        val maxTextW = (safeW * 0.84f).toInt().coerceAtLeast(100)
        val displayCopy = if (config.wordByWordCaptions) {
            config.text.split(" ").filter { it.isNotBlank() }.joinToString("  •  ")
        } else {
            config.text
        }
        val layoutAlign = when (config.alignment) {
            "LEFT" -> Layout.Alignment.ALIGN_NORMAL
            "RIGHT" -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_CENTER
        }
        val layout = StaticLayout.Builder.obtain(displayCopy, 0, displayCopy.length, textPaint, maxTextW)
            .setAlignment(layoutAlign)
            .build()

        canvas.save()
        val x = when (config.alignment) {
            "LEFT" -> safeW * 0.08f
            "RIGHT" -> (safeW * 0.92f - layout.width).coerceAtLeast(safeW * 0.08f)
            else -> (safeW - layout.width) / 2f
        }
        val anchorFrac = when (config.verticalPosition) {
            "TOP" -> 0.16f
            "CENTER" -> 0.50f
            "LOWER_THIRD" -> 0.68f
            else -> 0.80f
        }
        val y = (safeH * anchorFrac - layout.height / 2f).coerceIn(12f, (safeH - layout.height - 12f).coerceAtLeast(12f))
        canvas.translate(x, y)

        // Pseudo-3D depth extrusion layers
        if (config.pseudo3dDepth > 0.02f) {
            val depthSteps = (config.pseudo3dDepth * 8).toInt().coerceIn(1, 6)
            val depthPaint = TextPaint(textPaint).apply {
                shader = null
                clearShadowLayer()
                color = Color.argb(140, 62, 38, 128)
            }
            val depthLayout = StaticLayout.Builder.obtain(displayCopy, 0, displayCopy.length, depthPaint, maxTextW)
                .setAlignment(layoutAlign)
                .build()
            for (step in depthSteps downTo 1) {
                canvas.save()
                canvas.translate(step * 1.8f, step * 2.2f)
                depthLayout.draw(canvas)
                canvas.restore()
            }
        }

        if (config.outlineWidth > 0f) {
            val strokePaint = TextPaint(textPaint).apply {
                shader = null
                style = Paint.Style.STROKE
                strokeWidth = config.outlineWidth * 2f
                color = Color.argb(230, 14, 16, 22)
            }
            val strokeLayout = StaticLayout.Builder.obtain(displayCopy, 0, displayCopy.length, strokePaint, maxTextW)
                .setAlignment(layoutAlign)
                .build()
            strokeLayout.draw(canvas)
        }
        layout.draw(canvas)
        canvas.restore()
        return bitmap
    }
}
