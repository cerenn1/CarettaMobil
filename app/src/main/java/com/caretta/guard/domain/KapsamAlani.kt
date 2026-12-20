package com.caretta.guard.domain

import com.caretta.guard.util.haversineKm

/**
 * "Etkimiz / Kapsam Alanımız" — web'deki `KapsamAlaniService`in yerel karşılığı.
 * Üç AYRI veri kümesi bilerek birbirine karıştırılmaz:
 *  1) resmi korumalı yuvalama kumsalları (sabit liste),
 *  2) il bazında Mavi Bayrak sayıları (farklı bir sertifika, sabit veri),
 *  3) platformun kendi verisi (Room'daki gerçek kayıtlardan anlık hesap).
 * Kayıtlar bölgeye harici bir servise koordinat gönderilmeden, yalnızca cihazda Haversine ile atanır.
 */
object KapsamAlani {

    data class ResmiKumsal(val ad: String, val il: String, val lat: Double, val lon: Double)
    data class BolgeSayisi(val bolge: String, val il: String?, val sayi: Int)

    /** Web ile aynı: bir bölgede bu sayının altında kayıt varsa ayrı gösterilmez (k-anonimlik). */
    const val K_ANONIMLIK_ESIGI = 3
    /** En yakın resmi kumsala "ait" sayılmak için en fazla mesafe. */
    const val ESLESME_ESIGI_KM = 25.0
    const val DIGER_BOLGE = "Diğer Bölge"

    const val RESMI_VERI_KAYNAGI =
        "Haber kaynaklarından derlenmiş resmi koruma statüsü bilgisidir; resmi ürünleştirmede Çevre, Şehircilik ve " +
            "İklim Değişikliği Bakanlığı'nın güncel yönetmelik metniyle doğrulanmalıdır. Kumsal konumları yaklaşık referans koordinatlardır."

    const val MAVI_BAYRAK_YILI = 2026
    const val MAVI_BAYRAK_KAYNAGI =
        "FEE (Foundation for Environmental Education) 2026 verisi — haber kaynaklarından derlenmiştir; resmi teyit için " +
            "FEE / Türkiye Çevre Eğitim Vakfı (TÜRÇEV) güncel yayınına bakılmalıdır."
    val MAVI_BAYRAK = linkedMapOf("Antalya" to 234, "Muğla" to 114, "Mersin" to 12)

    /** Web'deki `ResmiKumsal.TUMU` ile birebir aynı 21 kumsal (koordinatlar yaklaşık, GPS ölçümü değil). */
    val RESMI_KUMSALLAR = listOf(
        ResmiKumsal("Ekincik", "Muğla", 36.75, 28.55),
        ResmiKumsal("Dalyan", "Muğla", 36.83, 28.63),
        ResmiKumsal("Dalaman", "Muğla", 36.77, 28.80),
        ResmiKumsal("Fethiye", "Muğla", 36.62, 29.12),
        ResmiKumsal("Patara", "Antalya", 36.27, 29.32),
        ResmiKumsal("Kale (Demre)", "Antalya", 36.24, 29.98),
        ResmiKumsal("Kumluca", "Antalya", 36.37, 30.29),
        ResmiKumsal("Olimpos-Çıralı", "Antalya", 36.39, 30.47),
        ResmiKumsal("Tekirova", "Antalya", 36.53, 30.53),
        ResmiKumsal("Belek", "Antalya", 36.86, 31.05),
        ResmiKumsal("Kızılot", "Antalya", 36.75, 31.45),
        ResmiKumsal("Demirtaş", "Antalya", 36.57, 31.95),
        ResmiKumsal("Gazipaşa", "Antalya", 36.27, 32.31),
        ResmiKumsal("Anamur", "Mersin", 36.08, 32.84),
        ResmiKumsal("Göksu Deltası", "Mersin", 36.25, 33.95),
        ResmiKumsal("Alata", "Mersin", 36.55, 34.30),
        ResmiKumsal("Davultepe", "Mersin", 36.75, 34.55),
        ResmiKumsal("Kazanlı", "Mersin", 36.82, 34.63),
        ResmiKumsal("Akyatan", "Adana", 36.63, 35.28),
        ResmiKumsal("Yumurtalık", "Adana", 36.77, 35.79),
        ResmiKumsal("Samandağ", "Hatay", 36.08, 35.98)
    )

    /** İl → kumsal adları; il sırası kaynak listedeki gibi (Muğla, Antalya, Mersin, Adana, Hatay). */
    fun ilBazinda(): Map<String, List<String>> = RESMI_KUMSALLAR.groupBy({ it.il }, { it.ad })

    /** Koordinata en yakın resmi kumsal (25 km içinde); yoksa null. */
    fun enYakinKumsal(lat: Double, lon: Double): ResmiKumsal? =
        RESMI_KUMSALLAR.minByOrNull { haversineKm(lat, lon, it.lat, it.lon) }
            ?.takeIf { haversineKm(lat, lon, it.lat, it.lon) <= ESLESME_ESIGI_KM }

    /**
     * Kayıt konumlarını en yakın resmi kumsala atar, k-anonimlik eşiğini uygular
     * (3'ten az kayıtlı bölgeler "Diğer Bölge"ye taşınır), sayıya göre azalan sıralar.
     */
    fun bolgeDagilimi(konumlar: List<Pair<Double, Double>>): List<BolgeSayisi> {
        val sayac = LinkedHashMap<String, Int>()
        val il = HashMap<String, String?>()
        for ((lat, lon) in konumlar) {
            val k = enYakinKumsal(lat, lon)
            val ad = k?.ad ?: DIGER_BOLGE
            il.putIfAbsent(ad, k?.il)
            sayac[ad] = (sayac[ad] ?: 0) + 1
        }
        var diger = sayac.remove(DIGER_BOLGE) ?: 0
        val sonuc = mutableListOf<BolgeSayisi>()
        sayac.forEach { (ad, n) -> if (n < K_ANONIMLIK_ESIGI) diger += n else sonuc += BolgeSayisi(ad, il[ad], n) }
        sonuc.sortByDescending { it.sayi }
        if (diger > 0) sonuc += BolgeSayisi(DIGER_BOLGE, null, diger)
        return sonuc
    }
}
