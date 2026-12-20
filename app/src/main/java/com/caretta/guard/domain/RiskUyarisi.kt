package com.caretta.guard.domain

import com.caretta.guard.util.Tarih

/**
 * Ana Panel'deki "risk uyarı kartı" kuralları (saf Kotlin, birim testli).
 * Otelin denetimde zor durumda kalacağı durumları önceden gösterir: art arda kanıtsız günler, düşük uyum oranı,
 * süresi aşılan / dolmak üzere olan ihlal bildirimleri (yalnızca yönetici).
 */
object RiskUyarisi {
    enum class Seviye { UYARI, KRITIK }
    enum class Tur { KANIT, UYUM, SLA }
    data class Madde(val seviye: Seviye, val tur: Tur, val metin: String)
    data class Sonuc(val seviye: Seviye, val baslik: String, val maddeler: List<Madde>)

    const val HEDEF_UYUM = 80.0
    private const val EN_FAZLA_GERI_GUN = 60

    /**
     * Bugünden (bugunuSay=false ise dünden) geriye doğru art arda kaç gün kanıt yok?
     * Otelin platforma katılmadan önceki günler sayılmaz.
     */
    fun ardisikEksikGun(kanitliTarihler: Set<String>, bugun: String, katilimTarihi: String, bugunuSay: Boolean): Int {
        var gun = if (bugunuSay) 0 else 1
        var sayac = 0
        while (sayac < EN_FAZLA_GERI_GUN) {
            val t = Tarih.gunOnce(gun, bugun)
            if (t < katilimTarihi || t in kanitliTarihler) break
            sayac++; gun++
        }
        return sayac
    }

    fun hesapla(ardisikEksik: Int, uyumOrani: Double?, takipGun: Int, slaAsilan: Int, slaYaklasan: Int): Sonuc? {
        val m = mutableListOf<Madde>()
        when {
            ardisikEksik >= 3 -> m += Madde(Seviye.KRITIK, Tur.KANIT, "Son $ardisikEksik gündür kapanış kanıtı yok — denetimde art arda eksik gün olarak görünür.")
            ardisikEksik == 2 -> m += Madde(Seviye.UYARI, Tur.KANIT, "Son 2 gündür kapanış kanıtı yüklenmedi.")
        }
        // Yeni katılan otelde birkaç günlük oran yanıltıcı olur → en az 7 takip günü olsun
        if (uyumOrani != null && takipGun >= 7 && uyumOrani < HEDEF_UYUM)
            m += Madde(if (uyumOrani < 60) Seviye.KRITIK else Seviye.UYARI, Tur.UYUM,
                "Son 30 günde uyum %${"%.1f".format(java.util.Locale.forLanguageTag("tr"), uyumOrani)} — hedef %${HEDEF_UYUM.toInt()}'in altında.")
        if (slaAsilan > 0) m += Madde(Seviye.KRITIK, Tur.SLA, "$slaAsilan ihlal bildiriminin müdahale süresi aşıldı.")
        if (slaYaklasan > 0) m += Madde(Seviye.UYARI, Tur.SLA, "$slaYaklasan acil ihlalin müdahale süresi dolmak üzere.")
        if (m.isEmpty()) return null
        val seviye = if (m.any { it.seviye == Seviye.KRITIK }) Seviye.KRITIK else Seviye.UYARI
        val baslik = if (seviye == Seviye.KRITIK) "Yüksek risk: hemen ilgilen" else "Dikkat: uyum riski"
        return Sonuc(seviye, baslik, m.sortedBy { if (it.seviye == Seviye.KRITIK) 0 else 1 })
    }
}
