package com.caretta.guard.data.repository

import androidx.annotation.StringRes
import androidx.lifecycle.LiveData
import com.caretta.guard.R
import androidx.room.withTransaction
import com.caretta.guard.data.db.*
import com.caretta.guard.data.model.*
import com.caretta.guard.domain.KapsamAlani
import com.caretta.guard.domain.PlatformIstatistigi
import com.caretta.guard.domain.RiskliKayitKurali
import com.caretta.guard.domain.RaporDonemi
import com.caretta.guard.domain.BolgeselKarsilastirma
import com.caretta.guard.domain.HatirlatmaPlani
import com.caretta.guard.domain.RiskHesaplayici
import com.caretta.guard.domain.RiskUyarisi
import com.caretta.guard.domain.SiralamaHesaplayici
import com.caretta.guard.domain.UyumHesaplayici
import com.caretta.guard.domain.KaydedenEtiketi
import com.caretta.guard.domain.SupheRozeti
import com.caretta.guard.domain.SupheliKayitKurallari
import com.caretta.guard.domain.UyelikKurallari
import com.caretta.guard.domain.SlaHesaplayici
import com.caretta.guard.util.SifreYardimcisi
import com.caretta.guard.util.Tarih
import com.caretta.guard.util.haversineKm

/** Giriş/kayıt sonucu: ya kullanıcı ya da kullanıcıya gösterilecek hata mesajı. */
sealed class AuthSonuc {
    data class Basarili(val user: User) : AuthSonuc()
    /** [metinId] verilmişse arayüz onu cihaz dilinde gösterir; [mesaj] Türkçe yedek / dinamik metindir. */
    data class Hata(val mesaj: String, @StringRes val metinId: Int = 0, val argumanlar: List<Any> = emptyList()) : AuthSonuc()
}

/** Arayüzde cihaz dilinde gösterilecek mesaj: metin kaynağı + biçim argümanları (ör. koltuk sınırı "3/3"). */
data class Metin(@StringRes val id: Int, val argumanlar: List<Any> = emptyList())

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
    val takipGunSayisi: Int?,          // son 30 günden otelin platformda olduğu gün sayısı
    val bugunKanitVarMi: Boolean?,
    val sonYuvaKaydi: YuvaKaydi?,
    val riskUyarisi: RiskUyarisi.Sonuc? = null,   // yalnızca otel rollerinde; sorun yoksa null
    val otelIli: String? = null,                                    // bölgesel karşılaştırmanın "bölgesi"
    val karsilastirma: BolgeselKarsilastirma.Sonuc? = null,         // yeterli otel yoksa null
    val cevreDagilimi: Map<YuvaDurumu, Int>? = null                 // otel rolleri: otelin 7 km çevresindeki tüm kayıtlar
)

data class CalisanSatiri(val user: User, val kanitGunSayisi: Int)
data class YoneticiOzeti(
    val otel: Otel,
    val kullanilanKoltuk: Int,          // aktif çalışan sayısı (koltuk sayan)
    val calisanlar: List<CalisanSatiri>,
    val bolgeselKayitlar: List<YuvaKaydi>,
    val satinAlmalar: List<KoltukSatinAlma> = emptyList(),
    val kaydedenEtiketleri: Map<Long, String> = emptyMap(),   // yuva kaydı id → "kim kaydetti" (KaydedenEtiketi)
    val supheRozetleri: Map<Long, List<SupheRozeti>> = emptyMap()   // yuva kaydı id → şüphe rozetleri
)

/** Yöneticinin karar vermesini destekleyen kısa analiz (tek otel). */
data class KararDestekOzeti(
    val toplam: Int,
    val bekleyen: Int,
    val slaAsilan: Int,                 // hâlâ bekleyip süresi dolanlar
    val kategoriDagilimi: List<Pair<IhlalKategorisi, Int>>,   // çoktan aza
    val saatDilimleri: List<Pair<String, Int>>,                // 4'er saatlik 6 dilim, sabit sırada
    val ortalamaMudahaleMs: Long?,     // karara bağlananların ortalaması; yoksa null
    val slaUyumOrani: Int?,            // karara bağlananların yüzde kaçı SLA içinde; yoksa null
    val kararDagilimi: List<Pair<Karar, Int>>
)

/** Puan detayı alt sayfası: liderlik tablosu + son hareketler. */
data class LiderSatiri(val sira: Int, val kullaniciId: Long, val ad: String, val email: String, val puan: Int, val rozet: Rozet?)
data class PuanDetayi(
    val ilkler: List<LiderSatiri>,
    val kendi: LiderSatiri?,
    val toplamKatilimci: Int,
    val sonHareketler: List<KullaniciPuani>
)

