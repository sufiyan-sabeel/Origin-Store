package com.origin.store.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

/**
 * Catalog diagnostics.
 *
 * The data repository resolves every listing against its own source and publishes the result as
 * diagnostics/report.json. The app reads that file instead of guessing: a listing that the report
 * calls external-only really has releases with no APK in them, and one it calls no-releases really
 * has none. Nothing here is inferred from a repository URL alone.
 */
@Serializable
data class DiagListing(
    val id: String = "",
    val name: String = "",
    val host: String = "",
    val repo: String? = null,
    /** downloadable | external-only | no-releases | pending | invalid | error */
    val state: String = "",
    val reason: String = "",
)

@Serializable
data class DiagReport(
    val total: Int = 0,
    val repos: Int = 0,
    val mirrorRepos: Int = 0,
    val states: Map<String, Int> = emptyMap(),
    val reasons: Map<String, Int> = emptyMap(),
    val listings: List<DiagListing> = emptyList(),
) {
    fun count(state: String) = states[state] ?: listings.count { it.state == state }
}

object CatalogDiagnostics {
    const val URL = "https://raw.githubusercontent.com/sufiyan-sabeel/Origin-Store-Data/main/diagnostics/report.json"

    @Volatile private var cached: DiagReport? = null

    /** Parsed report, or null when it cannot be read. Cached for the session; [force] refetches. */
    suspend fun load(force: Boolean = false): DiagReport? = withContext(Dispatchers.IO) {
        if (!force) cached?.let { return@withContext it }
        runCatching {
            val raw = Net.text(URL, noStore = force)
            json.decodeFromString(DiagReport.serializer(), raw).also { cached = it }
        }.getOrNull()
    }

    /** Why a listing is or is not downloadable, as the data repository classified it. */
    fun stateOf(report: DiagReport?, appId: String): String? =
        report?.listings?.firstOrNull { it.id == appId }?.state?.takeIf { it.isNotEmpty() }
}
