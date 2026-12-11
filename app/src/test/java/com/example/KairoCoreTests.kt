package com.example

import com.example.auth.KairoAuthManager
import com.example.core.model.AiDirectorPlan
import com.example.core.model.AnimationBlueprintPayload
import com.example.core.model.AspectRatioPreset
import com.example.data.remote.CloudEcosystemRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import com.example.core.model.AudioMixConfig
import com.example.core.model.BlendModeType
import com.example.core.model.ClipTransform
import com.example.core.model.EffectNode
import com.example.core.model.EffectType
import com.example.core.model.InterpolationMode
import com.example.core.model.KairoViralEffectsCatalog
import com.example.core.model.KairoViralStyles
import com.example.core.model.KeyframePoint
import com.example.core.model.KeyframeProperty
import com.example.core.model.SpeedRampPoint
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TrackType
import com.example.core.model.ViralEffectTab
import com.example.core.model.WorkspaceDensityMode
import com.example.core.timeline.TimelineEngine
import com.example.data.local.AuditLogDao
import com.example.data.local.AuditLogEntity
import com.example.data.local.InstalledPluginEntity
import com.example.data.local.KAIRO_VELVET_MIDNIGHT_DISCORD_URL
import com.example.data.local.PluginDao
import com.example.media.AudioAnalysisHelper
import com.example.media.MediaAssetAnalyzer
import com.example.media.SfxPreset
import com.example.media.SfxSynthesizer
import com.example.plugins.PluginSandboxEngine
import com.example.security.KairoEncryptedVault
import com.example.security.KairoSecurityScanner
import com.example.security.ThreatSeverity
import com.example.updates.GitHubReleasesUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakePluginDao : PluginDao {
    private val items = MutableStateFlow<List<InstalledPluginEntity>>(emptyList())
    override fun observeAll(): Flow<List<InstalledPluginEntity>> = items
    override suspend fun getAll(): List<InstalledPluginEntity> = items.value
    override suspend fun upsert(plugin: InstalledPluginEntity) {
        items.value = items.value.filterNot { it.id == plugin.id } + plugin
    }
    override suspend fun setEnabled(id: String, enabled: Boolean) {
        items.value = items.value.map { if (it.id == id) it.copy(enabled = enabled) else it }
    }
    override suspend fun setGlobalKillSwitch(killed: Boolean) {
        items.value = items.value.map { it.copy(emergencyKilled = killed, enabled = if (killed) false else it.enabled) }
    }
    override suspend fun deleteById(id: String) {
        items.value = items.value.filterNot { it.id == id }
    }
}

private class FakeAuditLogDao : AuditLogDao {
    private val logs = MutableStateFlow<List<AuditLogEntity>>(emptyList())
    override fun observeRecent(): Flow<List<AuditLogEntity>> = logs
    override suspend fun insert(entry: AuditLogEntity) {
        logs.value = logs.value + entry
    }
    override suspend fun clearAll() {
        logs.value = emptyList()
    }
}

class KairoCoreTests {

    @Test
    fun `timeline engine split, ripple delete, lock guard, and bezier interpolation`() {
        var doc = TimelineProjectDocument(title = "Test Timeline")
        doc = TimelineEngine.addClip(doc, "track_v1", "Clip A", "file:///a.mp4", TrackType.VIDEO, 4_000L, atTimeMs = 0L)
        doc = TimelineEngine.addClip(doc, "track_v1", "Clip B", "file:///b.mp4", TrackType.VIDEO, 2_000L, atTimeMs = 4_000L)
        assertEquals(2, doc.clips.size)

        // Split Clip A at 1500ms -> should produce 3 clips total
        val clipA = doc.clips.first()
        doc = TimelineEngine.splitClipAt(doc, clipA.id, 1_500L)
        assertEquals(3, doc.clips.size)

        // Ripple delete first piece (1500ms) -> shifts Clip B left by 1500ms
        val firstPiece = doc.clips.first()
        doc = TimelineEngine.deleteClip(doc, firstPiece.id, ripple = true)
        assertEquals(2, doc.clips.size)
        val clipB = doc.clips.last()
        assertEquals(2_500L, clipB.startTimeMs)

        // Lock track prevents edits
        doc = TimelineEngine.toggleTrackFlag(doc, "track_v1", "LOCK")
        val beforeLockedDelete = doc.clips.size
        doc = TimelineEngine.deleteClip(doc, clipB.id)
        assertEquals(beforeLockedDelete, doc.clips.size)

        // Keyframe interpolation
        doc = TimelineEngine.addKeyframe(doc, clipB.id, KeyframeProperty.SCALE, 0L, 1.0f, InterpolationMode.LINEAR)
        doc = TimelineEngine.addKeyframe(doc, clipB.id, KeyframeProperty.SCALE, 1_000L, 2.0f, InterpolationMode.LINEAR)
        val updatedB = doc.clips.first { it.id == clipB.id }
        val midScale = TimelineEngine.evaluateKeyframeValue(updatedB.keyframes, KeyframeProperty.SCALE, 500L, 1.0f)
        assertEquals(1.5f, midScale, 0.05f)
    }

    @Test
    fun `timeline engine amv preset and nested sequence creation`() {
        var doc = TimelineProjectDocument(title = "AMV", isAmvProject = true)
        doc = TimelineEngine.addClip(doc, "track_v1", "Shot 1", "file:///1.mp4", TrackType.VIDEO, 1_500L)
        doc = TimelineEngine.addClip(doc, "track_v1", "Shot 2", "file:///2.mp4", TrackType.VIDEO, 1_500L)
        val ids = doc.clips.map { it.id }.toSet()

        doc = TimelineEngine.applyAmvBeatPreset(doc, doc.clips.first().id, "Manga Flash")
        assertTrue(doc.clips.first().effects.isNotEmpty())

        doc = TimelineEngine.createNestedSequence(doc, ids, "Chorus Comp")
        assertEquals(1, doc.nestedSequences.size)
        assertEquals("Chorus Comp", doc.nestedSequences.first().name)
    }

