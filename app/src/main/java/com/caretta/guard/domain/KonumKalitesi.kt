package com.caretta.guard.domain

import kotlin.math.roundToInt

/**
 * GPS konumunun ne kadar güvenilir olduğunu yorumlayan saf Kotlin yardımcısı (Android'e bağımlı değil → birim testi yazılabilir).
 * Doğruluk (accuracy) metre cinsindendir: "gerçek konum %68 olasılıkla bu yarıçap içinde" demektir.
 */
object KonumKalitesi {
    enum class Seviye(val etiket: String) { IYI("iyi doğruluk"), ORTA("orta doğruluk"), ZAYIF("zayıf doğruluk") }

    /** Son bilinen konum en fazla bu kadar eskiyse yeniden ölçmeden kullanılır. */
    const val TAZELIK_SINIRI_MS = 2 * 60 * 1000L

    fun seviye(dogrulukMetre: Float): Seviye = when {
        dogrulukMetre <= 20f -> Seviye.IYI
        dogrulukMetre <= 100f -> Seviye.ORTA
        else -> Seviye.ZAYIF
    }

    /** Örn. 7.6 → "±8 m", 1450 → "±1,5 km" */
    fun dogrulukMetni(dogrulukMetre: Float): String {
        val m = dogrulukMetre.coerceAtLeast(1f)
        return if (m < 1000f) "±${m.roundToInt()} m" else "±%.1f km".format(java.util.Locale.forLanguageTag("tr"), m / 1000f)
    }

    fun tazeMi(olcumYasiMs: Long, sinirMs: Long = TAZELIK_SINIRI_MS) = olcumYasiMs in 0..sinirMs

    /** Bu doğruluğa (veya daha iyisine) ulaşılınca ölçüm beklemeyi bırakırız; yoksa süre dolana kadar en iyi ölçüm tutulur. */
    const val HEDEF_DOGRULUK_M = 20f

    fun yeterliMi(dogrulukMetre: Float) = dogrulukMetre <= HEDEF_DOGRULUK_M

    /** İki ölçümden daha doğru olanı (küçük yarıçap) seçer; ilki yoksa yenisi kazanır. */
    fun dahaIyiMi(yeni: Float, eski: Float?) = eski == null || yeni < eski

    /** Haritadaki iki nokta arasındaki mesafe metni: 340 → "340 m", 1250 → "1,3 km" */
    /** yerel: arayüz dili (TR "1,3 km", EN "1.3 km"); varsayılan Türkçe. */
    fun mesafeMetni(metre: Double, yerel: java.util.Locale = java.util.Locale.forLanguageTag("tr")): String =
        if (metre < 1000) "${metre.roundToInt()} m" else "%.1f km".format(yerel, metre / 1000)

    /** Forma yazılacak bilgi satırı: "✔ GPS konumu · ±8 m (iyi doğruluk)" */
    fun ozet(dogrulukMetre: Float): String {
        val s = seviye(dogrulukMetre)
        val uyari = if (s == Seviye.ZAYIF) " — açık alanda tekrar dene" else ""
        return "✔ GPS konumu · ${dogrulukMetni(dogrulukMetre)} (${s.etiket})$uyari"
    }
}
