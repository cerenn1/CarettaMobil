package com.caretta.guard.domain

import com.caretta.guard.domain.UyumHesaplayici.GunDurumu
import org.junit.Assert.assertEquals
import org.junit.Test

class UyumHesaplayiciTest {
    @Test fun katilimDonemdenOnceyseTumDonemSayilir() {
        assertEquals(90, UyumHesaplayici.takipGunSayisi("2026-09-22", "2026-12-20", "2025-01-01"))
    }

    @Test fun katilimDonemIcindeyseKatilimdanItibarenSayilir() {
        // 01.12 – 20.12 dahil = 20 gün
        assertEquals(20, UyumHesaplayici.takipGunSayisi("2026-09-22", "2026-12-20", "2026-12-01"))
    }

    @Test fun katilimDonemSonundanSonraysaSifir() {
        assertEquals(0, UyumHesaplayici.takipGunSayisi("2026-09-22", "2026-12-20", "2026-12-25"))
        assertEquals(0.0, UyumHesaplayici.oran(0, 0), 0.0)
    }

    @Test fun oranTakipGunuUzerindenHesaplanir() {
        assertEquals(90.0, UyumHesaplayici.oran(18, 20), 0.001)
        assertEquals(100.0, UyumHesaplayici.oran(25, 20), 0.001)   // taşma olmaz
    }

    @Test fun gunDurumuKatilimOncesiniAyirir() {
        assertEquals(GunDurumu.KATILIM_ONCESI, UyumHesaplayici.gunDurumu("2026-11-30", "2026-12-01", false))
        assertEquals(GunDurumu.KANITLI, UyumHesaplayici.gunDurumu("2026-12-01", "2026-12-01", true))
        assertEquals(GunDurumu.EKSIK, UyumHesaplayici.gunDurumu("2026-12-02", "2026-12-01", false))
    }
}
