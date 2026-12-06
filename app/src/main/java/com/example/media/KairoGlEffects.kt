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
import com.example.core.model.ColourGradeConfig
import com.example.core.model.EffectNode
import com.example.core.model.EffectType
import com.example.core.model.KeyframeProperty
import com.example.core.model.MaskConfig
import com.example.core.model.TextLayerConfig
import com.example.core.model.TimelineClip
import com.example.core.timeline.TimelineEngine
import kotlin.math.PI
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
    val flashAmount: Float = 0f,
    val mangaFlashAmount: Float = 0f,
    val speedLinesAmount: Float = 0f,
    val chromaKeyAmount: Float = 0f,
    val lumaKeyAmount: Float = 0f,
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
        ): KairoShaderParams {
            val grade: ColourGradeConfig = clip.colourGrade
            val fx: List<EffectNode> = clip.effects.filter { it.enabled }
            fun fxVal(type: EffectType): Float = fx.lastOrNull { it.type == type }?.intensity ?: 0f

            val blurMax = listOf(
                fxVal(EffectType.GAUSSIAN_BLUR),
                fxVal(EffectType.DIRECTIONAL_BLUR),
                fxVal(EffectType.MOTION_BLUR),
                fxVal(EffectType.RADIAL_BLUR),
            ).maxOrNull() ?: 0f

            val lutContrast = when (grade.lutName) {
                "Icy Graphite" -> 0.14f
                "AMV Crimson" -> 0.22f
                "Cyber Violet" -> 0.16f
                else -> 0f
            }
            val lutTemp = when (grade.lutName) {
                "Icy Graphite" -> -0.18f
                "AMV Crimson" -> 0.20f
                "Cyber Violet" -> -0.10f
                else -> 0f
            }

            return KairoShaderParams(
                exposure = grade.exposure,
                contrast = (grade.contrast + lutContrast).coerceIn(0.4f, 2.2f),
                saturation = grade.saturation,
                temperature = (grade.temperature + lutTemp).coerceIn(-1f, 1f),
                tint = grade.tint,
                shadows = grade.shadows,
                highlights = grade.highlights,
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
                flashAmount = maxOf(fxVal(EffectType.FLASH), fxVal(EffectType.IMPACT_FRAME)),
                mangaFlashAmount = fxVal(EffectType.MANGA_FLASH),
                speedLinesAmount = fxVal(EffectType.SPEED_LINES),
                chromaKeyAmount = fxVal(EffectType.CHROMA_KEY),
                lumaKeyAmount = fxVal(EffectType.LUMA_KEY),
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
            program.setFloatUniform("uFlash", params.flashAmount)
            program.setFloatUniform("uMangaFlash", params.mangaFlashAmount)
            program.setFloatUniform("uSpeedLines", params.speedLinesAmount)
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
            uniform float uFlash;
            uniform float uMangaFlash;
            uniform float uSpeedLines;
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
                    uv = 0.5 + centered * (1.0 + uLensDistort * 0.45 * r2);
                }

                // Digital glitch horizontal scanlines
                if (uGlitch > 0.001) {
                    float band = floor(uv.y * 28.0 + uTime * 12.0);
                    float n = hash12(vec2(band, floor(uTime * 16.0)));
                    if (n > (1.0 - uGlitch * 0.45)) {
                        uv.x += (n - 0.5) * 0.08 * uGlitch;
                    }
                }

                vec2 safeUv = clamp(uv, 0.001, 0.999);
                vec4 baseSample = texture2D(uTexSampler, safeUv);
                vec3 col = baseSample.rgb;

                // Blur / Zoom blur / Glow tap sampling
                if (uBlur > 0.001 || uZoomBlur > 0.001 || uGlow > 0.001 || uSharpen > 0.001) {
                    float tap = 0.0045 * max(max(uBlur, uZoomBlur), uGlow * 0.9);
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
                        vec3 zb = texture2D(uTexSampler, clamp(safeUv - dirToCenter * 0.03 * uZoomBlur, 0.0, 1.0)).rgb;
                        col = mix(col, (col + zb) * 0.5, uZoomBlur * 0.65);
                    }
                    if (uSharpen > 0.001) {
                        col = col + (col - acc) * (uSharpen * 1.4);
                    }
                    if (uGlow > 0.001) {
                        vec3 bloom = max(acc - vec3(0.45), vec3(0.0));
                        col += bloom * (uGlow * 1.6);
                    }
                }

                // RGB Split / Chromatic aberration
                if (uRgbSplit > 0.001) {
                    float shift = 0.012 * uRgbSplit;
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

                // AMV Manga Flash & Impact Flash
                if (uMangaFlash > 0.001) {
                    float bw = step(0.48, luma);
                    float pulse = abs(sin(uTime * 18.0));
                    vec3 manga = mix(vec3(bw), vec3(1.0 - bw), pulse * 0.65);
                    col = mix(col, manga, clamp(uMangaFlash, 0.0, 1.0));
                }
                if (uFlash > 0.001) {
                    float flashPulse = exp(-fract(uTime * 1.5) * 4.5);
                    col = mix(col, vec3(1.0, 0.97, 1.0), clamp(uFlash * flashPulse * 0.8, 0.0, 1.0));
                }

                // Anime radial speed lines
                if (uSpeedLines > 0.001) {
                    vec2 d = safeUv - 0.5;
                    float ang = atan(d.y, d.x);
                    float dist = length(d);
                    float streak = smoothstep(0.65, 0.98, sin(ang * 44.0 + uTime * 20.0));
                    float radialMask = smoothstep(0.22, 0.55, dist);
                    col += vec3(0.75, 0.88, 1.0) * streak * radialMask * (uSpeedLines * 0.7);
                }

                // Light leak
                if (uLightLeak > 0.001) {
                    float leak = smoothstep(0.85, 0.0, length(safeUv - vec2(0.15, 0.18)));
                    col += vec3(0.55, 0.36, 0.96) * leak * uLightLeak * 0.65;
                }

                // Film grain
                if (uGrain > 0.001) {
                    float gn = (hash12(safeUv * 400.0 + uTime * 37.0) - 0.5) * (0.22 * uGrain);
                    col += gn;
                }

                // Vignette
                if (uVignette > 0.001) {
                    float d = distance(safeUv, vec2(0.5));
                    float vig = smoothstep(0.78, 0.25, d);
                    col *= mix(1.0, vig, clamp(uVignette, 0.0, 1.0));
                }

                // Keying alpha / matte simulation
                float alpha = baseSample.a;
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

                gl_FragColor = vec4(clamp(col, 0.0, 1.0), alpha);
            }
        """
    }
}

@OptIn(UnstableApi::class)
object KairoVideoEffectFactory {

    fun buildEffectsForClip(
        clip: TimelineClip,
        targetWidth: Int,
        targetHeight: Int,
        sideBySideCompare: Boolean,
        compareSplitFraction: Float,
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
        val shakeIntensity = clip.effects.firstOrNull { it.enabled && it.type == EffectType.ANIME_SHAKE }?.intensity ?: 0f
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

        // Custom OpenGL ES shader pipeline (colour grade + effects + mask + side-by-side wipe)
        val shaderParams = KairoShaderParams.fromClip(clip, sideBySideCompare, compareSplitFraction)
        effects.add(KairoCompositeGlEffect(shaderParams))

        // Text / Caption overlay if this clip carries text
        clip.textConfig?.let { textCfg ->
            if (textCfg.text.isNotBlank()) {
                val bmp = renderTextOverlayBitmap(textCfg, targetWidth, targetHeight)
                effects.add(OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(bmp))))
            }
        }

        // Normalize frame presentation dimensions
        if (targetHeight > 0) {
            effects.add(Presentation.createForHeight(targetHeight))
        }
        return effects
    }

    fun renderTextOverlayBitmap(config: TextLayerConfig, width: Int, height: Int): Bitmap {
        val safeW = width.coerceIn(320, 1920)
        val safeH = height.coerceIn(180, 1080)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = (config.fontSizeSp * (safeH / 540f)).coerceIn(20f, 160f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = config.letterSpacingEm
            color = config.textColorHex.toInt()
            if (config.shadowRadius > 0f) {
                setShadowLayer(config.shadowRadius, 0f, 4f, Color.argb(180, 12, 14, 20))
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
        val layout = StaticLayout.Builder.obtain(config.text, 0, config.text.length, textPaint, maxTextW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()

        canvas.save()
        val x = (safeW - layout.width) / 2f
        val y = safeH * 0.76f - layout.height / 2f
        canvas.translate(x, y)

        if (config.outlineWidth > 0f) {
            val strokePaint = TextPaint(textPaint).apply {
                shader = null
                style = Paint.Style.STROKE
                strokeWidth = config.outlineWidth * 2f
                color = Color.argb(220, 16, 18, 24)
            }
            val strokeLayout = StaticLayout.Builder.obtain(config.text, 0, config.text.length, strokePaint, maxTextW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .build()
            strokeLayout.draw(canvas)
        }
        layout.draw(canvas)
        canvas.restore()
        return bitmap
    }
}
