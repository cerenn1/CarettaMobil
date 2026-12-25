package com.caretta.guard.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KonumKalitesiTest {
    @Test fun seviyeSinirlari() {
        assertEquals(KonumKalitesi.Seviye.IYI, KonumKalitesi.seviye(20f))
        assertEquals(KonumKalitesi.Seviye.ORTA, KonumKalitesi.seviye(20.5f))
        assertEquals(KonumKalitesi.Seviye.ORTA, KonumKalitesi.seviye(100f))
        assertEquals(KonumKalitesi.Seviye.ZAYIF, KonumKalitesi.seviye(250f))
    }

    @Test fun dogrulukMetni() {
        assertEquals("±8 m", KonumKalitesi.dogrulukMetni(7.6f))
        assertEquals("±1 m", KonumKalitesi.dogrulukMetni(0f))
        assertEquals("±1,5 km", KonumKalitesi.dogrulukMetni(1450f))
    }

    @Test fun tazelik() {
        assertTrue(KonumKalitesi.tazeMi(30_000))
        assertFalse(KonumKalitesi.tazeMi(3 * 60_000))
        assertFalse(KonumKalitesi.tazeMi(-1))
    }

    @Test fun zayifKonumdaUyariVar() {
        assertTrue(KonumKalitesi.ozet(300f).contains("tekrar dene"))
        assertFalse(KonumKalitesi.ozet(8f).contains("tekrar dene"))
    }

    @Test fun hedefDoguluk() {
        assertTrue(KonumKalitesi.yeterliMi(12f))
        assertTrue(KonumKalitesi.yeterliMi(20f))
        assertFalse(KonumKalitesi.yeterliMi(150f))   // ağ (baz istasyonu) konumu: beklemeye devam
    }

    @Test fun dahaIyiOlcum() {
        assertTrue(KonumKalitesi.dahaIyiMi(30f, null))
        assertTrue(KonumKalitesi.dahaIyiMi(8f, 120f))
        assertFalse(KonumKalitesi.dahaIyiMi(300f, 25f))
    }

    @Test fun mesafeMetni() {
        assertEquals("340 m", KonumKalitesi.mesafeMetni(340.4))
        assertEquals("1,3 km", KonumKalitesi.mesafeMetni(1250.0))
        assertEquals("1.3 km", KonumKalitesi.mesafeMetni(1250.0, java.util.Locale.ENGLISH))
    }
}
