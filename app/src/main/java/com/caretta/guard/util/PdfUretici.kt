package com.caretta.guard.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.caretta.guard.data.repository.PanelOzeti
import com.caretta.guard.data.repository.UyumRaporuVerisi
import com.caretta.guard.domain.RaporDonemi
import com.caretta.guard.domain.SlaHesaplayici
import com.caretta.guard.domain.UyumHesaplayici.GunDurumu
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Android'in yerleşik PdfDocument sınıfıyla (ek kütüphane yok) A4 PDF üretir.
 * Her şey Canvas üzerine elle çizilir; dosya uygulamanın önbelleğindeki rapor/ klasörüne yazılır.
 */
object PdfUretici {
    private const val G = 595   // A4 genişlik (pt)
    private const val Y = 842   // A4 yükseklik (pt)
    private const val K = 48f   // kenar boşluğu

    private val LACIVERT = Color.parseColor("#1D4550")
    private val DENIZ = Color.parseColor("#2F6F72")
    private val TURKUAZ = Color.parseColor("#5FB3B8")
    private val KUM = Color.parseColor("#F3E8D5")
    private val KUM_CIZGI = Color.parseColor("#E0D0AE")
    private val MERCAN = Color.parseColor("#E8917A")
    private val BASARI = Color.parseColor("#4A8F63")
    private val SOLUK = Color.parseColor("#64797D")
    private val GRI = Color.parseColor("#D5DADB")
    private val METIN = Color.parseColor("#23383C")

