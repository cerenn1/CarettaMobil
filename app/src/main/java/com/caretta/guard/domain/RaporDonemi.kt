package com.caretta.guard.domain

import com.caretta.guard.domain.UyumHesaplayici.GunDurumu
import com.caretta.guard.util.Tarih

/**
 * Uyum raporunun dönem doğrulaması ve "Eksik Günler" bölümü — web'deki UyumRaporuService.donemCozumle
 * ve UyumRaporuPdfOlusturucu.eksikGunlerMetni ile aynı kurallar. Saf fonksiyonlar, birim testli.
 */
object RaporDonemi {
    const val MAKS_GUN = 365

    /** Özel tarih aralığı için hata metni; geçerliyse null. */
    fun dogrula(baslangic: String, bitis: String, bugun: String): String? = when {
        bitis < baslangic -> "Bitiş tarihi başlangıç tarihinden önce olamaz."
        bitis > bugun -> "Bitiş tarihi gelecekte olamaz."
        Tarih.gunFarki(baslangic, bitis) + 1 > MAKS_GUN -> "Rapor aralığı en fazla $MAKS_GUN gün olabilir."
        else -> null
    }

    /** Dönemin tüm günleri (eskiden yeniye, dahil). */
    fun gunler(baslangic: String, bitis: String): List<String> =
        (0..Tarih.gunFarki(baslangic, bitis)).map { Tarih.gunOnce(-it, baslangic) }

    /**
     * Kanıtı eksik günleri ardışık aralıklara gruplar (katılım öncesi günler eksik sayılmaz).
     * Örnek: 22, 23, 25, 26 Temmuz → [(22–23), (25–26)]
     */
    fun eksikAraliklar(gunler: List<Pair<String, GunDurumu>>): List<Pair<String, String>> {
        val eksik = gunler.filter { it.second == GunDurumu.EKSIK }.map { it.first }.distinct().sorted()
        if (eksik.isEmpty()) return emptyList()
        val sonuc = mutableListOf<Pair<String, String>>()
        var bas = eksik.first(); var onceki = bas
        for (t in eksik.drop(1)) {
            if (Tarih.gunFarki(onceki, t) != 1) { sonuc += bas to onceki; bas = t }
            onceki = t
        }
        sonuc += bas to onceki
        return sonuc
    }

    /** Web'deki metinle aynı: "3 gün eksik: 22.07.2026, 25.07.2026 – 26.07.2026" / "… arası kesintisiz". */
    fun eksikGunMetni(araliklar: List<Pair<String, String>>): String {
        if (araliklar.isEmpty()) return "Dönemde eksik gün bulunmamaktadır."
        val toplam = araliklar.sumOf { Tarih.gunFarki(it.first, it.second) + 1 }
        val bas = "$toplam gün eksik: "
        if (araliklar.size == 1) {
            val a = araliklar[0]
            return if (a.first == a.second) bas + aralikMetni(a) else bas + aralikMetni(a) + " arası kesintisiz"
        }
        return bas + araliklar.joinToString(", ") { aralikMetni(it) }
    }

    private fun aralikMetni(a: Pair<String, String>) =
        if (a.first == a.second) Tarih.goster(a.first) else "${Tarih.goster(a.first)} – ${Tarih.goster(a.second)}"

    /** Web'deki "Yasal Bağlam" metni; doğrulanmamış ceza tutarı / yaptırım rakamı bilerek yazılmaz. */
    const val YASAL_BAGLAM =
        "Caretta caretta (deniz kaplumbağası) yuvalama sezonu Mayıs-Eylül ayları arasındadır. Bu dönemde yuvalama " +
            "sahillerinde gece 20:00 ile sabah 08:00 arası sahile giriş kısıtlaması uygulandığı, bu sahillerin 2872 sayılı " +
            "Çevre Kanunu kapsamında koruma bölgesi olarak sınıflandırıldığı kamuya açık kaynaklarda belirtilmektedir. Bu " +
            "bölümdeki bilgiler kamuya açık kaynaklardan derlenmiş olup resmi mevzuat metniyle doğrulanmamıştır ve hukuki " +
            "görüş niteliği taşımaz. Bu raporda herhangi bir ceza tutarı veya kesin yaptırım bilgisi yer almamaktadır; " +
            "ilgili yükümlülüklerin güncel ve kesin içeriği için resmi mevzuat metni esas alınmalıdır."
}
