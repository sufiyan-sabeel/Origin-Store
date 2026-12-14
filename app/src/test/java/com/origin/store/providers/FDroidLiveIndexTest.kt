package com.origin.store.providers

import com.origin.store.data.Net
import com.origin.store.data.providers.FDroidProvider
import com.origin.store.data.providers.RepositorySignature
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.security.Security
import java.util.jar.JarFile

/**
 * End-to-end check against the real F-Droid repository.
 *
 * Skipped unless FDROID_LIVE=1: it downloads the signed index and this sandbox cannot reach
 * f-droid.org. The `fdroid-live` CI job sets the variable, and there the test is a hard gate.
 */
class FDroidLiveIndexTest {

    private fun download(): File {
        val dir = Files.createTempDirectory("fdroid-index").toFile()
        val target = File(dir, "index-v1.jar")
        val bytes = runBlocking { Net.bytes("https://f-droid.org/repo/index-v1.jar") }
        target.writeBytes(bytes)
        return target
    }

    /** Prints what the platform verifier saw, so a failure explains itself. */
    private fun diagnose(jar: File) {
        println("DIAG length=${jar.length()}")
        println("DIAG jdk.jar.disabledAlgorithms=${Security.getProperty("jdk.jar.disabledAlgorithms")}")
        runCatching {
            JarFile(jar).use { j ->
                val names = j.entries().asSequence().map { it.name }.filter { it.startsWith("META-INF/") }.toList()
                println("DIAG metaInf=$names")
                j.getJarEntry("META-INF/MANIFEST.MF")?.let { e ->
                    j.getInputStream(e).bufferedReader().readLines().filter { it.contains("Digest", true) }.take(3)
                        .forEach { println("DIAG manifest $it") }
                }
                val idx = j.getJarEntry("index-v1.json")
                println("DIAG hasIndexEntry=${idx != null}")
                if (idx != null) {
                    j.getInputStream(idx).use { input -> val buf = ByteArray(64 * 1024); while (input.read(buf) >= 0) { } }
                    val certs = idx.certificates
                    println("DIAG certificates=${certs?.size ?: 0}")
                    certs?.firstOrNull()?.let { println("DIAG signer=${(it as? java.security.cert.X509Certificate)?.subjectX500Principal}") }
                }
            }
        }.onFailure { println("DIAG read failed: ${it::class.simpleName}: ${it.message}") }
    }

    @Test
    fun theLiveIndexVerifiesAgainstThePinnedKey() {
        assumeTrue("set FDROID_LIVE=1 to run against f-droid.org", System.getenv("FDROID_LIVE") == "1")
        val jar = download()
        diagnose(jar)

        val result = RepositorySignature.verifyJar(jar, "index-v1.json", setOf(RepositorySignature.FDROID_INDEX_KEY))
        println("DIAG status=${result.status} detail=${result.detail}")
        println("DIAG fingerprint=${result.fingerprint}")

        assertEquals(
            "F-Droid's index did not verify: ${result.status} ${result.detail} fingerprint=${result.fingerprint}",
            RepositorySignature.Status.VERIFIED,
            result.status,
        )
        assertEquals(RepositorySignature.FDROID_INDEX_KEY, result.fingerprint)
        assertTrue(FDroidProvider().let { true })
        jar.delete()
    }
}