/** PDF uyum raporunun tüm içeriği: dönem, gün gün kanıt durumu, çalışan katkısı ve ihlal/karar özeti. */
data class UyumRaporuVerisi(
    val otel: Otel,
    val hazirlayan: User,
    val baslangic: String,
    val bitis: String,
    val gunler: List<Pair<String, UyumHesaplayici.GunDurumu>>,   // eskiden yeniye
    val kanitGunSayisi: Int,
    val takipGunSayisi: Int,
    val oran: Double,
    val calisanlar: List<CalisanSatiri>,
    val ihlal: KararDestekOzeti
)

/** "Etkimiz / Kapsam Alanımız" — yalnızca platformun kendi verisi (resmi listeler `KapsamAlani` içinde sabit). */
data class PlatformKapsami(
    val toplamYuvaKaydi: Int, val aktifOtel: Int, val bolgeler: List<KapsamAlani.BolgeSayisi>,
    val toplamKatkici: Int? = 0,      // null = 3'ten az (gizli)
    val ortalamaUyum: Double? = null  // null = 3'ten az aktif otel (gizli) — son 30 gün, web ile aynı tanım
)

class CarettaRepository(private val db: AppDatabase) {

    companion object {
        const val UYUM_DONEMI_GUN = 30
    }

    // ---------- Etkimiz / Kapsam Alanımız (giriş gerektirmez, kişisel veri içermez) ----------
    suspend fun platformKapsami(): PlatformKapsami {
        val aktifler = db.kapanisKanitiDao().aktifOtelIdleri()
        // Takip günü 0 olan (katılımı ileri tarihli) otel ortalamayı haksız yere düşürmesin diye atlanır
        val oranlar = aktifler.map { uyumOrani(it) }.filter { it.takipGun > 0 }.map { it.oran }
        return PlatformKapsami(
            toplamYuvaKaydi = db.yuvaKaydiDao().toplamSayi(),
            aktifOtel = aktifler.size,
            bolgeler = KapsamAlani.bolgeDagilimi(db.yuvaKaydiDao().tumKonumlar().map { it.lat to it.lon }),
            toplamKatkici = PlatformIstatistigi.katkiciSayisi(db.yuvaKaydiDao().katkiciSayisi()),
            ortalamaUyum = PlatformIstatistigi.ortalamaUyum(oranlar)
        )
    }

    // ---------- Auth ----------
    suspend fun girisYap(email: String, sifre: String): AuthSonuc {
        val user = db.userDao().emailIle(email.trim().lowercase())
            ?: return AuthSonuc.Hata("E-posta veya şifre hatalı", R.string.hata_giris)
        val ozet = SifreYardimcisi.ozetle(sifre, user.tuz)
        if (ozet != user.sifreHash) return AuthSonuc.Hata("E-posta veya şifre hatalı", R.string.hata_giris)
        // Şifre doğruysa söylenir: yanlış şifreyle hesabın pasif olup olmadığı öğrenilemesin
        if (!user.aktif) return AuthSonuc.Hata("Hesabınız otel yöneticisi tarafından pasif yapıldı. Yöneticinizle görüşün.", R.string.hata_pasif)
        return AuthSonuc.Basarili(user)
    }

    suspend fun otelleriGetir(): List<Otel> = db.otelDao().hepsi()
    suspend fun otelGetir(id: Long): Otel? = db.otelDao().getir(id)
    suspend fun ihlalGetir(id: Long): IhlalBildirimi? = db.ihlalBildirimiDao().getir(id)

