package com.caretta.guard.domain

import com.caretta.guard.util.Tarih

/**
 * Yuvalama sezonu (1 Mayıs – 30 Eylül) ve gece sahil yasağı (20:00 – 08:00) geri sayımı.
 * Saf fonksiyon: tarih + saat + dakika alır, Android'e bağımlı değil (birim testli).
 */
object SezonTakvimi {
    const val YASAK_BASLANGIC_SAAT = 20
    const val YASAK_BITIS_SAAT = 8

    data class Durum(
        val sezonda: Boolean,
        /** Sezondaysa bitişe (30 Eylül dahil) kalan gün; değilse bir sonraki 1 Mayıs'a kalan gün. */
        val gunKalan: Int,
        /** Sezonun yüzde kaçı geçti (sezon dışında 0). */
        val ilerlemeYuzde: Int,
        /** Şu an gece yasak saatlerinde mi (yalnızca sezonda anlamlı). */
        val yasakSaatinde: Boolean,
        /** Yasak saatindeyse bitişine (08:00), değilse başlangıcına (20:00) kalan dakika. */
        val yasakDegisimeDakika: Int
    )

    fun hesapla(tarih: String, saat: Int, dakika: Int): Durum {
        val yil = tarih.substring(0, 4).toInt()
        val bas = "$yil-05-01"
        val bit = "$yil-09-30"
        val sezonda = Tarih.sezondaMi(tarih)
        val gunKalan = when {
            sezonda -> Tarih.gunFarki(tarih, bit) + 1
            tarih < bas -> Tarih.gunFarki(tarih, bas)
            else -> Tarih.gunFarki(tarih, "${yil + 1}-05-01")
        }
        val toplamGun = Tarih.gunFarki(bas, bit) + 1
        val ilerleme = if (sezonda) (Tarih.gunFarki(bas, tarih) * 100 / toplamGun).coerceIn(0, 100) else 0

        val simdiDk = saat * 60 + dakika
        val yasakta = saat >= YASAK_BASLANGIC_SAAT || saat < YASAK_BITIS_SAAT
        val hedefDk = if (yasakta) YASAK_BITIS_SAAT * 60 else YASAK_BASLANGIC_SAAT * 60
        val kalan = ((hedefDk - simdiDk) + 24 * 60) % (24 * 60)
        return Durum(sezonda, gunKalan, ilerleme, yasakta, kalan)
    }

    /** 125 → "2 sa 5 dk", 40 → "40 dk". */
    fun sureMetni(dakika: Int): String = if (dakika >= 60) "${dakika / 60} sa ${dakika % 60} dk" else "$dakika dk"
}
