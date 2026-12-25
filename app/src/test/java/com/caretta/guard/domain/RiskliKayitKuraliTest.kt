package com.caretta.guard.domain

import com.caretta.guard.data.model.YuvaDurumu
import com.caretta.guard.domain.RiskliKayitKurali.Olay
import com.caretta.guard.domain.RiskliKayitKurali.Otel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskliKayitKuraliTest {
    @Test fun yalnizcaRiskeGeciste() {
        assertTrue(RiskliKayitKurali.bildirilmeliMi(null, YuvaDurumu.RISK_ALTINDA))            // yeni riskli kayıt
        assertTrue(RiskliKayitKurali.bildirilmeliMi(YuvaDurumu.AKTIF, YuvaDurumu.RISK_ALTINDA)) // düzenlemede riske çekildi
        assertFalse(RiskliKayitKurali.bildirilmeliMi(YuvaDurumu.RISK_ALTINDA, YuvaDurumu.RISK_ALTINDA)) // zaten riskliydi
        assertFalse(RiskliKayitKurali.bildirilmeliMi(null, YuvaDurumu.AKTIF))
        YuvaDurumu.values().filter { it != YuvaDurumu.RISK_ALTINDA }.forEach {
            assertFalse(RiskliKayitKurali.bildirilmeliMi(null, it))
        }
    }

    @Test fun hedefOteller7KmVeKaydedeninOteli() {
        val belek = Otel(1, 36.8605, 31.0580)
        val kas = Otel(2, 36.20, 29.64)
        // Belek otelinin ~1 km yakınındaki kayıt → yalnızca Belek
        assertEquals(setOf(1L), RiskliKayitKurali.hedefOteller(36.8650, 31.0650, null, listOf(belek, kas)))
        // Uzakta ama Kaş personeli girdi → Kaş'ın yöneticisi de görür
        assertEquals(setOf(2L), RiskliKayitKurali.hedefOteller(36.50, 30.50, 2L, listOf(belek, kas)))
        assertEquals(emptySet<Long>(), RiskliKayitKurali.hedefOteller(36.50, 30.50, null, listOf(belek, kas)))
    }

    @Test fun kuyrukTeslimiVeKendiKaydi() {
        var k = RiskliKayitKurali.kuyrugaEkle(emptyList(), Olay(yuvaId = 10, kaydedenId = 5, otelIdleri = setOf(1, 2)))
        k = RiskliKayitKurali.kuyrugaEkle(k, Olay(yuvaId = 10, kaydedenId = 5, otelIdleri = setOf(1)))   // mükerrer eklenmez
        k = RiskliKayitKurali.kuyrugaEkle(k, Olay(yuvaId = 11, kaydedenId = 9, otelIdleri = setOf(1)))  // yöneticinin kendi kaydı
        assertEquals(3, k.size)
        val t = RiskliKayitKurali.teslimAl(k, otelId = 1, yoneticiId = 9)
        assertEquals(listOf(10L), t.yuvaIdleri)
        assertEquals(listOf("2:10:5"), t.kalanKuyruk)
        // İkinci teslimde aynı bildirim tekrar gelmez
        assertEquals(emptyList<Long>(), RiskliKayitKurali.teslimAl(t.kalanKuyruk, 1, 9).yuvaIdleri)
    }

    @Test fun kuyrukSiniri() {
        var k = emptyList<String>()
        repeat(80) { k = RiskliKayitKurali.kuyrugaEkle(k, Olay(it.toLong(), 1, setOf(1))) }
        assertEquals(RiskliKayitKurali.KUYRUK_SINIRI, k.size)
        assertEquals("1:79:1", k.last())
    }
}
