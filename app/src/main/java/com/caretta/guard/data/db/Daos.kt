package com.caretta.guard.data.db

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Update
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.caretta.guard.data.model.*

@Dao
interface OtelDao {
    @Insert suspend fun ekle(otel: Otel): Long
    @Query("SELECT * FROM oteller ORDER BY ad") suspend fun hepsi(): List<Otel>
    @Query("SELECT * FROM oteller WHERE id = :id") suspend fun getir(id: Long): Otel?
    @Query("SELECT * FROM oteller WHERE davetKodu = :kod") suspend fun davetKoduyla(kod: String): Otel?
    @Query("SELECT COUNT(*) FROM oteller") suspend fun sayi(): Int
    @Update suspend fun guncelle(otel: Otel)
}

@Dao
interface UserDao {
    @Insert suspend fun ekle(user: User): Long
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1") suspend fun emailIle(email: String): User?
    @Query("SELECT * FROM users WHERE id = :id") suspend fun getir(id: Long): User?
    @Query("SELECT COUNT(*) FROM users") suspend fun sayi(): Int
    @Query("SELECT * FROM users WHERE otelId = :otelId ORDER BY rol, email") suspend fun otelKullanicilari(otelId: Long): List<User>
    /** Koltuk sayan: otelin AKTİF çalışanları (yönetici koltuktan sayılmaz, web ile aynı). */
    @Query("SELECT COUNT(*) FROM users WHERE otelId = :otelId AND rol = 'OTEL_CALISANI' AND aktif = 1")
    suspend fun aktifCalisanSayisi(otelId: Long): Int
    @Query("UPDATE users SET aktif = :aktif WHERE id = :id") suspend fun aktifDurumuAyarla(id: Long, aktif: Boolean)
}

@Dao
interface KoltukSatinAlmaDao {
    @Insert suspend fun ekle(s: KoltukSatinAlma): Long
    @Update suspend fun guncelle(s: KoltukSatinAlma)
    @Query("SELECT * FROM koltuk_satin_almalar WHERE otelId = :otelId ORDER BY olusturulma DESC")
    suspend fun otelGecmisi(otelId: Long): List<KoltukSatinAlma>
}

/** Panel kartları için yuva istatistik satırı: durum + adet. */
data class DurumSayisi(val durum: YuvaDurumu, val adet: Int)

@Dao
interface YuvaKaydiDao {
    @Insert suspend fun ekle(kayit: YuvaKaydi): Long
    @Update suspend fun guncelle(kayit: YuvaKaydi)
    @Delete suspend fun sil(kayit: YuvaKaydi)
    /** Silmeyi geri alırken aynı id ile kaydı yeniden yazar. */
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun geriYukle(kayit: YuvaKaydi)
    @Query("SELECT * FROM yuva_kayitlari WHERE id = :id") suspend fun getir(id: Long): YuvaKaydi?
    @Query("SELECT * FROM yuva_kayitlari WHERE userId = :userId ORDER BY tarih DESC, id DESC")
    fun kullaniciKayitlari(userId: Long): LiveData<List<YuvaKaydi>>
    @Query("SELECT COUNT(*) FROM yuva_kayitlari WHERE userId = :userId")
    suspend fun kullaniciKayitSayisi(userId: Long): Int
    @Query("SELECT COUNT(*) FROM yuva_kayitlari") suspend fun toplamSayi(): Int
    @Query("SELECT * FROM yuva_kayitlari WHERE userId = :userId ORDER BY tarih DESC, id DESC LIMIT 1")
    suspend fun sonKayit(userId: Long): YuvaKaydi?
    @Query("SELECT * FROM yuva_kayitlari ORDER BY tarih DESC, id DESC") suspend fun tumKayitlar(): List<YuvaKaydi>
    @Query("SELECT durum, COUNT(*) AS adet FROM yuva_kayitlari WHERE userId = :userId GROUP BY durum")
    suspend fun durumDagilimi(userId: Long): List<DurumSayisi>
    @Query("SELECT userId AS kisiId, olusturulma AS zaman FROM yuva_kayitlari WHERE userId IN (:kisiler)")
    suspend fun kisiZamanlari(kisiler: List<Long>): List<KisiZamani>
    /** Yalnızca koordinatlar (kimlik yok) — "Kapsam Alanımız" bölge dağılımı için. */
    @Query("SELECT latitude AS lat, longitude AS lon FROM yuva_kayitlari")
    suspend fun tumKonumlar(): List<Konum>
    /** Web'deki distinctKullaniciSayisi: en az bir kayıt girmiş farklı kişi sayısı ("toplam katkıcı"). */
    @Query("SELECT COUNT(DISTINCT userId) FROM yuva_kayitlari")
    suspend fun katkiciSayisi(): Int
}

data class Konum(val lat: Double, val lon: Double)

/** Bir kişinin bir kayıt/ihlal giriş zamanı (şüpheli kayıt kuralı için). */
data class KisiZamani(val kisiId: Long, val zaman: Long)