    suspend fun kayitOl(email: String, sifre: String, rol: Rol, otelId: Long?, davetKodu: String?): AuthSonuc {
        val eposta = email.trim().lowercase()
        if (db.userDao().emailIle(eposta) != null) return AuthSonuc.Hata("Bu e-posta ile zaten bir hesap var", R.string.hata_eposta_var)

        if (rol.otelRolumu) {
            val otel = otelId?.let { db.otelDao().getir(it) } ?: return AuthSonuc.Hata("Lütfen bir otel seçin", R.string.hata_otel_sec)
            // Seçilen otelin davet kodu doğru girilmeli (web'deki akışla aynı).
            if (otel.davetKodu != davetKodu.orEmpty().trim().uppercase()) return AuthSonuc.Hata("Davet kodu geçersiz", R.string.hata_davet)
            // Koltuk sınırı yalnızca çalışan kaydında (web: AuthService#rolVeOteliDogrula)
            if (rol == Rol.OTEL_CALISANI) {
                val aktif = db.userDao().aktifCalisanSayisi(otel.id)
                if (!UyelikKurallari.bosKoltukVarMi(aktif, otel.koltukSayisi))
                    return AuthSonuc.Hata(UyelikKurallari.koltukSinirMesaji(aktif, otel.koltukSayisi), R.string.hata_koltuk_dolu, listOf(aktif, otel.koltukSayisi))
            }
        }
        val tuz = SifreYardimcisi.tuzUret()
        val yeni = User(
            email = eposta, ad = eposta.substringBefore("@"), sifreHash = SifreYardimcisi.ozetle(sifre, tuz),
            tuz = tuz, rol = rol, otelId = if (rol.otelRolumu) otelId else null
        )
        return AuthSonuc.Basarili(yeni.copy(id = db.userDao().ekle(yeni)))
    }

    suspend fun kullaniciGetir(id: Long): User? = db.userDao().getir(id)

    // ---------- Otel ekleme (kayıt ekranındaki "Listede yok, yeni otel ekle") ----------
    /** Yeni otel: benzersiz 8 haneli davet kodu, 1 deneme koltuğu, DENEME üyelik, katılım bugün. Hata mesajı veya otel döner. */
    suspend fun otelEkle(ad: String, bolge: String, lat: Double, lon: Double): Pair<Otel?, Metin?> {
        val temizAd = ad.trim()
        if (temizAd.length < 3) return null to Metin(R.string.hata_otel_ad_kisa)
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null to Metin(R.string.hata_gecerli_konum)
        if (db.otelDao().hepsi().any { it.ad.equals(temizAd, ignoreCase = true) }) return null to Metin(R.string.hata_otel_var)
        var kod: String
        do { kod = UyelikKurallari.davetKoduUret() } while (db.otelDao().davetKoduyla(kod) != null)
        val otel = Otel(ad = temizAd, bolge = bolge.trim().ifEmpty { "Diğer" }, latitude = lat, longitude = lon,
            davetKodu = kod, koltukSayisi = UyelikKurallari.DENEME_KOLTUK_SAYISI)
        return otel.copy(id = db.otelDao().ekle(otel)) to null
    }

    // ---------- Yönetici: çalışan aktif/pasif + koltuk satın alma ----------
    /**
     * Yönetici kendi otelindeki bir çalışanı aktif/pasif yapar (yatay yetki: başka otelin çalışanına dokunamaz).
     * Pasif yapmak koltuğu boşaltır; yeniden aktif yapmak boş koltuk ister. Geçmiş kayıtları silinmez. Hata mesajı ya da null döner.
     */
    suspend fun calisanDurumuDegistir(yoneticiId: Long, calisanId: Long, aktif: Boolean): Metin? {
        val yonetici = db.userDao().getir(yoneticiId)
        val calisan = db.userDao().getir(calisanId)
        if (yonetici?.rol != Rol.OTEL_YONETICISI || calisan == null || calisan.rol != Rol.OTEL_CALISANI ||
            calisan.otelId == null || calisan.otelId != yonetici.otelId) return Metin(R.string.hata_calisan_yok)
        if (calisan.aktif == aktif) return null
        if (aktif) {
            val otel = db.otelDao().getir(calisan.otelId) ?: return Metin(R.string.hata_otel_bulunamadi)
            val dolu = db.userDao().aktifCalisanSayisi(otel.id)
            if (!UyelikKurallari.bosKoltukVarMi(dolu, otel.koltukSayisi))
                return Metin(R.string.hata_koltuk_bos_yok, listOf(dolu, otel.koltukSayisi))
        }
        db.userDao().aktifDurumuAyarla(calisanId, aktif)
        return null
    }

