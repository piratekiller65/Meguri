package io.github.thisisartman.collectibles.alerts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** #265: the trip's background work, and what happens when Android won't let the trip start again. */
class TripSafetyTest {
    @Test fun twoFixesAtOnceSoundGetOffOnce() {
        // Review C10: fixes come every 2 s, and two can be worked on at the same time
        val claims = GetOffClaims()
        val start = CountDownLatch(1)
        val sounded = AtomicInteger()
        val pool = Executors.newFixedThreadPool(8)
        repeat(8) { pool.execute { start.await(); if (claims.claim("urasa", 600.0)) sounded.incrementAndGet() } }
        start.countDown()
        pool.shutdown()
        assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS))
        assertEquals(1, sounded.get())
    }

    @Test fun eachStopSoundsOnceAndOnlyWhenNear() {
        val claims = GetOffClaims()
        assertFalse(claims.claim("urasa", 1_500.0))
        assertTrue(claims.claim("urasa", 900.0))
        assertFalse(claims.claim("urasa", 300.0))
        assertTrue(claims.claim("nagaoka", 300.0))
        // Another route: every stop can sound again
        claims.reset()
        assertTrue(claims.claim("urasa", 300.0))
    }

    @Test fun refusedByAndroidKeepsTheTripToStartAgain() {
        // Review C9: restarted from the background after Android stopped the app, the trip may not go to the front.
        // It stays on, so opening Meguri starts it again; any other failure turns it off as before.
        assertTrue(TripRestart.keepsTripOn("android.app.ForegroundServiceStartNotAllowedException"))
        assertFalse(TripRestart.keepsTripOn(SecurityException::class.java.name))
        assertFalse(TripRestart.keepsTripOn(IllegalStateException::class.java.name))
    }
}
