package com.origin.store.providers

import com.origin.store.data.providers.Availability
import com.origin.store.data.providers.FDroidProvider
import com.origin.store.data.providers.SourceProvider
import com.origin.store.data.providers.TrustModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Runs the F-Droid provider against responses captured from the live endpoints, so the parsing is
 * tested on the real shape rather than a shape written to match the code.
 */
class FDroidProviderTest {

    private val provider = FDroidProvider()

    /** https://search.f-droid.org/api/search_apps?q=keyboard (trimmed to three hits). */
    private val searchPayload = """
    {"apps": [
      {"name": "Unexpected Keyboard", "summary": "Lightweight and privacy-conscious virtual keyboard for Android.",
       "icon": "https://ftp.fau.de/fdroid/repo/juloo.keyboard2/en-US/icon_ug0YqsQXv5P1BYhuyZ-Vi11iEw0KHxcNPykVJIHAFs8=.png",
       "url": "https://f-droid.org/en/packages/juloo.keyboard2"},
      {"name": "Neo2 External Keyboard", "summary": "Supports the Neo2-Layout when using a physical keyboard.",
       "icon": "https://ftp.fau.de/fdroid/repo/de.viatorus.neo2externalkeyboard/en-US/icon_7-_RIK0Ow7OqvZhVUqSL_TOJWC3ZxKPM09pIMFd6zAs=.png",
       "url": "https://f-droid.org/en/packages/de.viatorus.neo2externalkeyboard"},
      {"name": "8Vim Keyboard", "summary": "A small screen keyboard inspired by VIM and 8Pen",
       "icon": "https://ftp.fau.de/fdroid/repo/inc.flide.vi8/en-US/icon_UgzWpVbB10BJhpbQa3tR7tT3av2GviWW888CfaqXmgs=.png",
       "url": "https://f-droid.org/en/packages/inc.flide.vi8"}
    ]}
    """.trimIndent()

    /** https://f-droid.org/api/v1/packages/org.fdroid.fdroid */
    private val packagesPayload = """
    {"packageName":"org.fdroid.fdroid","suggestedVersionCode":2000053,
     "packages":[{"versionName":"2.0.3","versionCode":2000053},{"versionName":"2.0.2","versionCode":2000052},{"versionName":"2.0.1","versionCode":2000051}]}
    """.trimIndent()

    @Test
    fun searchMapsEveryHitToItsOwnPackage() {
        val apps = provider.parseSearch(searchPayload)
        assertEquals(3, apps.size)
        assertEquals(listOf("juloo.keyboard2", "de.viatorus.neo2externalkeyboard", "inc.flide.vi8"), apps.map { it.packageName })
        assertEquals("Unexpected Keyboard", apps[0].name)
        assertTrue(apps[0].icon.startsWith("https://ftp.fau.de/fdroid/repo/"))
        assertTrue(apps.all { it.provider == SourceProvider.FDROID })
    }

    @Test
    fun searchResultsDoNotClaimToBeInstallable() {
        // A search hit carries no version code, so there is no APK path yet: metadata only.
        val apps = provider.parseSearch(searchPayload)
        assertTrue(apps.all { it.availability == Availability.METADATA_ONLY })
        assertTrue(apps.all { it.apkUrl == null })
        assertTrue(apps.none { it.canInstall })
    }

    @Test
    fun nothingIsMarkedVerifiedWithoutASignatureCheck() {
        assertTrue(provider.parseSearch(searchPayload).none { it.sourceVerified })
        val detail = provider.parsePackages(packagesPayload, "org.fdroid.fdroid")
        assertNotNull(detail)
        assertFalse(detail!!.sourceVerified)
        assertEquals(TrustModel.SIGNED_REPOSITORY, SourceProvider.FDROID.trust)
    }

    @Test
    fun detailPicksTheNewestVersionAndBuildsTheRepositoryPath() {
        val app = provider.parsePackages(packagesPayload, "org.fdroid.fdroid")!!
        assertEquals("2.0.3", app.version)
        assertEquals(2000053L, app.versionCode)
        assertEquals("https://f-droid.org/repo/org.fdroid.fdroid_2000053.apk", app.apkUrl)
        assertEquals(Availability.DOWNLOADABLE, app.availability)
        assertTrue(app.canInstall)
    }

    @Test
    fun malformedPayloadsReturnNothingInsteadOfThrowing() {
        assertTrue(provider.parseSearch("not json").isEmpty())
        assertTrue(provider.parseSearch("""{"apps": []}""").isEmpty())
        assertNull(provider.parsePackages("not json", "org.example"))
        assertNull(provider.parsePackages("""{"packageName":"org.example","packages":[]}""", "org.example"))
    }

    @Test
    fun packageNameExtractionRejectsJunk() {
        assertEquals("juloo.keyboard2", provider.packageOf("https://f-droid.org/en/packages/juloo.keyboard2"))
        assertEquals("juloo.keyboard2", provider.packageOf("https://f-droid.org/packages/juloo.keyboard2/"))
        assertNull(provider.packageOf("https://f-droid.org/en/"))
        assertFalse(provider.isPackageName("not a package"))
    }
}