    /**
     * Demo koltuk satın alma (web'deki Stripe Checkout + webhook akışının yerel karşılığı; gerçek ödeme ALINMAZ).
     * Önce BEKLIYOR kayıt açılır, "ödeme" onaylanınca TAMAMLANDI olur, koltuklar eklenir ve üyelik AKTIF olur.
     */
    suspend fun koltukSatinAl(yoneticiId: Long, adet: Int): Metin? {
        if (!UyelikKurallari.gecerliAdetMi(adet)) return Metin(R.string.hata_koltuk_adet, listOf(UyelikKurallari.EN_AZ_KOLTUK, UyelikKurallari.EN_FAZLA_KOLTUK))
        val yonetici = db.userDao().getir(yoneticiId)
        if (yonetici?.rol != Rol.OTEL_YONETICISI) return Metin(R.string.hata_koltuk_yetki)
        val otel = yonetici.otelId?.let { db.otelDao().getir(it) } ?: return Metin(R.string.hata_otel_bulunamadi)
        // Tek işlem (transaction): yarıda kalırsa ne kayıt ne koltuk eklenir — web'deki "iki kez koltuk ekleme" riskinin karşılığı
        db.withTransaction {
            val kayit = KoltukSatinAlma(otelId = otel.id, satinAlanId = yoneticiId, koltukSayisi = adet, toplamTutarUsd = UyelikKurallari.toplamTutar(adet))
            val id = db.koltukSatinAlmaDao().ekle(kayit)
            db.koltukSatinAlmaDao().guncelle(kayit.copy(id = id, durum = SatinAlmaDurumu.TAMAMLANDI, tamamlanma = System.currentTimeMillis()))
            val guncel = db.otelDao().getir(otel.id) ?: return@withTransaction
            db.otelDao().guncelle(guncel.copy(koltukSayisi = guncel.koltukSayisi + adet, uyelikDurumu = UyelikDurumu.AKTIF))
        }
        return null
    }

    // ---------- Yuva kayıtları ----------
    fun yuvaKayitlari(userId: Long): LiveData<List<YuvaKaydi>> = db.yuvaKaydiDao().kullaniciKayitlari(userId)

    suspend fun yuvaGetir(id: Long): YuvaKaydi? = db.yuvaKaydiDao().getir(id)

