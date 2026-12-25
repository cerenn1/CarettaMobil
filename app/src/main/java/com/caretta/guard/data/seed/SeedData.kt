package com.caretta.guard.data.seed

import com.caretta.guard.data.db.AppDatabase
import com.caretta.guard.data.model.*
import com.caretta.guard.util.SifreYardimcisi
import com.caretta.guard.domain.UyelikKurallari
import com.caretta.guard.util.Tarih
import com.caretta.guard.domain.RiskHesaplayici
import kotlin.random.Random

/**
 * Uygulama ilk açıldığında veritabanı boşsa gerçekçi başlangıç verisini yükler.
 * Sunum günü sunucuya ihtiyaç kalmasın diye tüm demo veri burada, tamamen yerel.
 * Random(42) sabit tohum: her kurulumda aynı veri üretilir.
 */
object SeedData {
    const val DEMO_SIFRE = "demo123"

    private val bolgeler = Bolgeler.liste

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

    private val ihlalNotlari = mapOf(
        IhlalKategorisi.YUVA_YAKINI_RAHATSIZLIK to "Yuva işaretinin birkaç metre yakınında grup halinde yürüyüş yapılıyordu.",
        IhlalKategorisi.GECE_ISIK_IHLALI to "Sahile bakan balkon ve havuz ışıkları gece boyunca açık kaldı.",
        IhlalKategorisi.YASAK_SAAT_SAHIL_GIRISI to "Yasak saatte plaja misafir girişi gözlendi.",
        IhlalKategorisi.EKIPMAN_SEZLONG to "Şezlong ve şemsiyeler gece kumsalda bırakılmış.",
        IhlalKategorisi.COP_ATIK to "Kumsalda plastik atık ve yiyecek artıkları var."
    )

