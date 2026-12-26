package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Test

class PenaGateTest {
    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    @Test
    fun pbkdf2CocokDenganVektorUji() {
        // PBKDF2-HMAC-SHA256("password", "salt", 2 putaran, 32 bita)
        assertEquals(
            "ae4d0c95af6b46d32d0adff928f06dd02a303f8ef3c251dfd6e2d85a95474c43",
            hex(PenaGate.pbkdf2Sha256("password".toByteArray(), "salt".toByteArray(), 2, 32))
        )
    }
}
