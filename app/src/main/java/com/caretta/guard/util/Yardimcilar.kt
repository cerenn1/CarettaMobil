package com.caretta.guard.util

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Şifreyi tuzlayıp SHA-256 ile özetler; düz metin şifre asla saklanmaz (web'deki BCrypt kuralının yerel karşılığı). */
object SifreYardimcisi {
    fun tuzUret(): String {
        val bayt = ByteArray(16)
        SecureRandom().nextBytes(bayt)
        return Base64.encodeToString(bayt, Base64.NO_WRAP)
    }

    fun ozetle(sifre: String, tuz: String): String {
        val ozet = MessageDigest.getInstance("SHA-256").digest((tuz + sifre).toByteArray())
        return Base64.encodeToString(ozet, Base64.NO_WRAP)
    }
}

/** "yyyy-MM-dd" biçimli tarih işlemleri. */
object Tarih {
    private val bicim get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun bugun(): String = bicim.format(Date())

    /** Bugünden [gunOnce] gün öncesi. */
    fun gunOnce(gunOnce: Int): String {
        val takvim = Calendar.getInstance()
        takvim.add(Calendar.DAY_OF_YEAR, -gunOnce)
        return bicim.format(takvim.time)
    }

    /** "2026-08-17" -> "17.08.2026" */
    fun goster(tarih: String): String {
        val p = tarih.split("-")
        return if (p.size == 3) "${p[2]}.${p[1]}.${p[0]}" else tarih
    }
}
