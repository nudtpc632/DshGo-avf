package io.github.ccch1mneyyy.dsh_app.runtime

import java.io.File
import java.nio.file.Files
import java.util.Base64
import org.junit.Assert.*
import org.junit.Test

/**
 * The one-way DSH_HOME copy behind the run-mode switch. Pure JVM: the PRoot
 * side is a plain directory layout; the AVF side is the base64 map that
 * AvfProcess persists.
 */
class HomeMigrationTest {
    private fun rootfs(vararg files: Pair<String, String>): File {
        val base = Files.createTempDirectory("home-migrate").toFile()
        for ((rel, text) in files) {
            File(base, "root/.dsh/$rel").apply { parentFile!!.mkdirs() }.writeText(text)
        }
        return base
    }

    private fun b64(s: String): String = Base64.getEncoder().encodeToString(s.toByteArray())

    @Test fun exportReadsRegularFilesRelative() {
        val root = rootfs(
            "profiles/web/cordis.patch.yml" to "providers: {}",
            ".credentials.yaml" to "keys: []",
        )
        val out = HomeMigration.exportProot(root, "/storage/emulated/0")
        assertEquals(setOf("profiles/web/cordis.patch.yml", ".credentials.yaml"), out.keys)
        assertEquals("providers: {}", String(Base64.getDecoder().decode(out["profiles/web/cordis.patch.yml"])))
    }

    @Test fun exportEmptyWhenNoHome() {
        val base = Files.createTempDirectory("home-migrate-empty").toFile()
        assertTrue(HomeMigration.exportProot(base, "/storage/emulated/0").isEmpty())
    }

    @Test fun importWritesAndOverwrites() {
        val root = rootfs("profiles/web/cordis.patch.yml" to "old")
        val n = HomeMigration.importToProot(root, mapOf(
            "profiles/web/cordis.patch.yml" to b64("new"),
            "storages/workspace.json" to b64("{}"),
        ))
        assertEquals(2, n)
        assertEquals("new", File(root, "root/.dsh/profiles/web/cordis.patch.yml").readText())
        assertEquals("{}", File(root, "root/.dsh/storages/workspace.json").readText())
    }

    @Test fun importRejectsEscapeAndPhoneKeys() {
        val root = rootfs()
        assertThrows(IllegalArgumentException::class.java) {
            HomeMigration.importToProot(root, mapOf("../outside" to b64("x")))
        }
        assertThrows(IllegalArgumentException::class.java) {
            HomeMigration.importToProot(root, mapOf("/abs" to b64("x")))
        }
        assertThrows(IllegalArgumentException::class.java) {
            HomeMigration.importToProot(root, mapOf("@phone/bridge.json" to b64("x")))
        }
    }

    @Test fun importReplacesSymlinkDestination() {
        val root = rootfs("target.txt" to "target")
        val link = File(root, "root/.dsh/link.txt")
        Files.createSymbolicLink(link.toPath(), File(root, "root/.dsh/target.txt").toPath())
        HomeMigration.importToProot(root, mapOf("link.txt" to b64("plain")))
        assertFalse(Files.isSymbolicLink(link.toPath()))
        assertEquals("plain", link.readText())
        assertEquals("target", File(root, "root/.dsh/target.txt").readText())
    }

    @Test fun snapshotRoundTrip() {
        val files = mapOf("a.yml" to b64("a"), "b/c.json" to b64("{}"))
        val json = HomeMigration.snapshotJson(files)
        assertEquals(files, HomeMigration.avfSnapshot(json))
        assertTrue(HomeMigration.avfSnapshot(null).isEmpty())
        assertTrue(HomeMigration.avfSnapshot("").isEmpty())
    }

}