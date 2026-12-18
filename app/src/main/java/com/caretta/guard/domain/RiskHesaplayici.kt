package com.caretta.guard.domain

import com.caretta.guard.data.model.IhlalKategorisi
import com.caretta.guard.data.model.Oncelik

/**
 * İhlal bildirimi için 0–100 arası risk skoru. Üç bileşenin toplamıdır:
 *  - kategori ağırlığı (en çok 40): yuvaya doğrudan zarar veren ihlal daha ağırdır,
 *  - saat aralığı (en çok 30): yasak aralığında (20:00–08:00) gece yarısından sabaha doğru risk artar,
 *  - tekrar sıklığı (en çok 30): aynı otel + aynı kategoride son 14 günde kaç bildirim daha var.
 * Android'e bağımlı değildir; bu yüzden birim testiyle doğrulanabilir.
 */
object RiskHesaplayici {
    const val TEKRAR_PENCERESI_GUN = 14

    data class Sonuc(val skor: Int, val oncelik: Oncelik, val kategoriPuani: Int, val saatPuani: Int, val tekrarPuani: Int)

    fun hesapla(kategori: IhlalKategorisi, saat: Int, oncekiTekrarSayisi: Int): Sonuc {
        val k = kategori.agirlik
        val s = saatPuani(saat)
        val t = tekrarPuani(oncekiTekrarSayisi)
        val skor = (k + s + t).coerceIn(0, 100)
        return Sonuc(skor, oncelikOf(skor), k, s, t)
    }

    /** Saat 0–23. Yasak aralığı dışında (08:00–19:59) saat puanı 0'dır. */
    fun saatPuani(saat: Int): Int = when (saat) {
        in 0..5 -> 30      // gece yarısı–sabaha karşı: yavrular denize en çok bu saatlerde yürür
        in 22..23 -> 25
        in 20..21 -> 18
        in 6..7 -> 15      // yasak hâlâ sürüyor ama gün ağarıyor
        else -> 0
    }

    /** Aynı otel + kategoride önceki bildirim sayısı: 0→0, 1→10, 2→20, 3 ve üzeri→30. */
    fun tekrarPuani(oncekiTekrarSayisi: Int): Int = oncekiTekrarSayisi.coerceIn(0, 3) * 10

    fun oncelikOf(skor: Int): Oncelik = when {
        skor >= 80 -> Oncelik.KRITIK
        skor >= 55 -> Oncelik.YUKSEK
        skor >= 30 -> Oncelik.ORTA
        else -> Oncelik.DUSUK
    }
}
