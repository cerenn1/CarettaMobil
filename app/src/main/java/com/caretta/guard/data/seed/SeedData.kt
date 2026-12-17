package com.caretta.guard.data.seed

import com.caretta.guard.data.db.AppDatabase
import com.caretta.guard.data.model.*
import com.caretta.guard.util.SifreYardimcisi
import com.caretta.guard.util.Tarih
import kotlin.random.Random

/**
 * Uygulama ilk açıldığında veritabanı boşsa gerçekçi başlangıç verisini yükler.
 * Sunum günü sunucuya ihtiyaç kalmasın diye tüm demo veri burada, tamamen yerel.
 * Random(42) sabit tohum: her kurulumda aynı veri üretilir.
 */
object SeedData {
    const val DEMO_SIFRE = "demo123"

    private class BolgeNoktasi(val ad: String, val lat: Double, val lon: Double)

    private val bolgeler = listOf(
        BolgeNoktasi("Belek", 36.8620, 31.0550),
        BolgeNoktasi("Side", 36.7670, 31.3900),
        BolgeNoktasi("Kemer", 36.5980, 30.5600),
        BolgeNoktasi("Kumluca-Adrasan", 36.3000, 30.5000),
        BolgeNoktasi("Patara", 36.2600, 29.3100),
        BolgeNoktasi("Dalyan-İztuzu", 36.7900, 28.6200)
    )

    private val notlar = listOf(
        "Sabah devriyesinde iz tespit edildi, yuva işaretlendi.",
        "Yuva çevresine koruma kafesi yerleştirildi.",
        "Yavrular gece çıkış yaptı, ışık kirliliği yoktu.",
        "Şezlong yuvaya çok yakındı, otel yönetimine bildirildi.",
        "Yuva çevresi ip ile sınırlandı, tabela eklendi.",
        "Gece yürüyüşü sırasında plajda ışık ihlali gözlendi.",
        "Yuva sağlam, sıcaklık takibi için işaret bırakıldı.",
        "Köpek izleri görüldü, yuva çevresi kontrol edildi."
    )

    suspend fun yukle(db: AppDatabase) {
        if (db.userDao().sayi() > 0) return
        val rnd = Random(42)

        // --- Oteller (Antalya kıyı şeridi) ---
        val oteller = listOf(
            Otel(ad = "Belek Palm Resort", bolge = "Belek", latitude = 36.8605, longitude = 31.0580, davetKodu = "BELEK2026", koltukSayisi = 5),
            Otel(ad = "Side Mare Hotel", bolge = "Side", latitude = 36.7655, longitude = 31.3880, davetKodu = "SIDE2026X", koltukSayisi = 3),
            Otel(ad = "Kemer Olympos Beach", bolge = "Kemer", latitude = 36.5990, longitude = 30.5570, davetKodu = "KEMER2026", koltukSayisi = 4),
            Otel(ad = "Patara Dunes Lodge", bolge = "Patara", latitude = 36.2590, longitude = 29.3120, davetKodu = "PATARA026", koltukSayisi = 2),
            Otel(ad = "Dalyan Lagoon Hotel", bolge = "Dalyan-İztuzu", latitude = 36.7880, longitude = 28.6240, davetKodu = "DALYAN026", koltukSayisi = 1)
        ).map { it.copy(id = db.otelDao().ekle(it)) }

        // --- Kullanıcılar ---
        suspend fun kullanici(email: String, ad: String, rol: Rol, otel: Otel? = null): Long {
            val tuz = SifreYardimcisi.tuzUret()
            return db.userDao().ekle(
                User(email = email, ad = ad, sifreHash = SifreYardimcisi.ozetle(DEMO_SIFRE, tuz),
                    tuz = tuz, rol = rol, otelId = otel?.id)
            )
        }

        val demoGonullu = kullanici("demo@caretta.com", "Deniz Yılmaz", Rol.KULLANICI)
        val gonulluIsimleri = listOf(
            "Elif Kaya", "Mert Aydın", "Zeynep Çelik", "Burak Şahin", "Ayşe Demir", "Can Özkan", "Selin Arslan"
        )
        val gonulluler = mutableListOf(demoGonullu)
        gonulluIsimleri.forEachIndexed { i, ad ->
            gonulluler += kullanici("gonullu${i + 1}@caretta.com", ad, Rol.KULLANICI)
        }

        val calisanlar = oteller.map { otel ->
            val slug = otel.bolge.substringBefore("-").lowercase().replace("ı", "i")
            otel to kullanici("calisan@$slug.com", "${otel.ad} Çalışanı", Rol.OTEL_CALISANI, otel)
        }
        // Belek için ayrıca bir yönetici hesabı (yönetici ekranını göstermek için).
        kullanici("yonetici@belek.com", "Belek Yöneticisi", Rol.OTEL_YONETICISI, oteller[0])

        // --- Yuva kayıtları: demo kullanıcıya 12 (Bronz rozet), diğerlerine 2-9 ---
        suspend fun yuvaKaydiEkle(userId: Long, gunOnce: Int) {
            val b = bolgeler[rnd.nextInt(bolgeler.size)]
            val durum = when (rnd.nextInt(10)) { in 0..5 -> YuvaDurumu.AKTIF; in 6..8 -> YuvaDurumu.CIKIS_YAPTI; else -> YuvaDurumu.RISK_ALTINDA }
            db.yuvaKaydiDao().ekle(
                YuvaKaydi(
                    userId = userId,
                    latitude = b.lat + (rnd.nextDouble() - 0.5) * 0.02,
                    longitude = b.lon + (rnd.nextDouble() - 0.5) * 0.02,
                    tarih = Tarih.gunOnce(gunOnce), durum = durum,
                    notlar = notlar[rnd.nextInt(notlar.size)], bolge = b.ad
                )
            )
            db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = userId, puan = 10, sebep = "YUVA_KAYDI_EKLENDI"))
        }
        gonulluler.forEachIndexed { i, id ->
            val adet = if (i == 0) 12 else 2 + rnd.nextInt(8)
            repeat(adet) { yuvaKaydiEkle(id, 1 + rnd.nextInt(60)) }
        }

        // --- Kapanış kanıtları: son 30 gün, otel başına farklı uyum seviyesi ---
        val uyumSeviyeleri = listOf(0.93, 0.80, 0.60, 0.45, 0.97)
        calisanlar.forEachIndexed { i, (otel, calisanId) ->
            for (gun in 0 until 30) {
                if (rnd.nextDouble() < uyumSeviyeleri[i]) {
                    db.kapanisKanitiDao().ekle(KapanisKaniti(otelId = otel.id, kullaniciId = calisanId, tarih = Tarih.gunOnce(gun)))
                    db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = calisanId, puan = 5, sebep = "KAPANIS_KANITI_YUKLENDI"))
                }
            }
        }
    }
}
