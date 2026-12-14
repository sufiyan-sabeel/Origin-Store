package com.origin.store.providers

import com.origin.store.data.providers.RepositorySignature
import com.origin.store.data.providers.RepositorySignature.Status
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Real JAR fixtures, not mocks: one signed with a throwaway key, one whose content was changed
 * after signing, one with no signature at all. The verifier is the only thing standing between a
 * tampered index and a "verified" badge, so each failure mode gets its own test.
 */
class RepositorySignatureTest {

    /** SHA-256 of the fixture's signing certificate (CN=Origin Store Test Index). */
    private val testKey = "7a171275e94b9a3b0369161e3dd9d90855cad2380dd61e5c61d62ba7dc840a2c"

    private fun fixture(name: String): File {
        val url = javaClass.classLoader!!.getResource("jar/$name") ?: error("missing fixture $name")
        return File(url.toURI())
    }

    @Test
    fun signedByATrustedKeyIsVerified() {
        val r = RepositorySignature.verifyJar(fixture("fixture-signed.jar"), trustedFingerprints = setOf(testKey))
        assertEquals(Status.VERIFIED, r.status)
        assertTrue(r.trusted)
        assertEquals(testKey, r.fingerprint)
        assertTrue(r.subject.orEmpty().contains("Origin Store Test Index"))
    }

    @Test
    fun aValidSignatureFromAnUnknownKeyIsNotTrusted() {
        // The signature is intact; the key simply is not one we pinned. This must never be "verified".
        val r = RepositorySignature.verifyJar(fixture("fixture-signed.jar"), trustedFingerprints = setOf(RepositorySignature.FDROID_INDEX_KEY))
        assertEquals(Status.UNTRUSTED_KEY, r.status)
        assertFalse(r.trusted)
        assertFalse(RepositorySignature.isVerified(r))
        assertEquals(testKey, r.fingerprint)
    }

    @Test
    fun contentChangedAfterSigningIsRejected() {
        val r = RepositorySignature.verifyJar(fixture("fixture-tampered.jar"), trustedFingerprints = setOf(testKey))
        assertTrue("expected a rejected signature, got ${r.status}", r.status == Status.INVALID_SIGNATURE || r.status == Status.UNREADABLE)
        assertFalse(r.trusted)
    }

    @Test
    fun unsignedMetadataIsNeverTrusted() {
        val r = RepositorySignature.verifyJar(fixture("fixture-unsigned.jar"), trustedFingerprints = setOf(testKey))
        assertEquals(Status.UNSIGNED, r.status)
        assertFalse(r.trusted)
    }

    @Test
    fun aMissingEntryIsUnreadable() {
        val r = RepositorySignature.verifyJar(fixture("fixture-signed.jar"), entryName = "not-there.json", trustedFingerprints = setOf(testKey))
        assertEquals(Status.UNREADABLE, r.status)
    }

    @Test
    fun aMissingFileIsUnreadableNotVerified() {
        val r = RepositorySignature.verifyJar(File("/nonexistent/index.jar"), trustedFingerprints = setOf(testKey))
        assertEquals(Status.UNREADABLE, r.status)
        assertFalse(r.trusted)
    }

    @Test
    fun anExpiredCertificateDoesNotVerify() {
        // Same intact signature and trusted key, but judged as if the certificate had run out.
        val r = RepositorySignature.verifyJar(fixture("fixture-signed.jar"), trustedFingerprints = setOf(testKey), now = Long.MAX_VALUE / 2)
        assertEquals(Status.EXPIRED, r.status)
        assertFalse(r.trusted)
        assertNotNull(r.notAfter)
    }

    @Test
    fun aSignatureBlockIsDetectedEvenWhenItCannotBeChecked() {
        // The distinction that matters: "no signature" and "signature we could not check" are
        // different facts, and only one of them is the archive's fault.
        assertTrue(RepositorySignature.hasSignatureFiles(fixture("fixture-signed.jar")))
        assertFalse(RepositorySignature.hasSignatureFiles(fixture("fixture-unsigned.jar")))
    }

    @Test
    fun theFdroidKeyIsTheOneTheyPublish() {
        // Pinned from F-Droid's published signing keys page; a typo here would trust the wrong key.
        assertEquals(64, RepositorySignature.FDROID_INDEX_KEY.length)
        assertEquals(RepositorySignature.FDROID_INDEX_KEY.lowercase(), RepositorySignature.FDROID_INDEX_KEY)
        assertTrue(RepositorySignature.FDROID_INDEX_KEY.startsWith("43238d512c1e5eb2"))
    }
}