    private fun yazi(boyut: Float, renk: Int = METIN, kalin: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = boyut; color = renk; typeface = if (kalin) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }
    private fun dolgu(renk: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = renk; style = Paint.Style.FILL }
    private fun cizgi(renk: Int, kalinlik: Float = 1f) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = renk; style = Paint.Style.STROKE; strokeWidth = kalinlik }

    private fun simdiMetni() = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr")).format(Date())

    private fun dosya(context: Context, ad: String): File {
        val klasor = File(context.cacheDir, "rapor").apply { mkdirs() }
        klasor.listFiles()?.forEach { it.delete() }   // eski raporlar birikmesin
        return File(klasor, ad)
    }

    /** Sayfa yönetimi: içerik sayfa sonuna gelince yeni sayfa açar ve alt bilgiyi basar. */
    private class Sayfalayici(val doc: PdfDocument, val altBilgi: String, val toplamSayfa: Int? = null) {
        var no = 0
        lateinit var sayfa: PdfDocument.Page
        val c: Canvas get() = sayfa.canvas
        var y = 0f

        fun yeni() {
            if (no > 0) bitir()
            no++
            sayfa = doc.startPage(PdfDocument.PageInfo.Builder(G, Y, no).create())
            y = K
        }
        fun yerAc(yukseklik: Float) { if (y + yukseklik > Y - 60) yeni() }
        fun bitir() {
            val p = yazi(8f, SOLUK)
            c.drawLine(K, Y - 42f, G - K, Y - 42f, cizgi(KUM_CIZGI))
            c.drawText(altBilgi, K, Y - 28f, p)
            val s = if (toplamSayfa != null) "Sayfa $no / $toplamSayfa" else "Sayfa $no"
            c.drawText(s, G - K - p.measureText(s), Y - 28f, p)
            doc.finishPage(sayfa)
        }
    }

    // ------------------------------------------------------------------ Uyum raporu
    /** Web raporundaki (UyumRaporuPdfOlusturucu) dürüstlük notu — kelimesi kelimesine aynı tutulur. */
    const val DURUSTLUK_NOTU =
        "Bu rapor, otel personeli tarafından yüklenen kanıt fotoğraflarının kayıt sıklığına dayanır. " +
            "Fotoğrafların içeriği bağımsız olarak doğrulanmamıştır. Bu belge resmi bir sertifika veya " +
            "denetim raporu değildir; sertifikasyon başvurularında destekleyici belge olarak kullanılmak " +
            "üzere hazırlanmıştır."

    /** Web ile aynı değerlendirme eşikleri: %90+ yüksek, %70–90 kabul edilebilir, %70 altı iyileştirme gerekli. */
    fun degerlendirmeCumlesi(oran: Double) = when {
        oran >= 90.0 -> "Değerlendirme: Yüksek uyum."
        oran >= 70.0 -> "Değerlendirme: Kabul edilebilir uyum."
        else -> "Değerlendirme: İyileştirme gerekli."
    }

    /**
     * "Sayfa X / Y" yazabilmek için rapor iki kez çizilir: ilk geçişte yalnızca sayfa sayısı öğrenilir,
     * ikinci geçişte toplamla birlikte gerçek dosya yazılır (rapor no ve üretim zamanı iki geçişte aynı kalır).
     */
    fun uyumRaporu(context: Context, v: UyumRaporuVerisi): File {
        val raporNo = java.util.UUID.randomUUID().toString()
        val uretim = simdiMetni()
        val taslak = uyumRaporuCiz(v, raporNo, uretim, null)
        val toplam = taslak.pages.size
        taslak.close()
        val doc = uyumRaporuCiz(v, raporNo, uretim, toplam)
        val f = dosya(context, "uyum_raporu_${v.bitis}.pdf")
        try { f.outputStream().use { doc.writeTo(it) } } finally { doc.close() }
        return f
    }

    private fun uyumRaporuCiz(v: UyumRaporuVerisi, raporNo: String, uretim: String, toplamSayfa: Int?): PdfDocument {
        val doc = PdfDocument()
        val s = Sayfalayici(doc, "CarettaGuard · ${v.otel.ad} uyum raporu · Rapor No: ${raporNo.take(8)}", toplamSayfa)
        s.yeni()
        val c = { s.c }

        // Başlık bandı
        c().drawRect(0f, 0f, G.toFloat(), 96f, dolgu(LACIVERT))
        c().drawText("CarettaGuard", K, 40f, yazi(12f, TURKUAZ, true))
        c().drawText("Kapanış Kanıtı Uyum Raporu", K, 70f, yazi(22f, Color.WHITE, true))
        s.y = 124f
        // Künye (web raporundaki gibi etiket | değer satırları)
        val kunye = listOf(
            "Otel" to v.otel.ad,
            "Konum (Enlem, Boylam)" to String.format(Locale.US, "%.4f, %.4f", v.otel.latitude, v.otel.longitude),
            "Rapor Dönemi" to "${Tarih.goster(v.baslangic)} – ${Tarih.goster(v.bitis)} (${v.gunler.size} gün)",
            "Hazırlayan" to v.hazirlayan.email,
            "Rapor Üretim Tarihi" to "$uretim (${java.util.TimeZone.getDefault().id})",
            "Rapor No" to raporNo
        )
        kunye.forEach { (etiket, deger) ->
            c().drawText(etiket, K, s.y, yazi(9.5f, LACIVERT, true))
            c().drawText(deger, K + 150f, s.y, yazi(9.5f))
            s.y += 5f; c().drawLine(K, s.y, G - K, s.y, cizgi(KUM_CIZGI, 0.6f)); s.y += 12f
        }
        s.y += 10f

        // Özet kutuları
        val kutuG = (G - 2 * K - 2 * 12f) / 3f
        val ozet = listOf(
            "UYUM ORANI" to "%%%.1f".format(Locale("tr"), v.oran),
            "KANITLI GÜN" to "${v.kanitGunSayisi} / ${v.takipGunSayisi}",
            "EKSİK GÜN" to "${v.takipGunSayisi - v.kanitGunSayisi}"
        )
        ozet.forEachIndexed { i, (baslik, deger) ->
            val x = K + i * (kutuG + 12f)
            val r = RectF(x, s.y, x + kutuG, s.y + 64f)
            c().drawRoundRect(r, 10f, 10f, dolgu(KUM))
            c().drawText(baslik, x + 12f, s.y + 20f, yazi(8.5f, DENIZ, true))
            c().drawText(deger, x + 12f, s.y + 50f, yazi(20f, if (i == 0) oranRengi(v.oran) else LACIVERT, true))
        }
        s.y += 84f
        // Değerlendirme cümlesi (oran rengiyle) + eşik açıklaması — web raporuyla aynı metin
        c().drawText(degerlendirmeCumlesi(v.oran), K, s.y, yazi(11f, oranRengi(v.oran), true)); s.y += 15f
        paragraf(s, "Değerlendirme eşikleri: %90 ve üzeri \"Yüksek uyum\", %70-90 arası \"Kabul edilebilir uyum\", " +
            "%70 altı \"İyileştirme gerekli\" olarak sınıflandırılır.", yazi(8.5f, SOLUK))
        paragraf(s, "Hesaplama: kanıt yüklenen gün / takip edilen gün × 100. Takip, otelin platforma katıldığı günden " +
            "(${Tarih.goster(v.otel.katilimTarihi)}) itibaren sayılır.", yazi(8.5f, SOLUK))
        paragraf(s, "Sezon kuralı: 1 Mayıs–30 Eylül, 20:00–08:00 sahil giriş yasağı.", yazi(8.5f, SOLUK))
        s.y += 14f

        // Takvim (ay ay)
        baslik(s, "Günlük Kanıt Takvimi")
        aylikTakvim(s, v.gunler)
        s.y += 6f
        lejant(s)

        // Eksik günler (ardışık aralıklar halinde, web ile aynı metin)
        s.y += 18f
        baslik(s, "Eksik Günler")
        paragraf(s, RaporDonemi.eksikGunMetni(RaporDonemi.eksikAraliklar(v.gunler)), yazi(10f))

        // Çalışan katkısı
        s.y += 18f
        s.yerAc(60f); baslik(s, "Çalışan Katkısı")
        if (v.calisanlar.isEmpty()) { c().drawText("Bu otelde kayıtlı çalışan yok.", K, s.y, yazi(10f, SOLUK)); s.y += 16f }
        v.calisanlar.forEach {
            s.yerAc(18f)
            c().drawText(it.user.email, K, s.y, yazi(10f))
            val t = "${it.kanitGunSayisi} gün kanıt"
            c().drawText(t, G - K - yazi(10f).measureText(t), s.y, yazi(10f, DENIZ, true))
            s.y += 6f; c().drawLine(K, s.y, G - K, s.y, cizgi(KUM_CIZGI, 0.6f)); s.y += 12f
        }

        // İhlal / karar özeti
        s.y += 10f
        s.yerAc(110f); baslik(s, "İhlal Bildirimleri ve Kararlar")
        val i = v.ihlal
        val satirlar = listOf(
            "Toplam bildirim" to "${i.toplam}",
            "Bekleyen" to "${i.bekleyen}",
            "Süresi aşılan (bekleyen)" to "${i.slaAsilan}",
            "Ortalama müdahale süresi" to (i.ortalamaMudahaleMs?.let { SlaHesaplayici.sureMetni(it) } ?: "—"),
            "SLA içinde karar oranı" to (i.slaUyumOrani?.let { "%$it" } ?: "—")
        )
        satirlar.forEach { (a, b) ->
            s.yerAc(16f)
            c().drawText(a, K, s.y, yazi(10f)); c().drawText(b, G - K - yazi(10f, kalin = true).measureText(b), s.y, yazi(10f, LACIVERT, true)); s.y += 16f
        }
        if (i.kararDagilimi.isNotEmpty()) {
            s.yerAc(16f)
            c().drawText("Kararlar: " + i.kararDagilimi.joinToString("  ·  ") { "${it.first.etiket} ${it.second}" }, K, s.y, yazi(9f, SOLUK)); s.y += 16f
        }

        // Yasal bağlam (doğrulanmamış ceza tutarı yazılmaz)
        s.y += 14f
        baslik(s, "Yasal Bağlam")
        paragraf(s, RaporDonemi.YASAL_BAGLAM, yazi(9.5f))

        // Dürüstlük notu (web ile birebir): rapor resmi sertifika değildir
        s.y += 14f; s.yerAc(50f)
        paragraf(s, DURUSTLUK_NOTU, yazi(8.5f, SOLUK))

        s.bitir()
        return doc
    }

    /** Metni sayfa genişliğine göre kelime kelime satırlara böler; satırlar sayfa sonuna gelirse yeni sayfaya geçer. */
    private fun paragraf(s: Sayfalayici, metin: String, p: Paint, satirAraligi: Float = p.textSize * 1.45f) {
        val genislik = G - 2 * K
        var satir = ""
        fun yaz() { s.yerAc(satirAraligi); s.c.drawText(satir, K, s.y, p); s.y += satirAraligi }
        metin.split(" ").forEach { kelime ->
            val aday = if (satir.isEmpty()) kelime else "$satir $kelime"
            if (p.measureText(aday) > genislik && satir.isNotEmpty()) { yaz(); satir = kelime } else satir = aday
        }
        if (satir.isNotEmpty()) yaz()
    }

    /** Uygulamadaki gösterge ve web raporuyla aynı eşikler: %90+ yeşil, %70–90 turuncu, %70 altı mercan. */
    private fun oranRengi(oran: Double) = when { oran >= 90 -> BASARI; oran >= 70 -> Color.parseColor("#D9933A"); else -> MERCAN }

    private fun baslik(s: Sayfalayici, metin: String) {
        s.yerAc(30f)
        s.c.drawText(metin, K, s.y, yazi(13f, LACIVERT, true))
        s.y += 6f
        s.c.drawLine(K, s.y, K + 40f, s.y, cizgi(TURKUAZ, 2.5f))
        s.y += 16f
    }

    private val AYLAR = listOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")

    /** Dönemdeki her ay için 7 sütunlu mini takvim; 3 ay yan yana. Dönem dışı günler boş, kanıtlı yeşil, eksik mercan. */
    private fun aylikTakvim(s: Sayfalayici, gunler: List<Pair<String, GunDurumu>>) {
        val harita = gunler.toMap()
        val aylar = gunler.map { it.first.substring(0, 7) }.distinct()
        val blokG = (G - 2 * K - 2 * 14f) / 3f
        val hucre = blokG / 7f
        val blokY = 20f + 12f + 6 * hucre
        aylar.chunked(3).forEach { satir ->
            s.yerAc(blokY + 8f)
            satir.forEachIndexed { i, ay ->
                val x0 = K + i * (blokG + 14f)
                val (yil, ayNo) = ay.split("-").map { it.toInt() }
                s.c.drawText("${AYLAR[ayNo - 1]} $yil", x0, s.y + 10f, yazi(9.5f, DENIZ, true))
                listOf("Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pz").forEachIndexed { j, g ->
                    s.c.drawText(g, x0 + j * hucre + 3f, s.y + 26f, yazi(6.5f, SOLUK))
                }
                val tk = Calendar.getInstance().apply { clear(); set(yil, ayNo - 1, 1) }
                val ilkSutun = (tk.get(Calendar.DAY_OF_WEEK) + 5) % 7   // Pazartesi = 0
                val gunSayisi = tk.getActualMaximum(Calendar.DAY_OF_MONTH)
                for (g in 1..gunSayisi) {
                    val idx = ilkSutun + g - 1
                    val hx = x0 + (idx % 7) * hucre
                    val hy = s.y + 32f + (idx / 7) * hucre
                    val r = RectF(hx + 1f, hy + 1f, hx + hucre - 1f, hy + hucre - 1f)
                    val tarih = "%04d-%02d-%02d".format(yil, ayNo, g)
                    val durum = harita[tarih]
                    when (durum) {
                        GunDurumu.KANITLI -> s.c.drawRoundRect(r, 3f, 3f, dolgu(BASARI))
                        GunDurumu.EKSIK -> s.c.drawRoundRect(r, 3f, 3f, dolgu(MERCAN))
                        GunDurumu.KATILIM_ONCESI -> s.c.drawRoundRect(r, 3f, 3f, dolgu(GRI))
                        null -> s.c.drawRoundRect(r, 3f, 3f, cizgi(KUM_CIZGI, 0.6f))
                    }
                    val p = yazi(6.5f, if (durum == GunDurumu.KANITLI || durum == GunDurumu.EKSIK) Color.WHITE else SOLUK)
                    s.c.drawText("$g", hx + 3f, hy + 9f, p)
                }
            }
            s.y += blokY + 8f
        }
    }

    private fun lejant(s: Sayfalayici) {
        s.yerAc(16f)
        var x = K
        listOf(BASARI to "Kanıt yüklendi", MERCAN to "Kanıt eksik", GRI to "Katılım öncesi", -1 to "Dönem dışı").forEach { (renk, ad) ->
            val r = RectF(x, s.y - 8f, x + 10f, s.y + 2f)
            if (renk == -1) s.c.drawRoundRect(r, 2f, 2f, cizgi(KUM_CIZGI)) else s.c.drawRoundRect(r, 2f, 2f, dolgu(renk))
            s.c.drawText(ad, x + 14f, s.y, yazi(8.5f, SOLUK)); x += 112f
        }
        s.y += 10f
    }

    // ------------------------------------------------------------------ Katkı sertifikası
    /** Tek sayfalık katkı sertifikası: puan, yuva kaydı sayısı, rozet ve durum dağılımı. */
    fun katkiSertifikasi(context: Context, o: PanelOzeti): File {
        val doc = PdfDocument()
        val sayfa = doc.startPage(PdfDocument.PageInfo.Builder(G, Y, 1).create())
        val c = sayfa.canvas
        val orta = G / 2f
        fun ortala(metin: String, y: Float, p: Paint) = c.drawText(metin, orta - p.measureText(metin) / 2f, y, p)

        // Çift çerçeve ve köşe süsleri
        c.drawRect(0f, 0f, G.toFloat(), Y.toFloat(), dolgu(Color.parseColor("#FBF5EA")))
        c.drawRoundRect(RectF(24f, 24f, G - 24f, Y - 24f), 14f, 14f, cizgi(DENIZ, 3f))
        c.drawRoundRect(RectF(34f, 34f, G - 34f, Y - 34f), 10f, 10f, cizgi(TURKUAZ, 1f))
        listOf(48f to 48f, G - 48f to 48f, 48f to Y - 48f, G - 48f to Y - 48f).forEach { (x, y) -> c.drawCircle(x, y, 5f, dolgu(TURKUAZ)) }

        ortala("CarettaGuard", 110f, yazi(14f, TURKUAZ, true))
        ortala("KATKI SERTİFİKASI", 160f, yazi(30f, LACIVERT, true))
        c.drawLine(orta - 60f, 178f, orta + 60f, 178f, cizgi(TURKUAZ, 2.5f))
        ortala("Caretta caretta yuvalama alanlarının korunmasına yaptığı katkılardan dolayı", 222f, yazi(11f, SOLUK))
        ortala(o.user.ad.ifBlank { o.user.email }, 270f, yazi(24f, DENIZ, true))
        ortala(o.user.email + (o.otel?.let { " · ${it.ad}" } ?: ""), 292f, yazi(10f, SOLUK))
        ortala("bu sertifikayı almaya hak kazanmıştır.", 322f, yazi(11f, SOLUK))

        // Rozet madalyası
        val rozetRengi = when (o.rozet?.name) { "ALTIN" -> Color.parseColor("#D4A62A"); "GUMUS" -> Color.parseColor("#9AA6AC"); "BRONZ" -> Color.parseColor("#C47F3B"); else -> KUM_CIZGI }
        c.drawCircle(orta, 410f, 52f, dolgu(rozetRengi))
        c.drawCircle(orta, 410f, 44f, cizgi(Color.WHITE, 2f))
        ortala(o.rozet?.etiket?.uppercase() ?: "KATILIMCI", 405f, yazi(13f, Color.WHITE, true))
        ortala("ROZET", 423f, yazi(9f, Color.WHITE, true))

        // İstatistik kutuları
        val kutuG = 140f; val bosluk = 18f
        val x0 = orta - (3 * kutuG + 2 * bosluk) / 2f
        listOf("TOPLAM PUAN" to "${o.toplamPuan}", "YUVA KAYDI" to "${o.yuvaKayitToplam}",
            "AKTİF YUVA" to "${o.durumDagilimi[com.caretta.guard.data.model.YuvaDurumu.AKTIF] ?: 0}").forEachIndexed { i, (b, d) ->
            val x = x0 + i * (kutuG + bosluk)
            c.drawRoundRect(RectF(x, 500f, x + kutuG, 566f), 10f, 10f, dolgu(KUM))
            val pb = yazi(8.5f, DENIZ, true); c.drawText(b, x + kutuG / 2 - pb.measureText(b) / 2, 520f, pb)
            val pd = yazi(22f, LACIVERT, true); c.drawText(d, x + kutuG / 2 - pd.measureText(d) / 2, 552f, pd)
        }
        val dagilim = com.caretta.guard.data.model.YuvaDurumu.entries.joinToString("  ·  ") { "${it.etiket}: ${o.durumDagilimi[it] ?: 0}" }
        ortala(dagilim, 596f, yazi(9.5f, SOLUK))

        // İmza alanı ve doğrulama numarası
        val tarih = SimpleDateFormat("dd.MM.yyyy", Locale("tr")).format(Date())
        c.drawLine(K + 40f, 700f, K + 200f, 700f, cizgi(SOLUK, 0.8f))
        c.drawText("Düzenlenme tarihi: $tarih", K + 40f, 716f, yazi(9f, SOLUK))
        c.drawLine(G - K - 200f, 700f, G - K - 40f, 700f, cizgi(SOLUK, 0.8f))
        c.drawText("CarettaGuard Platformu", G - K - 200f, 716f, yazi(9f, SOLUK))
        val no = "CG-" + Integer.toHexString((o.user.id.toString() + o.toplamPuan + tarih).hashCode()).uppercase().padStart(8, '0')
        ortala("Sertifika no: $no", 770f, yazi(8.5f, SOLUK))

        doc.finishPage(sayfa)
        val f = dosya(context, "katki_sertifikasi_${Tarih.bugun()}.pdf")
        f.outputStream().use { doc.writeTo(it) }
        doc.close()
        return f
    }
}
