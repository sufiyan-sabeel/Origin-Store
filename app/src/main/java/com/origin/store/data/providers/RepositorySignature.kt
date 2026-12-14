package com.origin.store.data.providers

import java.io.File
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.util.jar.JarEntry
import java.util.jar.JarFile

/**
 * Signature verification for a signed repository index.
 *
 * F-Droid publishes its index as a signed JAR. Verifying it means two separate things, and both
 * have to hold before anything is called verified:
 *
 *  1. the JAR signature itself is intact — reading an entry throws if the content no longer matches
 *     the digests in META-INF;
 *  2. the certificate that signed it is the key we already trust.
 *
 * A valid signature from an unknown key is [Status.UNTRUSTED_KEY], not success. HTTPS is not
 * verification, and a valid APK signature says nothing about the metadata that pointed at it.
 */
object RepositorySignature {

    /** F-Droid's repository index signing certificate, from their published signing keys page. */
    const val FDROID_INDEX_KEY = "43238d512c1e5eb2d6569f4a3afbf5523418b82e0a3ed1552770abb9a9c9ccab"

    enum class Status {
        /** Signature intact and signed by a trusted key. */
        VERIFIED,
        /** Signature intact, but the signer is not a key we trust. */
        UNTRUSTED_KEY,
        /** The content does not match the signature: tampered or corrupted. */
        INVALID_SIGNATURE,
        /** No signature at all. Unsigned metadata is not trusted. */
        UNSIGNED,
        /**
         * Signature files are present, but this runtime refused to check them (a legacy digest the
         * platform's JAR verifier declines, for example). Not the same as unsigned, and never
         * treated as verified.
         */
        UNVERIFIABLE_ALGORITHM,
        /** Signed by a trusted key whose certificate has expired. */
        EXPIRED,
        /** Could not be opened or the index entry is missing. */
        UNREADABLE,
    }

    data class Result(
        val status: Status,
        /** SHA-256 of the signing certificate, lowercase hex, when one could be read. */
        val fingerprint: String? = null,
        val subject: String? = null,
        val notAfter: Long? = null,
        val detail: String = "",
    ) {
        val trusted: Boolean get() = status == Status.VERIFIED
    }

    /**
     * Verifies [entryName] inside [file].
     *
     * @param trustedFingerprints lowercase SHA-256 certificate fingerprints accepted for this repository.
     * @param now clock override for tests.
     */
    fun verifyJar(
        file: File,
        entryName: String = "index-v1.json",
        trustedFingerprints: Set<String> = setOf(FDROID_INDEX_KEY),
        now: Long = System.currentTimeMillis(),
    ): Result {
        if (!file.isFile || !file.canRead()) return Result(Status.UNREADABLE, detail = "cannot read ${file.name}")

        var entry: JarEntry?
        var cert: X509Certificate? = null
        try {
            JarFile(file).use { jar ->
                entry = jar.getJarEntry(entryName)
                    ?: return Result(Status.UNREADABLE, detail = "$entryName is not in the archive")
                // The whole entry has to be read: the JAR verifier checks digests as the bytes stream,
                // and it throws rather than returning bad data.
                jar.getInputStream(entry).use { input ->
                    val buf = ByteArray(64 * 1024)
                    while (input.read(buf) >= 0) { /* drain */ }
                }
                val fromEntry: List<java.security.cert.Certificate>? = entry.certificates?.toList()
                val chain: List<java.security.cert.Certificate>? = fromEntry
                    ?: entry.codeSigners?.firstOrNull()?.signerCertPath?.certificates
                cert = chain?.firstOrNull() as? X509Certificate
            }
        } catch (e: SecurityException) {
            return Result(Status.INVALID_SIGNATURE, detail = e.message ?: "signature does not match the content")
        } catch (e: Exception) {
            return Result(Status.UNREADABLE, detail = e.message ?: e::class.simpleName ?: "unreadable")
        }

        val c = cert ?: return Result(
            if (hasSignatureFiles(file)) Status.UNVERIFIABLE_ALGORITHM else Status.UNSIGNED,
            detail = if (hasSignatureFiles(file)) "signature present but this runtime would not check it" else "no signing certificate on $entryName",
        )
        val fp = fingerprint(c)
        val trusted = trustedFingerprints.any { it.equals(fp, ignoreCase = true) }
        val expired = c.notAfter?.time?.let { it < now } ?: false
        return when {
            !trusted -> Result(Status.UNTRUSTED_KEY, fp, c.subjectX500Principal?.name, c.notAfter?.time, "signed by an unknown key")
            expired -> Result(Status.EXPIRED, fp, c.subjectX500Principal?.name, c.notAfter?.time, "the signing certificate has expired")
            else -> Result(Status.VERIFIED, fp, c.subjectX500Principal?.name, c.notAfter?.time, "signature intact, key trusted")
        }
    }

    /** True when the archive carries a JAR signature block, whatever the verifier made of it. */
    fun hasSignatureFiles(file: File): Boolean = runCatching {
        JarFile(file).use { jar ->
            jar.entries().asSequence().any { e ->
                val n = e.name.uppercase()
                n.startsWith("META-INF/") && (n.endsWith(".SF") || n.endsWith(".RSA") || n.endsWith(".DSA") || n.endsWith(".EC"))
            }
        }
    }.getOrDefault(false)

    /** SHA-256 of the DER-encoded certificate, lowercase hex, the form F-Droid publishes. */
    fun fingerprint(cert: X509Certificate): String =
        MessageDigest.getInstance("SHA-256").digest(cert.encoded).joinToString("") { "%02x".format(it) }

    /** True only when a result may be shown as verified. */
    fun isVerified(result: Result?): Boolean = result?.status == Status.VERIFIED
}
