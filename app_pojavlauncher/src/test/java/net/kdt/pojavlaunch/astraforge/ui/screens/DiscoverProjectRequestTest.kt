package net.kdt.pojavlaunch.astraforge.ui.screens

import net.kdt.pojavlaunch.astraforge.bridge.*
import net.kdt.pojavlaunch.astraforge.ui.LauncherSection
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class DiscoverProjectRequestTest {
    @After fun clear() { AstraForgeDownloadRequest.consumeProject(); AstraForgeDownloadRequest.type = null }
    @Test fun cataloguePinsOnlyTheSuppliedFabricProject() {
        val entry = teamReleases.single()
        assertEquals("1749327", entry.projectId)
        assertEquals("aetherium-fabric", entry.slug)
        assertEquals(AssetType.MOD, entry.type)
        assertTrue(entry.warning.contains("OptiFine"))
    }
    @Test fun exactProjectIsSentToDiscoverNotAnExternalDownload() {
        val project = AssetProject(AssetPlatform.CURSEFORGE, AssetType.MOD, "123", "Fixture", "", "", null, 0)
        var destination: LauncherSection? = null
        AstraForgeDownloadRequest.openProject(project) { destination = it }
        assertEquals(LauncherSection.DISCOVER, destination)
        assertSame(project, AstraForgeDownloadRequest.project)
        assertNull(AstraForgeDownloadRequest.type)
        AstraForgeDownloadRequest.consumeProject()
        assertNull(AstraForgeDownloadRequest.project)
    }
    @Test fun categoryRequestReplacesAnOldProjectRequest() {
        AstraForgeDownloadRequest.openProject(AssetProject(AssetPlatform.CURSEFORGE, AssetType.MOD, "123", "", "", "", null, 0)) {}
        AstraForgeDownloadRequest.open(AssetType.RESOURCE_PACK) {}
        assertNull(AstraForgeDownloadRequest.project)
        assertEquals(AssetType.RESOURCE_PACK, AstraForgeDownloadRequest.type)
    }
}
