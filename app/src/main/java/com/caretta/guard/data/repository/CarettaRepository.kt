package com.caretta.guard.data.repository

import androidx.lifecycle.LiveData
import com.caretta.guard.data.db.*
import com.caretta.guard.data.model.*
import com.caretta.guard.util.SifreYardimcisi
import com.caretta.guard.util.Tarih

/** Giriş/kayıt sonucu: ya kullanıcı ya da kullanıcıya gösterilecek hata mesajı. */
sealed class AuthSonuc {
    data class Basarili(val user: User) : AuthSonuc()
    data class Hata(val mesaj: String) : AuthSonuc()
}

/** Panel ekranının ihtiyaç duyduğu tüm özet veriyi tek pakette toplar (web'deki PanelOzetiResponse karşılığı). */
data class PanelOzeti(
    val user: User,
    val otel: Otel?,
    val yuvaKayitToplam: Int,
    val durumDagilimi: Map<YuvaDurumu, Int>,
    val toplamPuan: Int,
    val rozet: Rozet?,
    val sonrakiRozet: Rozet?,
    val sonrakiRozeteKalan: Int?,
    val uyumOrani: Double?,
    val kanitGunSayisi: Int?,
    val bugunKanitVarMi: Boolean?
)

class CarettaRepository(private val db: AppDatabase) {

    companion object {
        const val UYUM_DONEMI_GUN = 30
    }

    // ---------- Auth ----------
    suspend fun girisYap(email: String, sifre: String): AuthSonuc {
        val user = db.userDao().emailIle(email.trim().lowercase())
            ?: return AuthSonuc.Hata("E-posta veya şifre hatalı")
        val ozet = SifreYardimcisi.ozetle(sifre, user.tuz)
        return if (ozet == user.sifreHash) AuthSonuc.Basarili(user) else AuthSonuc.Hata("E-posta veya şifre hatalı")
    }

    suspend fun kayitOl(ad: String, email: String, sifre: String, rol: Rol, davetKodu: String?): AuthSonuc {
        val eposta = email.trim().lowercase()
        if (db.userDao().emailIle(eposta) != null) return AuthSonuc.Hata("Bu e-posta ile zaten bir hesap var")

        var otelId: Long? = null
        if (rol.otelRolumu) {
            val otel = db.otelDao().davetKoduyla(davetKodu.orEmpty().trim().uppercase())
                ?: return AuthSonuc.Hata("Davet kodu geçersiz")
            otelId = otel.id
        }
        val tuz = SifreYardimcisi.tuzUret()
        val yeni = User(
            email = eposta, ad = ad.trim(), sifreHash = SifreYardimcisi.ozetle(sifre, tuz),
            tuz = tuz, rol = rol, otelId = otelId
        )
        return AuthSonuc.Basarili(yeni.copy(id = db.userDao().ekle(yeni)))
    }

    suspend fun kullaniciGetir(id: Long): User? = db.userDao().getir(id)

    // ---------- Yuva kayıtları ----------
    fun yuvaKayitlari(userId: Long): LiveData<List<YuvaKaydi>> = db.yuvaKaydiDao().kullaniciKayitlari(userId)

    // ---------- Otel uyum oranı: (kanıt yüklenen gün / dönemdeki gün) x 100 ----------
    suspend fun uyumOrani(otelId: Long): Pair<Double, Int> {
        val kanit = db.kapanisKanitiDao()
            .donemdekiKanitGunSayisi(otelId, Tarih.gunOnce(UYUM_DONEMI_GUN - 1), Tarih.bugun())
        return Pair(kanit * 100.0 / UYUM_DONEMI_GUN, kanit)
    }

    // ---------- Panel özeti ----------
    suspend fun panelOzeti(userId: Long): PanelOzeti? {
        val user = db.userDao().getir(userId) ?: return null
        val kayitSayisi = db.yuvaKaydiDao().kullaniciKayitSayisi(userId)
        val dagilim = db.yuvaKaydiDao().durumDagilimi(userId).associate { it.durum to it.adet }
        val rozet = Rozet.hesapla(kayitSayisi)
        val sonraki = if (rozet == null) Rozet.BRONZ else rozet.sonraki()

        var otel: Otel? = null
        var uyum: Double? = null
        var kanitGun: Int? = null
        var bugunVar: Boolean? = null
        if (user.rol.otelRolumu && user.otelId != null) {
            otel = db.otelDao().getir(user.otelId)
            val (oran, gun) = uyumOrani(user.otelId)
            uyum = oran
            kanitGun = gun
            bugunVar = db.kapanisKanitiDao().gunKanitVarMi(user.otelId, Tarih.bugun()) > 0
        }
        return PanelOzeti(
            user = user, otel = otel, yuvaKayitToplam = kayitSayisi, durumDagilimi = dagilim,
            toplamPuan = db.kullaniciPuaniDao().toplam(userId), rozet = rozet, sonrakiRozet = sonraki,
            sonrakiRozeteKalan = sonraki?.let { maxOf(0, it.esikYuvaKaydi - kayitSayisi) },
            uyumOrani = uyum, kanitGunSayisi = kanitGun, bugunKanitVarMi = bugunVar
        )
    }
}
