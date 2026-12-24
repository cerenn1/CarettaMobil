package com.caretta.guard.ui.ortak

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Açık / koyu tema tercihi. Seçim SharedPreferences'ta saklanır (gizli veri değil) ve uygulama açılışında
 * AppCompatDelegate ile uygulanır; değiştirildiğinde açık ekranlar kendiliğinden yeniden çizilir.
 */
object TemaYoneticisi {
    enum class Tercih(val etiket: String, val simge: String, val mod: Int) {
        SISTEM("Sistem ayarını izle", "🌓", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
        ACIK("Açık tema", "☀️", AppCompatDelegate.MODE_NIGHT_NO),
        KOYU("Koyu tema", "🌙", AppCompatDelegate.MODE_NIGHT_YES);

        companion object {
            /** Kayıtlı ad bozuk/eskiyse güvenli varsayılan: sistem ayarı. */
            fun adiyla(ad: String?): Tercih = entries.firstOrNull { it.name == ad } ?: SISTEM
        }
    }

    private const val DOSYA = "ayarlar"
    private const val ANAHTAR = "tema"

    fun kayitli(c: Context): Tercih = Tercih.adiyla(c.getSharedPreferences(DOSYA, Context.MODE_PRIVATE).getString(ANAHTAR, null))

    /** Uygulama açılışında çağrılır. */
    fun uygula(c: Context) {
        val t = kayitli(c)
        AppCompatDelegate.setDefaultNightMode(t.mod)
        sistemeBildir(c, t)
    }

    fun sec(c: Context, t: Tercih) {
        c.getSharedPreferences(DOSYA, Context.MODE_PRIVATE).edit().putString(ANAHTAR, t.name).apply()
        AppCompatDelegate.setDefaultNightMode(t.mod)
        sistemeBildir(c, t)
    }

    /**
     * Android 12+ : tercihi sisteme de bildirir; böylece uygulama açılırken gösterilen başlangıç penceresi
     * de doğru temada gelir (koyu temada beyaz parlama olmaz). Eski sürümlerde gerek yok.
     */
    private fun sistemeBildir(c: Context, t: Tercih) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val mod = when (t) {
            Tercih.SISTEM -> UiModeManager.MODE_NIGHT_AUTO
            Tercih.ACIK -> UiModeManager.MODE_NIGHT_NO
            Tercih.KOYU -> UiModeManager.MODE_NIGHT_YES
        }
        c.getSystemService(UiModeManager::class.java)?.setApplicationNightMode(mod)
    }

    /** Üç seçenekli küçük pencere; şu anki seçim işaretli gelir. */
    fun secimPenceresi(c: Context) {
        val secenekler = Tercih.entries
        MaterialAlertDialogBuilder(c)
            .setTitle("Görünüm")
            .setSingleChoiceItems(secenekler.map { "${it.simge}  ${it.etiket}" }.toTypedArray(), secenekler.indexOf(kayitli(c))) { d, i ->
                d.dismiss(); sec(c, secenekler[i])
            }
            .setNegativeButton("Kapat", null)
            .show()
    }
}
