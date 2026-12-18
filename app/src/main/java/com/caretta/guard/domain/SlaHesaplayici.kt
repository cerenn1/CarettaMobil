package com.caretta.guard.domain

import com.caretta.guard.data.model.Oncelik

/** Müdahale süresi (SLA): bildirim anından itibaren önceliğe göre tanınan süre. Zamanlar milisaniyedir. */
object SlaHesaplayici {
    private const val SAAT_MS = 3_600_000L

    fun bitis(olusturulma: Long, oncelik: Oncelik) = olusturulma + oncelik.slaSaat * SAAT_MS

    /** Negatifse süre aşılmıştır. */
    fun kalanMs(olusturulma: Long, oncelik: Oncelik, simdi: Long) = bitis(olusturulma, oncelik) - simdi

    fun asildiMi(olusturulma: Long, oncelik: Oncelik, simdi: Long) = kalanMs(olusturulma, oncelik, simdi) < 0

    /** Karar verildiyse süreyi aşıp aşmadığı (karar zamanı SLA bitişinden sonra mı). */
    fun slaIcindeMi(olusturulma: Long, oncelik: Oncelik, kararZamani: Long) = kararZamani <= bitis(olusturulma, oncelik)

    /** "3 sa 20 dk" / "45 dk" / "2 gün 4 sa" biçiminde kısa süre metni (mutlak değer). */
    fun sureMetni(ms: Long): String {
        val dk = Math.abs(ms) / 60_000
        val gun = dk / (60 * 24); val sa = (dk / 60) % 24; val d = dk % 60
        return when {
            gun > 0 -> "$gun gün $sa sa"
            sa > 0 -> "$sa sa $d dk"
            else -> "$d dk"
        }
    }
}
