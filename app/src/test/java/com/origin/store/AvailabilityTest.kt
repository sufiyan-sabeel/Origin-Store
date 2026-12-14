package com.origin.store

import com.origin.store.data.AppItem
import com.origin.store.data.listingHasNoSource
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression tests for the "Currently unavailable" bug.
 *
 * Both listings below load their metadata correctly and have a real APK in their repository, but
 * their catalog entry still carries the placeholders (`downloadUrl "#"`, `latestVersion "Latest"`,
 * `size "Varies"`) because the release is resolved on first download. The detail screen used to read
 * those placeholders as "unavailable" and disable the button before that could ever happen.
 */
class AvailabilityTest {

    private fun listing(id: String, repoUrl: String?, githubRepo: String?, pkg: String) = AppItem(
        id = id,
        name = id,
        description = "",
        icon = "",
        version = "Latest",
        latestVersion = "Latest",
        downloadUrl = "#",
        repoUrl = repoUrl,
        githubRepo = githubRepo,
        packageName = pkg,
        category = "Utility",
        size = "Varies",
    )

    /** Paplo-painite/Kinora-Effect, as the catalog stores it. */
    private val kinora = listing(
        "kinora-effect",
        "https://github.com/Paplo-painite/Kinora-Effect.git",
        "Paplo-painite/Kinora-Effect",
        "com.artcraft.effectcraft",
    )

    /** coleblvck/MethodCall, as the catalog stores it. */
    private val methodCall = listing(
        "method-call",
        "https://github.com/coleblvck/MethodCall",
        "coleblvck/MethodCall",
        "com.coleblvck.methodcall",
    )

    @Test
    fun unresolvedListingsWithARepositoryAreNotUnavailable() {
        assertFalse(listingHasNoSource(kinora))
        assertFalse(listingHasNoSource(methodCall))
    }

    @Test
    fun aRepositoryUrlAloneIsEnough() {
        val urlOnly = listing("url-only", "https://github.com/owner/repo", null, "com.example.urlonly")
        assertFalse(listingHasNoSource(urlOnly))
    }

    @Test
    fun aListingWithNoSourceIsUnavailable() {
        val orphan = listing("orphan", null, null, "com.example.orphan")
        assertTrue(listingHasNoSource(orphan))
    }

    @Test
    fun orbitOwnedListingsAreNeverUnavailable() {
        val orbit = listing("orbit:demo", null, null, "com.example.orbit")
        assertFalse(listingHasNoSource(orbit))
    }

    @Test
    fun nonGithubHostsCountAsSources() {
        val gitlab = listing("gitlab-demo", "https://gitlab.com/owner/repo", null, "com.example.gl")
        assertFalse(listingHasNoSource(gitlab))
        val codeberg = listing("codeberg-demo", "https://codeberg.org/owner/repo", null, "com.example.cb")
        assertFalse(listingHasNoSource(codeberg))
    }
}
