package com.caretta.guard.data.repository

import androidx.lifecycle.LiveData
import com.caretta.guard.data.db.*
import com.caretta.guard.data.model.*
import com.caretta.guard.util.SifreYardimcisi
import com.caretta.guard.util.Tarih
import com.caretta.guard.util.haversineKm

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
    val bugunKanitVarMi: Boolean?,
    val sonYuvaKaydi: YuvaKaydi?
)

data class CalisanSatiri(val user: User, val kanitGunSayisi: Int)
data class YoneticiOzeti(
    val otel: Otel,
    val kullanilanKoltuk: Int,
    val calisanlar: List<CalisanSatiri>,
    val bolgeselKayitlar: List<YuvaKaydi>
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

    suspend fun otelleriGetir(): List<Otel> = db.otelDao().hepsi()

    suspend fun kayitOl(email: String, sifre: String, rol: Rol, otelId: Long?, davetKodu: String?): AuthSonuc {
        val eposta = email.trim().lowercase()
        if (db.userDao().emailIle(eposta) != null) return AuthSonuc.Hata("Bu e-posta ile zaten bir hesap var")

        if (rol.otelRolumu) {
            val otel = otelId?.let { db.otelDao().getir(it) } ?: return AuthSonuc.Hata("Lütfen bir otel seçin")
            // Seçilen otelin davet kodu doğru girilmeli (web'deki akışla aynı).
            if (otel.davetKodu != davetKodu.orEmpty().trim().uppercase()) return AuthSonuc.Hata("Davet kodu geçersiz")
        }
        val tuz = SifreYardimcisi.tuzUret()
        val yeni = User(
            email = eposta, ad = eposta.substringBefore("@"), sifreHash = SifreYardimcisi.ozetle(sifre, tuz),
            tuz = tuz, rol = rol, otelId = if (rol.otelRolumu) otelId else null
        )
        return AuthSonuc.Basarili(yeni.copy(id = db.userDao().ekle(yeni)))
    }

    suspend fun kullaniciGetir(id: Long): User? = db.userDao().getir(id)

    // ---------- Yuva kayıtları ----------
    fun yuvaKayitlari(userId: Long): LiveData<List<YuvaKaydi>> = db.yuvaKaydiDao().kullaniciKayitlari(userId)

    suspend fun yuvaGetir(id: Long): YuvaKaydi? = db.yuvaKaydiDao().getir(id)

    /** id null ise yeni kayıt (+10 puan), değilse mevcut kaydı günceller (puan değişmez). */
    suspend fun yuvaKaydet(
        userId: Long, id: Long?, lat: Double, lon: Double, tarih: String,
        durum: YuvaDurumu, notlar: String?
    ) {
        val bolge = Bolgeler.enYakinAdi(lat, lon) ?: "Özel konum"
        val not = notlar?.trim()?.takeIf { it.isNotEmpty() }
        if (id == null) {
            db.yuvaKaydiDao().ekle(YuvaKaydi(userId = userId, latitude = lat, longitude = lon, tarih = tarih, durum = durum, notlar = not, bolge = bolge))
            db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = userId, puan = 10, sebep = "YUVA_KAYDI_EKLENDI"))
        } else {
            val eski = db.yuvaKaydiDao().getir(id) ?: return
            db.yuvaKaydiDao().guncelle(eski.copy(latitude = lat, longitude = lon, tarih = tarih, durum = durum, notlar = not, bolge = bolge))
        }
    }

    /** Kaydı siler ve kazandırdığı puanı geri alır (rozet kayıt sayısından hesaplandığı için otomatik düşer). */
    suspend fun yuvaSil(k: YuvaKaydi) {
        db.yuvaKaydiDao().sil(k)
        db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = k.userId, puan = -10, sebep = "YUVA_KAYDI_SILINDI"))
    }

    /** "Geri Al": aynı id ile kaydı yeniden yazar ve puanı iade eder. */
    suspend fun yuvaGeriAl(k: YuvaKaydi) {
        db.yuvaKaydiDao().geriYukle(k)
        db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = k.userId, puan = 10, sebep = "YUVA_KAYDI_GERI_ALINDI"))
    }

    // ---------- Kapanış kanıtı ----------
    suspend fun bugunKaniti(otelId: Long): KapanisKaniti? = db.kapanisKanitiDao().gunKaniti(otelId, Tarih.bugun())

    /** Bugün için kanıtı kaydeder (+5 puan). Otel başına günde tek kanıt; zaten varsa false döner. */
    suspend fun kapanisKanitiYukle(kullaniciId: Long, otelId: Long, fotografYolu: String): Boolean {
        val id = db.kapanisKanitiDao().ekle(KapanisKaniti(otelId = otelId, kullaniciId = kullaniciId, tarih = Tarih.bugun(), fotografUri = fotografYolu))
        if (id == -1L) return false
        db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = kullaniciId, puan = 5, sebep = "KAPANIS_KANITI_YUKLENDI"))
        return true
    }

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
            uyumOrani = uyum, kanitGunSayisi = kanitGun, bugunKanitVarMi = bugunVar,
            sonYuvaKaydi = db.yuvaKaydiDao().sonKayit(userId)
        )
    }

    // ---------- Otel yöneticisi paneli ----------
    suspend fun yoneticiOzeti(otelId: Long): YoneticiOzeti? {
        val otel = db.otelDao().getir(otelId) ?: return null
        val kullanicilar = db.userDao().otelKullanicilari(otelId)
        val bas = Tarih.gunOnce(UYUM_DONEMI_GUN - 1)
        val calisanlar = kullanicilar.filter { it.rol == Rol.OTEL_CALISANI }
            .map { CalisanSatiri(it, db.kapanisKanitiDao().kullaniciKanitSayisi(it.id, bas, Tarih.bugun())) }
        // Otelin 7 km çevresindeki herkese ait yuva kayıtları
        val bolgesel = db.yuvaKaydiDao().tumKayitlar()
            .filter { haversineKm(otel.latitude, otel.longitude, it.latitude, it.longitude) <= 7.0 }
            .take(10)
        return YoneticiOzeti(otel, kullanicilar.size, calisanlar, bolgesel)
    }
}
