package com.caretta.guard.data.model

/** Web projedeki auth.entity.Rol karşılığı. */
enum class Rol(private val tr: String, private val en: String) {
    KULLANICI("Vatandaş / Gözlemci", "Citizen / Observer"),
    OTEL_CALISANI("Otel Çalışanı", "Hotel Staff"),
    OTEL_YONETICISI("Otel Yöneticisi", "Hotel Manager");
    val etiket: String get() = com.caretta.guard.ui.ortak.DilYoneticisi.sec(tr, en)

    val otelRolumu: Boolean get() = this != KULLANICI
}

/** Web projedeki yuvatakip.entity.YuvaDurumu karşılığı. */
enum class YuvaDurumu(private val tr: String, private val en: String) {
    AKTIF("Aktif", "Active"),
    CIKIS_YAPTI("Çıkış Yaptı", "Hatched"),
    RISK_ALTINDA("Risk Altında", "At Risk");
    val etiket: String get() = com.caretta.guard.ui.ortak.DilYoneticisi.sec(tr, en)
}

/** Web projedeki puansistemi.entity.Rozet karşılığı (eşikler birebir aynı). */
enum class Rozet(private val tr: String, private val en: String, val esikYuvaKaydi: Int) {
    BRONZ("Bronz", "Bronze", 5),
    GUMUS("Gümüş", "Silver", 20),
    ALTIN("Altın", "Gold", 50);
    val etiket: String get() = com.caretta.guard.ui.ortak.DilYoneticisi.sec(tr, en)

    fun sonraki(): Rozet? = when (this) {
        BRONZ -> GUMUS
        GUMUS -> ALTIN
        ALTIN -> null
    }

    companion object {
        fun hesapla(yuvaKayitSayisi: Int): Rozet? = when {
            yuvaKayitSayisi >= ALTIN.esikYuvaKaydi -> ALTIN
            yuvaKayitSayisi >= GUMUS.esikYuvaKaydi -> GUMUS
            yuvaKayitSayisi >= BRONZ.esikYuvaKaydi -> BRONZ
            else -> null
        }
    }
}

/** İhlal bildirimi kategorileri; `agirlik` risk skorundaki kategori puanıdır (en çok 40). */
enum class IhlalKategorisi(private val tr: String, private val en: String, val agirlik: Int) {
    YUVA_YAKINI_RAHATSIZLIK("Yuva yakını rahatsızlık", "Disturbance near nest", 40),
    GECE_ISIK_IHLALI("Gece ışık ihlali", "Night light violation", 35),
    YASAK_SAAT_SAHIL_GIRISI("Yasak saatte sahil girişi", "Beach entry at banned hours", 30),
    EKIPMAN_SEZLONG("Sahilde ekipman / şezlong", "Equipment / sunbeds on beach", 20),
    COP_ATIK("Çöp / atık", "Litter / waste", 15),
    DIGER("Diğer", "Other", 10);
    val etiket: String get() = com.caretta.guard.ui.ortak.DilYoneticisi.sec(tr, en)
}

/** Risk skorundan türetilen öncelik; `slaSaat` o önceliğin müdahale süresidir. */
enum class Oncelik(private val tr: String, private val en: String, val slaSaat: Int) {
    DUSUK("Düşük", "Low", 72),
    ORTA("Orta", "Medium", 24),
    YUKSEK("Yüksek", "High", 12),
    KRITIK("Kritik", "Critical", 4);
    val etiket: String get() = com.caretta.guard.ui.ortak.DilYoneticisi.sec(tr, en)
}

enum class IhlalDurumu(private val tr: String, private val en: String) { BEKLIYOR("Bekliyor", "Pending"), KARARLANDI("Karara bağlandı", "Decided");
    val etiket: String get() = com.caretta.guard.ui.ortak.DilYoneticisi.sec(tr, en)
}

/** Yöneticinin bir ihlal için verebileceği kararlar. */
enum class Karar(private val tr: String, private val en: String, val gerekceZorunlu: Boolean) {
    GECICI_KAPATMA("Geçici Kapatma", "Temporary Closure", false),
    KALICI_ONLEM_BAKIM("Kalıcı Önlem / Bakım Talebi", "Permanent Measure / Maintenance Request", false),
    GEREKCELI_RED("Gerekçeli Red", "Reasoned Rejection", true);
    val etiket: String get() = com.caretta.guard.ui.ortak.DilYoneticisi.sec(tr, en)
}

/** Web projedeki uyelik.entity.UyelikDurumu karşılığı: hiç koltuk satın alınmadıysa DENEME, satın alma tamamlanınca AKTIF. */
enum class UyelikDurumu(private val tr: String, private val en: String) {
    DENEME("Deneme", "Trial"),
    AKTIF("Aktif (Premium)", "Active (Premium)"),
    PASIF("Pasif", "Inactive");   // web'de de yalnızca tanımlı; abonelik iptali için ileride kullanılacak
    val etiket: String get() = com.caretta.guard.ui.ortak.DilYoneticisi.sec(tr, en)
}

/** Koltuk satın alma kaydının durumu (web: SatinAlmaDurumu). Demo akışta ödeme anında TAMAMLANDI olur. */
enum class SatinAlmaDurumu { BEKLIYOR, TAMAMLANDI }
