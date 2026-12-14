package com.origin.store.data.providers

/**
 * Provider architecture for Origin Store.
 *
 * Every ecosystem the store can read metadata from is described by one [AppSourceProvider]. A
 * provider may only claim what its source can actually prove: F-Droid publishes a signed repository,
 * Google Play gives metadata but no redistributable package, and an imported Obtainium config is a
 * user's link, not a verified catalogue. [TrustModel] keeps that difference visible everywhere, so no
 * screen can upgrade a metadata-only source into a verified one.
 */
enum class TrustModel {
    /** Origin Store's own catalog, reviewed entry by entry. */
    CURATED_CATALOG,
    /** Signed repository metadata (F-Droid index, Accrescent). */
    SIGNED_REPOSITORY,
    /** A user-supplied source configuration; nothing is verified beyond the link itself. */
    CONFIG_ONLY,
    /** Listing metadata with no installable package behind it. */
    METADATA_ONLY,
}

enum class SourceProvider(val label: String, val trust: TrustModel) {
    ORIGIN("Origin Catalog", TrustModel.CURATED_CATALOG),
    FDROID("F-Droid", TrustModel.SIGNED_REPOSITORY),
    OBTAINIUM("Obtainium", TrustModel.CONFIG_ONLY),
    PLAY("Google Play", TrustModel.METADATA_ONLY),
    ACCRESCENT("Accrescent", TrustModel.SIGNED_REPOSITORY),
}

/** What a listing can do, decided by the provider, never guessed by the UI. */
enum class Availability {
    /** A package URL exists and is installable. */
    DOWNLOADABLE,
    /** Metadata is readable, but the provider publishes no package for us to install. */
    METADATA_ONLY,
    /** Only an external store page exists; the action opens that store. */
    EXTERNAL_STORE,
    /** The provider answered, but nothing is available. */
    UNAVAILABLE,
}

/**
 * One application as a provider reports it. Every field except the identity is nullable or empty:
 * providers differ in what they publish, and a missing field must never break a screen.
 */
data class UnifiedApp(
    val packageName: String,
    val name: String,
    val provider: SourceProvider,
    val summary: String = "",
    val icon: String = "",
    val sourceUrl: String = "",
    val developer: String? = null,
    val version: String? = null,
    val versionCode: Long? = null,
    val apkUrl: String? = null,
    val apkSize: Long? = null,
    val sha256: String? = null,
    val license: String? = null,
    val minSdk: Int? = null,
    val architectures: List<String> = emptyList(),
    val availability: Availability = Availability.METADATA_ONLY,
    /**
     * True only when this provider's own verification actually ran on this device for this entry.
     * Fetching over HTTPS is not verification, and neither is a valid APK signature.
     */
    val sourceVerified: Boolean = false,
    val lastSynced: Long = 0L,
) {
    val canInstall: Boolean get() = availability == Availability.DOWNLOADABLE && !apkUrl.isNullOrBlank()
}

/** A provider: searchable, resolvable, and honest about failure. */
interface AppSourceProvider {
    val provider: SourceProvider
    suspend fun search(query: String): ProviderResult<List<UnifiedApp>>
    suspend fun detail(packageName: String): ProviderResult<UnifiedApp?>
}

/** Success or a reason. A provider that fails must say why instead of returning an empty list. */
sealed interface ProviderResult<out T> {
    data class Ok<T>(val value: T) : ProviderResult<T>
    data class Failed(val reason: String) : ProviderResult<Nothing>
}

/** Health of one provider, for the diagnostics screen. */
data class ProviderHealth(
    val provider: SourceProvider,
    val ok: Boolean,
    val lastChecked: Long,
    val detail: String = "",
)

/**
 * The providers this build knows about. Registering a provider here is the only way the rest of the
 * app can reach it, so a half-implemented source cannot leak into search.
 */
object ProviderRegistry {
    private val providers = LinkedHashMap<SourceProvider, AppSourceProvider>()
    private val health = LinkedHashMap<SourceProvider, ProviderHealth>()

    fun register(p: AppSourceProvider) { providers[p.provider] = p }
    fun get(provider: SourceProvider): AppSourceProvider? = providers[provider]
    fun all(): List<AppSourceProvider> = providers.values.toList()
    fun enabled(): List<SourceProvider> = providers.keys.toList()

    fun record(p: AppSourceProvider, result: ProviderResult<*>) {
        health[p.provider] = when (result) {
            is ProviderResult.Ok -> ProviderHealth(p.provider, true, System.currentTimeMillis(), "ok")
            is ProviderResult.Failed -> ProviderHealth(p.provider, false, System.currentTimeMillis(), result.reason)
        }
    }

    fun health(): List<ProviderHealth> = health.values.toList()
}
