package com.caretta.guard.data.repository

import android.content.Context

/** Giriş yapan kullanıcının id'sini cihazda tutar (sunucu/JWT olmadığı için yerel oturum). */
class OturumYoneticisi(context: Context) {
    private val tercihler = context.getSharedPreferences("oturum", Context.MODE_PRIVATE)

    var kullaniciId: Long
        get() = tercihler.getLong(ANAHTAR, -1L)
        set(deger) = tercihler.edit().putLong(ANAHTAR, deger).apply()

    val girisYapildiMi: Boolean get() = kullaniciId != -1L

    fun cikisYap() = tercihler.edit().remove(ANAHTAR).apply()

    private companion object { const val ANAHTAR = "kullanici_id" }
}