    /**
     * Demo ihlallerinde kullanılacak örnek "kanıt fotoğrafı": gerçek bir fotoğraf repoya konmasın diye
     * kum/deniz/gece ışığı çizilerek üretilir. Dosya uygulamanın özel klasöründe durur; EXIF içermez.
     */
    private fun demoKanitFotografi(klasor: java.io.File): String? = try {
        val bmp = android.graphics.Bitmap.createBitmap(640, 420, android.graphics.Bitmap.Config.RGB_565)
        val c = android.graphics.Canvas(bmp)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        c.drawColor(0xFF1E2A44.toInt())                                   // gece gökyüzü
        p.color = 0xFF2F6F72.toInt(); c.drawRect(0f, 200f, 640f, 290f, p)  // deniz
        p.color = 0xFFE6D3B3.toInt(); c.drawRect(0f, 290f, 640f, 420f, p)  // kum
        p.color = 0xFFFFE08A.toInt(); c.drawCircle(520f, 150f, 26f, p)     // sahile vuran ışık
        p.alpha = 70; c.drawCircle(520f, 150f, 70f, p); p.alpha = 255
        p.color = 0xFFFFFFFF.toInt(); p.textSize = 30f; c.drawText("Demo kanıt fotoğrafı", 24f, 60f, p)
        klasor.mkdirs()
        val dosya = java.io.File(klasor, "demo_ihlal_kaniti.jpg")
        dosya.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, it) }
        dosya.path
    } catch (e: Exception) { null }

    suspend fun yukle(db: AppDatabase, demoFotoKlasoru: java.io.File? = null) {
        if (db.userDao().sayi() > 0) return
        val rnd = Random(42)
        val demoFoto = demoFotoKlasoru?.let { demoKanitFotografi(it) }

        // --- Oteller (Antalya kıyı şeridi) ---
        val oteller = listOf(
            Otel(ad = "Belek Palm Resort", bolge = "Belek", latitude = 36.8605, longitude = 31.0580, davetKodu = "BELEK2026", koltukSayisi = 5, katilimTarihi = Tarih.gunOnce(420), uyelikDurumu = UyelikDurumu.AKTIF),
            Otel(ad = "Side Mare Hotel", bolge = "Side", latitude = 36.7655, longitude = 31.3880, davetKodu = "SIDE2026X", koltukSayisi = 3, katilimTarihi = Tarih.gunOnce(400), uyelikDurumu = UyelikDurumu.AKTIF),
            Otel(ad = "Kemer Olympos Beach", bolge = "Kemer", latitude = 36.5990, longitude = 30.5570, davetKodu = "KEMER2026", koltukSayisi = 4, katilimTarihi = Tarih.gunOnce(380), uyelikDurumu = UyelikDurumu.AKTIF),
            Otel(ad = "Patara Dunes Lodge", bolge = "Patara", latitude = 36.2590, longitude = 29.3120, davetKodu = "PATARA026", koltukSayisi = 2, katilimTarihi = Tarih.gunOnce(200), uyelikDurumu = UyelikDurumu.AKTIF),
            Otel(ad = "Dalyan Lagoon Hotel", bolge = "Dalyan-İztuzu", latitude = 36.7880, longitude = 28.6240, davetKodu = "DALYAN026", koltukSayisi = 1, katilimTarihi = Tarih.gunOnce(21))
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
        val belekYonetici = kullanici("yonetici@belek.com", "Belek Yöneticisi", Rol.OTEL_YONETICISI, oteller[0])

        // --- İhlal bildirimleri: Belek zengin (yönetici demosu), diğer oteller az. Bir kısmı karara bağlı, bir kısmı bekliyor
        //     (bekleyenlerin bir bölümünün SLA süresi dolmuş olsun diye kimi bildirimler saatler önce açıldı). ---
        val ri = Random(7) // ayrı tohum: bu blok önceki demo verisini (yuva/kanıt) değiştirmesin
        val simdi = System.currentTimeMillis()
        val saatMs = 3_600_000L
        val geceSaatleri = listOf(0, 1, 2, 3, 4, 21, 22, 23, 1, 2, 22, 23, 3, 20, 5, 6, 14, 10)
        oteller.forEachIndexed { oi, otel ->
            val adet = if (oi == 0) 16 else 5
            // Eskiden yeniye üret ki "tekrar sıklığı" doğal şekilde birikebilsin.
            val saatOnce = (0 until adet).map { j ->
                val bekleyenMi = j >= adet - (if (oi == 0) 6 else 2)
                if (bekleyenMi) 2L + ri.nextInt(60) else 72L + ri.nextInt(24 * 18)
            }.sortedDescending()
            saatOnce.forEachIndexed { j, onceSaat ->
                val bekleyenMi = j >= adet - (if (oi == 0) 6 else 2)
                val kat = IhlalKategorisi.entries[ri.nextInt(IhlalKategorisi.entries.size)]
                val saat = geceSaatleri[ri.nextInt(geceSaatleri.size)]
                val olusturulma = simdi - onceSaat * saatMs
                val tekrar = db.ihlalBildirimiDao().tekrarSayisi(otel.id, kat, olusturulma - 14 * 24 * saatMs, olusturulma)
                val sonuc = RiskHesaplayici.hesapla(kat, saat, tekrar)
                var b = IhlalBildirimi(
                    bildirenId = gonulluler[ri.nextInt(gonulluler.size)], otelId = otel.id, kategori = kat,
                    olayTarihi = Tarih.gunOnce((onceSaat / 24).toInt()), olaySaati = saat, notlar = ihlalNotlari[kat],
                    riskSkoru = sonuc.skor, oncelik = sonuc.oncelik, olusturulma = olusturulma,
                    // Her 3 bildirimden 2'si fotoğraflı (rastgele sayı tüketmez, önceki veri değişmez)
                    fotografYolu = if (j % 3 != 2) demoFoto else null
                )
                if (!bekleyenMi) {
                    val karar = when (ri.nextInt(10)) { in 0..3 -> Karar.GECICI_KAPATMA; in 4..7 -> Karar.KALICI_ONLEM_BAKIM; else -> Karar.GEREKCELI_RED }
                    // Müdahale süresi SLA'nın %15–%170'i: bir kısmı süresinde, bir kısmı süre aşımıyla çözülür.
                    val sureMs = (sonuc.oncelik.slaSaat * saatMs * (0.15 + ri.nextDouble() * 1.55)).toLong()
                    b = b.copy(
                        durum = IhlalDurumu.KARARLANDI, karar = karar, kararVerenId = belekYonetici, kararZamani = olusturulma + sureMs,
                        kararGerekcesi = if (karar == Karar.GEREKCELI_RED) "Yerinde kontrol yapıldı, ihlal doğrulanamadı." else null
                    )
                }
                db.ihlalBildirimiDao().ekle(b)
            }
        }

        // Kayıtların giriş zamanı tarihine uygun olsun (varsayılan "şimdi" olursa hepsi aynı saniyede girilmiş görünür ve
        // "kısa sürede çoklu kayıt" kuralını yanlışlıkla tetikler). 02:00'den başlayıp 13'er dakika kayan sayaç; rastgelelik yok.
        var zamanSayaci = 0
        fun kayitZamani(gunOnce: Int): Long =
            Tarih.tarihToUtcMilis(Tarih.gunOnce(gunOnce)) + 2 * saatMs + (zamanSayaci++ % 97) * 13 * 60_000L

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
                    notlar = notlar[rnd.nextInt(notlar.size)], bolge = b.ad, olusturulma = kayitZamani(gunOnce)
                )
            )
            db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = userId, puan = 10, sebep = "YUVA_KAYDI_EKLENDI"))
        }
        gonulluler.forEachIndexed { i, id ->
            val adet = if (i == 0) 12 else 2 + rnd.nextInt(8)
            repeat(adet) { yuvaKaydiEkle(id, 1 + rnd.nextInt(60)) }
        }

        // --- Otel personeli kayıtları: Harita sekmesi yönetici/çalışan hesaplarında da dolu görünsün diye.
        //     Belek yöneticisine sahil şeridi boyunca 6, her çalışana kendi otelinin önünde 3 kayıt (ayrı tohum: önceki veri değişmez). ---
        val rp = Random(11)
        val personelNotlari = listOf("Sabah devriyesinde yuva izi bulundu, çevresi şeritle işaretlendi.", "Yuva çevresine koruma kafesi yerleştirildi.", "Gece turunda yavru çıkışı gözlendi.", "Işık ihlali tespit edildi, otel yönetimine bildirildi.")
        suspend fun personelKaydi(userId: Long, lat: Double, lon: Double, gunOnce: Int, bolge: String) {
            val durum = when (rp.nextInt(10)) { in 0..5 -> YuvaDurumu.AKTIF; in 6..8 -> YuvaDurumu.CIKIS_YAPTI; else -> YuvaDurumu.RISK_ALTINDA }
            db.yuvaKaydiDao().ekle(YuvaKaydi(userId = userId, latitude = lat, longitude = lon, tarih = Tarih.gunOnce(gunOnce), durum = durum,
                notlar = personelNotlari[rp.nextInt(personelNotlari.size)], bolge = bolge, olusturulma = kayitZamani(gunOnce)))
            db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = userId, puan = 10, sebep = "YUVA_KAYDI_EKLENDI"))
        }
        // Belek sahil şeridi (yaklaşık, doğu-batı uzanan kıyı): batıdan doğuya eşit aralıklı noktalar
        listOf(31.0300, 31.0420, 31.0540, 31.0660, 31.0780, 31.0900).forEachIndexed { i, lon ->
            personelKaydi(belekYonetici, 36.8555 + rp.nextDouble() * 0.0015, lon + rp.nextDouble() * 0.004, 2 + i * 4, "Belek")
        }
        calisanlar.forEach { (otel, calisanId) ->
            repeat(3) { j ->
                personelKaydi(calisanId, otel.latitude + (rp.nextDouble() - 0.5) * 0.006, otel.longitude + (rp.nextDouble() - 0.5) * 0.006, 3 + j * 6, otel.bolge)
            }
        }

        // --- Kapanış kanıtları: son 30 gün, otel başına farklı uyum seviyesi ---
        val uyumSeviyeleri = listOf(0.93, 0.80, 0.60, 0.45, 0.97)
        calisanlar.forEachIndexed { i, (otel, calisanId) ->
            for (gun in 0 until 30) {
                // Bugün (gun = 0) için kanıt ÜRETİLMEZ: sunumda çalışan bugünün kanıtını canlı yükleyebilsin.
                // Rastgele sayı yine tüketilir → geçmiş günlerin verisi değişmez.
                if (rnd.nextDouble() < uyumSeviyeleri[i] && gun > 0 && Tarih.gunOnce(gun) >= otel.katilimTarihi) {
                    db.kapanisKanitiDao().ekle(KapanisKaniti(otelId = otel.id, kullaniciId = calisanId, tarih = Tarih.gunOnce(gun)))
                    db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = calisanId, puan = 5, sebep = "KAPANIS_KANITI_YUKLENDI"))
                }
            }
        }

        // --- Eski kapanış kanıtları: 30-364 gün önce (90/365 günlük raporlar gerçekçi görünsün diye).
        //     Ayrı tohum (önceki veri değişmez); yalnızca katılım tarihinden sonrası; eski günlere puan yazılmaz. ---
        val rk = Random(13)
        calisanlar.forEachIndexed { i, (otel, calisanId) ->
            for (gun in 30 until 365) {
                val tarih = Tarih.gunOnce(gun)
                if (tarih < otel.katilimTarihi) continue
                if (rk.nextDouble() < uyumSeviyeleri[i]) {
                    db.kapanisKanitiDao().ekle(KapanisKaniti(otelId = otel.id, kullaniciId = calisanId, tarih = tarih))
                }
            }
        }

        // --- Üyelik: AKTİF otellerin satın alma geçmişi (1 deneme koltuğu + satın alınanlar). Dalyan hâlâ DENEME (1/1 dolu).
        //     Rastgelelik yok, önceki veriyi etkilemez. ---
        oteller.filter { it.uyelikDurumu == UyelikDurumu.AKTIF }.forEach { otel ->
            val adet = otel.koltukSayisi - UyelikKurallari.DENEME_KOLTUK_SAYISI
            val zaman = Tarih.tarihToUtcMilis(otel.katilimTarihi) + 3 * 86_400_000L
            db.koltukSatinAlmaDao().ekle(KoltukSatinAlma(otelId = otel.id, satinAlanId = if (otel.id == oteller[0].id) belekYonetici else null,
                koltukSayisi = adet, toplamTutarUsd = UyelikKurallari.toplamTutar(adet), durum = SatinAlmaDurumu.TAMAMLANDI,
                olusturulma = zaman, tamamlanma = zaman + 60_000))
        }

        // --- Aktif/pasif demosu (Belek): bir aktif gece vardiyası çalışanı ve geçmiş kayıtları duran PASİF bir eski çalışan ---
        kullanici("gece@belek.com", "Belek Gece Vardiyası", Rol.OTEL_CALISANI, oteller[0])
        val eski = kullanici("eski@belek.com", "Belek Eski Çalışan", Rol.OTEL_CALISANI, oteller[0])
        db.userDao().aktifDurumuAyarla(eski, false)
        listOf(Triple(36.8570, 31.0490, 75), Triple(36.8552, 31.0615, 68)).forEach { (lat, lon, gun) ->
            db.yuvaKaydiDao().ekle(YuvaKaydi(userId = eski, latitude = lat, longitude = lon, tarih = Tarih.gunOnce(gun),
                durum = YuvaDurumu.CIKIS_YAPTI, notlar = "Pasif yapılmadan önce girilen kayıt (silinmez).", bolge = "Belek", olusturulma = kayitZamani(gun)))
            db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = eski, puan = 10, sebep = "YUVA_KAYDI_EKLENDI"))
        }

        // --- Şüpheli kayıt demosu (rastgelelik yok): Yönetim/Kararlar ekranında rozetler görünsün diye ---
        // (1) Belek çalışanı, otelinden ~31 km uzakta (Side) bir yuva kaydı girmiş → "Konum otelden uzak"
        val belekCalisan = calisanlar[0].second
        db.yuvaKaydiDao().ekle(YuvaKaydi(userId = belekCalisan, latitude = 36.7690, longitude = 31.3870, tarih = Tarih.gunOnce(1),
            durum = YuvaDurumu.AKTIF, notlar = "İzin günü Side'de görülen yuva işaretlendi.", bolge = "Side", olusturulma = kayitZamani(1)))
        db.kullaniciPuaniDao().ekle(KullaniciPuani(kullaniciId = belekCalisan, puan = 10, sebep = "YUVA_KAYDI_EKLENDI"))
        // (2) Aynı gönüllü 4 dakika arayla Belek'e iki fotoğrafsız bildirim göndermiş → "Kısa sürede çoklu kayıt" (+ Yüksek/Kritik ise "Fotoğraf kanıtı yok")
        val ardArda = gonulluler[1]
        listOf(IhlalKategorisi.YUVA_YAKINI_RAHATSIZLIK to 50L, IhlalKategorisi.GECE_ISIK_IHLALI to 46L).forEach { (kat, dkOnce) ->
            val zaman = simdi - dkOnce * 60_000L
            val tekrar = db.ihlalBildirimiDao().tekrarSayisi(oteller[0].id, kat, zaman - 14 * 24 * saatMs, zaman)
            val sonuc = RiskHesaplayici.hesapla(kat, 23, tekrar)
            db.ihlalBildirimiDao().ekle(IhlalBildirimi(bildirenId = ardArda, otelId = oteller[0].id, kategori = kat,
                olayTarihi = Tarih.gunOnce(1), olaySaati = 23, notlar = ihlalNotlari[kat], riskSkoru = sonuc.skor,
                oncelik = sonuc.oncelik, olusturulma = zaman))
        }
    }
}
