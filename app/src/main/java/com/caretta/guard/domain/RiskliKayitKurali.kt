package com.caretta.guard.domain

import com.caretta.guard.data.model.YuvaDurumu
import com.caretta.guard.util.haversineKm

/**
 * "Riskli yuva kaydında yöneticiye bildirim" kuralları (saf, birim testli).
 *  - Yalnızca kayıt "Risk Altında" DURUMUNA GEÇTİĞİNDE (yeni riskli kayıt ya da düzenlemede riske çekilme)
 *    bildirim üretilir; zaten riskli olan kaydın notunu düzeltmek veya Aktif/Çıkış kayıtları bildirim üretmez.
 *  - Bildirim, kaydın yönetici panelinde görüneceği otellere gider: otelin 7 km çevresi (panelle aynı yarıçap)
 *    ve kaydı giren otel personelinin kendi oteli (7 km dışına girilmiş şüpheli kayıtlar da panelde listelenir).
 *  - Kaydı giren kişi yöneticinin kendisiyse bildirim gösterilmez (kendi girdiği kaydı zaten biliyor).
 */
object RiskliKayitKurali {
    const val YARICAP_KM = 7.0
    /** Kuyruk taşmasın: yönetici uzun süre giriş yapmazsa en eski kayıtlar düşer. */
    const val KUYRUK_SINIRI = 50

    data class Otel(val id: Long, val lat: Double, val lon: Double)
    data class Olay(val yuvaId: Long, val kaydedenId: Long, val otelIdleri: Set<Long>)

    fun bildirilmeliMi(eskiDurum: YuvaDurumu?, yeniDurum: YuvaDurumu): Boolean =
        yeniDurum == YuvaDurumu.RISK_ALTINDA && eskiDurum != YuvaDurumu.RISK_ALTINDA

    fun hedefOteller(lat: Double, lon: Double, kaydedenOtelId: Long?, oteller: List<Otel>, km: Double = YARICAP_KM): Set<Long> =
        oteller.filter { haversineKm(it.lat, it.lon, lat, lon) <= km }.map { it.id }.toSet() + listOfNotNull(kaydedenOtelId)

    // Cihaz içi kuyruk satırı: "otelId:yuvaId:kaydedenId"
    fun kuyrugaEkle(kuyruk: List<String>, olay: Olay): List<String> =
        (kuyruk + olay.otelIdleri.map { "$it:${olay.yuvaId}:${olay.kaydedenId}" }).distinct().takeLast(KUYRUK_SINIRI)

    data class Teslim(val yuvaIdleri: List<Long>, val kalanKuyruk: List<String>)

    /** Bu yöneticinin oteline ait satırları kuyruktan çıkarır; kendi girdiği kayıtları bildirmez. */
    fun teslimAl(kuyruk: List<String>, otelId: Long, yoneticiId: Long): Teslim {
        val (benim, kalan) = kuyruk.partition { it.split(":").firstOrNull()?.toLongOrNull() == otelId }
        val idler = benim.mapNotNull { satir ->
            val p = satir.split(":")
            val yuva = p.getOrNull(1)?.toLongOrNull()
            val kaydeden = p.getOrNull(2)?.toLongOrNull()
            yuva?.takeIf { kaydeden != yoneticiId }
        }.distinct()
        return Teslim(idler, kalan)
    }
}
