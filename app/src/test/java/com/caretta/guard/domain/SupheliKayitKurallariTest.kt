package com.caretta.guard.domain

import com.caretta.guard.data.model.Oncelik
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupheliKayitKurallariTest {
    private val belek = 36.8605 to 31.0580
    private val dk = 60_000L

    @Test fun yediKmIciYakinSayilir_disiUzak() {
        assertFalse(SupheliKayitKurallari.konumUzakMi(belek.first, belek.second, 36.8560, 31.0450))   // ~1,3 km
        assertTrue(SupheliKayitKurallari.konumUzakMi(belek.first, belek.second, 36.7670, 31.3900))    // Side, ~31 km
    }

    @Test fun onDakikaIcindeIkinciKayitCokluSayilir() {
        val t = 1_000_000_000L
        assertTrue(SupheliKayitKurallari.kisaSuredeCokluMu(t, listOf(t, t + 4 * dk)))
        assertTrue(SupheliKayitKurallari.kisaSuredeCokluMu(t, listOf(t - 10 * dk, t)))      // sınır dahil
        assertFalse(SupheliKayitKurallari.kisaSuredeCokluMu(t, listOf(t, t + 11 * dk)))
        assertFalse(SupheliKayitKurallari.kisaSuredeCokluMu(t, listOf(t)))                   // tek kayıt
    }

    @Test fun fotografKuraliYalnizcaYuksekVeKritikte() {
        assertTrue(SupheliKayitKurallari.fotografEksikMi(Oncelik.KRITIK, null))
        assertTrue(SupheliKayitKurallari.fotografEksikMi(Oncelik.YUKSEK, " "))
        assertFalse(SupheliKayitKurallari.fotografEksikMi(Oncelik.YUKSEK, "/data/ihlal/a.jpg"))
        assertFalse(SupheliKayitKurallari.fotografEksikMi(Oncelik.ORTA, null))
    }

    @Test fun rozetlerBirlesir() {
        val t = 5_000_000L
        assertEquals(listOf(SupheRozeti.COKLU_KAYIT, SupheRozeti.FOTO_YOK),
            SupheliKayitKurallari.ihlalRozetleri(t, Oncelik.KRITIK, null, listOf(t, t + dk)))
        assertEquals(listOf(SupheRozeti.KONUM_UZAK),
            SupheliKayitKurallari.yuvaRozetleri(t, 36.7670, 31.3900, belek, listOf(t)))
        // Gönüllünün otel konumu yok: konum kuralı uygulanmaz
        assertEquals(emptyList<SupheRozeti>(), SupheliKayitKurallari.yuvaRozetleri(t, 36.7670, 31.3900, null, listOf(t)))
    }
}