    @Test
    fun `plugin sandbox blocks unsafe native code and installs clean declarative manifests`() = runTest {
        val pluginDao = FakePluginDao()
        val engine = PluginSandboxEngine(pluginDao, FakeAuditLogDao())

        val unsafe = """
            {"id":"bad","name":"Evil","author":"X","version":"1.0","category":"EFFECT","description":"payload.dex","capabilities":["SHADER_UNIFORM"]}
        """.trimIndent()
        val badRes = engine.validateManifestJson(unsafe)
        assertFalse(badRes.valid)
        assertTrue(badRes.errors.any { it.contains("forbidden", ignoreCase = true) })

        val sample = engine.builtInCatalog().first()
        val installRes = engine.installManifest(sample)
        assertTrue(installRes.isSuccess)
        assertEquals(1, pluginDao.getAll().size)

        engine.setEmergencyKillSwitch(true)
        assertTrue(pluginDao.getAll().first().emergencyKilled)
        assertFalse(pluginDao.getAll().first().enabled)
    }

    @Test
    fun `timeline engine copy paste keyframes, detach audio, bulk fx, and speed ramp`() {
        var doc = TimelineProjectDocument(title = "Pro Ops")
        doc = TimelineEngine.addClip(doc, "track_v1", "V1", "file:///v1.mp4", TrackType.VIDEO, 3_000L, atTimeMs = 0L)
        doc = TimelineEngine.addClip(doc, "track_v1", "V2", "file:///v2.mp4", TrackType.VIDEO, 3_000L, atTimeMs = 3_000L)
        val c1 = doc.clips[0]
        val c2 = doc.clips[1]

        // Keyframes add, handle update, copy, paste, delete
        doc = TimelineEngine.addKeyframe(doc, c1.id, KeyframeProperty.OPACITY, 200L, 0.8f, InterpolationMode.BEZIER)
        val kfId = doc.clips.first { it.id == c1.id }.keyframes.first().id
        doc = TimelineEngine.updateKeyframeHandles(doc, c1.id, kfId, 0.35f, 0.75f)
        val updatedKf = doc.clips.first { it.id == c1.id }.keyframes.first()
        assertEquals(0.35f, updatedKf.handleInY, 0.01f)

        val copied = TimelineEngine.copyClipKeyframes(doc, c1.id)
        assertEquals(1, copied.size)
        doc = TimelineEngine.pasteClipKeyframes(doc, c2.id, copied)
        assertEquals(1, doc.clips.first { it.id == c2.id }.keyframes.size)

        doc = TimelineEngine.deleteKeyframe(doc, c1.id, kfId)
        assertTrue(doc.clips.first { it.id == c1.id }.keyframes.isEmpty())

        // Bulk effect apply
        doc = TimelineEngine.applyEffectToClips(doc, setOf(c1.id, c2.id), EffectNode(type = EffectType.GLOW, intensity = 0.7f))
        assertTrue(doc.clips.all { it.effects.any { fx -> fx.type == EffectType.GLOW } })

        // Speed ramp points
        val ramp = listOf(SpeedRampPoint(0f, 1.0f), SpeedRampPoint(0.5f, 2.5f), SpeedRampPoint(1f, 0.5f))
        doc = TimelineEngine.updateSpeedRampPoints(doc, c1.id, ramp)
        assertEquals(3, doc.clips.first { it.id == c1.id }.speedRamp.size)

        // Detach audio from video clip -> creates audio clip & mutes video audio mix
        doc = TimelineEngine.detachAudioFromVideoClip(doc, c1.id)
        val detachedVideo = doc.clips.first { it.id == c1.id }
        assertTrue(detachedVideo.audioMix.muted)
        assertTrue(doc.clips.any { it.mediaType == TrackType.AUDIO && it.title.contains("(Audio)") })
    }

    @Test
    fun `sfx synthesizer generates valid non-silent pcm samples for all presets`() {
        SfxPreset.entries.forEach { preset ->
            val samples = SfxSynthesizer.synthesizePcmSamples(preset)
            assertTrue("Expected non-empty samples for ${preset.name}", samples.size > 10_000)
            assertTrue("Expected audible waveform for ${preset.name}", samples.any { kotlin.math.abs(it.toInt()) > 500 })
        }
    }

