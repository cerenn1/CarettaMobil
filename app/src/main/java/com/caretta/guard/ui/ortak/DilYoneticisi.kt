package com.caretta.guard.ui.ortak

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/**
 * Uygulama dili (TR / EN). AppCompat'in uygulama bazlı dil API'si kullanılır: seçim sistem tarafından
 * (Android 13+) ya da AppCompat tarafından (eski sürümler, manifestteki autoStoreLocales) saklanır ve
 * açık ekranlar kendiliğinden yeniden çizilir. Çeviri kısmi olduğundan ilk açılışta Türkçe seçilir;
 * İngilizce yalnızca kullanıcı TR/EN anahtarına bastığında (veya Android 13+ uygulama dili ayarından) gelir.
 */
object DilYoneticisi {
    /** Şu an geçerli dil kodu: "tr" veya "en". */
    fun gecerli(): String {
        val secili = AppCompatDelegate.getApplicationLocales()
        val dil = if (secili.isEmpty) Locale.getDefault().language else secili[0]?.language
        return digerineGore(dil)
    }

    /** Desteklenmeyen diller İngilizceye düşer (values-en), Türkçe ise Türkçe kalır. */
    fun digerineGore(dil: String?): String = if (dil == "tr") "tr" else "en"

    /** İlk ekranın onCreate'inde: henüz bir dil seçilmediyse Türkçeyi seçer (cihaz İngilizce olsa bile). */
    fun varsayilaniUygula() {
        if (AppCompatDelegate.getApplicationLocales().isEmpty) AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("tr"))
    }

    /** Kodda üretilen metinler için: İngilizce seçiliyse [en], değilse [tr]. Dil okunamazsa Türkçe. */
    fun sec(tr: String, en: String): String = try { if (gecerli() == "en") en else tr } catch (e: Throwable) { tr }

    fun karsiti(dil: String): String = if (dil == "tr") "en" else "tr"

    fun degistir() = AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(karsiti(gecerli())))
}
