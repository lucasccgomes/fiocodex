package br.com.fiocodex.app

import br.com.fiocodex.app.ui.components.meterFraction
import org.junit.Assert.*
import org.junit.Test

class SignalMeterTest {
    @Test fun noMeterWhenDataIsMissing() {
        assertNull(meterFraction(null))
        assertNull(meterFraction(Double.NaN))
        assertNull(meterFraction(Double.POSITIVE_INFINITY))
    }

    @Test fun fillStaysWithinBounds() {
        assertEquals(0f, meterFraction(-1.0))
        assertEquals(.625f, meterFraction(62.5))
        assertEquals(1f, meterFraction(201.0))
    }
}
