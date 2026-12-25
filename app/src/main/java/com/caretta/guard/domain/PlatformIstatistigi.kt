package com.caretta.guard.domain

import kotlin.math.roundToInt

/**
 * Web'deki /api/istatistikler (IstatistikService) karşılığı: "Toplam katkıcı" ve "Ortalama uyum".
 * Saf kurallar (Android'e bağımlı değil → birim testi var).
 *
 * Gizlilik eşiği (k-anonimlik, ESIK = 3): 1 veya 2 otelin "ortalaması" pratikte o otellerin kendi
 * oranını ifşa eder; bu yüzden aktif otel sayısı 3'ün altındaysa ortalama hiç gösterilmez (null).
 * Katkıcı sayısı da 1–2 iken gizlenir (null): "1 katkıcı" bilgisi tek bir kişiyi işaret eder.
 */
object PlatformIstatistigi {
    const val ESIK = 3

    /** Otellerin dönem uyum oranlarından ortalama (1 ondalık). Eşik altında, boş listede veya geçersiz değerde null — asla NaN / sıfıra bölme yok. */
    fun ortalamaUyum(oranlar: List<Double>): Double? {
        val gecerli = oranlar.filter { !it.isNaN() && !it.isInfinite() }
        if (gecerli.size < ESIK) return null
        return (gecerli.sum() / gecerli.size * 10).roundToInt() / 10.0
    }

    /** 0 → 0 (kimseyi işaret etmez), 1–2 → null (gizli), 3+ → kendisi. */
    fun katkiciSayisi(adet: Int): Int? = when {
        adet <= 0 -> 0
        adet < ESIK -> null
        else -> adet
    }
}
