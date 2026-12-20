package com.caretta.guard.domain

import com.caretta.guard.data.model.Oncelik
import com.caretta.guard.util.haversineKm
import kotlin.math.abs

/** Yönetici ekranlarında kayıt kartına eklenen otomatik uyarı rozeti. */
enum class SupheRozeti(val metin: String, val aciklama: String) {
    KONUM_UZAK("⚠️ Konum otelden uzak", "Kayıt, kaydedenin otelinin 7 km çevresi dışında"),
    COKLU_KAYIT("⚠️ Kısa sürede çoklu kayıt", "Aynı kişi 10 dakika içinde birden fazla kayıt/ihlal girdi"),
    FOTO_YOK("⚠️ Fotoğraf kanıtı yok", "Yüksek/Kritik öncelikli bildirimde fotoğraf yok")
}

/**
 * Şüpheli / doğrulanmamış kayıt kuralları (Karar Destek). Rozet kaydı reddetmez; yöneticiye
 * "karar vermeden önce yerinde doğrula" sinyali verir. Saf Kotlin, birim testli.
 */
object SupheliKayitKurallari {
    const val UZAK_KM = 7.0
    const val COKLU_PENCERE_MS = 10 * 60 * 1000L

    /** Kaydın koordinatı, kaydedenin bağlı olduğu otelin [UZAK_KM] çevresi dışında mı? */
    fun konumUzakMi(otelLat: Double, otelLon: Double, lat: Double, lon: Double): Boolean =
        haversineKm(otelLat, otelLon, lat, lon) > UZAK_KM

    /**
     * Aynı kişinin tüm kayıt/ihlal zamanları içinde, [zaman]'a 10 dakikadan yakın başka bir giriş var mı?
     * [kisininZamanlari] bu kaydın kendi zamanını da içerir; bu yüzden en az 2 eşleşme aranır.
     */
    fun kisaSuredeCokluMu(zaman: Long, kisininZamanlari: List<Long>): Boolean =
        kisininZamanlari.count { abs(it - zaman) <= COKLU_PENCERE_MS } >= 2

    fun fotografEksikMi(oncelik: Oncelik, fotografYolu: String?): Boolean =
        (oncelik == Oncelik.YUKSEK || oncelik == Oncelik.KRITIK) && fotografYolu.isNullOrBlank()

    /** İhlal bildirimi rozetleri (ihlalde koordinat tutulmadığı için konum kuralı uygulanmaz). */
    fun ihlalRozetleri(zaman: Long, oncelik: Oncelik, fotografYolu: String?, kisininZamanlari: List<Long>): List<SupheRozeti> = buildList {
        if (kisaSuredeCokluMu(zaman, kisininZamanlari)) add(SupheRozeti.COKLU_KAYIT)
        if (fotografEksikMi(oncelik, fotografYolu)) add(SupheRozeti.FOTO_YOK)
    }

    /**
     * Yuva kaydı rozetleri. [kaydedenOtelKonumu] kaydedenin otelinin konumu; gönüllüler bir otele bağlı
     * olmadığı için null gelir ve konum kuralı uygulanmaz. Yuva kaydında öncelik olmadığından fotoğraf kuralı yok.
     */
    fun yuvaRozetleri(zaman: Long, lat: Double, lon: Double, kaydedenOtelKonumu: Pair<Double, Double>?, kisininZamanlari: List<Long>): List<SupheRozeti> = buildList {
        if (kaydedenOtelKonumu != null && konumUzakMi(kaydedenOtelKonumu.first, kaydedenOtelKonumu.second, lat, lon)) add(SupheRozeti.KONUM_UZAK)
        if (kisaSuredeCokluMu(zaman, kisininZamanlari)) add(SupheRozeti.COKLU_KAYIT)
    }
}
