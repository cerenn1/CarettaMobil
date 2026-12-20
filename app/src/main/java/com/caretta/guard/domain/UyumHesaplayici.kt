package com.caretta.guard.domain

import com.caretta.guard.util.Tarih

/**
 * Kapanış kanıtı uyum oranı. Oran yalnızca otelin platformda olduğu günler üzerinden hesaplanır:
 * dönem otelin katılımından önce başlıyorsa, katılım öncesi günler paydaya katılmaz
 * (yeni katılan bir otel 365 günlük raporda haksız yere düşük görünmesin diye).
 */
object UyumHesaplayici {
    enum class GunDurumu { KANITLI, EKSIK, KATILIM_ONCESI }

    /** Takibin başladığı gün: dönem başı ile katılım tarihinden geç olanı. */
    fun takipBaslangici(donemBaslangici: String, katilimTarihi: String): String = maxOf(donemBaslangici, katilimTarihi)

    /** [baslangic]..[bitis] (dahil) arasındaki takip edilen gün sayısı; katılım dönem sonundan sonraysa 0. */
    fun takipGunSayisi(baslangic: String, bitis: String, katilimTarihi: String): Int {
        val bas = takipBaslangici(baslangic, katilimTarihi)
        return if (bas > bitis) 0 else Tarih.gunFarki(bas, bitis) + 1
    }

    /** Yüzde oran; takip edilen gün yoksa 0. Kanıt sayısı takip gününü aşamaz. */
    fun oran(kanitGun: Int, takipGun: Int): Double =
        if (takipGun <= 0) 0.0 else minOf(kanitGun, takipGun) * 100.0 / takipGun

    fun gunDurumu(tarih: String, katilimTarihi: String, kanitliMi: Boolean): GunDurumu = when {
        tarih < katilimTarihi -> GunDurumu.KATILIM_ONCESI
        kanitliMi -> GunDurumu.KANITLI
        else -> GunDurumu.EKSIK
    }
}
