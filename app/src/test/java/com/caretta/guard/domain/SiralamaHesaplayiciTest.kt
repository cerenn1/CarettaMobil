package com.caretta.guard.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SiralamaHesaplayiciTest {
    @Test fun esitPuanlarAyniSirayiPaylasirVeSonrakiAtlanir() {
        val s = SiralamaHesaplayici.sirala(listOf(1L to 120, 2L to 90, 3L to 90, 4L to 50), kendiId = 4)
        assertEquals(listOf(1, 2, 2, 4), s.ilkler.map { it.sira })
        assertEquals(4, s.kendi?.sira)
    }

    @Test fun ilkNSinirlanirAmaKendiSiraBulunur() {
        val puanlar = (1L..15L).map { it to (200 - it.toInt() * 10) }   // 1. kullanıcı en yüksek
        val s = SiralamaHesaplayici.sirala(puanlar, kendiId = 14, ilkN = 10)
        assertEquals(10, s.ilkler.size)
        assertEquals(14, s.kendi?.sira)
        assertEquals(15, s.toplamKatilimci)
    }

    @Test fun sifirPuanlilarListelenmez() {
        val s = SiralamaHesaplayici.sirala(listOf(1L to 30, 2L to 0, 3L to -10), kendiId = 2)
        assertEquals(1, s.toplamKatilimci)
        assertNull(s.kendi)
    }
}
