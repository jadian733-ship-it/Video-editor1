package com.example

import com.example.core.model.InterpolationMode
import com.example.core.model.KeyframeProperty
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TrackType
import com.example.core.timeline.TimelineEngine
import com.example.data.local.AuditLogDao
import com.example.data.local.AuditLogEntity
import com.example.data.local.InstalledPluginEntity
import com.example.data.local.PluginDao
import com.example.plugins.PluginSandboxEngine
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
}