    @Test
    fun `expansion 3_0 fx stack reorder reset paste, replace media, gaps, adjustment layer, and blueprints`() {
        var doc = TimelineProjectDocument(title = "Expansion 3.0")
        doc = TimelineEngine.addClip(doc, "track_v1", "A", "file:///a.mp4", TrackType.VIDEO, 4_000L, atTimeMs = 0L)
        doc = TimelineEngine.addClip(doc, "track_v1", "B", "file:///b.mp4", TrackType.VIDEO, 2_000L, atTimeMs = 6_000L)
        val clipAId = doc.clips[0].id
        val clipBId = doc.clips[1].id

        // Close gap -> clip B should shift to 4_000L
        doc = TimelineEngine.closeTimelineGaps(doc)
        assertEquals(4_000L, doc.clips.first { it.id == clipBId }.startTimeMs)

        // Add two effects, reorder up/down, reset, and paste onto B
        doc = TimelineEngine.addOrUpdateEffect(doc, clipAId, EffectNode(type = EffectType.HALATION, intensity = 0.9f))
        doc = TimelineEngine.addOrUpdateEffect(doc, clipAId, EffectNode(type = EffectType.SCANLINES, intensity = 0.25f))
        val fxStackA = doc.clips.first { it.id == clipAId }.effects
        assertEquals(EffectType.HALATION, fxStackA[0].type)
        assertEquals(EffectType.SCANLINES, fxStackA[1].type)

        doc = TimelineEngine.moveEffect(doc, clipAId, fxStackA[1].id, -1)
        val movedStack = doc.clips.first { it.id == clipAId }.effects
        assertEquals(EffectType.SCANLINES, movedStack[0].type)

        doc = TimelineEngine.resetEffect(doc, clipAId, fxStackA[0].id)
        val resetHalation = doc.clips.first { it.id == clipAId }.effects.first { it.type == EffectType.HALATION }
        assertEquals(EffectType.HALATION.defaultIntensity, resetHalation.intensity, 0.01f)

        doc = TimelineEngine.pasteEffectStack(doc, clipBId, movedStack)
        assertEquals(2, doc.clips.first { it.id == clipBId }.effects.size)

        // Replace clip media preserves existing effects & duration
        doc = TimelineEngine.replaceClipMedia(doc, clipAId, "A_Replaced", "file:///a_new.mp4", TrackType.VIDEO, 8_000L)
        val replacedA = doc.clips.first { it.id == clipAId }
        assertEquals("A_Replaced", replacedA.title)
        assertEquals("file:///a_new.mp4", replacedA.mediaUri)
        assertEquals(2, replacedA.effects.size)
        assertEquals(4_000L, replacedA.durationMs)

        // Adjustment layer creation
        doc = TimelineEngine.addAdjustmentClip(doc, 1_000L, 2_500L, "Film Look Adj")
        assertTrue(doc.clips.any { it.mediaType == TrackType.EFFECT && it.title == "Film Look Adj" })

        // Animation Blueprint scaling across different clip lengths
        val bp = AnimationBlueprintPayload(
            name = "Zoom Punch",
            keyframes = listOf(
                KeyframePoint(property = KeyframeProperty.SCALE, timeOffsetMs = 0L, value = 1.0f),
                KeyframePoint(property = KeyframeProperty.SCALE, timeOffsetMs = 4_000L, value = 1.4f),
            ),
            transform = ClipTransform(rotationDeg = 5f),
            sourceDurationMs = 4_000L,
        )
        doc = TimelineEngine.applyAnimationBlueprint(doc, clipBId, bp)
        val bpClipB = doc.clips.first { it.id == clipBId }
        assertEquals(5f, bpClipB.transform.rotationDeg, 0.01f)
        assertEquals(2_000L, bpClipB.keyframes.last().timeOffsetMs)
    }

    @Test
    fun `audio analysis helper detects clipping and normalises gain safely`() {
        val quietSamples = listOf(0.1f, 0.25f, 0.22f, 0.15f)
        val quietEst = AudioAnalysisHelper.estimatePeakAndLufs(quietSamples, AudioMixConfig(volume = 1f, limiterEnabled = false))
        assertFalse(quietEst.isClippingRisk)

        val normGain = AudioAnalysisHelper.computeNormalizedGain(quietSamples)
        assertEquals(2.0f, normGain, 0.01f)

        val hotEst = AudioAnalysisHelper.estimatePeakAndLufs(
            listOf(0.95f, 0.88f),
            AudioMixConfig(volume = 1.6f, limiterEnabled = false),
        )
        assertTrue(hotEst.isClippingRisk)
    }

