package com.origin.store.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * The catalog entry a developer hands to Origin-Store-Data.
 *
 * A static app cannot write to a protected GitHub repository, so publishing is a manifest
 * plus a pull request. This produces exactly the object the catalog stores, so a developer
 * can diff what the form says against what the catalog will contain.
 */
object Manifest {
    const val DATA_REPO = "https://github.com/sufiyan-sabeel/Origin-Store-Data"
    const val GUIDE_URL = "$DATA_REPO/blob/main/CONTRIBUTING.md"
    const val SUBMIT_URL = "$DATA_REPO/issues/new?labels=catalog&title="

    fun entry(
        id: String,
        name: String,
        packageName: String,
        author: String,
        description: String,
        icon: String,
        screenshots: List<String>,
        repoUrl: String,
        downloadUrl: String,
        category: String,
        platform: String,
        releaseKeyword: String,
    ): JsonObject = buildJsonObject {
        put("id", id)
        put("name", name)
        put("description", description)
        put("icon", icon)
        put("version", "Latest")
        put("latestVersion", "Latest")
        put("downloadUrl", downloadUrl.ifBlank { "#" })
        put("repoUrl", repoUrl)
        put("packageName", packageName)
        put("category", category)
        put("platform", platform)
        put("author", author)
        if (releaseKeyword.isNotBlank()) put("releaseKeyword", releaseKeyword)
        put("screenshots", JsonArray(screenshots.map { JsonPrimitive(it) }))
    }

    /** The manifest as the file the catalog wants: pretty printed, one entry. */
    fun pretty(entry: JsonObject): String =
        kotlinx.serialization.json.Json { prettyPrint = true }.encodeToString(JsonObject.serializer(), entry)
}
