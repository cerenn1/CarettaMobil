package com.caretta.guard.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// NOT: Tarihler "yyyy-MM-dd" String olarak tutulur (minSdk 24'te java.time desugaring
// gerektirmesin diye). Bu biçim alfabetik sıralamada da doğru kronolojik sırayı verir.

@Entity(tableName = "oteller", indices = [Index(value = ["davetKodu"], unique = true)])
data class Otel(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ad: String,
    val bolge: String,
    val latitude: Double,
    val longitude: Double,
    val davetKodu: String,
    val koltukSayisi: Int = 1,
    val katilimTarihi: String = com.caretta.guard.util.Tarih.bugun(),   // platforma katıldığı gün (yyyy-MM-dd); uyum oranı bu günden itibaren hesaplanır
    val uyelikDurumu: UyelikDurumu = UyelikDurumu.DENEME
)

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)],
    foreignKeys = [ForeignKey(Otel::class, ["id"], ["otelId"], onDelete = ForeignKey.SET_NULL)]
)
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val email: String,
    val ad: String,
    val sifreHash: String,
    val tuz: String,
    val rol: Rol = Rol.KULLANICI,
    val otelId: Long? = null,
    val aktif: Boolean = true,   // yönetici çalışanı pasif yapınca false: giriş yapamaz, geçmiş kayıtları silinmez
    val olusturulma: Long = System.currentTimeMillis()
)

/** Web'deki koltuk_satin_almalar tablosu: her "N koltuk satın al" işlemi bir kayıt (satın alma geçmişi). */
@Entity(
    tableName = "koltuk_satin_almalar",
    indices = [Index("otelId")],
    foreignKeys = [ForeignKey(Otel::class, ["id"], ["otelId"], onDelete = ForeignKey.CASCADE)]
)
data class KoltukSatinAlma(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val otelId: Long,
    val satinAlanId: Long?,
    val koltukSayisi: Int,
    val toplamTutarUsd: Int,
    val durum: SatinAlmaDurumu = SatinAlmaDurumu.BEKLIYOR,
    val olusturulma: Long = System.currentTimeMillis(),
    val tamamlanma: Long? = null
)

@Entity(
    tableName = "yuva_kayitlari",
    indices = [Index("userId"), Index("tarih")],
    foreignKeys = [ForeignKey(User::class, ["id"], ["userId"], onDelete = ForeignKey.CASCADE)]
)
data class YuvaKaydi(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val latitude: Double,
    val longitude: Double,
    val tarih: String,
    val durum: YuvaDurumu,
    val notlar: String? = null,
    val bolge: String? = null,
    val haritadanSecildi: Boolean = false,   // konum haritadan seçildiyse +5 bonus verildi (silinince geri alınır)
    val fotografYolu: String? = null,   // opsiyonel kanıt fotoğrafı (uygulamanın özel klasöründe, UUID adlı)
    val olusturulma: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "kapanis_kanitlari",
    indices = [Index(value = ["otelId", "tarih"], unique = true), Index("kullaniciId")],
    foreignKeys = [
        ForeignKey(Otel::class, ["id"], ["otelId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(User::class, ["id"], ["kullaniciId"], onDelete = ForeignKey.CASCADE)
    ]
)
data class KapanisKaniti(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val otelId: Long,
    val kullaniciId: Long,
    val tarih: String,
    val fotografUri: String? = null, // Faz 2'de kamera/galeri ile doldurulacak
    val olusturulma: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "kullanici_puanlari",
    indices = [Index("kullaniciId")],
    foreignKeys = [ForeignKey(User::class, ["id"], ["kullaniciId"], onDelete = ForeignKey.CASCADE)]
)
data class KullaniciPuani(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kullaniciId: Long,
    val puan: Int,
    val sebep: String,
    val olusturulma: Long = System.currentTimeMillis()
)

/**
 * Vatandaş/gözlemcinin bildirdiği ihlal. Risk skoru ve öncelik bildirim anında hesaplanıp saklanır
 * (sonradan kuralların değişmesi eski kararların gerekçesini bozmasın diye). Yönetici karar verince
 * karar/gerekçe/zaman alanları dolar; karar zamanı − oluşturulma = gerçekleşen müdahale süresidir.
 */
@Entity(
    tableName = "ihlal_bildirimleri",
    indices = [Index("otelId"), Index("bildirenId"), Index("olusturulma")],
    foreignKeys = [
        ForeignKey(Otel::class, ["id"], ["otelId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(User::class, ["id"], ["bildirenId"], onDelete = ForeignKey.CASCADE)
    ]
)
data class IhlalBildirimi(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bildirenId: Long,
    val otelId: Long,
    val kategori: IhlalKategorisi,
    val olayTarihi: String,
    val olaySaati: Int,
    val notlar: String? = null,
    val riskSkoru: Int,
    val oncelik: Oncelik,
    val durum: IhlalDurumu = IhlalDurumu.BEKLIYOR,
    val karar: Karar? = null,
    val kararGerekcesi: String? = null,
    val kararVerenId: Long? = null,
    val kararZamani: Long? = null,
    val fotografYolu: String? = null,   // opsiyonel kanıt fotoğrafı (EXIF temizlenmiş, UUID adlı); Yüksek/Kritik'te yoksa şüphe rozeti
    val olusturulma: Long = System.currentTimeMillis()
)
