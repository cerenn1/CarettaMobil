package com.caretta.guard.bildirim

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.caretta.guard.CarettaApp
import com.caretta.guard.data.model.Rol
import com.caretta.guard.domain.HatirlatmaPlani

/**
 * Bildirimleri AlarmManager ile ileri bir zamana kurar. Kesin (exact) alarm Android 13+'ta kullanıcının ayrıca izin
 * vermesini gerektirdiği için "pencereli" alarm kullanılır: sistem alarmı verilen birkaç dakikalık aralıkta tetikler.
 * (Sıradan "inexact" alarm 1 saate kadar gecikebilir; 20:00 hatırlatması gece yarısına yakın, 4 saatlik
 * Kritik SLA uyarısı süre dolduktan sonraya kayabilirdi — pencere bunu önler.)
 * Hangi alarmın kurulacağı oturumdaki kullanıcının rolüne bağlıdır; alıcı tetiklendiğinde durumu yeniden kontrol eder.
 */
object HatirlatmaZamanlayici {
    const val EYLEM_KANIT = "com.caretta.guard.KANIT_KONTROLU"
    const val EYLEM_SLA = "com.caretta.guard.SLA_UYARISI"
    const val EKSTRA_IHLAL = "ihlal_id"
    private const val ISTEK_KANIT = 1
    private const val KANIT_PENCERESI_MS = 10 * 60_000L   // 20:00–20:10 arası
    private const val SLA_PENCERESI_MS = 10 * 60_000L
    private const val TERCIH = "bildirimler"
    private const val ANAHTAR_SLA = "uyarilan_ihlaller"
    private const val ANAHTAR_KANIT_GUNU = "kanit_bildirim_gunu"

    private fun niyet(c: Context, eylem: String, istekKodu: Int, ihlalId: Long? = null) = PendingIntent.getBroadcast(
        c, istekKodu,
        Intent(c, HatirlatmaAlicisi::class.java).setAction(eylem).apply { ihlalId?.let { putExtra(EKSTRA_IHLAL, it) } },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    /** Oturumdaki kullanıcıya göre alarmları (yeniden) kurar. Uygulama açılışında, cihaz yeniden başlayınca ve her alarmdan sonra çağrılır. */
    suspend fun planla(c: Context) {
        val app = c.applicationContext as CarettaApp
        app.seedHazir.await()
        val oturum = app.oturum
        val user = if (oturum.girisYapildiMi) app.repository.kullaniciGetir(oturum.kullaniciId) else null
        val otelId = user?.otelId
        if (user == null || !user.aktif || !user.rol.otelRolumu || otelId == null) { iptal(c); return }

        val am = c.getSystemService(AlarmManager::class.java)
        val simdi = System.currentTimeMillis()
        am.setWindow(AlarmManager.RTC_WAKEUP, HatirlatmaPlani.sonrakiKanitKontrolu(simdi), KANIT_PENCERESI_MS, niyet(c, EYLEM_KANIT, ISTEK_KANIT))

        if (user.rol == Rol.OTEL_YONETICISI) {
            RiskBildirimKuyrugu.teslimEt(c)   // çalışanların girdiği bekleyen riskli yuva kayıtları
            val uyarilanlar = uyarilanIhlaller(c)
            app.repository.bekleyenIhlaller(otelId).forEach { b ->
                if (b.id in uyarilanlar) return@forEach
                val zaman = HatirlatmaPlani.slaUyariPlani(b.olusturulma, b.oncelik, simdi) ?: return@forEach
                am.setWindow(AlarmManager.RTC_WAKEUP, zaman, SLA_PENCERESI_MS, niyet(c, EYLEM_SLA, Bildirimler.idSla(b.id), b.id))
            }
        }
    }

    /** Çıkışta günlük hatırlatma durdurulur. Kurulu SLA alarmları tetiklense bile alıcı oturumu kontrol ettiği için sessiz kalır. */
    fun iptal(c: Context) {
        c.getSystemService(AlarmManager::class.java).cancel(niyet(c, EYLEM_KANIT, ISTEK_KANIT))
    }

    // Aynı ihlal için ikinci kez uyarı gönderilmesin diye uyarılan id'ler cihazda tutulur.
    fun uyarilanIhlaller(c: Context): Set<Long> =
        c.getSharedPreferences(TERCIH, Context.MODE_PRIVATE).getStringSet(ANAHTAR_SLA, emptySet())!!.mapNotNull { it.toLongOrNull() }.toSet()

    fun uyarildiIsaretle(c: Context, ihlalId: Long) {
        val p = c.getSharedPreferences(TERCIH, Context.MODE_PRIVATE)
        val yeni = p.getStringSet(ANAHTAR_SLA, emptySet())!!.toMutableSet().apply { add(ihlalId.toString()) }
        p.edit().putStringSet(ANAHTAR_SLA, yeni).apply()
    }

    // Kanıt hatırlatmasının en son gönderildiği gün (yyyy-MM-dd): aynı gün ikinci bildirim gitmesin.
    fun sonKanitBildirimGunu(c: Context): String? =
        c.getSharedPreferences(TERCIH, Context.MODE_PRIVATE).getString(ANAHTAR_KANIT_GUNU, null)

    fun kanitBildirimiGonderildi(c: Context, gun: String) {
        c.getSharedPreferences(TERCIH, Context.MODE_PRIVATE).edit().putString(ANAHTAR_KANIT_GUNU, gun).apply()
    }
}
