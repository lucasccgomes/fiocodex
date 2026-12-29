package br.com.fiocodex.app

import br.com.fiocodex.app.data.matchesImage
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateImageTest {
    @Test fun onlyExactContentMatches() {
        val digest = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertTrue(matchesImage("abc".toByteArray(), digest))
        assertFalse(matchesImage("abc ".toByteArray(), digest))
    }
}
