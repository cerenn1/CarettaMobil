package com.caretta.guard.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KapsamAlaniTest {

    @Test fun yirmiBirResmiKumsalBesIldeGruplanir() {
        assertEquals(21, KapsamAlani.RESMI_KUMSALLAR.size)
        assertEquals(listOf("Muğla", "Antalya", "Mersin", "Adana", "Hatay"), KapsamAlani.ilBazinda().keys.toList())
    }

    @Test fun yakinKonumEnYakinKumsalaUzakKonumHicbirineAtanmaz() {
        assertEquals("Belek", KapsamAlani.enYakinKumsal(36.85, 31.10)?.ad)
        assertNull(KapsamAlani.enYakinKumsal(39.92, 32.85)) // Ankara: 25 km eşiğinin çok dışında
    }

    @Test fun ucunAltindakiBolgeDigerBolgeyeTasinirVeSonaYazilir() {
        val belek = List(4) { 36.86 to 31.05 }
        val patara = List(2) { 36.27 to 29.32 }   // k-anonimlik: 2 < 3 → ayrı gösterilmez
        val ankara = listOf(39.92 to 32.85)       // eşleşmeyen → Diğer Bölge
        val sonuc = KapsamAlani.bolgeDagilimi(belek + patara + ankara)
        assertEquals(listOf("Belek", KapsamAlani.DIGER_BOLGE), sonuc.map { it.bolge })
        assertEquals(4, sonuc[0].sayi)
        assertEquals("Antalya", sonuc[0].il)
        assertEquals(3, sonuc[1].sayi)
    }

    @Test fun bosListeBosSonucVerir() {
        assertEquals(emptyList<KapsamAlani.BolgeSayisi>(), KapsamAlani.bolgeDagilimi(emptyList()))
    }
}
