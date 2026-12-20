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
 * Önce yeterince taze bir "son bilinen konum" varsa onu kullanır; yoksa GPS (kapalıysa ağ) sağlayıcısından tek ölçüm bekler.
 */
object KonumAlici {
    sealed class Sonuc {
        data class Basarili(val konum: Location) : Sonuc()
        object IzinYok : Sonuc()
        object KonumKapali : Sonuc()
        object ZamanAsimi : Sonuc()
    }

    val IZINLER = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

    fun izinVarMi(c: Context) = IZINLER.any { ContextCompat.checkSelfPermission(c, it) == PackageManager.PERMISSION_GRANTED }

    @SuppressLint("MissingPermission")   // izin izinVarMi() ile kontrol ediliyor
    suspend fun mevcutKonum(c: Context, zamanAsimiMs: Long = 15_000): Sonuc {
        if (!izinVarMi(c)) return Sonuc.IzinYok
        val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (!LocationManagerCompat.isLocationEnabled(lm)) return Sonuc.KonumKapali
        val saglayicilar = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        if (saglayicilar.isEmpty()) return Sonuc.KonumKapali

        // 1) Taze son bilinen konum (en doğru olanı)
        val simdi = SystemClock.elapsedRealtimeNanos()
        saglayicilar.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .filter { KonumKalitesi.tazeMi((simdi - it.elapsedRealtimeNanos) / 1_000_000) }
            .minByOrNull { it.accuracy }
            ?.let { return Sonuc.Basarili(it) }

        // 2) Yeni ölçüm: ilk gelen konumu al, dinlemeyi bırak
        val konum = withTimeoutOrNull(zamanAsimiMs) {
            suspendCancellableCoroutine { devam ->
                val dinleyici = object : LocationListener {
                    override fun onLocationChanged(l: Location) {
                        lm.removeUpdates(this)
                        if (devam.isActive) devam.resume(l)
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
        return if (konum != null) Sonuc.Basarili(konum) else Sonuc.ZamanAsimi
    }
}