@Dao
interface KapanisKanitiDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun ekle(kanit: KapanisKaniti): Long
    @Query("SELECT COUNT(*) FROM kapanis_kanitlari WHERE otelId = :otelId AND tarih BETWEEN :baslangic AND :bitis")
    suspend fun donemdekiKanitGunSayisi(otelId: Long, baslangic: String, bitis: String): Int
    @Query("SELECT tarih FROM kapanis_kanitlari WHERE otelId = :otelId AND tarih BETWEEN :baslangic AND :bitis")
    suspend fun donemKanitTarihleri(otelId: Long, baslangic: String, bitis: String): List<String>
    @Query("SELECT * FROM kapanis_kanitlari WHERE otelId = :otelId AND tarih = :tarih LIMIT 1")
    suspend fun gunKaniti(otelId: Long, tarih: String): KapanisKaniti?
    @Query("SELECT COUNT(*) FROM kapanis_kanitlari WHERE kullaniciId = :kullaniciId AND tarih BETWEEN :baslangic AND :bitis")
    suspend fun kullaniciKanitSayisi(kullaniciId: Long, baslangic: String, bitis: String): Int
    @Query("SELECT COUNT(*) FROM kapanis_kanitlari WHERE otelId = :otelId AND tarih = :tarih")
    suspend fun gunKanitVarMi(otelId: Long, tarih: String): Int
    /** Web ile aynı tanım: en az bir kapanış kanıtı yüklemiş (platformu gerçekten kullanan) otel sayısı. */
    @Query("SELECT COUNT(DISTINCT otelId) FROM kapanis_kanitlari")
    suspend fun aktifOtelSayisi(): Int
    @Query("SELECT DISTINCT otelId FROM kapanis_kanitlari")
    suspend fun aktifOtelIdleri(): List<Long>
}

/** Liderlik tablosu satırı. */
data class SiralamaSatirHam(val kullaniciId: Long, val ad: String, val email: String, val toplamPuan: Int, val kayitSayisi: Int)

@Dao
interface KullaniciPuaniDao {
    @Insert suspend fun ekle(puan: KullaniciPuani): Long
    @Query("SELECT COALESCE(SUM(puan), 0) FROM kullanici_puanlari WHERE kullaniciId = :userId")
    suspend fun toplam(userId: Long): Int
    @Query(
        "SELECT u.id AS kullaniciId, u.ad AS ad, u.email AS email, SUM(p.puan) AS toplamPuan, " +
        "(SELECT COUNT(*) FROM yuva_kayitlari y WHERE y.userId = u.id) AS kayitSayisi " +
        "FROM users u JOIN kullanici_puanlari p ON p.kullaniciId = u.id " +
        "GROUP BY u.id ORDER BY toplamPuan DESC, u.id ASC"
    )
    suspend fun siralama(): List<SiralamaSatirHam>

    /** Puan detayındaki "Son puan hareketleri" listesi. */
    @Query("SELECT * FROM kullanici_puanlari WHERE kullaniciId = :userId ORDER BY olusturulma DESC, id DESC LIMIT :limit")
    suspend fun sonHareketler(userId: Long, limit: Int): List<KullaniciPuani>
}

@Dao
interface IhlalBildirimiDao {
    @Insert suspend fun ekle(b: IhlalBildirimi): Long
    @Query("SELECT * FROM ihlal_bildirimleri WHERE id = :id") suspend fun getir(id: Long): IhlalBildirimi?

    /** Yönetici ekranı: bekleyenler önce, sonra en yeni. Önceliğe göre sıralama ViewModel'de yapılır. */
    @Query("SELECT * FROM ihlal_bildirimleri WHERE otelId = :otelId ORDER BY olusturulma DESC")
    fun otelBildirimleri(otelId: Long): LiveData<List<IhlalBildirimi>>

    @Query("SELECT * FROM ihlal_bildirimleri WHERE bildirenId = :userId ORDER BY olusturulma DESC")
    fun bildirenBildirimleri(userId: Long): LiveData<List<IhlalBildirimi>>

    @Query("SELECT * FROM ihlal_bildirimleri WHERE otelId = :otelId") suspend fun otelTumu(otelId: Long): List<IhlalBildirimi>

    /** Şüphe kuralı "kısa sürede çoklu kayıt" için: verilen kişilerin tüm bildirim zamanları. */
    @Query("SELECT bildirenId AS kisiId, olusturulma AS zaman FROM ihlal_bildirimleri WHERE bildirenId IN (:kisiler)")
    suspend fun kisiZamanlari(kisiler: List<Long>): List<KisiZamani>

    /** Tekrar sıklığı: aynı otel + kategoride [baslangic, bitis) aralığındaki bildirim sayısı. */
    @Query("SELECT COUNT(*) FROM ihlal_bildirimleri WHERE otelId = :otelId AND kategori = :kategori AND olusturulma >= :baslangic AND olusturulma < :bitis")
    suspend fun tekrarSayisi(otelId: Long, kategori: IhlalKategorisi, baslangic: Long, bitis: Long): Int

    /** Yalnızca hâlâ bekleyen bildirime karar yazar; zaten karara bağlandıysa 0 satır etkilenir. */
    @Query("UPDATE ihlal_bildirimleri SET durum = 'KARARLANDI', karar = :karar, kararGerekcesi = :gerekce, kararVerenId = :verenId, kararZamani = :zaman WHERE id = :id AND durum = 'BEKLIYOR'")
    suspend fun kararVer(id: Long, karar: Karar, gerekce: String?, verenId: Long, zaman: Long): Int
}
