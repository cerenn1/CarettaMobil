package com.caretta.guard.domain

import com.caretta.guard.data.model.Oncelik
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class HatirlatmaPlaniTest {
    private val saat = 3_600_000L
    private val ist = TimeZone.getTimeZone("Europe/Istanbul")

    @Test fun kritikIhlalUcSaatSonraUyarilir() {
        assertEquals(3 * saat, HatirlatmaPlani.slaUyariZamani(0, Oncelik.KRITIK))     // 4 sa × %75
        assertEquals(9 * saat, HatirlatmaPlani.slaUyariZamani(0, Oncelik.YUKSEK))     // 12 sa × %75
        assertNull(HatirlatmaPlani.slaUyariZamani(0, Oncelik.ORTA))
        assertNull(HatirlatmaPlani.slaUyariZamani(0, Oncelik.DUSUK))
    }

    @Test fun planGecmisteyseHemenSureDolduysaHic() {
        assertEquals(3 * saat, HatirlatmaPlani.slaUyariPlani(0, Oncelik.KRITIK, simdi = 1 * saat))
        assertEquals(3 * saat + 5, HatirlatmaPlani.slaUyariPlani(0, Oncelik.KRITIK, simdi = 3 * saat + 5))
        assertNull(HatirlatmaPlani.slaUyariPlani(0, Oncelik.KRITIK, simdi = 4 * saat))
    }

    private fun an(gun: Int, sa: Int, dk: Int) = Calendar.getInstance(ist).apply {
        clear(); set(2026, Calendar.DECEMBER, gun, sa, dk)
    }.timeInMillis

    @Test fun sonrakiKontrolBugunVeyaYarin2000() {
        assertEquals(an(20, 20, 0), HatirlatmaPlani.sonrakiKanitKontrolu(an(20, 10, 0), ist))
        assertEquals(an(20, 20, 0), HatirlatmaPlani.sonrakiKanitKontrolu(an(20, 19, 59), ist))
        assertEquals(an(21, 20, 0), HatirlatmaPlani.sonrakiKanitKontrolu(an(20, 20, 0), ist))   // tam 20:00 → yarın
        assertEquals(an(21, 20, 0), HatirlatmaPlani.sonrakiKanitKontrolu(an(20, 23, 0), ist))
    }

    @Test fun sezonDuyurulari() {
        assertEquals(HatirlatmaPlani.SezonDuyurusu.YAKLASIYOR, HatirlatmaPlani.sezonDuyurusu("2027-04-24"))
        assertEquals(HatirlatmaPlani.SezonDuyurusu.BASLADI, HatirlatmaPlani.sezonDuyurusu("2027-05-01"))
        assertNull(HatirlatmaPlani.sezonDuyurusu("2026-12-20"))
    }

    @Test fun hatirlatmaMetniSezonaGore() {
        assertTrue(HatirlatmaPlani.kanitHatirlatmasi(sezonda = true, yoneticiMi = false).second.contains("20:00"))
        assertTrue(HatirlatmaPlani.kanitHatirlatmasi(sezonda = false, yoneticiMi = true).first.contains("Otelinden"))
    }

    @Test fun kanitBildirimiGundeBirKez() {
        assertEquals(true, HatirlatmaPlani.kanitBildirimiGonderilsinMi(null, "2026-12-25", false))
        assertEquals(true, HatirlatmaPlani.kanitBildirimiGonderilsinMi("2026-12-24", "2026-12-25", false))
        assertEquals(false, HatirlatmaPlani.kanitBildirimiGonderilsinMi("2026-12-25", "2026-12-25", false))   // bugün zaten gitti
        assertEquals(false, HatirlatmaPlani.kanitBildirimiGonderilsinMi(null, "2026-12-25", true))           // kanıt yüklendi
    }
}
