package com.caretta.guard.bildirim

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.caretta.guard.CarettaApp
import com.caretta.guard.R
import com.caretta.guard.data.model.IhlalDurumu
import com.caretta.guard.data.model.Rol
import com.caretta.guard.domain.HatirlatmaPlani
import com.caretta.guard.domain.SlaHesaplayici
import com.caretta.guard.util.Tarih
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Alarm zamanı gelince (veya cihaz yeniden başlayınca) Android bu sınıfı çağırır.
 * Bildirim göndermeden önce durumu YENİDEN kontrol eder: kanıt bu arada yüklendiyse ya da ihlale karar verildiyse sessiz kalır.
 */
class HatirlatmaAlicisi : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val bitti = goAsync()   // veritabanı işi ana iş parçacığında yapılmasın; Android'e "biraz bekle" denir
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (i.action) {
                    HatirlatmaZamanlayici.EYLEM_KANIT -> kanitKontrolu(c)
                    HatirlatmaZamanlayici.EYLEM_SLA -> slaUyarisi(c, i.getLongExtra(HatirlatmaZamanlayici.EKSTRA_IHLAL, -1L))
                    // BOOT_COMPLETED / MY_PACKAGE_REPLACED: yeniden başlatmada alarmlar silinir → aşağıda tekrar kurulur
                }
                HatirlatmaZamanlayici.planla(c)
            } catch (e: Exception) {
                Log.e("HatirlatmaAlicisi", "Bildirim işlenemedi", e)
            } finally {
                bitti.finish()
            }
        }
    }

    private suspend fun kanitKontrolu(c: Context) {
        val app = c.applicationContext as CarettaApp
        app.seedHazir.await()
        if (!app.oturum.girisYapildiMi) return
        val user = app.repository.kullaniciGetir(app.oturum.kullaniciId) ?: return
        val otelId = user.otelId ?: return
        if (!user.rol.otelRolumu) return
        val yonetici = user.rol == Rol.OTEL_YONETICISI
        val bugun = Tarih.bugun()

        val kanitVar = app.repository.bugunKaniti(otelId) != null
        // Günde en fazla bir kez: alarm aynı gün yeniden tetiklense (cihaz yeniden başlatma vb.) tekrar gönderilmez
        if (HatirlatmaPlani.kanitBildirimiGonderilsinMi(HatirlatmaZamanlayici.sonKanitBildirimGunu(c), bugun, kanitVar)) {
            val (baslik, metin) = HatirlatmaPlani.kanitHatirlatmasi(Tarih.sezondaMi(bugun), yonetici)
            HatirlatmaZamanlayici.kanitBildirimiGonderildi(c, bugun)
            Bildirimler.goster(c, Bildirimler.ID_KANIT, Bildirimler.KANAL_HATIRLATMA, baslik, metin,
                if (yonetici) R.id.yoneticiFragment else R.id.kapanisFragment, R.drawable.ic_otel)
        }
        HatirlatmaPlani.sezonDuyurusu(bugun)?.let { d ->
            Bildirimler.goster(c, Bildirimler.ID_SEZON, Bildirimler.KANAL_HATIRLATMA, "🐢 " + d.baslik, d.metin, R.id.panelFragment, R.drawable.ic_kaplumbaga)
        }
    }

    private suspend fun slaUyarisi(c: Context, ihlalId: Long) {
        val app = c.applicationContext as CarettaApp
        app.seedHazir.await()
        if (ihlalId < 0 || !app.oturum.girisYapildiMi) return
        val user = app.repository.kullaniciGetir(app.oturum.kullaniciId) ?: return
        val ihlal = app.repository.ihlalGetir(ihlalId) ?: return
        // Yalnızca o otelin yöneticisi, ve hâlâ karar bekliyorsa
        if (user.rol != Rol.OTEL_YONETICISI || user.otelId != ihlal.otelId || ihlal.durum != IhlalDurumu.BEKLIYOR) return
        val kalan = SlaHesaplayici.kalanMs(ihlal.olusturulma, ihlal.oncelik, System.currentTimeMillis())
        if (kalan <= 0) return
        HatirlatmaZamanlayici.uyarildiIsaretle(c, ihlalId)
        Bildirimler.goster(c, Bildirimler.idSla(ihlalId), Bildirimler.KANAL_SLA,
            "${ihlal.oncelik.etiket} ihlal: ${SlaHesaplayici.sureMetni(kalan)} kaldı",
            "${ihlal.kategori.etiket} bildirimi için müdahale süresi dolmak üzere (SLA ${ihlal.oncelik.slaSaat} sa). Karar vermek için dokun.",
            R.id.kararFragment, R.drawable.ic_uyari)
    }
}
