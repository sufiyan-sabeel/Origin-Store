package com.origin.store.data.providers

import com.origin.store.data.Net
import com.origin.store.data.json
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

/**
 * F-Droid.
 *
 * Two documented endpoints, both public:
 *   search.f-droid.org/api/search_apps?q=   name, summary, icon, package page
 *   f-droid.org/api/v1/packages/{pkg}       version names and codes
 *
 * The APK lives at a deterministic path in the repository (`{package}_{versionCode}.apk`), which is
 * why a version code is enough to build an install URL. What this class does NOT do is verify the
 * repository index signature: that is a signing-key check against F-Droid's published key, and until
 * it runs, [UnifiedApp.sourceVerified] stays false. An HTTPS fetch is not a signature check.
 */
class FDroidProvider(
    private val repoBase: String = "https://f-droid.org/repo/",
    private val searchBase: String = "https://search.f-droid.org/api/search_apps",
    private val apiBase: String = "https://f-droid.org/api/v1/packages/",
) : AppSourceProvider {

    override val provider = SourceProvider.FDROID

    /** The signed index. Verification downloads this once and checks it against the pinned key. */
    val indexUrl = "https://f-droid.org/repo/index-v1.jar"

    @Volatile private var indexResult: RepositorySignature.Result? = null

    /** Result of the last index verification this session, or null if it has not run. */
    fun lastVerification(): RepositorySignature.Result? = indexResult

    /** True only after the index signature was checked and the key matched. */
    fun repositoryTrusted(): Boolean = RepositorySignature.isVerified(indexResult)

    /**
     * Downloads the signed index and verifies it. Deliberately explicit: the index is tens of
     * megabytes, so this runs when the user asks for verification, not on every search.
     */
    suspend fun verifyIndex(cacheDir: File, trusted: Set<String> = setOf(RepositorySignature.FDROID_INDEX_KEY)): RepositorySignature.Result {
        val target = File(cacheDir, "fdroid-index-v1.jar")
        val result = try {
            if (!target.isFile || target.length() == 0L) {
                val bytes = Net.bytes(indexUrl)
                target.writeBytes(bytes)
            }
            RepositorySignature.verifyJar(target, "index-v1.json", trusted)
        } catch (e: Exception) {
            RepositorySignature.Result(RepositorySignature.Status.UNREADABLE, detail = e.message ?: "download failed")
        }
        indexResult = result
        // A failed or untrusted verification must not leave a file behind that a later run trusts.
        if (!result.trusted) runCatching { target.delete() }
        return result
    }

    @Serializable
    private data class SearchResponse(val apps: List<SearchHit> = emptyList())

    @Serializable
    private data class SearchHit(
        val name: String = "",
        val summary: String = "",
        val icon: String = "",
        val url: String = "",
    )

    @Serializable
    private data class PackagesResponse(
        val packageName: String = "",
        val suggestedVersionCode: Long? = null,
        val packages: List<PackageVersion> = emptyList(),
    )

    @Serializable
    private data class PackageVersion(val versionName: String = "", val versionCode: Long = 0L)

    override suspend fun search(query: String): ProviderResult<List<UnifiedApp>> {
        if (query.isBlank()) return ProviderResult.Ok(emptyList())
        return try {
            val raw = Net.text("$searchBase?q=${enc(query)}", noStore = true)
            ProviderResult.Ok(parseSearch(raw))
        } catch (e: Exception) {
            ProviderResult.Failed(e.message ?: "search failed")
        }
    }

    override suspend fun detail(packageName: String): ProviderResult<UnifiedApp?> {
        if (!isPackageName(packageName)) return ProviderResult.Failed("not a package name: $packageName")
        return try {
            val raw = Net.text("$apiBase$packageName", noStore = true)
            ProviderResult.Ok(parsePackages(raw, packageName))
        } catch (e: Exception) {
            ProviderResult.Failed(e.message ?: "lookup failed")
        }
    }

    /** Search payload -> listings. Exposed for tests, which run against a captured response. */
    internal fun parseSearch(raw: String): List<UnifiedApp> =
        runCatching { json.decodeFromString(SearchResponse.serializer(), raw).apps }
            .getOrDefault(emptyList())
            .mapNotNull(::fromHit)

    /** Package payload -> the newest release. Exposed for tests, which run against a captured response. */
    internal fun parsePackages(raw: String, requested: String): UnifiedApp? {
        val r = runCatching { json.decodeFromString(PackagesResponse.serializer(), raw) }.getOrNull() ?: return null
        val newest = r.packages.maxByOrNull { it.versionCode } ?: return null
        val pkg = r.packageName.ifEmpty { requested }
        return UnifiedApp(
            packageName = pkg,
            name = pkg,
            provider = SourceProvider.FDROID,
            sourceUrl = "https://f-droid.org/packages/$pkg/",
            version = newest.versionName,
            versionCode = newest.versionCode,
            apkUrl = apkUrl(pkg, newest.versionCode),
            availability = Availability.DOWNLOADABLE,
            sourceVerified = repositoryTrusted(),
        )
    }

    /** The repository path F-Droid uses for a release. */
    fun apkUrl(packageName: String, versionCode: Long): String = "$repoBase$packageName" + "_" + versionCode + ".apk"

    private fun fromHit(h: SearchHit): UnifiedApp? {
        val pkg = packageOf(h.url) ?: return null
        return UnifiedApp(
            packageName = pkg,
            name = h.name.ifEmpty { pkg },
            provider = SourceProvider.FDROID,
            summary = h.summary,
            icon = h.icon,
            sourceUrl = h.url,
            availability = Availability.METADATA_ONLY,
            sourceVerified = false,
        )
    }

    /** f-droid.org/en/packages/juloo.keyboard2 -> juloo.keyboard2 */
    internal fun packageOf(url: String): String? {
        val after = url.substringAfter("/packages/", "").trim('/')
        val pkg = after.substringBefore('/')
        return pkg.takeIf { isPackageName(it) }
    }

    internal fun isPackageName(s: String): Boolean =
        s.length in 3..200 && PKG.matches(s)

    private fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8")

    private companion object {
        val PKG = Regex("""^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)+$""")
    }
}
