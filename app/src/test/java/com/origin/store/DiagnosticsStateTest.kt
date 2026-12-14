package com.origin.store

import com.origin.store.data.ListingAvailability
import com.origin.store.data.availabilityFromDiagnostics
import com.origin.store.data.listingPublishesNoApk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The download button must not guess. These pin the mapping from a diagnostics state to what the
 * user is offered, including the case that matters most: a listing that is simply not resolved yet
 * must stay downloadable instead of being written off.
 */
class DiagnosticsStateTest {

    @Test
    fun everyReportedStateMapsToADecision() {
        assertEquals(ListingAvailability.DOWNLOADABLE, availabilityFromDiagnostics("downloadable"))
        assertEquals(ListingAvailability.NO_APK_PUBLISHED, availabilityFromDiagnostics("external-only"))
        assertEquals(ListingAvailability.NO_RELEASES, availabilityFromDiagnostics("no-releases"))
        assertEquals(ListingAvailability.SOURCE_MISSING, availabilityFromDiagnostics("invalid"))
        assertEquals(ListingAvailability.SOURCE_MISSING, availabilityFromDiagnostics("error"))
        assertEquals(ListingAvailability.PENDING, availabilityFromDiagnostics("pending"))
        assertEquals(ListingAvailability.UNKNOWN, availabilityFromDiagnostics(null))
    }

    @Test
    fun pendingIsItsOwnStateNotAnUnknownOne() {
        // A listing waiting on a provider must be labelled as unverified, never as confirmed.
        assertEquals(ListingAvailability.PENDING, availabilityFromDiagnostics("pending"))
    }

    @Test
    fun onlyProvenDeadEndsHideTheDownloadButton() {
        assertTrue(listingPublishesNoApk("external-only"))
        assertTrue(listingPublishesNoApk("no-releases"))
        assertTrue(listingPublishesNoApk("invalid"))
    }

    @Test
    fun unresolvedListingsStayDownloadable() {
        // A pending listing, or one with no report at all, must never lose its Download button.
        assertFalse(listingPublishesNoApk("pending"))
        assertFalse(listingPublishesNoApk(null))
        // and the pending state is never the same value as a confirmed download
        assertTrue(ListingAvailability.PENDING != ListingAvailability.DOWNLOADABLE)
        assertFalse(listingPublishesNoApk("downloadable"))
    }
}
