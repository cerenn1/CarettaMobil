package com.caretta.guard.domain

import com.caretta.guard.data.model.Oncelik
import java.util.Calendar
import java.util.TimeZone

/**
 * Yerel bildirimlerin NE ZAMAN gönderileceğine karar veren saf kurallar (Android'e bağımlı değil → birim testi var).
 *  - SLA uyarısı: Kritik/Yüksek bir ihlal bekliyorsa, müdahale süresinin %75'i dolduğunda yöneticiye haber ver.
 *  - Kanıt hatırlatması: her gün 20:00'de (sahil giriş yasağının başladığı an) bugünün kanıtı yoksa hatırlat; günde en fazla bir kez.
 *  - Sezon duyurusu: 1 Mayıs'tan 7 gün önce ve 1 Mayıs'ta yuvalama sezonu hatırlatması.
 */
object HatirlatmaPlani {
    const val KANIT_SAATI = 20
    const val KANIT_DAKIKASI = 0
    const val SLA_UYARI_ORANI = 0.75
    private const val SAAT_MS = 3_600_000L

    /** Uyarı yalnızca acil önceliklerde; Orta/Düşük için bildirim gürültü olur. */
    val UYARILI_ONCELIKLER = setOf(Oncelik.KRITIK, Oncelik.YUKSEK)

    fun slaUyariZamani(olusturulma: Long, oncelik: Oncelik): Long? =
        if (oncelik in UYARILI_ONCELIKLER) olusturulma + (oncelik.slaSaat * SAAT_MS * SLA_UYARI_ORANI).toLong() else null

    /**
     * Uyarının planlanacağı an: %75 noktası henüz gelmediyse o an; geçtiyse ama süre dolmadıysa HEMEN (simdi);
     * süre zaten dolduysa null (artık "yaklaşıyor" uyarısı anlamsız, panelde "süre aşıldı" olarak görünür).
     */
    fun slaUyariPlani(olusturulma: Long, oncelik: Oncelik, simdi: Long): Long? {
        val uyari = slaUyariZamani(olusturulma, oncelik) ?: return null
        if (simdi >= SlaHesaplayici.bitis(olusturulma, oncelik)) return null
        return maxOf(uyari, simdi)
    }

    /** simdi'den SONRAKİ ilk 20:00 (bugün geçtiyse yarın). */
    fun sonrakiKanitKontrolu(simdi: Long, tz: TimeZone = TimeZone.getDefault()): Long {
        val c = Calendar.getInstance(tz).apply {
            timeInMillis = simdi
            set(Calendar.HOUR_OF_DAY, KANIT_SAATI); set(Calendar.MINUTE, KANIT_DAKIKASI)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        if (c.timeInMillis <= simdi) c.add(Calendar.DAY_OF_MONTH, 1)
        return c.timeInMillis
    }

    enum class SezonDuyurusu(val baslik: String, val metin: String) {
        YAKLASIYOR("Yuvalama sezonu 7 gün sonra başlıyor",
            "1 Mayıs'tan itibaren 20:00–08:00 arası sahil giriş yasağı ve ışık kısıtlaması geçerli. Ekibini ve misafirlerini bilgilendir."),
        BASLADI("Yuvalama sezonu bugün başladı",
            "30 Eylül'e kadar her akşam kapanış kanıtını yüklemeyi unutma; 20:00'de eksikse hatırlatacağız.")
    }

    /** tarih: yyyy-MM-dd */
    fun sezonDuyurusu(tarih: String): SezonDuyurusu? = when (tarih.substring(5)) {
        "04-24" -> SezonDuyurusu.YAKLASIYOR
        "05-01" -> SezonDuyurusu.BASLADI
        else -> null
    }

    /** 20:00 hatırlatmasının metni: sezonda yasak vurgulanır, sezon dışında uyum oranı. */
    /** Aynı gün ikinci kez gönderilmesin: en son gönderilen gün bugünse false. */
    fun kanitBildirimiGonderilsinMi(sonGonderilenGun: String?, bugun: String, bugunKanitVar: Boolean): Boolean =
        !bugunKanitVar && sonGonderilenGun != bugun

    fun kanitHatirlatmasi(sezonda: Boolean, yoneticiMi: Boolean): Pair<String, String> {
        val baslik = if (yoneticiMi) "Otelinden bugün kapanış kanıtı yüklenmedi" else "Bugünün kapanış kanıtı eksik"
        val metin = if (sezonda) "Sahil giriş yasağı başladı (20:00–08:00). Kapanış fotoğrafı yüklenmezse bugün uyum raporunda eksik gün olarak görünecek."
        else "Sezon dışı olsa da uyum oranı her gün hesaplanıyor; bugünün fotoğrafı yüklenmezse eksik gün sayılır."
        return baslik to metin
    }
}
