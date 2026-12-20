package com.caretta.guard.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RiskUyarisiTest {
    private val bugun = "2026-12-20"

    @Test fun ardisikEksikGunDundenGeriyeSayilir() {
        val kanitli = setOf("2026-12-16", "2026-12-20")
        // 19, 18, 17 eksik; 16 kanıtlı → 3 (bugün sayılmıyor)
        assertEquals(3, RiskUyarisi.ardisikEksikGun(kanitli, bugun, "2026-01-01", bugunuSay = false))
        // bugün sayılırsa ama bugün kanıtlıysa → 0
        assertEquals(0, RiskUyarisi.ardisikEksikGun(kanitli, bugun, "2026-01-01", bugunuSay = true))
    }

    @Test fun katilimOncesiGunlerSayilmaz() {
        assertEquals(1, RiskUyarisi.ardisikEksikGun(emptySet(), bugun, "2026-12-19", bugunuSay = false))
        assertEquals(0, RiskUyarisi.ardisikEksikGun(emptySet(), bugun, "2026-12-20", bugunuSay = false))
    }

    @Test fun sorunYoksaKartYok() {
        assertNull(RiskUyarisi.hesapla(ardisikEksik = 1, uyumOrani = 95.0, takipGun = 30, slaAsilan = 0, slaYaklasan = 0))
    }

    @Test fun seviyeEnKotuMaddeyeGore() {
        val uyari = RiskUyarisi.hesapla(2, 85.0, 30, 0, 0)!!
        assertEquals(RiskUyarisi.Seviye.UYARI, uyari.seviye)
        val kritik = RiskUyarisi.hesapla(4, 85.0, 30, 0, 1)!!
        assertEquals(RiskUyarisi.Seviye.KRITIK, kritik.seviye)
        assertEquals(RiskUyarisi.Seviye.KRITIK, kritik.maddeler.first().seviye)   // kritik madde önce
    }

    @Test fun yeniOteldeDusukOranUyarmaz() {
        assertNull(RiskUyarisi.hesapla(0, 40.0, takipGun = 3, slaAsilan = 0, slaYaklasan = 0))
        assertEquals(RiskUyarisi.Seviye.KRITIK, RiskUyarisi.hesapla(0, 40.0, takipGun = 20, slaAsilan = 0, slaYaklasan = 0)!!.seviye)
    }
}
