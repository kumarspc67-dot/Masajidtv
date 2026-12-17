package com.example

import com.example.data.local.AnnouncementEntity
import com.example.data.local.RunningTextEntity
import com.example.data.model.MosqueSettings
import com.example.data.remote.LocalWebTvServer
import com.example.ui.viewmodel.MasajidunUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LocalWebTvServerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun httpMethodAllowlistOnlyPermitsGetAndHead() {
        assertTrue(LocalWebTvServer.isAllowedHttpMethod("GET"))
        assertTrue(LocalWebTvServer.isAllowedHttpMethod("HEAD"))
        assertFalse(LocalWebTvServer.isAllowedHttpMethod("POST"))
        assertFalse(LocalWebTvServer.isAllowedHttpMethod("PUT"))
        assertFalse(LocalWebTvServer.isAllowedHttpMethod("DELETE"))
        assertFalse(LocalWebTvServer.isAllowedHttpMethod("PATCH"))
        assertFalse(LocalWebTvServer.isAllowedHttpMethod("OPTIONS"))
        assertFalse(LocalWebTvServer.isAllowedHttpMethod("get"))
    }

    @Test
    fun sanitizeRequestPathStripsQueryAndRejectsTraversal() {
        assertEquals("/", LocalWebTvServer.sanitizeRequestPath("/"))
        assertEquals("/index.html", LocalWebTvServer.sanitizeRequestPath("/index.html?tv=1"))
        assertEquals("/api/state", LocalWebTvServer.sanitizeRequestPath("/api/state?t=123#frag"))
        assertNull(LocalWebTvServer.sanitizeRequestPath(""))
        assertNull(LocalWebTvServer.sanitizeRequestPath("index.html"))
        assertNull(LocalWebTvServer.sanitizeRequestPath("/../etc/passwd"))
        assertNull(LocalWebTvServer.sanitizeRequestPath("/assets/../../secret"))
        assertNull(LocalWebTvServer.sanitizeRequestPath("/%2e%2e/secret"))
        assertNull(LocalWebTvServer.sanitizeRequestPath("/%2E%2E/secret"))
        assertNull(LocalWebTvServer.sanitizeRequestPath("/assets/%2fsecret"))
        assertNull(LocalWebTvServer.sanitizeRequestPath("/assets\\logo.jpg"))
        assertNull(LocalWebTvServer.sanitizeRequestPath("/assets//logo.jpg"))
        assertNull(LocalWebTvServer.sanitizeRequestPath("/index.html\u0000.jpg"))
    }

    @Test
    fun resolveConfinedMediaFileAcceptsInsideAndRejectsEscapes() {
        val baseDir = tempFolder.newFolder("masajidun_media")
        val siblingDir = tempFolder.newFolder("masajidun_media_evil")
        val validLogo = File(baseDir, "mosque_logo_1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
        val svgFile = File(baseDir, "bad.svg").apply { writeText("<svg/>") }
        val siblingFile = File(siblingDir, "steal.jpg").apply { writeBytes(byteArrayOf(5, 6, 7)) }
        val outsideFile = File(tempFolder.root, "outside.jpg").apply { writeBytes(byteArrayOf(8, 9)) }

        val resolved = LocalWebTvServer.resolveConfinedMediaFile(baseDir, validLogo.toURI().toString())
        assertNotNull(resolved)
        assertEquals(validLogo.canonicalPath, resolved?.canonicalPath)
        val tripleSlash = "file://${validLogo.absolutePath}"
        val resolvedTriple = LocalWebTvServer.resolveConfinedMediaFile(baseDir, tripleSlash)
        assertNotNull(resolvedTriple)
        assertEquals(validLogo.canonicalPath, resolvedTriple?.canonicalPath)

        // Reject SVG, sibling prefix match, parent traversal, remote file authority, and non-existent files
        assertNull(LocalWebTvServer.resolveConfinedMediaFile(baseDir, svgFile.toURI().toString()))
        assertNull(LocalWebTvServer.resolveConfinedMediaFile(baseDir, siblingFile.toURI().toString()))
        assertNull(LocalWebTvServer.resolveConfinedMediaFile(baseDir, outsideFile.toURI().toString()))
        assertNull(LocalWebTvServer.resolveConfinedMediaFile(baseDir, "${baseDir.absolutePath}/../outside.jpg"))
        assertNull(LocalWebTvServer.resolveConfinedMediaFile(baseDir, "file://evil.host${validLogo.absolutePath}"))
        assertNull(LocalWebTvServer.resolveConfinedMediaFile(baseDir, ""))
        assertNull(LocalWebTvServer.resolveConfinedMediaFile(baseDir, "http://example.com/a.jpg"))
    }

    @Test
    fun buildWebStateJsonIncludesDisplayDataAndExcludesRawPathsOrSecrets() {
        val baseDir = tempFolder.newFolder("masajidun_media")
        val logoFile = File(baseDir, "mosque_logo_99.png").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val state = MasajidunUiState(
            settings = MosqueSettings(
                mosqueName = "Masjid Al-Falah",
                logoUri = logoFile.toURI().toString(),
                backgroundImageUri = "file:///data/user/0/secret/private.jpg"
            ),
            runningTexts = listOf(
                RunningTextEntity(id = 1, content = "Selamat datang jamaah", isEnabled = true, sortOrder = 1)
            ),
            announcements = listOf(
                AnnouncementEntity(id = 2, title = "Kajian Subuh", description = "Ba'da Subuh", category = "KAJIAN")
            )
        )

        val json = LocalWebTvServer.buildWebStateJson(state, baseDir)
        assertTrue(json.contains("\"schema\":\"masajidun_tv_state_v1\""))
        assertTrue(json.contains("Masjid Al-Falah"))
        assertTrue(json.contains("Selamat datang jamaah"))
        assertTrue(json.contains("Kajian Subuh"))
        assertTrue(json.contains("\"hasCustomLogo\":true"))
        assertTrue(json.contains("\"hasCustomBg\":false"))
        assertFalse(json.contains("file://"))
        assertFalse(json.contains("mosque_logo_99.png"))
        assertFalse(json.contains("private.jpg"))
        assertFalse(json.contains("password"))
        assertFalse(json.contains("masajidun123"))
    }
}
