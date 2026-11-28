package com.noscroll.app

import com.noscroll.app.data.UpdateRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {

    @Test
    fun newerPatchIsDetected() {
        assertTrue(UpdateRepository.isNewer("1.0.2", "1.0.1"))
    }

    @Test
    fun sameVersionIsNotNewer() {
        assertFalse(UpdateRepository.isNewer("1.0.2", "1.0.2"))
    }

    @Test
    fun numericPartsAreComparedAsNumbers() {
        assertTrue(UpdateRepository.isNewer("1.0.10", "1.0.9"))
    }

    @Test
    fun olderVersionIsNotNewer() {
        assertFalse(UpdateRepository.isNewer("1.0.1", "1.0.2"))
    }
}
