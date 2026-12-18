package com.caretta.guard.domain

import com.caretta.guard.data.model.IhlalKategorisi
import com.caretta.guard.data.model.Oncelik
import org.junit.Assert.*
import org.junit.Test

class RiskHesaplayiciTest {
    @Test fun gece_yarisi_yuva_ihlali_tekrarla_kritik() {
        val s = RiskHesaplayici.hesapla(IhlalKategorisi.YUVA_YAKINI_RAHATSIZLIK, saat = 2, oncekiTekrarSayisi = 3)
        assertEquals(100, s.skor); assertEquals(Oncelik.KRITIK, s.oncelik)
    }

    @Test fun gunduz_copu_tekrarsiz_dusuk() {
        val s = RiskHesaplayici.hesapla(IhlalKategorisi.COP_ATIK, saat = 14, oncekiTekrarSayisi = 0)
        assertEquals(15, s.skor); assertEquals(Oncelik.DUSUK, s.oncelik)
    }

    @Test fun saat_puani_yasak_araliga_gore() {
        assertEquals(30, RiskHesaplayici.saatPuani(0)); assertEquals(30, RiskHesaplayici.saatPuani(5))
        assertEquals(15, RiskHesaplayici.saatPuani(6)); assertEquals(15, RiskHesaplayici.saatPuani(7))
        assertEquals(0, RiskHesaplayici.saatPuani(8)); assertEquals(0, RiskHesaplayici.saatPuani(19))
        assertEquals(18, RiskHesaplayici.saatPuani(20)); assertEquals(25, RiskHesaplayici.saatPuani(23))
    }

    @Test fun tekrar_puani_ucte_sinirlanir() {
        assertEquals(0, RiskHesaplayici.tekrarPuani(0)); assertEquals(10, RiskHesaplayici.tekrarPuani(1))
        assertEquals(30, RiskHesaplayici.tekrarPuani(3)); assertEquals(30, RiskHesaplayici.tekrarPuani(9))
        assertEquals(0, RiskHesaplayici.tekrarPuani(-2))
    }

    @Test fun oncelik_esikleri() {
        assertEquals(Oncelik.DUSUK, RiskHesaplayici.oncelikOf(29)); assertEquals(Oncelik.ORTA, RiskHesaplayici.oncelikOf(30))
        assertEquals(Oncelik.ORTA, RiskHesaplayici.oncelikOf(54)); assertEquals(Oncelik.YUKSEK, RiskHesaplayici.oncelikOf(55))
        assertEquals(Oncelik.YUKSEK, RiskHesaplayici.oncelikOf(79)); assertEquals(Oncelik.KRITIK, RiskHesaplayici.oncelikOf(80))
    }

    @Test fun skor_bilesenleri_toplamdir() {
        val s = RiskHesaplayici.hesapla(IhlalKategorisi.GECE_ISIK_IHLALI, saat = 21, oncekiTekrarSayisi = 1)
        assertEquals(35 + 18 + 10, s.skor); assertEquals(Oncelik.YUKSEK, s.oncelik)
    }
}
