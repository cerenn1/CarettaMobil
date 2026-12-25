# PROJE_DURUMU — CarettaGuard Mobil (Kotlin / Android)

> Bu dosya projenin **hafızasıdır**. Her faz/commit sonunda güncellenir. Sunum hazırlığında ve projeye ara verip
> döndüğümüzde ilk buradan başlanır.
> **Son güncelleme:** 25 Aralık 2026 · **Teslim:** en geç 25 Aralık 2026 (Cuma) 23:59 · APK telefona kurulacak (+10)

## 1. Proje özeti

Eski Java/Spring Boot web projesinin (`CarettaProje`, klasör: `frontend/` + `src/`) **sunucusuz, tamamen yerel çalışan**
Android uygulamasına dönüşümü. Ders: Mobil Programlama (YBS 4. sınıf). Sunum gününde backend/Docker/PostgreSQL
gerekmesin diye tüm veri Room (SQLite) içinde, ilk açılışta gerçekçi demo veriyle dolar.

- **Repo:** https://github.com/cerenn1/CarettaMobil (dal: `main`)
- **Yerel klasör:** `C:\Users\Lenovo\AndroidStudioProjects\CarettaMobil`
- **Paket / applicationId:** `com.caretta.guard`
- **Marka:** CarettaGuard (web ile aynı)

## 2. Hedef test cihazı

| | |
|---|---|
| **Emülatör** | **Pixel 8, API 34 (Android 14), x86_64 sistem imajı** |
| Neden | Hocanın kullandığı cihazla aynı; küçük/hafif olduğu için Pixel 9/Pro'ya göre daha az kasar; API 34 olgun ve kararlı |
| Önerilen AVD ayarı | RAM 2 GB, Graphics: Hardware, Hyper-V/WHPX açık |
| Uygulama sınırları | minSdk 24 · compileSdk/targetSdk 37 |

## 3. Mimari kararlar

