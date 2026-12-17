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
}

@Dao
interface UserDao {
    @Insert suspend fun ekle(user: User): Long
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1") suspend fun emailIle(email: String): User?
    @Query("SELECT * FROM users WHERE id = :id") suspend fun getir(id: Long): User?
    @Query("SELECT COUNT(*) FROM users") suspend fun sayi(): Int
    @Query("SELECT * FROM users WHERE otelId = :otelId ORDER BY rol, email") suspend fun otelKullanicilari(otelId: Long): List<User>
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
}

@Dao
interface KapanisKanitiDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun ekle(kanit: KapanisKaniti): Long
    @Query("SELECT COUNT(*) FROM kapanis_kanitlari WHERE otelId = :otelId AND tarih BETWEEN :baslangic AND :bitis")
    suspend fun donemdekiKanitGunSayisi(otelId: Long, baslangic: String, bitis: String): Int
    @Query("SELECT * FROM kapanis_kanitlari WHERE otelId = :otelId AND tarih = :tarih LIMIT 1")
    suspend fun gunKaniti(otelId: Long, tarih: String): KapanisKaniti?
    @Query("SELECT COUNT(*) FROM kapanis_kanitlari WHERE kullaniciId = :kullaniciId AND tarih BETWEEN :baslangic AND :bitis")
    suspend fun kullaniciKanitSayisi(kullaniciId: Long, baslangic: String, bitis: String): Int
    @Query("SELECT COUNT(*) FROM kapanis_kanitlari WHERE otelId = :otelId AND tarih = :tarih")
    suspend fun gunKanitVarMi(otelId: Long, tarih: String): Int
}

/** Liderlik tablosu satırı. */
data class SiralamaSatirHam(val kullaniciId: Long, val ad: String, val toplamPuan: Int)

@Dao
interface KullaniciPuaniDao {
    @Insert suspend fun ekle(puan: KullaniciPuani): Long
    @Query("SELECT COALESCE(SUM(puan), 0) FROM kullanici_puanlari WHERE kullaniciId = :userId")
    suspend fun toplam(userId: Long): Int
    @Query(
        "SELECT u.id AS kullaniciId, u.ad AS ad, COALESCE(SUM(p.puan), 0) AS toplamPuan " +
        "FROM users u LEFT JOIN kullanici_puanlari p ON p.kullaniciId = u.id " +
        "GROUP BY u.id ORDER BY toplamPuan DESC"
    )
    suspend fun siralama(): List<SiralamaSatirHam>
}
