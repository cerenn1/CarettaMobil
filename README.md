# 🐢 CarettaGuard

**Kaplumbağa yuvalama sahillerinde kıyı turizmi uyum platformu — Android uygulaması**

Antalya ve çevresindeki *Caretta caretta* yuvalama sahillerinde faaliyet gösteren otellerin yasal koruma yükümlülüklerine (gece 20:00–08:00 sahil giriş yasağı, ışıklandırma kısıtlaması) uyumunu izler. Sahadaki yuva/gözlem kayıtlarını dijitalleştirir ve denetim/sertifikasyon (Travelife, Green Key) için kanıt üretir.

Uygulama **tamamen cihaz üzerinde çalışır**: sunucu yok, internet gerekmez (yalnızca harita karoları internetten gelir). Veriler Room veritabanında tutulur. İlk açılışta demo veri yüklenir.

> Sürüm **1.0.0** · minSdk 24 (Android 7.0) · targetSdk 37 · Test cihazı: Pixel 8 / API 34

---

## Ekran görüntüleri

| Giriş (açık) | Ana Panel | Bölgesel karşılaştırma | Etkimiz / Kapsam |
|:---:|:---:|:---:|:---:|
| <img src="docs/ekranlar/01_giris_acik.jpg" width="200"> | <img src="docs/ekranlar/02_panel_acik.jpg" width="200"> | <img src="docs/ekranlar/03_karsilastirma_acik.jpg" width="200"> | <img src="docs/ekranlar/04_etkimiz_acik.jpg" width="200"> |

| Giriş (koyu, gece sahnesi) | Kanıt yükleme onayı | Kararlar (koyu) | Yönetim (koyu) |
|:---:|:---:|:---:|:---:|
| <img src="docs/ekranlar/05_giris_gece.jpg" width="200"> | <img src="docs/ekranlar/06_kanit_onay_koyu.jpg" width="200"> | <img src="docs/ekranlar/07_kararlar_koyu.jpg" width="200"> | <img src="docs/ekranlar/08_yonetim_koyu.jpg" width="200"> |

| Boş durum | İngilizce arayüz |
|:---:|:---:|
| <img src="docs/ekranlar/09_bos_durum_koyu.jpg" width="200"> | <img src="docs/ekranlar/10_giris_ingilizce.jpg" width="200"> |

---

## Özellikler

**Üç rol, rol bazlı alt menü**
- **Gözlemci:** yuva/gözlem kaydı (konum, tarih, durum, not, fotoğraf), puan ve rozet, liderlik tablosu, katkı sertifikası (PDF), ihlal bildirimi.
- **Otel çalışanı:** günlük kapanış kanıtı fotoğrafı (kamera/galeri, EXIF temizliği), son 30 günlük uyum oranı, PDF uyum raporu (son 30/90/365 gün veya özel tarih aralığı; "Eksik Günler" ve "Yasal Bağlam" bölümleriyle).
- **Otel yöneticisi:** çalışanları aktif/pasif yapma, koltuk bazlı üyelik (demo satın alma), davet kodu, 7 km çevredeki kayıtlar, ihlal bildirimleri için **Karar Destek** ekranı (risk skoru, SLA süresi, kategori ve saat dağılımı).

**Karar destek ve güvenilirlik**
- Risk skoru (kategori + saat + tekrar) ve öncelik; müdahale süresi (SLA) takibi ve yerel bildirimler.
- Şüpheli kayıt rozetleri: otelden uzak konum, kısa sürede çoklu kayıt, fotoğraf kanıtı yok.
- Ana Panel'de risk uyarı kartı, yuvalama sezonu / gece yasağı geri sayımı, bölgesel uyum karşılaştırması, durum dağılımı grafikleri.

**Harita**
- OpenStreetMap (OSMDroid, API anahtarı gerektirmez); haritadan veya GPS ile konum seçme (haritadan seçime +5 puan).

**Arayüz**
- Material 3, **açık / koyu / sistem** teması (üst çubuktaki 🌓 düğmesi); koyu temada gece haritası ve ay ışıklı kumsal çizimi.
- **TR / EN** dil düğmesi (aşağıdaki nota bakın).
- Boş durum ekranları, sayarak dolan göstergeler, sırayla beliren kartlar, başarılı işlemde titreşimli ✓ onayı. Cihazda animasyonlar kapalıysa animasyonlar atlanır.

