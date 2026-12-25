package com.caretta.guard.bildirim

import android.content.Context
import com.caretta.guard.CarettaApp
import com.caretta.guard.R
import com.caretta.guard.data.model.Rol
import com.caretta.guard.data.model.YuvaDurumu
import com.caretta.guard.domain.RiskliKayitKurali
import com.caretta.guard.util.Tarih

/**
 * Riskli yuva kaydı → yönetici bildirimi.
 * Uygulamanın sunucusu olmadığı için (her şey cihazda, Room) bildirim "cihaz içi kuyruk" ile taşınır:
 * çalışan/gözlemci riskli kaydı kaydettiğinde ilgili otel(ler) kuyruğa yazılır; o otelin yöneticisi
 * uygulamayı açtığında (veya bir alarm tetiklendiğinde) kuyruk okunur ve bildirim düşer.
 * Sunucu + push (FCM) eklendiğinde aynı kural, yöneticinin kendi telefonuna anında gönderim olur.
 */
object RiskBildirimKuyrugu {
    private const val TERCIH = "bildirimler"
    private const val ANAHTAR = "risk_kuyrugu"

    private fun oku(c: Context): List<String> =
        c.getSharedPreferences(TERCIH, Context.MODE_PRIVATE).getString(ANAHTAR, null)
            ?.split(",")?.filter { it.isNotBlank() }.orEmpty()

    private fun yaz(c: Context, kuyruk: List<String>) {
        c.getSharedPreferences(TERCIH, Context.MODE_PRIVATE).edit().putString(ANAHTAR, kuyruk.joinToString(",")).apply()
    }

    @Synchronized
    fun ekle(c: Context, olay: RiskliKayitKurali.Olay) = yaz(c, RiskliKayitKurali.kuyrugaEkle(oku(c), olay))

    /** Oturumdaki kullanıcı bir otelin yöneticisiyse, o otele ait bekleyen riskli kayıtları bildirim olarak gösterir. */
    suspend fun teslimEt(c: Context) {
        val app = c.applicationContext as CarettaApp
        if (!app.oturum.girisYapildiMi) return
        val user = app.repository.kullaniciGetir(app.oturum.kullaniciId) ?: return
        val otelId = user.otelId ?: return
        if (user.rol != Rol.OTEL_YONETICISI || !user.aktif) return
        val teslim = synchronized(this) {
            RiskliKayitKurali.teslimAl(oku(c), otelId, user.id).also { yaz(c, it.kalanKuyruk) }
        }
        teslim.yuvaIdleri.forEach { id ->
            // Bu arada silindiyse ya da artık riskli değilse sessiz kal
            val k = app.repository.yuvaGetir(id)?.takeIf { it.durum == YuvaDurumu.RISK_ALTINDA } ?: return@forEach
            Bildirimler.goster(
                c, Bildirimler.idRisk(id), Bildirimler.KANAL_RISK,
                c.getString(R.string.bildirim_risk_baslik, k.bolge ?: "—"),
                c.getString(R.string.bildirim_risk_metin, Tarih.goster(k.tarih)),
                R.id.yoneticiFragment, R.drawable.ic_uyari, yuvaId = id
            )
        }
    }
}