    @Test
    fun `expansion 4_0 catalog counts, new timeline nle ops, recipes, motion presets, and github repo parser`() {
        assertEquals(50, EffectType.entries.size)
        assertEquals(9, SfxPreset.entries.size)

        var doc = TimelineProjectDocument(title = "Expansion 4.0", bpm = 120f)
        doc = TimelineEngine.addClip(doc, "track_v1", "Shot 1", "file:///1.mp4", TrackType.VIDEO, 4_000L, atTimeMs = 0L)
        doc = TimelineEngine.addClip(doc, "track_a1", "BGM", "file:///bgm.wav", TrackType.AUDIO, 4_000L, atTimeMs = 0L)
        val v1Id = doc.clips.first { it.trackId == "track_v1" }.id

        // Nudge & Align
        doc = TimelineEngine.nudgeClip(doc, v1Id, 250L)
        assertEquals(250L, doc.clips.first { it.id == v1Id }.startTimeMs)
        doc = TimelineEngine.alignClipToPlayhead(doc, v1Id, 0L)
        assertEquals(0L, doc.clips.first { it.id == v1Id }.startTimeMs)

        // Trim In / Out to playhead
        doc = TimelineEngine.trimStartToPlayhead(doc, v1Id, 500L, ripple = false)
        assertEquals(500L, doc.clips.first { it.id == v1Id }.startTimeMs)
        assertEquals(3_500L, doc.clips.first { it.id == v1Id }.durationMs)
        doc = TimelineEngine.trimEndToPlayhead(doc, v1Id, 3_000L, ripple = false)
        assertEquals(2_500L, doc.clips.first { it.id == v1Id }.durationMs)

        // Move clip to adjacent compatible track (up to Overlay)
        doc = TimelineEngine.moveClipToAdjacentTrack(doc, v1Id, -1)
        assertEquals("track_overlay", doc.clips.first { it.id == v1Id }.trackId)
        doc = TimelineEngine.moveClipToAdjacentTrack(doc, v1Id, 1)
        assertEquals("track_v1", doc.clips.first { it.id == v1Id }.trackId)

        // Blade All tracks at 1500ms
        doc = TimelineEngine.splitAllTracksAt(doc, 1_500L)
        assertEquals(4, doc.clips.size)

        // Extract Loop range
        doc = doc.copy(loopStartMs = 1_500L, loopEndMs = 2_500L)
        doc = TimelineEngine.extractLoopRange(doc)
        assertTrue(doc.clips.none { it.startTimeMs >= 1_500L && it.startTimeMs + it.durationMs <= 2_500L && it.trackId == "track_v1" && it.durationMs == 1_000L })

        // Motion presets & reverse keyframes
        val targetId = doc.clips.first { it.trackId == "track_v1" }.id
        doc = TimelineEngine.applyMotionPreset(doc, targetId, "Ken Burns In")
        val kfs = doc.clips.first { it.id == targetId }.keyframes
        assertEquals(2, kfs.size)
        assertEquals(1.0f, kfs.first().value, 0.01f)
        assertEquals(1.24f, kfs.last().value, 0.01f)

        doc = TimelineEngine.reverseClipKeyframes(doc, targetId)
        val revKfs = doc.clips.first { it.id == targetId }.keyframes
        assertEquals(1.24f, revKfs.first().value, 0.01f)

        // Shader recipe & bypass
        doc = TimelineEngine.applyShaderRecipe(doc, targetId, "AMV Cyberpunk")
        assertEquals(3, doc.clips.first { it.id == targetId }.effects.size)
        doc = TimelineEngine.toggleClipEffectsBypass(doc, targetId)
        assertTrue(doc.clips.first { it.id == targetId }.effectsBypassed)
        doc = TimelineEngine.clearClipEffects(doc, targetId)
        assertTrue(doc.clips.first { it.id == targetId }.effects.isEmpty())

        // PiP Overlay duplicate
        val beforeCount = doc.clips.size
        doc = TimelineEngine.duplicateClipAsOverlay(doc, targetId)
        assertEquals(beforeCount + 1, doc.clips.size)

        // Auto Beat-Cut Sync
        doc = TimelineEngine.addMarker(doc, 500L, "Beat", true)
        doc = TimelineEngine.addMarker(doc, 1_000L, "Beat", true)
        doc = TimelineEngine.autoAlignClipsToBeatGrid(doc)
        assertEquals(500L, doc.clips.first { it.trackId == "track_v1" }.startTimeMs)

        // GitHub URL & owner/repo parsing
        assertEquals("kairo-org" to "kairo-android", GitHubReleasesUpdater.parseGitHubRepoInput("https://github.com/kairo-org/kairo-android.git"))
        assertEquals("octocat" to "hello-world", GitHubReleasesUpdater.parseGitHubRepoInput("octocat/hello-world"))
        assertEquals(null, GitHubReleasesUpdater.parseGitHubRepoInput("invalid_single_token"))
    }

