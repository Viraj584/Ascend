package com.ascend.workout

import com.ascend.workout.domain.security.PinHasher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {
    @Test
    fun `isValidPinFormat enforces 4 to 6 digits`() {
        assertFalse(PinHasher.isValidPinFormat("123"))
        assertFalse(PinHasher.isValidPinFormat("1234567"))
        assertFalse(PinHasher.isValidPinFormat("12ab"))
        assertTrue(PinHasher.isValidPinFormat("1234"))
        assertTrue(PinHasher.isValidPinFormat("048291"))
    }

    @Test
    fun `hashPin uses unique random salt and verifies exact pin only`() {
        val first = PinHasher.hashPin("4829")
        val second = PinHasher.hashPin("4829")

        assertNotEquals(first.saltBase64, second.saltBase64)
        assertNotEquals(first.hashBase64, second.hashBase64)

        assertTrue(PinHasher.verifyPin("4829", first.saltBase64, first.hashBase64))
        assertTrue(PinHasher.verifyPin("4829", second.saltBase64, second.hashBase64))
        assertFalse(PinHasher.verifyPin("0000", first.saltBase64, first.hashBase64))
        assertFalse(PinHasher.verifyPin("48291", first.saltBase64, first.hashBase64))
    }
}
