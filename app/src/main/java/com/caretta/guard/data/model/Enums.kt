package com.caretta.guard.data.model

/** Web projedeki auth.entity.Rol karşılığı. */
enum class Rol(val etiket: String) {
    KULLANICI("Vatandaş / Gözlemci"),
    OTEL_CALISANI("Otel Çalışanı"),
    OTEL_YONETICISI("Otel Yöneticisi");

    val otelRolumu: Boolean get() = this != KULLANICI
}

/** Web projedeki yuvatakip.entity.YuvaDurumu karşılığı. */
enum class YuvaDurumu(val etiket: String) {
    AKTIF("Aktif"),
    CIKIS_YAPTI("Çıkış Yaptı"),
    RISK_ALTINDA("Risk Altında")
}

/** Web projedeki puansistemi.entity.Rozet karşılığı (eşikler birebir aynı). */
enum class Rozet(val etiket: String, val esikYuvaKaydi: Int) {
    BRONZ("Bronz", 5),
    GUMUS("Gümüş", 20),
    ALTIN("Altın", 50);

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
enum class IhlalKategorisi(val etiket: String, val agirlik: Int) {
    YUVA_YAKINI_RAHATSIZLIK("Yuva yakını rahatsızlık", 40),
    GECE_ISIK_IHLALI("Gece ışık ihlali", 35),
    YASAK_SAAT_SAHIL_GIRISI("Yasak saatte sahil girişi", 30),
    EKIPMAN_SEZLONG("Sahilde ekipman / şezlong", 20),
    COP_ATIK("Çöp / atık", 15)
}

/** Risk skorundan türetilen öncelik; `slaSaat` o önceliğin müdahale süresidir. */
enum class Oncelik(val etiket: String, val slaSaat: Int) {
    DUSUK("Düşük", 72),
    ORTA("Orta", 24),
    YUKSEK("Yüksek", 12),
    KRITIK("Kritik", 4)
}

enum class IhlalDurumu(val etiket: String) { BEKLIYOR("Bekliyor"), KARARLANDI("Karara bağlandı") }

/** Yöneticinin bir ihlal için verebileceği kararlar. */
enum class Karar(val etiket: String, val gerekceZorunlu: Boolean) {
    GECICI_KAPATMA("Geçici Kapatma", false),
    KALICI_ONLEM_BAKIM("Kalıcı Önlem / Bakım Talebi", false),
    GEREKCELI_RED("Gerekçeli Red", true)
}

/** Web projedeki uyelik.entity.UyelikDurumu karşılığı: hiç koltuk satın alınmadıysa DENEME, satın alma tamamlanınca AKTIF. */
enum class UyelikDurumu(val etiket: String) {
    DENEME("Deneme"),
    AKTIF("Aktif (Premium)"),
    PASIF("Pasif")   // web'de de yalnızca tanımlı; abonelik iptali için ileride kullanılacak
}

/** Koltuk satın alma kaydının durumu (web: SatinAlmaDurumu). Demo akışta ödeme anında TAMAMLANDI olur. */
enum class SatinAlmaDurumu { BEKLIYOR, TAMAMLANDI }