    @Test
    fun `capcut beat highlight, auto cut, voice fx, captions, retouch, and speed ramps`() {
        var doc = TimelineProjectDocument(title = "CapCut Suite", bpm = 128f)
        doc = TimelineEngine.addClip(doc, "track_v1", "Main Clip", "file:///main.mp4", TrackType.VIDEO, 6_000L, atTimeMs = 0L)
        doc = TimelineEngine.addClip(doc, "track_a1", "BGM", "file:///bgm.wav", TrackType.AUDIO, 6_000L, atTimeMs = 0L)
        val bgmId = doc.clips.first { it.trackId == "track_a1" }.id

        // Toggle beat add & delete within tolerance
        val (addedDoc, addedFlag) = TimelineEngine.toggleBeatMarkerAt(doc, 1_000L)
        assertTrue(addedFlag)
        assertEquals(1, addedDoc.markers.count { it.isBeatMarker })

        val (removedDoc, removedFlag) = TimelineEngine.toggleBeatMarkerAt(addedDoc, 1_120L)
        assertFalse(removedFlag)
        assertEquals(0, removedDoc.markers.count { it.isBeatMarker })

        // Replace beat markers & Auto-Cut with Flash FX
        doc = TimelineEngine.replaceBeatMarkers(doc, listOf(1_500L, 3_000L, 4_500L))
        assertEquals(3, doc.markers.count { it.isBeatMarker })
        doc = TimelineEngine.autoCutAndFlashToBeats(doc, addBeatFlash = true)
        val v1ClipsAfterCut = doc.clips.filter { it.trackId == "track_v1" }
        assertTrue("Expected video clip to split along beat markers", v1ClipsAfterCut.size >= 3)
        assertTrue(v1ClipsAfterCut.any { c -> c.effects.any { it.type == EffectType.FLASH } })

        // Clear beat markers
        val clearedDoc = TimelineEngine.clearAllBeatMarkers(doc)
        assertEquals(0, clearedDoc.markers.count { it.isBeatMarker })

        // Voice isolation & Voice FX filters
        doc = TimelineEngine.applyVoiceIsolation(doc, bgmId, enabled = true)
        var bgm = doc.clips.first { it.id == bgmId }
        assertTrue(bgm.audioMix.voiceIsolated)
        assertTrue(bgm.audioMix.eq4kHzDb > 0f)

        doc = TimelineEngine.applyVoiceEffect(doc, bgmId, "Robot")
        bgm = doc.clips.first { it.id == bgmId }
        assertEquals("Robot", bgm.audioMix.voiceEffectName)
        assertTrue(bgm.audioMix.delayMix > 0f)

        doc = TimelineEngine.applyVoiceEffect(doc, bgmId, "Echo Hall")
        assertTrue(doc.clips.first { it.id == bgmId }.audioMix.reverbMix >= 0.6f)

        // Sequential non-overlapping Auto Captions
        doc = TimelineEngine.generateTimedCaptions(
            doc = doc,
            rawLines = listOf("Line one", "Line two", "Line three"),
            startMs = 0L,
            presetName = "Neon Karaoke",
            wordByWord = true,
        )
        val textClips = doc.clips.filter { it.mediaType == TrackType.TEXT }.sortedBy { it.startTimeMs }
        assertEquals(3, textClips.size)
        assertTrue(textClips[1].startTimeMs >= textClips[0].startTimeMs + textClips[0].durationMs)

        // Retouch & Enhance + Stabilization zoom
        doc = TimelineEngine.applyRetouchAndEnhance(
            doc = doc,
            clipId = v1ClipsAfterCut.first().id,
            skinSmooth = 0.6f,
            clarity = 0.5f,
            warmGlow = 0.4f,
            motionBlur = 0.35f,
            stabilizeCrop = 0.5f,
        )
        val enhancedClip = doc.clips.first { it.id == v1ClipsAfterCut.first().id }
        assertTrue(enhancedClip.effects.any { it.type == EffectType.DREAMY_SOFT })
        assertTrue(enhancedClip.effects.any { it.type == EffectType.SHARPEN })
        assertTrue(enhancedClip.effects.any { it.type == EffectType.SUNSET_WARM })
        assertTrue(enhancedClip.effects.any { it.type == EffectType.MOTION_BLUR })
        assertTrue(enhancedClip.transform.scaleX > 1.0f)

        // CapCut Speed Ramp presets
        doc = TimelineEngine.applySpeedRampPreset(doc, v1ClipsAfterCut.first().id, "Montage")
        assertTrue(doc.clips.first { it.id == v1ClipsAfterCut.first().id }.speedRamp.size >= 4)
        doc = TimelineEngine.applySpeedRampPreset(doc, v1ClipsAfterCut.first().id, "Hero")
        assertTrue(doc.clips.first { it.id == v1ClipsAfterCut.first().id }.speedRamp.any { it.speedMultiplier <= 0.4f })
        doc = TimelineEngine.applySpeedRampPreset(doc, v1ClipsAfterCut.first().id, "Jump Cut")
        assertTrue(doc.clips.first { it.id == v1ClipsAfterCut.first().id }.speedRamp.any { it.speedMultiplier >= 2.8f })
        doc = TimelineEngine.applySpeedRampPreset(doc, v1ClipsAfterCut.first().id, "Flash In")
        assertTrue(doc.clips.first { it.id == v1ClipsAfterCut.first().id }.speedRamp.any { it.speedMultiplier >= 3.0f })
    }

    @Test
    fun `editing modes expose Easy Normal and Advanced presets cleanly`() {
        assertEquals("Easy", WorkspaceDensityMode.BEGINNER.label)
        assertEquals("Normal", WorkspaceDensityMode.STANDARD.label)
        assertEquals("Advanced", WorkspaceDensityMode.EXPERT.label)
        assertTrue(WorkspaceDensityMode.entries.all { it.description.isNotBlank() })
    }

    @Test
    fun `one-tap R34 Phonk Velocity viral recipe builds beat cuts, mirror flips, shaders, ghost overlay, and EQ`() {
        assertEquals(6, KairoViralStyles.recipes.size)
        val r34 = KairoViralStyles.findById("R34_PHONK_VELOCITY")
        assertEquals("R34_PHONK_VELOCITY", r34.id)

        var doc = TimelineProjectDocument(title = "Skyline Raw")
        doc = TimelineEngine.addClip(doc, "track_v1", "R34 Run", "file:///r34.mp4", TrackType.VIDEO, 4_000L, atTimeMs = 0L)
        doc = TimelineEngine.addClip(doc, "track_a1", "Phonk Beat", "file:///phonk.wav", TrackType.AUDIO, 4_000L, atTimeMs = 0L)

        val edited = TimelineEngine.applyViralStylePreset(doc, "R34_PHONK_VELOCITY")
        assertEquals(AspectRatioPreset.RATIO_9_16, edited.aspectRatio)
        assertEquals(60, edited.targetFps)
        assertTrue(edited.markers.count { it.isBeatMarker } >= 3)

        val v1Clips = edited.clips.filter { it.trackId == "track_v1" }.sortedBy { it.startTimeMs }
        assertTrue("Expected beat-synced cuts from 4s clip", v1Clips.size >= 4)
        assertFalse(v1Clips[0].transform.flipHorizontal)
        assertTrue("Expected alternating horizontal mirror flip", v1Clips[1].transform.flipHorizontal)
        assertTrue(v1Clips.all { it.speedRamp.isNotEmpty() })
        assertTrue(v1Clips.first().effects.any { it.type == EffectType.ZOOM_BLUR })
        assertTrue(v1Clips.first().effects.any { it.type == EffectType.CHROMATIC_ABERRATION })
        assertTrue(v1Clips.first().effects.any { it.type == EffectType.VIGNETTE })
        assertEquals("Midnight", v1Clips.first().colourGrade.lutName)

        val ghostOverlay = edited.clips.firstOrNull { it.trackId == "track_overlay" && it.title.endsWith("[AI Ghost]") }
        assertTrue("Expected translucent ghost double-exposure overlay", ghostOverlay != null)
        assertEquals(BlendModeType.SCREEN, ghostOverlay!!.transform.blendMode)

        // Applying again replaces ghost cleanly instead of stacking duplicates
        val reapplied = TimelineEngine.applyViralStylePreset(edited, "R34_PHONK_VELOCITY")
        assertEquals(1, reapplied.clips.count { it.title.endsWith("[AI Ghost]") })

        val audioClip = edited.clips.first { it.trackId == "track_a1" }
        assertTrue(audioClip.audioMix.eq60HzDb >= 4f)
        assertTrue(audioClip.audioMix.limiterEnabled)
    }

