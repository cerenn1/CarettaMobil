package com.caretta.guard.domain

import com.caretta.guard.data.model.Oncelik
import org.junit.Assert.*
import org.junit.Test

class SlaHesaplayiciTest {
    private val sa = 3_600_000L

    @Test fun kritikte_dort_saat_sonra_asilir() {
        assertFalse(SlaHesaplayici.asildiMi(0, Oncelik.KRITIK, 4 * sa))
        assertTrue(SlaHesaplayici.asildiMi(0, Oncelik.KRITIK, 4 * sa + 1))
    }

    @Test fun kalan_sure_asilinca_negatif() {
        assertEquals(-sa, SlaHesaplayici.kalanMs(0, Oncelik.ORTA, 25 * sa))
    }

    @Test fun karar_sla_icinde_mi() {
        assertTrue(SlaHesaplayici.slaIcindeMi(0, Oncelik.YUKSEK, 12 * sa))
        assertFalse(SlaHesaplayici.slaIcindeMi(0, Oncelik.YUKSEK, 13 * sa))
    }

    @Test fun sure_metni() {
        assertEquals("45 dk", SlaHesaplayici.sureMetni(45 * 60_000L))
        assertEquals("3 sa 20 dk", SlaHesaplayici.sureMetni(-(3 * sa + 20 * 60_000L)))
        assertEquals("2 gün 4 sa", SlaHesaplayici.sureMetni(52 * sa))
    }
}
