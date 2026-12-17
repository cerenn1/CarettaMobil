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