    @Test
    fun `ai director plan applies custom title, hook caption, aspect ratio, and shaders`() {
        var doc = TimelineProjectDocument(title = "Original")
        doc = TimelineEngine.addClip(doc, "track_v1", "Drift", "file:///drift.mp4", TrackType.VIDEO, 3_000L, atTimeMs = 0L)

        val customPlan = AiDirectorPlan(
            editTitle = "Midnight GT-R Drop",
            summary = "Rapid beat drop with RGB split and hook title",
            aspectRatio = "16:9",
            targetBpm = 140,
            cutIntensity = "BALANCED",
            useBeatCuts = true,
            addBeatFlash = true,
            alternateMirrorFlips = false,
            addGhostOverlay = false,
            speedRampPreset = "Montage",
            motionPreset = "Ken Burns In",
            shaderEffects = listOf("RGB_SPLIT", "HALATION"),
            transitionName = "Glitch",
            moodLutName = "Cyber",
            contrast = 1.25,
            saturation = 0.9,
            audioPreset = "Deep Sub",
            hookCaptionText = "SKYLINE R34",
            captionPreset = "Manga Impact",
        )

        val applied = TimelineEngine.applyAiDirectorPlan(doc, customPlan)
        assertEquals("Midnight GT-R Drop", applied.title)
        assertEquals(AspectRatioPreset.RATIO_16_9, applied.aspectRatio)
        val firstV1 = applied.clips.first { it.trackId == "track_v1" }
        assertTrue(firstV1.effects.any { it.type == EffectType.RGB_SPLIT })
        assertTrue(firstV1.effects.any { it.type == EffectType.HALATION })
        assertEquals("Cyber", firstV1.colourGrade.lutName)
        assertFalse(firstV1.transform.flipHorizontal)
        assertTrue(applied.clips.any { it.trackId == "track_text" && it.textConfig?.text == "SKYLINE R34" })
        assertEquals(0, applied.clips.count { it.title.endsWith("[AI Ghost]") })
    }

    @Test
    fun `viral effects catalog contains over 1000 unique effects across all tabs and applies to clip or fx layer`() {
        val all = KairoViralEffectsCatalog.allEffects
        assertTrue("Expected at least 1000 viral effects, got ${all.size}", all.size >= 1000)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(all.size, all.map { it.name.lowercase() }.toSet().size)

        ViralEffectTab.entries.forEach { tab ->
            assertTrue("Expected effects in tab ${tab.label}", KairoViralEffectsCatalog.forTab(tab).isNotEmpty())
        }

        val diamond = KairoViralEffectsCatalog.findById("fx_diamond_zoom")
        assertTrue(diamond != null)
        val searchHits = KairoViralEffectsCatalog.search(query = "R34", tab = null)
        assertTrue(searchHits.any { it.id == "fx_r34_phonk_zoom" })

        var doc = TimelineProjectDocument(title = "Effects Test")
        doc = TimelineEngine.addClip(doc, "track_v1", "Shot 1", "file:///shot1.mp4", TrackType.VIDEO, 4_000L, atTimeMs = 0L)
        val v1Id = doc.clips.first().id

        // Apply directly onto clip
        val onClipDoc = TimelineEngine.applyViralEffectPreset(doc, v1Id, diamond!!, asAdjustmentLayer = false)
        val updatedClip = onClipDoc.clips.first { it.id == v1Id }
        assertTrue(updatedClip.effects.any { it.type == EffectType.ZOOM_BLUR })
        assertFalse(updatedClip.effectsBypassed)

        // Apply as CapCut FX adjustment layer
        val r34Fx = KairoViralEffectsCatalog.findById("fx_r34_phonk_zoom")!!
        val onLayerDoc = TimelineEngine.applyViralEffectPreset(onClipDoc, v1Id, r34Fx, asAdjustmentLayer = true, atTimeMs = 500L)
        val fxLayer = onLayerDoc.clips.firstOrNull { it.mediaType == TrackType.EFFECT && it.title == r34Fx.name }
        assertTrue("Expected adjustment layer for ${r34Fx.name}", fxLayer != null)
        assertEquals(500L, fxLayer!!.startTimeMs)
        assertTrue(fxLayer.effects.any { it.type == EffectType.CHROMATIC_ABERRATION })
    }

    @Test
    fun `offline auth and cloud repositories never crash when firebase is unconfigured`() = runBlocking {
        val offlineAuth = KairoAuthManager(authProvider = { null })
        assertEquals(null, offlineAuth.currentUser())
        assertEquals(null, offlineAuth.observeUser().first())

        val offlineCloud = CloudEcosystemRepository(db = null, auth = null)
        val res = offlineCloud.ensureProfileInitialized("Kairo User", null)
        assertTrue(res.isFailure)
    }

    @Test
    fun `anti-virus scanner blocks executables and non-https endpoints while passing clean payloads`() {
        val dexPayload = byteArrayOf('d'.code.toByte(), 'e'.code.toByte(), 'x'.code.toByte(), '\n'.code.toByte(), 0x30, 0x33)
        val dexScan = KairoSecurityScanner.scanHeaderBytes(dexPayload, "clip.mp4", "video/mp4")
        assertFalse(dexScan.safe)
        assertEquals(ThreatSeverity.BLOCKED, dexScan.severity)

        val jpgHeader = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10)
        val jpgScan = KairoSecurityScanner.scanHeaderBytes(jpgHeader, "frame.jpg", "image/jpeg")
        assertTrue(jpgScan.safe)
        assertEquals(ThreatSeverity.CLEAN, jpgScan.severity)

