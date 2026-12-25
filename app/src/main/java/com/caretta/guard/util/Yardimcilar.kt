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
    // SimpleDateFormat iş parçacığı güvenli değil ve oluşturması pahalı: her iş parçacığı kendi kopyasını bir kez oluşturur.
    // (Eskiden her çağrıda yeniden oluşturuluyordu; 365 günlük raporda bu ~730 nesne ve ana iş parçacığında saniyeler demekti.)
    private val yerelBicim = object : ThreadLocal<SimpleDateFormat>() {   // withInitial API 26 ister; minSdk 24
        override fun initialValue() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }
    private val bicim: SimpleDateFormat get() = yerelBicim.get()!!.apply { timeZone = java.util.TimeZone.getDefault() }

    fun bugun(): String = bicim.format(Date())

    /** Bugünden [gunOnce] gün öncesi. */
    fun gunOnce(gunOnce: Int): String {
        val takvim = Calendar.getInstance()
        takvim.add(Calendar.DAY_OF_YEAR, -gunOnce)
        return bicim.format(takvim.time)
    }

    /** Verilen [referans] tarihten [gunOnce] gün öncesi (UTC ile, saat diliminden bağımsız). */
    fun gunOnce(gunOnce: Int, referans: String): String = utcMilisToTarih(tarihToUtcMilis(referans) - gunOnce * 86_400_000L)

    /** İki "yyyy-MM-dd" tarih arasındaki gün farkı (b - a). Saat dilimi kaymasından etkilenmesin diye UTC ile hesaplanır. */
    fun gunFarki(a: String, b: String): Int = ((tarihToUtcMilis(b) - tarihToUtcMilis(a)) / 86_400_000L).toInt()

    /** Web'deki Mevsim.hesapla ile aynı: Mayıs-Eylül yuvalama sezonu. */
    fun sezondaMi(tarih: String): Boolean = tarih.substring(5, 7).toIntOrNull() in 5..9

    private val yerelUtcBicim = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
    }
    private val utcBicim: SimpleDateFormat get() = yerelUtcBicim.get()!!

    /** MaterialDatePicker UTC gece yarısı milisaniye verir. */
    fun utcMilisToTarih(ms: Long): String = utcBicim.format(Date(ms))
    fun tarihToUtcMilis(tarih: String): Long = utcBicim.parse(tarih)?.time ?: System.currentTimeMillis()

    /** "2026-08-17" -> "17.08.2026" */
    fun goster(tarih: String): String {
        val p = tarih.split("-")
        return if (p.size == 3) "${p[2]}.${p[1]}.${p[0]}" else tarih
    }
}

/** İki koordinat arası mesafe (km) - web'deki 7 km'lik bölgesel kayıt filtresi için. */
fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = Math.sin(dLat / 2).let { it * it } +
        Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2).let { it * it }
    return 2 * r * Math.asin(Math.sqrt(a))
}
