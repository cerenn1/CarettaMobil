package com.caretta.guard.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlatformIstatistigiTest {
    @Test fun bosListedeOrtalamaYok() {
        assertNull(PlatformIstatistigi.ortalamaUyum(emptyList()))
    }

    @Test fun birVeIkiOteldeOrtalamaGizlenir() {
        assertNull(PlatformIstatistigi.ortalamaUyum(listOf(80.0)))
        assertNull(PlatformIstatistigi.ortalamaUyum(listOf(80.0, 40.0)))
    }

    @Test fun ucOteldeOrtalamaHesaplanir() {
        // web testindeki örnek: (10 + 50 + 30) / 3 = 30,0
        assertEquals(30.0, PlatformIstatistigi.ortalamaUyum(listOf(10.0, 50.0, 30.0))!!, 0.0)
        assertEquals(66.7, PlatformIstatistigi.ortalamaUyum(listOf(100.0, 100.0, 0.0))!!, 0.0)
    }

    @Test fun gecersizDegerlerAtlanirVeEsikYenidenKontrolEdilir() {
        assertNull(PlatformIstatistigi.ortalamaUyum(listOf(90.0, Double.NaN, 70.0)))
        assertEquals(80.0, PlatformIstatistigi.ortalamaUyum(listOf(90.0, Double.NaN, 70.0, 80.0))!!, 0.0)
    }

    @Test fun katkiciEsigi() {
        assertEquals(0, PlatformIstatistigi.katkiciSayisi(0))
        assertNull(PlatformIstatistigi.katkiciSayisi(1))
        assertNull(PlatformIstatistigi.katkiciSayisi(2))
        assertEquals(3, PlatformIstatistigi.katkiciSayisi(3))
    }
}