        assertFalse(KairoSecurityScanner.scanPluginManifestText("DexClassLoader(\"bad.dex\")").safe)
        assertFalse(KairoSecurityScanner.scanExternalUrl("http://evil.example.com/v1").safe)
        assertTrue(KairoSecurityScanner.scanExternalUrl("https://api.openai.com/v1/chat/completions").safe)
    }

    @Test
    fun `encrypted vault parses runtime env blocks and masks secrets`() {
        val parsed = KairoEncryptedVault.parseEnvLines(
            """
            # comment line
            export GOOGLE_WEB_CLIENT_ID="123456-abcdef.apps.googleusercontent.com"
            PUTER_AUTH_TOKEN='pk_live_9876543210'
            """.trimIndent(),
        )
        assertEquals("123456-abcdef.apps.googleusercontent.com", parsed[KairoEncryptedVault.KEY_GOOGLE_WEB_CLIENT_ID])
        assertEquals("pk_live_9876543210", parsed[KairoEncryptedVault.KEY_PUTER_TOKEN])

        assertEquals("Not set", KairoEncryptedVault.maskSecret(""))
        val masked = KairoEncryptedVault.maskSecret("sk_test_1234567890")
        assertTrue(masked.startsWith("sk_t") && masked.endsWith("7890") && masked.contains("••••"))
    }

    @Test
    fun `auto beat markers detector never fails even on flat audio and aligns rhythmic peaks`() {
        val flatBeats = MediaAssetAnalyzer.detectBeatsFromWaveform(
            scaledWaveform = List(48) { 0.1f },
            durationMs = 8_000L,
            sensitivity = 0.6f,
            targetBpmHint = 128f,
        )
        assertTrue("Expected non-empty beat markers on flat fallback", flatBeats.size >= 4)

        val rhythmic = List(64) { idx -> if (idx % 8 == 0) 0.98f else 0.15f }
        val rhythmicBeats = MediaAssetAnalyzer.detectBeatsFromWaveform(
            scaledWaveform = rhythmic,
            durationMs = 8_000L,
            sensitivity = 0.7f,
            targetBpmHint = 120f,
        )
        assertTrue("Expected rhythmic beat markers", rhythmicBeats.size >= 4)
        assertTrue(rhythmicBeats.zipWithNext().all { (a, b) -> b > a })
    }

    @Test
    fun `whats new catalog includes device optimizations and velvet midnight discord url matches`() {
        assertEquals("https://discord.gg/EHTRbjJuYh", KAIRO_VELVET_MIDNIGHT_DISCORD_URL)

        val catalog = GitHubReleasesUpdater.defaultWhatsNewCatalog()
        assertTrue(catalog.isNotEmpty())
        val latest = catalog.first()
        assertTrue(latest.newFeatures.isNotEmpty())
        assertTrue(latest.fixes.isNotEmpty())
        assertTrue(latest.deviceOptimizations.isNotEmpty())
        assertTrue(latest.knownBugs.isNotEmpty())
        assertTrue(latest.futureUpdates.isNotEmpty())
    }

    @Test
    fun `planned features catalog provides 1000 unique features across all 10 categories and searches cleanly`() {
        val all = com.example.updates.KairoPlannedFeaturesCatalog.allFeatures
        assertTrue("Expected at least 1000 planned features, got ${all.size}", all.size >= 1000)
        assertEquals(1000, all.size)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(all.size, all.map { it.title.lowercase() }.toSet().size)

        com.example.updates.PlannedFeatureCategory.entries.forEach { category ->
            val count = all.count { it.category == category }
            assertEquals("Expected 100 features in ${category.label}", 100, count)
        }

        val hits = com.example.updates.KairoPlannedFeaturesCatalog.search("AI", null)
        assertTrue(hits.isNotEmpty())
        val catHits = com.example.updates.KairoPlannedFeaturesCatalog.search(
            "",
            com.example.updates.PlannedFeatureCategory.FEED_SOCIAL,
        )
        assertEquals(100, catHits.size)
    }

    @Test
    fun `shorts repository search filters by text, hashtag, creator, and following feed`() {
        val posts = listOf(
            com.example.data.local.ShortVideoPost(
                id = "s1",
                title = "R34 Phonk Drift",
                caption = "Midnight run #phonk #car",
                creatorHandle = "@r34_velocity",
                creatorName = "KuroVelocity",
                soundTitle = "Midnight Drift Phonk",
                tags = listOf("phonk", "car", "velocity"),
            ),
            com.example.data.local.ShortVideoPost(
                id = "s2",
                title = "Sakuga Boss Fight",
                caption = "140 BPM impact frames #amv #anime",
                creatorHandle = "@sakuga_kun14",
                creatorName = "Ren (14)",
                soundTitle = "Cyber Slash",
                tags = listOf("amv", "anime"),
            ),
        )

        val allSearch = com.example.data.local.KairoShortsRepository.searchPosts(posts, "")
        assertEquals(2, allSearch.size)

        val tagSearch = com.example.data.local.KairoShortsRepository.searchPosts(posts, "#phonk")
        assertEquals(1, tagSearch.size)
        assertEquals("s1", tagSearch.first().id)

        val followingOnly = com.example.data.local.KairoShortsRepository.searchPosts(
            posts = posts,
            query = "",
            onlyFollowing = setOf("@sakuga_kun14"),
        )
        assertEquals(1, followingOnly.size)
        assertEquals("@sakuga_kun14", followingOnly.first().creatorHandle)
    }

    @Test
    fun `video link parser detects embeds, direct streams, internal deep links, and blocks insecure http`() {
        val kairoDeepLink = com.example.data.local.KairoVideoLinkParser.parse("kairo://video/post_abc_123")
        assertTrue(kairoDeepLink.safe)
        assertEquals(com.example.data.local.ParsedVideoLinkKind.INTERNAL_KAIRO, kairoDeepLink.kind)
        assertEquals("post_abc_123", kairoDeepLink.internalPostId)

        val ytWatch = com.example.data.local.KairoVideoLinkParser.parse("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        assertTrue(ytWatch.safe)
        assertEquals(com.example.data.local.ParsedVideoLinkKind.YOUTUBE, ytWatch.kind)
        assertEquals("https://www.youtube.com/embed/dQw4w9WgXcQ?playsinline=1&rel=0", ytWatch.embedUrl)

        val ytShort = com.example.data.local.KairoVideoLinkParser.parse("https://youtube.com/shorts/abcDEF12345")
        assertEquals(com.example.data.local.ParsedVideoLinkKind.YOUTUBE, ytShort.kind)
        assertEquals("https://www.youtube.com/embed/abcDEF12345?playsinline=1&rel=0", ytShort.embedUrl)

        val vimeo = com.example.data.local.KairoVideoLinkParser.parse("https://vimeo.com/76979871")
        assertEquals(com.example.data.local.ParsedVideoLinkKind.VIMEO, vimeo.kind)
        assertEquals("https://player.vimeo.com/video/76979871", vimeo.embedUrl)

        val tiktok = com.example.data.local.KairoVideoLinkParser.parse("https://www.tiktok.com/@creator/video/7321098765432109876")
        assertEquals(com.example.data.local.ParsedVideoLinkKind.TIKTOK, tiktok.kind)
        assertEquals("https://www.tiktok.com/embed/v2/7321098765432109876", tiktok.embedUrl)

        val streamable = com.example.data.local.KairoVideoLinkParser.parse("https://streamable.com/a1b2c3")
        assertEquals(com.example.data.local.ParsedVideoLinkKind.STREAMABLE, streamable.kind)
        assertEquals("https://streamable.com/e/a1b2c3", streamable.embedUrl)

        val directMp4 = com.example.data.local.KairoVideoLinkParser.parse("https://cdn.example.com/clips/drift.mp4")
        assertEquals(com.example.data.local.ParsedVideoLinkKind.DIRECT_VIDEO, directMp4.kind)
        assertTrue(directMp4.isDirectStream)

        val blockedHttp = com.example.data.local.KairoVideoLinkParser.parse("http://insecure.example.com/video.mp4")
        assertFalse(blockedHttp.safe)
        assertEquals(com.example.data.local.ParsedVideoLinkKind.INVALID, blockedHttp.kind)

        val emptySnap = com.example.data.local.ShortsFeedSnapshot()
        assertEquals(0, emptySnap.myFollowersCount)
        assertTrue(emptySnap.posts.isEmpty())
        assertTrue(emptySnap.creators.isEmpty())

        val defaultPrefs = com.example.data.prefs.KairoUserPreferences()
        assertEquals("jadian733-ship-it", defaultPrefs.githubRepoOwner)
        assertEquals("Video-editor1", defaultPrefs.githubRepoName)
        assertFalse(defaultPrefs.hasSeenAuthWelcome)
        assertEquals(
            "jadian733-ship-it" to "Video-editor1",
            GitHubReleasesUpdater.parseGitHubRepoInput("https://github.com/jadian733-ship-it/Video-editor1"),
        )
    }

    @Test
    fun `startup release parser categorizes features updates and patches cleanly and ignores sha256 boilerplate`() {
        val release = com.example.updates.ReleaseItem(
            tag = "v1.0.99-beta",
            title = "KAIRO v1.0.99-beta",
            publishedDate = "2026-12-11",
            channel = com.example.core.model.UpdateChannel.BETA,
            notes = """
                Automated KAIRO Android build from commit `abc1234`.

                ### New Features
                - Room SQLite + Firestore database sync for user data
                - Startup update popup with categorized changes

                ### Updates & Improvements
                - Faster timeline playback buffering

                ### Patches & Fixes
                - Fixed default_web_client_id compile failure when google-services.json is absent

                SHA-256: 0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef
            """.trimIndent(),
            htmlUrl = "https://github.com/jadian733-ship-it/Video-editor1/releases/tag/v1.0.99-beta",
            apkAssetUrl = "https://example.com/KAIRO-v1.0.99-debug.apk",
            apkSizeBytes = 42_000_000L,
            expectedSha256 = null,
            isNewerThanInstalled = true,
        )

        val parsed = GitHubReleasesUpdater.parseReleaseChanges(release)
        assertEquals(2, parsed.newFeatures.size)
        assertTrue(parsed.newFeatures.first().contains("Room SQLite"))
        assertTrue(parsed.updates.any { it.contains("Faster timeline") })
        assertTrue(parsed.patches.any { it.contains("default_web_client_id") })
        assertFalse(parsed.updates.any { it.contains("SHA-256") })

        val stateEntity = com.example.data.local.UserAccountStateEntity(
            uid = "u1",
            displayName = "Kaydan",
            handle = "@kaydan",
        )
        assertEquals("active_user", stateEntity.id)
        assertEquals("@kaydan", stateEntity.handle)
    }
}
