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
    companion object {
        fun fromClip(
            clip: TimelineClip,
            sideBySideCompare: Boolean,
            compareSplitFraction: Float,
            soloEffectId: String? = null,
            adjustmentLayers: List<TimelineClip> = emptyList(),
        ): KairoShaderParams {
            val grade: ColourGradeConfig = clip.colourGrade
            val clipFx: List<EffectNode> = clip.effects.filter { it.enabled }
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
            val lutContrast = when (effectiveLutName) {
                "Icy Graphite" -> 0.14f
                "AMV Crimson" -> 0.22f
                "Cyber Violet" -> 0.16f
                "Cyber Neon" -> 0.20f
                else -> 0f
            }
            val lutTemp = when (effectiveLutName) {
                "Icy Graphite" -> -0.18f
                "AMV Crimson" -> 0.20f
                "Cyber Violet" -> -0.10f
                else -> 0f
            }
            val adjExposure = adjustmentLayers.sumOf { it.colourGrade.exposure.toDouble() }.toFloat()
            val adjTemp = adjustmentLayers.sumOf { it.colourGrade.temperature.toDouble() }.toFloat()

            return KairoShaderParams(
                exposure = (grade.exposure + adjExposure).coerceIn(-1.5f, 1.5f),
                contrast = (grade.contrast + lutContrast).coerceIn(0.4f, 2.2f),
                saturation = grade.saturation,
                temperature = (grade.temperature + adjTemp + lutTemp).coerceIn(-1f, 1f),
                tint = grade.tint,
                shadows = grade.shadows,
                highlights = grade.highlights,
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

                // Blur / Zoom blur / Glow tap sampling scaled by uParamA/B
                if (uBlur > 0.001 || uZoomBlur > 0.001 || uGlow > 0.001 || uSharpen > 0.001) {
                    float radiusScale = mix(0.6, 1.8, uParamA);
                    float tap = 0.0045 * radiusScale * max(max(uBlur, uZoomBlur), uGlow * 0.9);
                    vec2 dirToCenter = safeUv - 0.5;
                    vec3 acc = vec3(0.0);
                    acc += texture2D(uTexSampler, clamp(safeUv + vec2(tap, 0.0), 0.0, 1.0)).rgb;
                    acc += texture2D(uTexSampler, clamp(safeUv - vec2(tap, 0.0), 0.0, 1.0)).rgb;
                    acc += texture2D(uTexSampler, clamp(safeUv + vec2(0.0, tap), 0.0, 1.0)).rgb;
                    acc += texture2D(uTexSampler, clamp(safeUv - vec2(0.0, tap), 0.0, 1.0)).rgb;
                    acc *= 0.25;
                    if (uBlur > 0.001) {
                        col = mix(col, acc, clamp(uBlur, 0.0, 1.0));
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
                }

                // RGB Split / Chromatic aberration
                if (uRgbSplit > 0.001) {
                    float shift = mix(0.006, 0.024, uParamA) * uRgbSplit;
                    float r = texture2D(uTexSampler, clamp(safeUv + vec2(shift, 0.0), 0.0, 1.0)).r;
                    float b = texture2D(uTexSampler, clamp(safeUv - vec2(shift, 0.0), 0.0, 1.0)).b;
                    col = vec3(r, col.g, b);
                }

                // Colour Grading
                col *= exp2(uExposure);
                col = (col - 0.5) * uContrast + 0.5;
                col.r += uTemperature * 0.14;
                col.b -= uTemperature * 0.14;
                col.g += uTint * 0.10;
                float luma = dot(col, vec3(0.299, 0.587, 0.114));
                col = mix(vec3(luma), col, uSaturation);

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

                // AMV Manga Flash & Impact Flash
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

                // Anime radial speed lines
                if (uSpeedLines > 0.001) {
                    vec2 d = safeUv - 0.5;
                    float ang = atan(d.y, d.x);
                    float dist = length(d);
                    float lineDensity = mix(28.0, 64.0, uParamA);
                    float streak = smoothstep(0.65, 0.98, sin(ang * lineDensity + uTime * 20.0));
                    float radialMask = smoothstep(mix(0.15, 0.35, uParamB), 0.55, dist);
                    col += vec3(0.75, 0.88, 1.0) * streak * radialMask * (uSpeedLines * 0.72);
                }

                // Echo Trail ghost offset taps
                if (uEchoTrail > 0.001) {
                    float off = mix(0.012, 0.045, uParamA) * uEchoTrail;
                    vec3 echoA = texture2D(uTexSampler, clamp(safeUv - vec2(off, 0.0), 0.0, 1.0)).rgb;
                    vec3 echoB = texture2D(uTexSampler, clamp(safeUv - vec2(off * 2.0, 0.0), 0.0, 1.0)).rgb;
                    col = mix(col, max(col, mix(echoA, echoB, 0.45)), uEchoTrail * mix(0.35, 0.75, uParamB));
                }

                // Light leak
                if (uLightLeak > 0.001) {
                    float leak = smoothstep(0.85, 0.0, length(safeUv - vec2(0.15, 0.18)));
                    col += mix(vec3(0.55, 0.36, 0.96), vec3(0.98, 0.55, 0.25), uParamA) * leak * uLightLeak * 0.65;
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

                // Keying alpha / matte simulation
                float alpha = baseSample.a * clamp(uOpacity, 0.05, 1.0);
                if (uChromaKey > 0.001) {
                    float greenDist = length(col - vec3(0.05, 0.85, 0.15));
                    alpha *= smoothstep(0.25 * uChromaKey, 0.55 * uChromaKey + 0.05, greenDist);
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

        // Custom OpenGL ES shader pipeline (colour grade + effects + adjustment layers + mask + opacity + side-by-side wipe)
        val shaderParams = KairoShaderParams.fromClip(
            clip = clip,
            sideBySideCompare = sideBySideCompare,
            compareSplitFraction = compareSplitFraction,
            soloEffectId = soloEffectId,
            adjustmentLayers = adjustmentLayers,
        )
        effects.add(KairoCompositeGlEffect(shaderParams))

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
        val layout = StaticLayout.Builder.obtain(displayCopy, 0, displayCopy.length, textPaint, maxTextW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()

        canvas.save()
        val x = (safeW - layout.width) / 2f
        val y = safeH * 0.76f - layout.height / 2f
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
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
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
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .build()
            strokeLayout.draw(canvas)
        }
        layout.draw(canvas)
        canvas.restore()
        return bitmap
    }
}
