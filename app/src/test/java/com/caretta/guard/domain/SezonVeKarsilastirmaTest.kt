package com.caretta.guard.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SezonVeKarsilastirmaTest {

    // ---------- SezonTakvimi ----------
    @Test fun aralikta_sezonDisi_birSonrakiMayisaKalanGun() {
        val d = SezonTakvimi.hesapla("2026-12-20", 15, 0)
        assertFalse(d.sezonda)
        assertEquals(132, d.gunKalan)          // 20.12.2026 → 01.05.2027
        assertEquals(0, d.ilerlemeYuzde)
    }

    @Test fun nisanda_ayniYilinMayisinaSayar() {
        assertEquals(7, SezonTakvimi.hesapla("2026-04-24", 10, 0).gunKalan)
    }

    @Test fun sezonIcinde_bitiseKalanGunVeIlerleme() {
        val ilk = SezonTakvimi.hesapla("2026-05-01", 9, 0)
        assertTrue(ilk.sezonda); assertEquals(153, ilk.gunKalan); assertEquals(0, ilk.ilerlemeYuzde)
        val son = SezonTakvimi.hesapla("2026-09-30", 9, 0)
        assertEquals(1, son.gunKalan); assertEquals(99, son.ilerlemeYuzde)
    }

    @Test fun yasakSaatleri_gecisDakikalari() {
        val aksam = SezonTakvimi.hesapla("2026-07-01", 19, 30)
        assertFalse(aksam.yasakSaatinde); assertEquals(30, aksam.yasakDegisimeDakika)
        val gece = SezonTakvimi.hesapla("2026-07-01", 23, 0)
        assertTrue(gece.yasakSaatinde); assertEquals(9 * 60, gece.yasakDegisimeDakika)
        val sabah = SezonTakvimi.hesapla("2026-07-01", 7, 59)
        assertTrue(sabah.yasakSaatinde); assertEquals(1, sabah.yasakDegisimeDakika)
        val tam8 = SezonTakvimi.hesapla("2026-07-01", 8, 0)
        assertFalse(tam8.yasakSaatinde); assertEquals(12 * 60, tam8.yasakDegisimeDakika)
        assertEquals("2 sa 5 dk", SezonTakvimi.sureMetni(125))
    }

    // ---------- BolgeselKarsilastirma ----------
    @Test fun bolgedeUcOtelVarsa_bolgeOrtalamasiVeSira() {
        val s = BolgeselKarsilastirma.hesapla(90.0, listOf(80.0, 95.0, 70.0), listOf(80.0, 95.0, 70.0, 50.0))!!
        assertEquals(BolgeselKarsilastirma.Kapsam.BOLGE, s.kapsam)
        assertEquals(81.67, s.ortalama, 0.01)
        assertEquals(8.33, s.fark, 0.01)
        assertEquals(2, s.sira); assertEquals(4, s.toplamOtel)
    }

    @Test fun bolgedeYetersizOtel_platformaDuser_oDaYetmezseGosterilmez() {
        val s = BolgeselKarsilastirma.hesapla(60.0, listOf(80.0), listOf(80.0, 90.0, 70.0))!!
        assertEquals(BolgeselKarsilastirma.Kapsam.PLATFORM, s.kapsam)
        assertEquals(4, s.sira)
        assertNull(BolgeselKarsilastirma.hesapla(60.0, listOf(80.0), listOf(80.0, 90.0)))
    }

    @Test fun esitOranlarAyniSirayiPaylasir() {
        assertEquals(1, BolgeselKarsilastirma.hesapla(90.0, listOf(90.0, 90.0, 80.0), emptyList())!!.sira)
    }

    @Test fun yeniKatilanOtelKarsilastirmayaGirmez() {
        assertFalse(BolgeselKarsilastirma.karsilastirilabilir(1))
        assertTrue(BolgeselKarsilastirma.karsilastirilabilir(7))
    }
}
