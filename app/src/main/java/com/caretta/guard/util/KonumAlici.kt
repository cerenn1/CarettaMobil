package com.caretta.guard.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.caretta.guard.domain.KonumKalitesi
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Cihazın mevcut konumunu Android'in kendi LocationManager'ı ile alır (Google Play Services / ek kütüphane gerekmez).
 *
 * Doğruluk önceliklidir: ağ (baz istasyonu/Wi-Fi) konumu çoğu zaman ilk gelir ama yüzlerce metre sapabilir.
 * Bu yüzden ilk gelen ölçüm değil, [KonumKalitesi.HEDEF_DOGRULUK_M] kadar doğru bir ölçüm beklenir; süre dolarsa
 * o ana kadarki EN DOĞRU ölçüm döner (doğruluğu arayüzde ±m olarak gösterilir, kullanıcı haritada kontrol eder).
 */
object KonumAlici {
    sealed class Sonuc {
        data class Basarili(val konum: Location) : Sonuc()
        object IzinYok : Sonuc()
        object KonumKapali : Sonuc()
        object ZamanAsimi : Sonuc()
    }

    /** Canlı ölçümde kabul edilen en yaşlı konum: sağlayıcının elinde bekleyen eski bir konumu hemen döndürmesine karşı. */
    private const val CANLI_YAS_SINIRI_MS = 10_000L
    /** Canlı ölçüm hiç gelmezse yedek olarak kullanılabilecek son bilinen konumun en fazla yaşı. */
    private const val CANLI_YEDEK_YAS_MS = 30_000L

    private fun yasMs(l: Location) = (SystemClock.elapsedRealtimeNanos() - l.elapsedRealtimeNanos) / 1_000_000

    val IZINLER = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

    fun izinVarMi(c: Context) = IZINLER.any { ContextCompat.checkSelfPermission(c, it) == PackageManager.PERMISSION_GRANTED }

    /** Android 12+ "Yaklaşık konum" seçildiyse yalnızca kaba izin vardır: konum yüzlerce metre sapabilir. */
    fun yalnizcaYaklasikMi(c: Context) =
        ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /**
     * @param canliOlcum true: kullanıcı "Konumum"a kendisi bastı → önbellekteki son konum kısayolu ATLANIR, yeni ölçüm
     *   beklenir (kullanıcı birkaç dakika içinde yer değiştirdiyse eski nokta gösterilmesin). Önbellek yalnızca ölçüm
     *   hiç gelmezse yedek olarak döner.
     */
    @SuppressLint("MissingPermission")   // izin izinVarMi() ile kontrol ediliyor
    suspend fun mevcutKonum(c: Context, zamanAsimiMs: Long = 15_000, canliOlcum: Boolean = false): Sonuc {
        if (!izinVarMi(c)) return Sonuc.IzinYok
        val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (!LocationManagerCompat.isLocationEnabled(lm)) return Sonuc.KonumKapali
        val saglayicilar = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        if (saglayicilar.isEmpty()) return Sonuc.KonumKapali

        // 1) Taze VE yeterince doğru son bilinen konum varsa beklemeden kullan
        val tazeler = saglayicilar.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .filter { KonumKalitesi.tazeMi(yasMs(it)) }
        val enIyiTaze = tazeler.minByOrNull { it.accuracy }
        if (!canliOlcum && enIyiTaze != null && KonumKalitesi.yeterliMi(enIyiTaze.accuracy)) return Sonuc.Basarili(enIyiTaze)

        // 2) Yeni ölçüm: hedef doğruluğa ulaşan ilk ölçümde dur; süre dolarsa en doğru ölçümü kullan
        var enIyi: Location? = if (canliOlcum) null else enIyiTaze
        withTimeoutOrNull(zamanAsimiMs) {
            suspendCancellableCoroutine<Unit> { devam ->
                val dinleyici = object : LocationListener {
                    override fun onLocationChanged(l: Location) {
                        if (canliOlcum && yasMs(l) > CANLI_YAS_SINIRI_MS) return   // eski/önbellek konumu: yeni ölçüm beklenir
                        if (KonumKalitesi.dahaIyiMi(l.accuracy, enIyi?.accuracy)) enIyi = l
                        if (KonumKalitesi.yeterliMi(l.accuracy)) {
                            lm.removeUpdates(this)
                            if (devam.isActive) devam.resume(Unit)
                        }
                    }
                    @Deprecated("Eski API seviyeleri için gerekli")
                    override fun onStatusChanged(p: String?, s: Int, e: android.os.Bundle?) {}
                    override fun onProviderEnabled(p: String) {}
                    override fun onProviderDisabled(p: String) {}
                }
                saglayicilar.forEach { lm.requestLocationUpdates(it, 0L, 0f, dinleyici, Looper.getMainLooper()) }
                devam.invokeOnCancellation { lm.removeUpdates(dinleyici) }
            }
        }
        // Ölçüm gelmediyse yedek: canlı ölçümde yalnızca son 30 sn'lik konum (yer değiştirdiyse eski nokta gösterilmesin)
        val yedek = if (canliOlcum) tazeler.filter { yasMs(it) <= CANLI_YEDEK_YAS_MS }.minByOrNull { it.accuracy } else enIyiTaze
        return (enIyi ?: yedek)?.let { Sonuc.Basarili(it) } ?: Sonuc.ZamanAsimi
    }
}
