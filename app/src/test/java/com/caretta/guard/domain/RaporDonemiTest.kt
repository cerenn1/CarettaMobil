package com.caretta.guard.domain

import com.caretta.guard.domain.UyumHesaplayici.GunDurumu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RaporDonemiTest {
    private fun g(t: String, d: GunDurumu) = t to d

    @Test fun ardisikEksikGunlerAraliklaraGruplanir() {
        val gunler = listOf(
            g("2026-07-21", GunDurumu.KANITLI), g("2026-07-22", GunDurumu.EKSIK), g("2026-07-23", GunDurumu.EKSIK),
            g("2026-07-24", GunDurumu.KANITLI), g("2026-07-25", GunDurumu.EKSIK), g("2026-07-26", GunDurumu.EKSIK)
        )
        val a = RaporDonemi.eksikAraliklar(gunler)
        assertEquals(listOf("2026-07-22" to "2026-07-23", "2026-07-25" to "2026-07-26"), a)
        assertEquals("4 gün eksik: 22.07.2026 – 23.07.2026, 25.07.2026 – 26.07.2026", RaporDonemi.eksikGunMetni(a))
    }

    @Test fun ayGecisindeAralikBolunmez_katilimOncesiEksikSayilmaz() {
        val gunler = listOf(
            g("2026-07-30", GunDurumu.KATILIM_ONCESI), g("2026-07-31", GunDurumu.EKSIK),
            g("2026-08-01", GunDurumu.EKSIK), g("2026-08-02", GunDurumu.EKSIK)
        )
        assertEquals("3 gün eksik: 31.07.2026 – 02.08.2026 arası kesintisiz", RaporDonemi.eksikGunMetni(RaporDonemi.eksikAraliklar(gunler)))
    }

    @Test fun tekGunVeHicEksikYok() {
        assertEquals("1 gün eksik: 05.08.2026", RaporDonemi.eksikGunMetni(listOf("2026-08-05" to "2026-08-05")))
        assertEquals("Dönemde eksik gün bulunmamaktadır.", RaporDonemi.eksikGunMetni(emptyList()))
    }

    @Test fun donemDogrulamasi() {
        val bugun = "2026-12-20"
        assertNull(RaporDonemi.dogrula("2026-11-01", "2026-11-30", bugun))
        assertEquals("Bitiş tarihi başlangıç tarihinden önce olamaz.", RaporDonemi.dogrula("2026-11-30", "2026-11-01", bugun))
        assertEquals("Bitiş tarihi gelecekte olamaz.", RaporDonemi.dogrula("2026-12-01", "2026-12-21", bugun))
        assertNull(RaporDonemi.dogrula("2025-12-21", "2026-12-20", bugun))                 // tam 365 gün
        assertEquals("Rapor aralığı en fazla 365 gün olabilir.", RaporDonemi.dogrula("2025-12-20", "2026-12-20", bugun))
    }

    @Test fun donemGunleriUclarDahil() {
        assertEquals(listOf("2026-02-27", "2026-02-28", "2026-03-01"), RaporDonemi.gunler("2026-02-27", "2026-03-01"))
    }
}