- **Dil/UI:** %100 Kotlin, XML + ViewBinding (Compose değil — en hızlı ve hatasız derlenen yapı).
- **Mimari:** MVVM + Repository. `data/` (model, db, repository, seed) · `ui/` (auth, main, panel, yuva, kapanis, yonetici) · `util/`.
- **Veri:** Room (SQLite), 5 tablo: `oteller`, `users`, `yuva_kayitlari`, `kapanis_kanitlari`, `kullanici_puanlari`. Tarihler `yyyy-MM-dd` String.
- **Seed:** `SeedData` ilk açılışta (veritabanı boşsa) 5 Antalya oteli, 12 kullanıcı, ~50 yuva kaydı, otelin platforma katıldığı günden itibaren 365 güne yayılmış kapanış kanıtı yükler (son 30 gün puanlı, öncesi ayrı `Random(13)` ile). `Random(42)` → her kurulumda aynı veri.
- **Gezinme:** tek `MainActivity` + Navigation Component + BottomNavigationView; sekmeler **hesap türüne göre** gösterilir.
- **Oturum:** SharedPreferences'ta kullanıcı id'si (JWT/sunucu yok). Şifre: tuzlu SHA-256.
- **Tasarım:** web `style.css` paletinin birebir aktarımı (`colors.xml`), Inter fontu, `hero-kumsal.svg` → vector drawable.
- **Derleme notu:** AGP 9.3.3 + KSP eski sürüm çakışması için `gradle.properties` içinde `android.disallowKotlinSourceSets=false`.
- **Güvenlik (web'deki CLAUDE.md riskleri mobilde):** fotoğraflar dosya adı UUID ile yeniden üretilir, yalnızca JPEG/PNG, en çok 10 MB,
  yüklemede yeniden kodlanarak **EXIF (GPS/cihaz) temizlenir** ve gerçek içerik doğrulanır.

### Demo hesaplar (şifre hepsinde `demo123`)
| Tür | E-posta | Davet kodu (kayıtta) |
|---|---|---|
| Vatandaş / Gözlemci | `demo@caretta.com` | — |
| Otel Çalışanı | `calisan@belek.com` (Belek Palm Resort) | `BELEK2026` |
| Otel Yöneticisi | `yonetici@belek.com` | `BELEK2026` |
| Diğer davet kodları | | `SIDE2026X`, `KEMER2026`, `PATARA026`, `DALYAN026` |

## 4. Commit stratejisi

- Küçük, atomik, anlamlı commit'ler. Aynı günde birden fazla commit serbest. Ders kuralı: **en az 3 farklı günde en az 3 commit**.
- Biçim: `tip(scope): açıklama` (Conventional Commits, Türkçe).
- **Commit mesajlarına `Co-Authored-By: Claude` satırı EKLENMEZ** (sadece kullanıcının adı görünür).
- Commit tarihleri gerçek zamanlıdır, sahte tarih verilmez.

## 5. Özellik kontrol listesi

### 5.1 Tamamlananlar
- [x] Proje kurulumu, Gradle bağımlılıkları (Room, KSP, Navigation, Material 3)
- [x] Room veri katmanı (5 entity + DAO) ve demo veri (seed)
- [x] Giriş/Kayıt: sekmeli kart, **3 hesap türüne özel giriş arayüzü**, form doğrulama, davet kodu kontrolü
- [x] Web tasarımının birebir aktarımı: palet, Inter fontu, hero illüstrasyonu, gradyanlı kartlar, pill butonlar, alt sekme çubuğu
- [x] Role göre 3 panel (Gözlemci / Otel Çalışanı / Otel Yöneticisi) ve rol bazlı alt sekmeler
- [x] Ana Sayfa kartları: Hesabım, Puan ve Rozet (detay penceresi), Uyum Durumu, Yuva Kayıtları
- [x] Kayıtlarım listesi (durum şeritli kartlar, mevsim rozeti, boş durum)
- [x] Otel Paneli: halka uyum göstergesi, bugünün durumu
- [x] Yönetim paneli: üyelik/koltuk/davet kodu, çalışanlar, 7 km bölgesel yuva kayıtları
- [x] Uyum oranı hesabı ((kanıt günü / 30) × 100) ve web ile aynı renk eşikleri (≥90 / ≥70)

### 5.2 FAZ 2 — devam eden
- [x] Yuva kartı sol şeridindeki birleşme çizgisi düzeltmesi
- [x] Yuva ekleme/düzenleme formu (Bottom Sheet: hızlı bölge konumu, tarih seçici, durum, not) + puan (+10). Haritadan konum seçimi OSMDroid ile gelecek
- [x] Kaydırarak silme (Swipe-to-delete, kırmızı arka plan) + Snackbar "Geri Al" (silinince -10, geri alınca +10 puan)
- [x] Kapanış kanıtı fotoğrafı: kamera/galeri, doğrulama, EXIF temizliği, bugün için tek kanıt, +5 puan
- [x] Kayıtlarım: anlık arama, durum filtresi, sıralama

### 5.2b FAZ 2.5 — Karar Destek ve Aksiyon Sistemi (hoca geri bildirimi, 18 Aralık 2026)
Hoca: uygulama yalnızca bir bildirim/form uygulaması kalmamalı, **Karar Destek ve Aksiyon Sistemi** olmalı. Mevcut plan bozulmadan, Faz 2'nin hemen ardından eklendi.

**Alan modeli:** `IhlalBildirimi` (kategori, olay zamanı/saati, otel, not, risk skoru, öncelik, durum, karar, gerekçe, karar zamanı).
Kategoriler: Gece ışık ihlali · Yasak saatte sahil girişi · Sahilde ekipman/şezlong · Yuva yakını rahatsızlık · Çöp/atık.

- [x] **Risk skoru (0–100)** — saf, test edilebilir fonksiyon. Üç bileşen: *kategori ağırlığı* (en çok 40), *saat aralığı* (20:00–08:00 yasak aralığında; gece 00–05 en yüksek, en çok 30), *tekrar sıklığı* (aynı otel + aynı kategori, son 14 günde; en çok 30). Öncelik: 0–29 Düşük · 30–54 Orta · 55–79 Yüksek · 80+ Kritik. 10 birim testi geçiyor.
- [x] **İhlal Bildir formu** (gözlemci; yeni "İhlal Bildir" sekmesi, kendi bildirimleri altta listelenir): kategori, olay tarihi/saati, otel, not; gönderirken skor ve öncelik önizlemesi
- [x] **Yönetici karar ekranı:** bildirimler önceliğe göre sıralı; her kartta öncelik rozeti ve **SLA geri sayımı**
- [x] **Müdahale süresi (SLA):** Kritik 4 sa · Yüksek 12 sa · Orta 24 sa · Düşük 72 sa; süre aşımı uyarısı (kırmızı "SÜRE AŞILDI" rozeti, panelde sayaç); kartlarda geri sayım dakikada bir tazelenir
- [x] **Karar seçenekleri:** Geçici Kapatma · Kalıcı Önlem / Bakım Talebi · Gerekçeli Red (gerekçe zorunlu, en az 10 karakter). Karar zamanı kaydedilir → gerçekleşen müdahale süresi hesaplanır
- [x] **Karar destek özeti (yönetici):** kategori dağılımı, sık ihlal saatleri (saat dilimi çubukları), ortalama müdahale süresi, SLA'ya uyum oranı, bekleyen/aşılan sayısı
- [x] **Bölgesel kayıtlarda "kim kaydetti"** (Yönetim → Bölgedeki Yuva Kayıtları): kendi ekibinin kaydında "Ekibiniz · e-posta", başka otelin personelinde "Başka bir otelin personeli", gönüllüde "Sahil Gönüllüsü". Gizlilik: yalnızca yöneticinin kendi ekibinin e-postası görünür, ekip dışı kişiler anonim (web tüm kayıtlarda sabit "Sahil Gönüllüsü" yazıyordu). `KaydedenEtiketi` + 3 test
- [x] **Şüpheli / doğrulanmamış kayıt rozetleri** (`SupheliKayitKurallari` + 4 test; otomatik uyarıdır, kaydı reddetmez):
  - "⚠️ Konum otelden uzak" — otel personelinin girdiği yuva koordinatı kendi otelinin 7 km çevresi dışında (Yönetim ekranında ekibin 7 km dışı kayıtları da doğrulama için listelenir). İhlal bildiriminde koordinat olmadığı için bu kural yalnızca yuva kayıtlarına uygulanır
  - "⚠️ Kısa sürede çoklu kayıt" — aynı kişi 10 dakika içinde birden fazla yuva kaydı/ihlal bildirimi girdi (iki tablo birlikte sayılır)
  - "⚠️ Fotoğraf kanıtı yok" — Yüksek/Kritik öncelikli ihlal bildiriminde fotoğraf yok
  - Kararlar ekranında üstte "Karar bekleyen N bildirimde şüphe rozeti var" özeti; Yönetim ekranında rozetli kayıtlar listenin başında
- [x] **İhlal bildirimine kanıt fotoğrafı** (DB v8, `IhlalBildirimi.fotografYolu`): formda kamera / galeri, EXIF temizliği + içerik doğrulama (yuva fotoğrafıyla aynı `FotografYardimcisi`), kartlarda küçük resim. Demo veride bildirimlerin ~2/3'ü fotoğraflı; Belek'te gönüllü1'in 4 dk arayla girdiği 2 fotoğrafsız bildirim rozetleri tetikler (Belek toplam 18 bildirim). Kamerayla anlık çekim emülatörde test edildi
- Not: alt menü artık role göre ayrı menü dosyalarından kurulur (`menu_kullanici/calisan/yonetici`; Material en fazla 5 öğe kabul eder). Yöneticide: Ana Sayfa · Kayıtlarım · Harita · Kararlar · Yönetim.
- Not: veritabanı sürümü 1→2'ye çıkıyor (yeni tablo); geliştirme aşamasında şema değişince yerel veri sıfırlanıp demo veri yeniden yüklenir.

### 5.3 Web'den aktarılacak kalan modüller
- [x] **Harita (OSMDroid):** "Harita" sekmesi, tüm kayıtlar duruma göre renkli işaretçi + balon olarak (tamamlandı)
- [x] Haritadan konum seçme (+5 bonus puan) — yuva formunda "Haritadan Seç" ile tam ekran OSMDroid seçici
- [x] **GPS ile mevcut konum** — yuva formunda "🎯 Konumum (GPS)" (LocationManager, ek kütüphane yok): çalışma anında izin, doğruluk bilgisi ("±8 m, iyi doğruluk"), izin reddi / konum kapalı / 15 sn zaman aşımı mesajları, "bir daha sorma" durumunda Ayarlar kısayolu. Harita seçicide "Konumum" butonu + mavi "Buradasın" noktası (seçim yine dokunuşla → +5 bonus kötüye kullanılamaz)
- [x] Yuva kaydına opsiyonel fotoğraf — kamera/galeri, EXIF temizliği, kartta küçük resim (DB v4)
- [x] **PDF uyum raporu** (otel çalışanı/yöneticisi; 30/90/365 gün dönem seçimi, ay ay kanıt takvimi, çalışan katkısı, ihlal/karar özeti) — Android `PdfDocument` + `PdfRenderer` önizleme
- [x] **Katkı sertifikası PDF** (puan detay penceresinden; rozet madalyası, puan/kayıt kutuları, sertifika no)
- [x] Puan detayı + **liderlik tablosu** (ilk 10 + kendi sıran) — alt sayfa: rozet ilerlemesi, rozet basamakları, son puan hareketleri, maskelenmiş e-postalı sıralama, sertifika butonu
- [x] **Uyum oranı katılım tarihinden itibaren:** `Otel.katilimTarihi` (DB v6); oran = kanıtlı gün / max(dönem başı, katılım)…bugün arası gün. Raporda katılım öncesi günler gri
- [x] **"Etkimiz / Kapsam Alanımız"** — giriş ekranındaki "🌍 Etkimiz / Kapsam Alanımız" butonu (web'deki gibi girişsiz). Üç ayrı kutu, birbirine karıştırılmaz: 21 resmi korumalı yuvalama kumsalı (il il), 2026 Mavi Bayrak sayıları (ayrı sertifika notuyla), platformun kendi verisi (toplam yuva kaydı, en az bir kanıt yüklemiş otel sayısı, kayıtların bölge dağılımı çubuklarla). Bölge ataması cihaz içinde Haversine ile en yakın resmi kumsala (25 km), harici servise koordinat gönderilmez; 3'ten az kayıtlı bölgeler "Diğer Bölge"de toplanır (k-anonimlik). `KapsamAlani` + 4 test
- [x] Koltuk satın alma (Stripe yerine yerel **demo** akışı) ve üyelik durumu — `KoltukSatinAlma` tablosu (DB v7), adet × 49 USD (örnek fiyat), işlem (transaction) içinde BEKLİYOR → TAMAMLANDI, koltuk artışı + üyelik AKTİF; Yönetim ekranında koltuk çubuğu ve satın alma geçmişi. Deneme oteli 1 koltukla başlar; koltuk doluysa çalışan kaydı reddedilir
- [x] Yönetici: çalışan aktif/pasif yapma — anahtar + onay penceresi; pasif çalışan giriş yapamaz (açık oturumu da kapatılır, hatırlatma alarmı kurulmaz), koltuk kullanmaz; geçmiş kayıt/kanıtları silinmez. Yeniden aktif yapmak boş koltuk ister. Yatay yetki: yönetici yalnızca kendi otelinin çalışanını değiştirebilir. (Web'den bilinçli fark: web tüm çalışanları koltuk sayıyordu, mobilde yalnızca aktifler sayılıyor)
- [x] Kayıt ekranında otel listesi + "yeni otel ekle" — yalnızca **Yönetici** kaydında görünür (web'de bu işlem giriş gerektiriyordu); bölge seçince koordinat dolar, benzersiz 8 haneli davet kodu üretilir ve forma otomatik yazılır
- [ ] **TR / EN dil seçeneği** (web'deki "ENGLISH" butonu)

### 5.4 Tema
- [x] **Hem açık hem koyu tema desteği**: `values-night` paleti (web renklerinin koyu türevi), beyaz zemin yerine anlamsal `yuzey` / `secili_zemin` / `buton_zemin` renkleri, gece için ay ışıklı kumsal illüstrasyonu, koyu açılış penceresi. Giriş ekranı ve üst çubukta 🌓/☀️/🌙 anahtarı (Sistem / Açık / Koyu; tercih saklanır, Android 12+ sisteme de bildirilir). `TemaYoneticisi` + 2 test. Pixel 8 emülatöründe her iki temada kontrol edildi

### 5.5 Ekstra özellikler (web'de olmayan, farklılaştırıcı)
- [x] **Bölgesel karşılaştırma** (Ana Panel, otel rolleri): "Bölgenizdeki (Antalya) otellerin ortalaması %X, siz %Y" + iki çubuk, fark (▲/▼ puan) ve sıra. Bölge = otel koordinatına en yakın resmi kumsalın ili. Gizlilik: en az 3 başka otel olmadan ortalama verilmez (bölgede yetmezse platform geneli, o da yetmezse bilgi notu), diğer otellerin adları gösterilmez; 7 günden az takip edilen yeni oteller ortalamaya girmez. `BolgeselKarsilastirma` + testler
- [x] **Risk uyarı kartı:** Ana Panel'de (otel rolleri) art arda ≥2 gün kanıtsızlık, son 30 günde %80 altı uyum (en az 7 takip günü), yöneticide SLA'sı aşılan / dolmak üzere olan ihlaller; turuncu (uyarı) / kırmızı (kritik) kart + ilgili sekmeye götüren buton
- [x] **Yerel bildirimler** (AlarmManager + BroadcastReceiver, ek kütüphane yok; Android 13+ bildirim izni bir kez sorulur):
  - SLA: Kritik/Yüksek ihlalin müdahale süresinin %75'i dolunca yöneticiye "… kaldı" uyarısı (aynı ihlal için bir kez) → dokununca Kararlar
  - Kanıt: her gün 19:30–19:50 arasında bugünün kanıtı yoksa hatırlatma (sezonda 20:00 yasağı vurgulu) → çalışan Otel Paneli, yönetici Yönetim
  - Sezon: 24 Nisan "sezon 7 gün sonra başlıyor", 1 Mayıs "sezon bugün başladı"
  - Cihaz yeniden başlayınca alarmlar yeniden kurulur; çıkışta günlük hatırlatma iptal edilir; alıcı tetiklenince durumu yeniden kontrol eder (kanıt yüklendiyse / karar verildiyse sessiz)
  - Not: kesin (exact) alarm Android 13+'ta ayrı izin istediği için 10–20 dk'lık pencereli alarm kullanıldı. Test için alıcı yalnızca **debug** derlemede dışa açık (`src/debug/AndroidManifest.xml`).
- [x] **Liderlik tablosu** (yukarıdaki puan modülüyle birlikte; yarışma sıralaması 1-2-2-4)
- [x] **Sezon takvimi / geri sayım** (Ana Panel, tüm roller): sezon dışında "N gün — sezonun başlamasına (1 Mayıs)", sezonda bitişe kalan gün + ilerleme çubuğu ve "🌙 Sahil yasağı şu an geçerli · bitişine X" / "☀️ Sahil açık · gece yasağına X"; ekran açıkken dakikada bir tazelenir. `SezonTakvimi` + testler
- [x] **Uyum raporu paylaşımı:** önizlemedeki "Paylaş" butonu, FileProvider üzerinden sistem paylaşım menüsü (PDF)
- [x] **Dashboard durum dağılımı grafikleri** (Ana Panel → Yuva Kayıtları kartı): kendi kayıtlarının Aktif / Çıkış Yaptı / Risk Altında yığılmış çubuğu + renkli lejant (sayı, %); otel rollerinde ayrıca otelin 7 km çevresindeki tüm kayıtların dağılımı. Ek kütüphane yok (`DagilimCubugu`), ekran okuyucu için açıklama metni var
- [x] **Uyum raporu ek bölümleri:** dönem menüsüne "📅 Özel tarih aralığı…" (MaterialDatePicker aralık seçici; gelecek günler seçilemez, en fazla 365 gün — web ile aynı doğrulama), PDF'e "Eksik Günler" (ardışık günler aralık olarak: "2 gün eksik: 02.12.2026, 05.12.2026" / "… arası kesintisiz") ve "Yasal Bağlam" (web metniyle aynı, doğrulanmamış ceza tutarı yazılmaz) bölümleri; uzun metinler satırlara bölünür. `RaporDonemi` + 5 test

### 5.6 Son faz (Faz 3 / teslim öncesi)
- [x] Marka: kaplumbağa uygulama simgesi (adaptif + Android 13 tek renk + API 24-25), Android 12+ açılış ekranında logo, sürüm 1.0.0 (giriş alt bilgisinde görünür)
- [x] TR/EN kısmi çeviri: giriş ekranı, alt menü, kart başlıkları, butonlar, hata/bildirim mesajları (`values-en`); uzun açıklamalar ve PDF Türkçe. TR/EN düğmesi (ilk açılış Türkçe), Android 13+ "Uygulama dili" ayarı. `DilYoneticisi` + 2 test
- [x] Boş durum ekranları (kaplumbağa çizimi + başlık + açıklama + eylem: "+ Yeni Kayıt", "Filtreyi temizle") — Kayıtlarım, Bildirimlerim, Kararlar, bölgesel kayıtlar
- [x] Mikro animasyonlar: panel kartları sırayla belirir, puan / uyum oranı / kayıt sayısı / kapanış göstergesi sayarak dolar (sistem animasyonları kapalıysa atlanır)
- [x] Başarı onayı: yeşil ✓ + titreşimli geri bildirim (kanıt yükleme, yeni yuva kaydı, ihlal bildirimi; izin gerektirmez)
- [x] Koyu temada gece haritası (karo renkleri ters çevrilir; Harita + konum seçme)
- [x] Edge-case ve hata kontrolleri, boş durumlar (koyu temada tüm ekranlar kontrol edildi: Yönetim, Kararlar, karar sayfası, tarih seçici, yuva formu)
- [x] Profesyonel `README.md` (10 ekran görüntüsü `docs/ekranlar/`, özellikler, APK kurulumu, demo hesaplar, TR/EN notu, mimari)
- [x] Release APK (`assembleRelease`, yerel debug anahtarıyla imzalı, 7,5 MB, versionName 1.0.0): emülatörde kaldırıp sıfırdan kuruldu, TR açılış, giriş, Kararlar, SLA bildirimi çalıştı. Kamerayla kanıt çekme/yükleme test edildi
- [ ] APK'yı gerçek telefona kurup gece haritasını (internetli) kontrol etmek

## 6. İleride yapılacaklar (mobil dışı notlar)

- [ ] **`CarettaProje` (backend) repo'su geçmişindeki `Co-Authored-By: Claude` satırlarını temizle** (`git filter-branch --msg-filter` + `git push --force-with-lease`).
  Kullanıcı kararıyla **şimdilik ertelendi**; odak sadece `CarettaMobil`. Yaparken: önce push edilmiş mi ve başka klon var mı kontrol et,
  filter-branch yerel `origin/*` kaydını da yeniden yazdığı için `--force-with-lease=<dal>:<eski-sha>` biçimini kullan. (Yaklaşık 20 commit etkileniyor.)
- [ ] **Sonraki sürüm / vizyon (25.12'de bilinçli olarak kapsam dışı bırakıldı — teslim stabilitesi için):**
  - Detaylı yönetici aksiyon ve görev modülü: yuvayı "koruma altında / askıya alındı" işaretleme, çalışana görev atama ve özel bildirim, "ışıklar kapatıldı" fotoğraflı tamamlama (2–3 saat + Room şema değişikliği).
  - Ana ekran simgesine basılı tutunca kısayollar ("Kanıt Yükle" / "Yuva Ekle").
  - Yuva kaydını paylaşma (koordinat / harita linki) — konum gizliliği vizyonuyla çeliştiği için alınmadı.
  - Çevrimdışı harita karoları ve kendi karo sunucusu; 20:00–08:00 ve otel konumu saat/mekân doğrulaması; bulut senkronizasyonlu zincir otel paneli; telefon sensörüyle ışık ölçümü; misafire açık şeffaflık sayfası + QR kod.
  - Riskli kayıt bildirimi şu an cihaz içi kuyrukla çalışıyor (sunucu yok); sunucu + push (FCM) eklenince yöneticinin kendi telefonuna anında gider.
- [ ] (İsteğe bağlı) Web projesindeki bilinen riskler `CLAUDE.md` içinde: rate limit, EXIF, magic-byte — mobil tarafta EXIF ve içerik doğrulama zaten uygulanıyor.

## 7. Commit günlüğü

| # | Commit | Açıklama |
|---|---|---|
| 1 | `feat(proje-kurulumu)` | Kotlin projesi, Gradle, Room veri katmanı, tema, demo veri (seed) |
| 2 | `feat(arayuz)` | Giriş/kayıt ekranları, alt menülü ana ekran iskeleti (MVVM + Navigation) |
| 3 | `feat(tasarim)` | Web görsel kimliğinin birebir aktarımı, 3 rol arayüzü, 3 panel, yönetici paneli |
| 4 | `docs(proje-durumu)` | Bu takip dosyası eklendi |
| 5 | `fix(tasarim)` | Yuva kartı: şerit kartın yuvarlak köşelerine kırpıldı (clipToOutline), birleşme çizgisi giderildi |
| 6 | `feat(yuva-takip)` | Yuva ekleme/düzenleme formu (Bottom Sheet), doğrulama, +10 puan, kart dokununca düzenle |
| 7 | `feat(yuva-takip)` | Kaydırarak silme + Snackbar "Geri Al" (puan iadesiyle) |
| 8 | `feat(kapanis-kaniti)` | Kamera/galeri ile kanıt fotoğrafı: magic-byte, 10 MB sınırı, UUID ad, EXIF temizliği, günde tek kanıt, +5 puan |
| 9 | `feat(yuva-takip)` | Kayıtlarım: anlık arama, durum çipleri, 3 sıralama modu, "x / y kayıt" sayacı (MediatorLiveData) |
| 10 | `chore(harita)` | OSMDroid 6.1.20 bağımlılığı, INTERNET izni, kullanıcı kimliği (user agent) ve önbellek ayarı |
| 11 | `feat(harita)` | Harita sekmesi: kayıtlar duruma göre renkli işaretçi, balon, kayıtlara otomatik yakınlaşma |
| 12 | `docs(proje-durumu)` | Faz 2.5: Karar Destek ve Aksiyon Sistemi planı (risk skoru, SLA, karar seçenekleri, analiz) |
| 13 | `feat(karar-destek)` | Risk skoru (kategori+saat+tekrar), öncelik, SLA hesaplayıcıları ve birim testleri |
| 14 | `feat(karar-destek)` | Veri katmanı: `ihlal_bildirimleri` tablosu (DB v2), DAO, bildirim/karar/analiz repository işlevleri, demo ihlal verisi (Belek 16, diğerleri 5) |
| 15 | `feat(karar-destek)` | Gözlemci "İhlal Bildir" ekranı: kategori/saat/tarih, canlı risk skoru önizlemesi, öncelik rozetli bildirim kartları |
| 16 | `feat(karar-destek)` | Yönetici "Kararlar" sekmesi: öncelik+SLA sıralı liste, süre aşımı uyarısı, karar penceresi (3 karar, gerekçeli red doğrulaması); alt menü role göre ayrıldı |
| 17 | `feat(karar-destek)` | Yönetici karar destek özeti: ortalama müdahale süresi, SLA uyumu, kategori/saat/karar çubukları, kural tabanlı öneri |
| 18 | `feat(harita)` | Otel personeli için demo yuva kayıtları (Belek sahil şeridi, her çalışana 3 kayıt) + Harita'da otel işaretçisi ve 7 km çevre kayıtları (DB v3) |
| 19 | `feat(yuva-takip)` | Haritadan konum seçme: tam ekran OSMDroid seçici, "Konumu Kullan", yeni kayıtta +5 bonus puan |
| 20 | `feat(yuva-takip)` | Yuva kaydına opsiyonel kanıt fotoğrafı: kamera/galeri, JPEG/PNG doğrulama, EXIF temizliği, formda önizleme, kayıt kartında küçük resim (DB v4) |
| 21 | `fix(yuva-takip)` | Kayıt silinince haritadan konum bonusu (+5) da geri alınıyor, geri alınca iade ediliyor (YuvaKaydi.haritadanSecildi, DB v5) |
| 22 | `feat(raporlama)` | PdfDocument ile uyum raporu üretimi: özet kutuları, ay ay kanıt takvimi, çalışan katkısı, ihlal/karar özeti, çok sayfa + alt bilgi |
| 23 | `feat(raporlama)` | Dönem seçimi (30/90/365 gün), tam ekran PDF önizleme (PdfRenderer) ve paylaşım; Otel Paneli + Yönetim ekranına buton |
| 24 | `feat(raporlama)` | Puan detay penceresinden tek sayfa katkı sertifikası PDF'i |
| 25 | `feat(raporlama)` | Uyum oranı otelin platforma katıldığı günden itibaren hesaplanıyor (`UyumHesaplayici` + testleri, DB v6); PDF'te "katılım öncesi" gri gün |
| 26 | `chore(seed)` | Demo kapanış kanıtları 365 güne yayıldı, otellere katılım tarihi (420/400/380/200/21 gün önce) eklendi |
| 27 | `feat(puansistemi)` | Liderlik sıralaması ve son puan hareketleri sorguları, `SiralamaHesaplayici` + testleri |
| 28 | `feat(puansistemi)` | Puan detayı alt sayfası ve liderlik tablosu (ilk 10 + kendi sıran, e-posta maskeleme) |
| 29 | `docs(proje-durumu)` | 365 günlük uyum oranı ve liderlik tablosu adımları işlendi |
| 30 | `feat(konum)` | `KonumAlici` (LocationManager, taze son konum → tek ölçüm), `KonumKalitesi` + testleri, konum izinleri |
| 31 | `feat(yuva-takip)` | Yuva formunda GPS ile mevcut konum: izin akışı, doğruluk bilgisi, hata mesajları |
| 32 | `feat(harita)` | Konum seçicide "Konumum" butonu ve "Buradasın" noktası; izin varsa harita mevcut konumda açılır |
| 33 | `docs(proje-durumu)` | GPS ile mevcut konum adımı işlendi |
| 34 | `feat(bildirim)` | SLA uyarı zamanı, 19:30 kanıt hatırlatması, sezon duyurusu ve risk uyarısı kuralları (`HatirlatmaPlani`, `RiskUyarisi` + testleri) |
| 35 | `feat(panel)` | Ana Panel'e risk uyarı kartı |
| 36 | `feat(bildirim)` | Yerel bildirim altyapısı: kanallar, AlarmManager zamanlayıcı, alıcı (açılışta yeniden kurma), bildirim izni, dokununca ilgili sekme |
| 37 | `docs(proje-durumu)` | Bildirimler ve risk uyarı kartı işlendi |
| 38 | `feat(uyelik)` | Veri katmanı: `User.aktif`, `Otel.uyelikDurumu`, `koltuk_satin_almalar` (DB v7), `UyelikKurallari` + testleri, pasif giriş engeli, koltuk sınırı, otel ekleme |
| 39 | `feat(uyelik)` | Yönetim ekranı: çalışan aktif/pasif anahtarı, koltuk çubuğu, demo koltuk satın alma penceresi ve satın alma geçmişi |
| 40 | `feat(auth)` | Kayıt ekranında yönetici için "yeni otel ekle" formu, davet kodu otomatik doldurma |
| 41 | `docs(proje-durumu)` | Adım 5 (yönetim ve üyelik) işlendi |
| 42 | `feat(yuva-takip)` | Bölgesel yuva kayıtlarında "kim kaydetti" etiketi (`KaydedenEtiketi` + testleri), ekip dışı kaydedenler anonim |
| 43 | `feat(karar-destek)` | Şüpheli kayıt kuralları: 7 km dışı konum, 10 dk'da çoklu kayıt, fotoğrafsız Yüksek/Kritik (`SupheliKayitKurallari` + testleri) |
| 44 | `feat(karar-destek)` | İhlal bildirimine fotoğraf alanı (DB v8), rozet hesaplama, demo veri (gerçekçi kayıt zamanları, tetikleyen kayıtlar) |
| 45 | `feat(karar-destek)` | Kararlar ve Yönetim ekranında şüphe rozetleri, özet satırı, bildirim fotoğrafı önizlemesi |
| 46 | `feat(karar-destek)` | İhlal Bildir formuna kamera / galeriden kanıt fotoğrafı |
| 47 | `docs(proje-durumu)` | "Kim kaydetti" ve şüpheli kayıt rozetleri işlendi |
| 48 | `feat(istatistik)` | Kapsam alanı hesabı: 21 resmi kumsal, Mavi Bayrak, 25 km bölge eşleşmesi, k-anonimlik (`KapsamAlani` + testleri) |
| 49 | `feat(istatistik)` | Giriş ekranından girişsiz açılan "Etkimiz / Kapsam Alanımız" penceresi |
| 50 | `feat(istatistik)` | Sezon geri sayımı ve bölgesel uyum karşılaştırması hesaplayıcıları (`SezonTakvimi`, `BolgeselKarsilastirma` + testleri) |
| 51 | `feat(panel)` | Ana Panel: sezon/gece yasağı geri sayımı, bölgesel karşılaştırma kartı, durum dağılımı grafikleri |
| 52 | `feat(raporlama)` | Rapor dönemi doğrulaması, eksik gün aralıkları, yasal bağlam metni (`RaporDonemi` + testleri) |
| 53 | `feat(raporlama)` | Uyum raporunda özel başlangıç–bitiş seçimi, "Eksik Günler" ve "Yasal Bağlam" bölümleri |
| 54 | `docs(proje-durumu)` | Adım 6 tamamlandı |
| 55 | `feat(tema)` | Koyu tema paleti ve anlamsal yüzey renkleri |
| 56 | `feat(tema)` | Giriş ve ana ekrana açık/koyu/sistem tema seçim anahtarı |
| 57 | `docs(proje-durumu)` | Koyu tema tamamlandı |
| 58 | `feat(marka)` | Kaplumbağa uygulama simgesi, açılış ekranı logosu, sürüm 1.0.0 |
| 59 | `feat(ceviri)` | TR/EN kısmi çeviri ve dil anahtarı |
| 60 | `docs(proje-durumu)` | Marka ve çeviri tamamlandı |
| 61 | `feat(ui)` | Kaplumbağa çizimli ortak boş durum ekranı ve eylem düğmeleri |
| 62 | `feat(ui)` | Sayarak dolan sayılar, sırayla beliren kartlar, titreşimli başarı onayı |
| 63 | `feat(harita)` | Koyu temada gece haritası |
| 64 | `docs(proje-durumu)` | Profesyonel dokunuşlar tamamlandı |
| 65 | `fix(tema)` | Yuva formundaki takvim simgesi koyu temada görünür |
| 66 | `chore(apk)` | Release APK imzalama (repoya anahtar girmez) |
| 67 | `docs(readme)` | README: ekran görüntüleri, kurulum, demo hesaplar |
| 68 | `docs(proje-durumu)` | Final: README + APK |
| 69 | `feat(ceviri)` | Kalan buton/diyalog/hata mesajları EN; 7 km listesi web gibi sınırsız |
| 70 | `fix(foto)` | Büyük fotoğraf önizlemesi küçültülerek yükleniyor, hata yakalama genişletildi |
| 71 | `fix(rapor)` | PDF eşikleri 90/70, rapor no, değerlendirme cümlesi, dürüstlük notu, Sayfa X / Y |
| 72 | `perf(tarih)` | Önbellekli tarih biçimleyicileri; 365 günlük raporda donma giderildi |
| 73 | `feat(konum)` | GPS konumunu haritada doğrulama, doğruluk halkası, mesafe bilgisi |
| 74 | `chore(manifest)` | Dikey yön kilidi |
| 75 | `docs(proje-durumu)` | Kararlılık ve çeviri turu işlendi |
| 76 | `feat(istatistik)` | Etkimiz: toplam katkıcı + ortalama uyum kartı (3'lük gizlilik eşiği), ekranın kalan metinleri EN |
| 77 | `feat(bildirim)` | Kapanış kanıtı hatırlatması 20:00, günde tek bildirim, kanıt yüklenince bildirim kalkar |
| 78 | `feat(bildirim)` | Riskli yuva kaydında otel yöneticisine bildirim, dokununca Yönetim'de kayıt özeti |
| 79 | `fix(konum)` | "Konumum" her basışta canlı ölçüm; hata/izin mesajları; mesafe dil biçimi |
| 80 | `docs(proje-durumu)` | Sunum öncesi özellik turu işlendi |
| 81 | `fix(konum)` | Canlı ölçümde 10 sn'den eski / önbellek konumları reddediliyor |
| 82 | `feat(yonetici)` | Karar ekranında kanıt fotoğrafı; kayıt/ihlal fotoğrafları dokununca tam ekran |
| 83 | `refactor(auth)` | Giriş ekranındaki "Demo hesabını doldur" butonu kaldırıldı |
| 84 | `docs(proje-durumu)` | Son sunum düzeltmeleri işlendi |
| 85 | `feat(giris)` | Giriş ekranında web'deki gibi caretta silüeti deseni; hero'daki kaplumbağa artık kartın altında kalmıyor |
| 86 | `feat(yonetici)` | Davet koduna dokununca panoya kopyalama (eski Java sürümündeki "Kopyala" butonunun karşılığı) |
| 87 | `docs(proje-durumu)` | Eksik özellik denetimi ve web farkları işlendi |
| 88 | `fix(ceviri)` | Giriş ekranı tanıtım paragrafı ve alt bilgi strings.xml'e taşındı, EN çevirisi eklendi |
| 89 | `feat(yuva-takip)` | Kayıt hiçbir otelin 7 km kapsamında değilse kayıt anında "yönetici panelinde görünmez" uyarısı (`yoneticiKapsami`, risk bildirimiyle aynı kapsam) |
| 90 | `fix(kapanis)` | Demo veri bugünün kapanış kanıtını üretmiyor (Belek %90, 27/30); çalışan sunumda canlı yükleyince 28/30 |
| 91 | `fix(kapanis)` | Bugün kanıt yüklüyken kapalı Çek/Galeriden/Yükle butonları soluk görünüyor |
| 92 | `feat(yonetici)` | Yönetim'de yuva kartına dokun → ihlal türü seç → kaydın tarihi/notu/fotoğrafıyla Kararlar'a ihlal bildirimi (aynı kayıt karar beklerken ikinci kez gönderilmez) |

## 8. Nerede kaldık?

**Şu an (20 Aralık 2026, akşam):** Faz 2 ✔ · Harita ✔ · Faz 2.5 Karar Destek ✔ · Haritadan konum seçme ✔ · Yuva fotoğrafı ✔ · PDF uyum raporu + katkı sertifikası ✔ ·
Eksik analizi sonrası onaylanan 7 adımın **ilk 4'ü ✔**: (1) 365 günlük demo kanıt + katılım tarihinden uyum oranı, (2) puan detayı + liderlik tablosu, (3) GPS ile mevcut konum, (4) SLA/sezon/kanıt bildirimleri + risk uyarı kartı.
**2. oturum (20 Aralık 2026):** (5) Yönetim ve üyelik ✔ — çalışan aktif/pasif, demo koltuk satın alma + üyelik durumu, kayıtta "yeni otel ekle" (emülatörde test edildi: pasif giriş engeli, koltuk 5→7, Dalyan'da koltuk dolu hatası, yeni otel + davet koduyla yönetici kaydı).
Demo hesaplar: `gece@belek.com` (aktif), `eski@belek.com` (pasif, giriş yapamaz) — şifre `demo123`.
(6) başladı: "kim kaydetti" ✔ · şüpheli kayıt rozetleri ✔ · ihlal bildirimine kanıt fotoğrafı ✔ (emülatörde test: Kararlar'da "4 bildirimde şüphe rozeti", Yönetim'de Side'deki kayıt "Konum otelden uzak" ile en üstte, gözlemci kamerayla çekip bildirdi → kartta küçük resim).
(6) tamamlandı ✔ — Etkimiz / Kapsam Alanımız (giriş ekranı), Ana Panel'de sezon geri sayımı + bölgesel karşılaştırma + durum dağılımı grafikleri, uyum raporunda özel tarih aralığı + Eksik Günler + Yasal Bağlam (emülatörde test: 132 gün sezona, Belek %93,3 vs Antalya ort. %56,7 · 4 otel içinde 1., 01–20.12.2026 raporu %90 · "2 gün eksik: 02.12.2026, 05.12.2026").
**24 Aralık 2026:** (7) koyu tema ✔ — açık/koyu/sistem anahtarı, Pixel 8 emülatöründe giriş, Ana Panel, Otel Paneli, Etkimiz sayfası koyu temada kontrol edildi; açık temada gerileme yok.
**25 Aralık 2026:** marka (simge, açılış logosu, 1.0.0) ✔ · TR/EN kısmi çeviri + dil anahtarı ✔ (emülatörde: ilk açılış TR, EN'e geçişte giriş/menü/hata mesajları İngilizce, "Version 1.0.0").
Profesyonel dokunuşlar ✔ (emülatörde: "zzzz" aramasında boş durum + Filtreyi temizle → 12 kayıt; calisan@belek.com kamerayla kanıt çekip yükledi → yeşil ✓, gösterge %76→%80 saydı). Gece haritası filtresi uygulanıyor; emülatörde internet olmadığı için karolar telefonda kontrol edilecek.
Koyu tema kontrolü ✔ · README ✔ · Release APK ✔ (`CarettaGuard-1.0.0.apk`, Masaüstü'ne kopyalandı).
**25 Aralık 2026 (öğleden sonra):** Kararlılık turu ✔ — 50 MP fotoğrafla kanıt yükleme çökmeden çalıştı, PDF web ile eşitlendi (90/70, rapor no, dürüstlük notu), EN modunda kalan butonlar çevrildi, GPS konumu haritada mavi nokta + doğruluk halkasıyla doğrulanıyor, dikey yön kilidi eklendi, 365 günlük raporda ANR giderildi. 67 birim testi geçti; APK yeniden üretildi.
**25 Aralık 2026 (akşam):** Sunum öncesi özellik turu ✔ — Etkimiz'de toplam katkıcı (15) + ortalama uyum (%72,7, 5 aktif otel; 3'ten azsa gizli), 20:00 kanıt hatırlatması (emülatörde saat 19:57'ye alınıp test edildi: Patara'da bildirim düştü, Belek'te kanıt olduğu için düşmedi, kanıt yüklenince bildirim kalktı), riskli kayıt → yönetici bildirimi (calisan@belek.com riskli kayıt girdi → yonetici@belek.com girişinde bildirim → dokununca Yönetim'de kayıt özeti), GPS: Bucak/Belek sanal konumlarıyla mavi nokta, ±m halkası, mesafe (485 m / 78,4 km) ve konum değişince "Konumum"un yeni yere gitmesi doğrulandı. 77 birim testi geçti; APK yeniden üretildi.

**25 Aralık 2026 (gece, teslim öncesi):** "Konumum" artık yalnızca son 10 sn içinde ölçülmüş konumu kabul ediyor (önceki testte emülatörün sanal konumu Bucak'ta bırakılmıştı; Antalya merkezine alınınca form 36.89690 / 30.71330 aldı, Belek'e geçince mesafe 30,9 km oldu). Yönetici karar ekranında kanıt fotoğrafını görüyor (yoksa "kanıt fotoğrafı yok" yazıyor), kartlardaki fotoğraflar dokununca tam ekran açılıyor. Giriş ekranındaki "Demo hesabını doldur" butonu kaldırıldı. Kendiliğinden gelen "Kritik/Yüksek ihlal: X dk kaldı" bildirimi hata değil: demo verideki karar bekleyen ihlallerin SLA uyarısı (sürenin %75'i dolunca). 77 birim testi geçti; APK yenilendi.

**25 Aralık 2026 (son tur):** Eski Java sürümü (CarettaApp) ve web ile ekran ekran karşılaştırma yapıldı. Kazara eksik kalan tek madde davet kodu kopyalamaydı, eklendi. Bilinçli farklar: Google ile giriş, admin demo araçları (koltuk sayısı / kanıt doldurma / premium işaretleme — mobilde demo veri bunların yerini tutuyor), gerçek Stripe ödemesi, sunucu ve cihazlar arası anlık bildirim. Giriş ekranına web'deki hero-kumsal.svg'den alınan caretta silüeti deseni eklendi (vektör, ek kütüphane yok, koyu temada tema rengiyle). 77 birim testi geçti; APK yenilendi.
**Sıradaki:** APK'yı gerçek telefona kurup son kontrol (gece haritası internet gerektirir).
Kapsam dışı (kullanıcı kararı): Google ile giriş, admin demo araçları / fon istatistikleri.
Rapor oranı düzeltildi: demo kanıtlar 365 güne yayıldı ve oran otelin katılım tarihinden itibaren hesaplanıyor (Belek 365 gün: %93,7 · 342/365).
Karar destek tarafında ileride: ihlal bildirimlerini haritada göstermek. (SLA yerel bildirimi ✔ · bildirim fotoğrafı ✔)