**Gizlilik**
- Bölgesel istatistiklerde k-anonimlik (en az 3 otel); karşılaştırmada diğer otellerin adı gösterilmez.
- Fotoğraflar uygulamanın özel klasöründe tutulur, EXIF (konum/cihaz) bilgisi silinir, dosya adı yeniden üretilir.

### Dil notu (TR / EN)

Çeviri **kısmidir** ve bilinçli olarak böyle bırakıldı. İngilizce olanlar: giriş ekranı, alt menü, kart başlıkları, düğmeler, hata ve bilgi mesajları. **Uzun açıklama metinleri ve PDF raporları Türkçedir**, çünkü raporlar Türkiye'deki yasal mevzuata atıf yapıyor. Uygulama ilk açılışta Türkçe gelir. İngilizce, üst çubuktaki **TR/EN** düğmesiyle veya Android 13+ cihazlarda *Ayarlar → Uygulamalar → CarettaGuard → Dil* menüsünden seçilir.

---

## APK'yı telefona kurma

1. `CarettaGuard-1.0.0.apk` dosyasını telefona aktarın (USB, Google Drive, e-posta vb.).
2. Dosyaya dokunun. Telefon izin isterse **"Bu kaynaktan yüklemeye izin ver"** seçeneğini açın.
3. **Yükle**'ye dokunun. Uygulama "CarettaGuard" adıyla, kaplumbağa simgesiyle görünür.
4. İlk açılışta bildirim izni istenir (ihlal süresi ve kanıt hatırlatmaları için). Kamera ve konum izni ilgili özellik ilk kullanıldığında istenir.

> APK, yerel debug anahtarıyla imzalanmış bir **release** derlemesidir. Doğrudan kurulum için yeterlidir. Play Store'da yayınlamak için ayrı bir yayın anahtarı gerekir.

### Demo hesaplar (şifre hepsinde `demo123`)

Giriş ekranında hesap türünü seçip **"Demo hesabını doldur"** düğmesine basmak yeterlidir.

| Rol | E-posta |
|---|---|
| Gözlemci | `demo@caretta.com` (ayrıca `gonullu1..7@caretta.com`) |
| Otel çalışanı | `calisan@belek.com` (ayrıca `calisan@side.com`, `@kemer`, `@patara`, `@dalyan`) |
| Otel yöneticisi | `yonetici@belek.com` |
| Pasif çalışan (giriş yapamaz) | `eski@belek.com` |

---

## Kaynaktan derleme

Gereksinim: Android Studio (JDK 17+), Android SDK 37.

```bash
# Debug derleme ve birim testleri
./gradlew :app:assembleDebug :app:testDebugUnitTest

# Telefona kurulacak release APK
./gradlew :app:assembleRelease
# çıktı: app/build/outputs/apk/release/app-release.apk
```

Android Studio'da: **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.

---

## Mimari

- **Dil / arayüz:** Kotlin, XML layout + ViewBinding, Material 3, Navigation + BottomNavigationView.
- **Desen:** MVVM + Repository. Ekranlar ViewModel/LiveData üzerinden `CarettaRepository`'ye bağlanır, veri erişimi Room DAO'larındadır.
- **Veri:** Room (KSP). Demo veri, tarihler bugüne göre hesaplanarak ilk açılışta yüklenir.
- **İş kuralları:** `domain/` altında Android'den bağımsız, saf Kotlin nesneleri: uyum oranı, risk skoru, SLA, sıralama, sezon takvimi, bölgesel karşılaştırma, rapor dönemi, üyelik kuralları, şüpheli kayıt kuralları vb.
- **Testler:** `app/src/test` altında 15 test sınıfı, 64 birim testi (`./gradlew :app:testDebugUnitTest`).

```
app/src/main/java/com/caretta/guard/
  data/        Room varlıkları, DAO'lar, CarettaRepository, demo veri
  domain/      Saf iş kuralları (birim testli)
  ui/          auth, panel, yuva, harita, kapanis, ihlal, yonetici, rapor, ortak
  bildirim/    Yerel bildirimler ve hatırlatma alarmları
  util/        Tarih, fotoğraf (EXIF temizliği), konum ve PDF yardımcıları
```

---

*Yalnızca cihaz üzerinde çalışan bir ders projesidir. Harita verisi © OpenStreetMap katkıda bulunanlar.*
