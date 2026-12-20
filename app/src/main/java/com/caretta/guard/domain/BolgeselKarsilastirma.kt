package com.caretta.guard.domain

/**
 * "Bölgenizdeki otellerin ortalaması %X, siz %Y'desiniz" — otelin son 30 günlük uyum oranını
 * aynı ildeki diğer otellerle karşılaştırır.
 *
 * Gizlilik (k-anonimlik, web'deki istatistik eşiğiyle aynı = 3): ortalamaya en az 3 BAŞKA otel girmeden
 * gösterilmez; aksi halde tek bir rakibin oranı ortalamadan geri hesaplanabilirdi. Bölgede yeterli otel
 * yoksa platform geneline düşülür, o da yetmezse karşılaştırma hiç gösterilmez. Diğer otellerin adı asla verilmez.
 */
object BolgeselKarsilastirma {
    const val ESIK = 3
    /** Platforma yeni katılmış (7 günden az takip günü olan) oteller ortalamayı haksız yere düşürmesin diye dışarıda kalır. */
    const val MIN_TAKIP_GUN = 7

    fun karsilastirilabilir(takipGun: Int) = takipGun >= MIN_TAKIP_GUN

    enum class Kapsam { BOLGE, PLATFORM }

    data class Sonuc(
        val kapsam: Kapsam,
        val ortalama: Double,      // karşılaştırılan diğer otellerin ortalaması (siz hariç)
        val fark: Double,          // siz - ortalama (yüzde puanı)
        val sira: Int,             // siz dahil sıralama (1 = en yüksek; eşitlikte aynı sıra)
        val toplamOtel: Int        // siz dahil
    )

    fun hesapla(benim: Double, bolgedekiDigerler: List<Double>, tumDigerler: List<Double>): Sonuc? {
        val (kapsam, grup) = when {
            bolgedekiDigerler.size >= ESIK -> Kapsam.BOLGE to bolgedekiDigerler
            tumDigerler.size >= ESIK -> Kapsam.PLATFORM to tumDigerler
            else -> return null
        }
        val ort = grup.average()
        val sira = 1 + grup.count { it > benim }
        return Sonuc(kapsam, ort, benim - ort, sira, grup.size + 1)
    }
}
