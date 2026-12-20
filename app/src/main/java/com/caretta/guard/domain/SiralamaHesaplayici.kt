package com.caretta.guard.domain

/**
 * Liderlik tablosu sıralaması (web'deki /api/puan-siralamasi karşılığı; tüm roller tek sıralamada).
 * Eşit puanlar aynı sırayı paylaşır, sonraki sıra atlanır ("1, 2, 2, 4" — standart yarışma sıralaması).
 */
object SiralamaHesaplayici {
    data class Satir(val sira: Int, val kullaniciId: Long, val puan: Int)
    data class Sonuc(val ilkler: List<Satir>, val kendi: Satir?, val toplamKatilimci: Int)

    /** [puanlar]: (kullanıcı, toplam puan) çiftleri, herhangi bir sırada. Puanı 0 veya altı olanlar listelenmez. */
    fun sirala(puanlar: List<Pair<Long, Int>>, kendiId: Long, ilkN: Int = 10): Sonuc {
        val sirali = puanlar.filter { it.second > 0 }.sortedWith(compareByDescending<Pair<Long, Int>> { it.second }.thenBy { it.first })
        val satirlar = ArrayList<Satir>(sirali.size)
        sirali.forEachIndexed { i, (id, puan) ->
            val sira = if (i > 0 && sirali[i - 1].second == puan) satirlar[i - 1].sira else i + 1
            satirlar.add(Satir(sira, id, puan))
        }
        return Sonuc(satirlar.take(ilkN), satirlar.firstOrNull { it.kullaniciId == kendiId }, satirlar.size)
    }
}
