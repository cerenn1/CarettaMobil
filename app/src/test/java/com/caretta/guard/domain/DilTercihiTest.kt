package com.caretta.guard.domain

import com.caretta.guard.ui.ortak.DilYoneticisi
import org.junit.Assert.assertEquals
import org.junit.Test

class DilTercihiTest {
    @Test fun turkceTurkceKalirDigerleriIngilizceyeDuser() {
        assertEquals("tr", DilYoneticisi.digerineGore("tr"))
        assertEquals("en", DilYoneticisi.digerineGore("en"))
        assertEquals("en", DilYoneticisi.digerineGore("de"))
        assertEquals("en", DilYoneticisi.digerineGore(null))
    }

    @Test fun anahtarIkiDilArasindaGidipGelir() {
        assertEquals("en", DilYoneticisi.karsiti("tr"))
        assertEquals("tr", DilYoneticisi.karsiti("en"))
    }
}