    /**
     * id null ise yeni kayıt (+10 puan), değilse mevcut kaydı günceller (puan değişmez).
     * Kayıt "Risk Altında" durumuna GEÇTİYSE, bildirilecek otelleri içeren bir olay döner (yoksa null).
     */
    suspend fun yuvaKaydet(
        userId: Long, id: Long?, lat: Double, lon: Double, tarih: String,
        durum: YuvaDurumu, notlar: String?, haritadanSecildi: Boolean = false, fotografYolu: String? = null
    ): RiskliKayitKurali.Olay? {
        val bolge = Bolgeler.enYakinAdi(lat, lon) ?: "Özel konum"
        val not = notlar?.trim()?.takeIf { it.isNotEmpty() }
        val eskiDurum: YuvaDurumu?
        val kayitId: Long
        if (id == null) {
            eskiDurum = null
            kayitId = db.yuvaKaydiDao().ekle(YuvaKaydi(userId = userId, latitude = lat, longitude = lon, tarih = tarih, durum = durum, notlar = not, bolge = bolge, haritadanSecildi = haritadanSecildi, fotografYolu = fotografYolu))
            db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = userId, puan = 10, sebep = "YUVA_KAYDI_EKLENDI"))
            if (haritadanSecildi) db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = userId, puan = 5, sebep = "HARITADAN_KONUM_SECILDI"))
        } else {
            val eski = db.yuvaKaydiDao().getir(id) ?: return null
            eskiDurum = eski.durum
            kayitId = id
            db.yuvaKaydiDao().guncelle(eski.copy(latitude = lat, longitude = lon, tarih = tarih, durum = durum, notlar = not, bolge = bolge, fotografYolu = fotografYolu))
        }
        if (!RiskliKayitKurali.bildirilmeliMi(eskiDurum, durum)) return null
        val hedef = yoneticiKapsami(userId, lat, lon)
        return if (hedef.isEmpty()) null else RiskliKayitKurali.Olay(kayitId, userId, hedef)
    }

    /**
     * Bu konumdaki kaydı hangi otellerin yönetici paneli görür: 7 km içindeki oteller + kaydeden otel personeliyse kendi oteli
     * (yoneticiOzeti'ndeki "yakın + ekibin uzak kayıtları" kapsamıyla aynı). Boşsa kayıt hiçbir yönetici ekranına düşmez.
     */
    suspend fun yoneticiKapsami(userId: Long, lat: Double, lon: Double): Set<Long> {
        val kaydeden = db.userDao().getir(userId)
        val oteller = db.otelDao().hepsi().map { RiskliKayitKurali.Otel(it.id, it.latitude, it.longitude) }
        return RiskliKayitKurali.hedefOteller(lat, lon, kaydeden?.takeIf { it.rol.otelRolumu }?.otelId, oteller)
    }

    /** Kaydı siler ve kazandırdığı puanı geri alır (rozet kayıt sayısından hesaplandığı için otomatik düşer). */
    suspend fun yuvaSil(k: YuvaKaydi) {
        db.yuvaKaydiDao().sil(k)
        db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = k.userId, puan = -10, sebep = "YUVA_KAYDI_SILINDI"))
        if (k.haritadanSecildi) db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = k.userId, puan = -5, sebep = "HARITA_BONUSU_GERI_ALINDI"))
    }

    /** "Geri Al": aynı id ile kaydı yeniden yazar ve puanı iade eder. */
    suspend fun yuvaGeriAl(k: YuvaKaydi) {
        db.yuvaKaydiDao().geriYukle(k)
        db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = k.userId, puan = 10, sebep = "YUVA_KAYDI_GERI_ALINDI"))
        if (k.haritadanSecildi) db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = k.userId, puan = 5, sebep = "HARITADAN_KONUM_SECILDI"))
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
    data class Uyum(val oran: Double, val kanitGun: Int, val takipGun: Int)

    /** Son 30 günün uyum oranı; otel daha yeni katıldıysa yalnızca katılımdan bu yana olan günler sayılır. */
    suspend fun uyumOrani(otelId: Long): Uyum {
        val otel = db.otelDao().getir(otelId)
        val bas = Tarih.gunOnce(UYUM_DONEMI_GUN - 1); val bit = Tarih.bugun()
        val katilim = otel?.katilimTarihi ?: bas
        val takipBas = UyumHesaplayici.takipBaslangici(bas, katilim)
        val kanit = db.kapanisKanitiDao().donemdekiKanitGunSayisi(otelId, takipBas, bit)
        val takip = UyumHesaplayici.takipGunSayisi(bas, bit, katilim)
        return Uyum(UyumHesaplayici.oran(kanit, takip), kanit, takip)
    }

    // ---------- Puan detayı ve liderlik tablosu ----------
    suspend fun puanDetayi(userId: Long): PuanDetayi {
        val ham = db.kullaniciPuaniDao().siralama().associateBy { it.kullaniciId }
        val sonuc = SiralamaHesaplayici.sirala(ham.values.map { it.kullaniciId to it.toplamPuan }, userId)
        fun satir(s: SiralamaHesaplayici.Satir) = ham.getValue(s.kullaniciId).let {
            LiderSatiri(s.sira, it.kullaniciId, it.ad, it.email, s.puan, Rozet.hesapla(it.kayitSayisi))
        }
        return PuanDetayi(sonuc.ilkler.map(::satir), sonuc.kendi?.let(::satir), sonuc.toplamKatilimci,
            db.kullaniciPuaniDao().sonHareketler(userId, 6))
    }

    // ---------- PDF uyum raporu ----------
    /** [gun] günlük dönem (30/90/365) için rapor verisini toplar. Oran = kanıt yüklenen gün / dönemdeki gün × 100. */
    /** Hazır dönemler (Son 30 / 90 / 365 gün). */
    suspend fun uyumRaporuVerisi(otelId: Long, hazirlayanId: Long, gun: Int): UyumRaporuVerisi? =
        uyumRaporuVerisi(otelId, hazirlayanId, Tarih.gunOnce(gun - 1), Tarih.bugun())

    /** Özel başlangıç–bitiş aralığı (dahil); geçerliliği çağıran `RaporDonemi.dogrula` ile denetler. */
    suspend fun uyumRaporuVerisi(otelId: Long, hazirlayanId: Long, bas: String, bit: String): UyumRaporuVerisi? {
        val otel = db.otelDao().getir(otelId) ?: return null
        val hazirlayan = db.userDao().getir(hazirlayanId) ?: return null
        val kanitli = db.kapanisKanitiDao().donemKanitTarihleri(otelId, UyumHesaplayici.takipBaslangici(bas, otel.katilimTarihi), bit).toHashSet()
        val gunler = RaporDonemi.gunler(bas, bit).map { it to UyumHesaplayici.gunDurumu(it, otel.katilimTarihi, it in kanitli) }
        val takip = UyumHesaplayici.takipGunSayisi(bas, bit, otel.katilimTarihi)
        val calisanlar = db.userDao().otelKullanicilari(otelId).filter { it.rol == Rol.OTEL_CALISANI }
            .map { CalisanSatiri(it, db.kapanisKanitiDao().kullaniciKanitSayisi(it.id, bas, bit)) }
        return UyumRaporuVerisi(otel, hazirlayan, bas, bit, gunler, kanitli.size, takip, UyumHesaplayici.oran(kanitli.size, takip), calisanlar, kararDestekOzeti(otelId))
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
        var takipGun: Int? = null
        var bugunVar: Boolean? = null
        if (user.rol.otelRolumu && user.otelId != null) {
            otel = db.otelDao().getir(user.otelId)
            val u = uyumOrani(user.otelId)
            uyum = u.oran
            kanitGun = u.kanitGun
            takipGun = u.takipGun
            bugunVar = db.kapanisKanitiDao().gunKanitVarMi(user.otelId, Tarih.bugun()) > 0
        }
        return PanelOzeti(
            user = user, otel = otel, yuvaKayitToplam = kayitSayisi, durumDagilimi = dagilim,
            toplamPuan = db.kullaniciPuaniDao().toplam(userId), rozet = rozet, sonrakiRozet = sonraki,
            sonrakiRozeteKalan = sonraki?.let { maxOf(0, it.esikYuvaKaydi - kayitSayisi) },
            uyumOrani = uyum, kanitGunSayisi = kanitGun, takipGunSayisi = takipGun, bugunKanitVarMi = bugunVar,
            sonYuvaKaydi = db.yuvaKaydiDao().sonKayit(userId),
            riskUyarisi = if (otel != null) riskUyarisi(user, otel, uyum, takipGun ?: 0) else null,
            otelIli = otel?.let(::otelIli),
            karsilastirma = if (otel != null && uyum != null && (takipGun ?: 0) > 0) bolgeselKarsilastirma(otel, uyum) else null,
            cevreDagilimi = otel?.let { o -> otelCevresiKayitlari(o).groupingBy { it.durum }.eachCount() }
        )
    }

    /** Otelin "bölgesi": koordinatına en yakın resmi kumsalın ili (Antalya, Muğla…); eşleşmezse otelin kendi bölge adı. */
    private fun otelIli(o: Otel): String = KapsamAlani.enYakinKumsal(o.latitude, o.longitude)?.il ?: o.bolge

    /** Diğer otellerin son 30 günlük oranları (7 günden az takip edilen yeni oteller hariç); adlar dışarı verilmez. */
    private suspend fun bolgeselKarsilastirma(otel: Otel, benim: Double): BolgeselKarsilastirma.Sonuc? {
        val il = otelIli(otel)
        val digerleri = db.otelDao().hepsi().filter { it.id != otel.id }
            .mapNotNull { o -> uyumOrani(o.id).takeIf { BolgeselKarsilastirma.karsilastirilabilir(it.takipGun) }?.let { otelIli(o) to it.oran } }
        return BolgeselKarsilastirma.hesapla(benim, digerleri.filter { it.first == il }.map { it.second }, digerleri.map { it.second })
    }

    /** Ana Panel risk kartı: art arda kanıtsız gün, düşük uyum ve (yöneticide) SLA durumu. */
    private suspend fun riskUyarisi(user: User, otel: Otel, uyum: Double?, takipGun: Int, simdi: Long = System.currentTimeMillis()): RiskUyarisi.Sonuc? {
        val bugun = Tarih.bugun()
        val kanitli = db.kapanisKanitiDao().donemKanitTarihleri(otel.id, Tarih.gunOnce(70), bugun).toSet()
        // Bugün ancak sahil yasağı (20:00) başladıktan sonra "eksik" sayılır; gün içinde hâlâ yüklenebilir.
        val saat = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val ardisik = RiskUyarisi.ardisikEksikGun(kanitli, bugun, otel.katilimTarihi, bugunuSay = saat >= 20)
        var asilan = 0
        var yaklasan = 0
        if (user.rol == Rol.OTEL_YONETICISI) {
            val bekleyen = db.ihlalBildirimiDao().otelTumu(otel.id).filter { it.durum == IhlalDurumu.BEKLIYOR }
            asilan = bekleyen.count { SlaHesaplayici.asildiMi(it.olusturulma, it.oncelik, simdi) }
            yaklasan = bekleyen.count { b ->
                !SlaHesaplayici.asildiMi(b.olusturulma, b.oncelik, simdi) &&
                    HatirlatmaPlani.slaUyariZamani(b.olusturulma, b.oncelik)?.let { simdi >= it } == true
            }
        }
        return RiskUyarisi.hesapla(ardisik, uyum, takipGun, asilan, yaklasan)
    }

    // ---------- Otel yöneticisi paneli ----------
    /** Haritada otel personeline gösterilecek: otelin yarıçapı (varsayılan 7 km) içindeki herkese ait kayıtlar. */
    suspend fun otelCevresiKayitlari(otel: Otel, km: Double = 7.0): List<YuvaKaydi> =
        db.yuvaKaydiDao().tumKayitlar().filter { haversineKm(otel.latitude, otel.longitude, it.latitude, it.longitude) <= km }

    suspend fun yoneticiOzeti(otelId: Long): YoneticiOzeti? {
        val otel = db.otelDao().getir(otelId) ?: return null
        val kullanicilar = db.userDao().otelKullanicilari(otelId)
        val bas = Tarih.gunOnce(UYUM_DONEMI_GUN - 1)
        val calisanlar = kullanicilar.filter { it.rol == Rol.OTEL_CALISANI }
            .map { CalisanSatiri(it, db.kapanisKanitiDao().kullaniciKanitSayisi(it.id, bas, Tarih.bugun())) }
        // Otelin 7 km çevresindeki herkese ait TÜM yuva kayıtları (web ile aynı) + ekibin 7 km DIŞINDA girdiği kayıtlar (doğrulama için)
        val tumu = db.yuvaKaydiDao().tumKayitlar()
        val ekip = kullanicilar.map { it.id }.toSet()
        val yakin = tumu.filter { haversineKm(otel.latitude, otel.longitude, it.latitude, it.longitude) <= SupheliKayitKurallari.UZAK_KM }
        val ekipUzak = tumu.filter { it.userId in ekip && SupheliKayitKurallari.konumUzakMi(otel.latitude, otel.longitude, it.latitude, it.longitude) }
        val aday = (yakin + ekipUzak).distinctBy { it.id }
        val kaydedenler = aday.map { it.userId }.distinct().associateWith { db.userDao().getir(it) }
        val etiketler = aday.associate { it.id to KaydedenEtiketi.hesapla(kaydedenler[it.userId], otelId) }
        val rozetler = yuvaSupheRozetleri(aday, kaydedenler)
        // Rozetli (şüpheli) kayıtlar en üstte, sonra en yeni tarih
        val bolgesel = aday.sortedWith(compareByDescending<YuvaKaydi> { rozetler[it.id].orEmpty().isNotEmpty() }.thenByDescending { it.tarih })
        return YoneticiOzeti(otel, db.userDao().aktifCalisanSayisi(otelId), calisanlar, bolgesel,
            db.koltukSatinAlmaDao().otelGecmisi(otelId), etiketler, rozetler)
    }

    // ---------- Şüpheli / doğrulanmamış kayıt rozetleri (Karar Destek) ----------
    /** Kişi id → o kişinin tüm yuva kaydı + ihlal bildirimi giriş zamanları ("kısa sürede çoklu kayıt" kuralı için). */
    private suspend fun kisiZamanlari(kisiler: List<Long>): Map<Long, List<Long>> {
        if (kisiler.isEmpty()) return emptyMap()
        return (db.yuvaKaydiDao().kisiZamanlari(kisiler) + db.ihlalBildirimiDao().kisiZamanlari(kisiler))
            .groupBy({ it.kisiId }, { it.zaman })
    }

    private suspend fun yuvaSupheRozetleri(kayitlar: List<YuvaKaydi>, kaydedenler: Map<Long, User?>): Map<Long, List<SupheRozeti>> {
        val zamanlar = kisiZamanlari(kaydedenler.keys.toList())
        val otelKonumu = kaydedenler.values.mapNotNull { it?.otelId }.distinct()
            .associateWith { db.otelDao().getir(it)?.let { o -> o.latitude to o.longitude } }
        return kayitlar.associate { k ->
            val kaydeden = kaydedenler[k.userId]
            val konum = kaydeden?.takeIf { it.rol.otelRolumu }?.otelId?.let { otelKonumu[it] }
            k.id to SupheliKayitKurallari.yuvaRozetleri(k.olusturulma, k.latitude, k.longitude, konum, zamanlar[k.userId].orEmpty())
        }
    }

    /** Kararlar ekranı: her ihlal için şüphe rozetleri (fotoğrafsız Yüksek/Kritik, 10 dakikada çoklu giriş). */
    suspend fun ihlalSupheRozetleri(liste: List<IhlalBildirimi>): Map<Long, List<SupheRozeti>> {
        val zamanlar = kisiZamanlari(liste.map { it.bildirenId }.distinct())
        return liste.associate { it.id to SupheliKayitKurallari.ihlalRozetleri(it.olusturulma, it.oncelik, it.fotografYolu, zamanlar[it.bildirenId].orEmpty()) }
    }

    // ---------- Karar destek: ihlal bildirimi, risk skoru, yönetici kararı ----------
    private fun tekrarBaslangici(simdi: Long) = simdi - RiskHesaplayici.TEKRAR_PENCERESI_GUN * 24L * 3_600_000L

    /** Formdaki canlı önizleme: bildirim henüz kaydedilmeden skor ve öncelik. */
    suspend fun ihlalOnizleme(otelId: Long, kategori: IhlalKategorisi, saat: Int): RiskHesaplayici.Sonuc {
        val simdi = System.currentTimeMillis()
        val tekrar = db.ihlalBildirimiDao().tekrarSayisi(otelId, kategori, tekrarBaslangici(simdi), simdi + 1)
        return RiskHesaplayici.hesapla(kategori, saat, tekrar)
    }

    suspend fun ihlalBildir(bildirenId: Long, otelId: Long, kategori: IhlalKategorisi, olayTarihi: String, olaySaati: Int, notlar: String?,
                            fotografYolu: String? = null): IhlalBildirimi {
        val simdi = System.currentTimeMillis()
        val sonuc = ihlalOnizleme(otelId, kategori, olaySaati)
        val b = IhlalBildirimi(
            bildirenId = bildirenId, otelId = otelId, kategori = kategori, olayTarihi = olayTarihi, olaySaati = olaySaati,
            notlar = notlar?.trim()?.takeIf { it.isNotEmpty() }, riskSkoru = sonuc.skor, oncelik = sonuc.oncelik,
            fotografYolu = fotografYolu, olusturulma = simdi
        )
        return b.copy(id = db.ihlalBildirimiDao().ekle(b))
    }

    /** Bildirim zamanlayıcısı için: otelin hâlâ karar bekleyen ihlalleri. */
    suspend fun bekleyenIhlaller(otelId: Long): List<IhlalBildirimi> =
        db.ihlalBildirimiDao().otelTumu(otelId).filter { it.durum == IhlalDurumu.BEKLIYOR }

    fun otelIhlalleri(otelId: Long): LiveData<List<IhlalBildirimi>> = db.ihlalBildirimiDao().otelBildirimleri(otelId)
    fun benimIhlallerim(userId: Long): LiveData<List<IhlalBildirimi>> = db.ihlalBildirimiDao().bildirenBildirimleri(userId)

    /** Karar verir. Gerekçeli Red'de gerekçe (en az 10 karakter) zorunludur. Hata mesajı döner; null = başarılı. */
    suspend fun ihlalKararVer(id: Long, karar: Karar, gerekce: String?, verenId: Long): String? {
        val g = gerekce?.trim().orEmpty()
        if (karar.gerekceZorunlu && g.length < 10) return "Gerekçeli red için en az 10 karakterlik bir gerekçe yazmalısın."
        val etkilenen = db.ihlalBildirimiDao().kararVer(id, karar, g.takeIf { it.isNotEmpty() }, verenId, System.currentTimeMillis())
        return if (etkilenen == 0) "Bu bildirim zaten karara bağlanmış." else null
    }

    suspend fun kararDestekOzeti(otelId: Long, simdi: Long = System.currentTimeMillis()): KararDestekOzeti {
        val hepsi = db.ihlalBildirimiDao().otelTumu(otelId)
        val bekleyenler = hepsi.filter { it.durum == IhlalDurumu.BEKLIYOR }
        val kararlar = hepsi.filter { it.durum == IhlalDurumu.KARARLANDI && it.kararZamani != null }
        val bantlar = listOf("00–04", "04–08", "08–12", "12–16", "16–20", "20–24")
        return KararDestekOzeti(
            toplam = hepsi.size,
            bekleyen = bekleyenler.size,
            slaAsilan = bekleyenler.count { SlaHesaplayici.asildiMi(it.olusturulma, it.oncelik, simdi) },
            kategoriDagilimi = hepsi.groupingBy { it.kategori }.eachCount().toList().sortedByDescending { it.second },
            saatDilimleri = bantlar.mapIndexed { i, ad -> ad to hepsi.count { it.olaySaati / 4 == i } },
            ortalamaMudahaleMs = kararlar.takeIf { it.isNotEmpty() }?.map { it.kararZamani!! - it.olusturulma }?.average()?.toLong(),
            slaUyumOrani = kararlar.takeIf { it.isNotEmpty() }
                ?.let { k -> k.count { SlaHesaplayici.slaIcindeMi(it.olusturulma, it.oncelik, it.kararZamani!!) } * 100 / k.size },
            kararDagilimi = kararlar.groupingBy { it.karar!! }.eachCount().toList().sortedByDescending { it.second }
        )
    }
}
