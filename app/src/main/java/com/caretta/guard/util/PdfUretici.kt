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
import com.caretta.guard.domain.SlaHesaplayici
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
    private class Sayfalayici(val doc: PdfDocument, val altBilgi: String) {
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
            val s = "Sayfa $no"
            c.drawText(s, G - K - p.measureText(s), Y - 28f, p)
            doc.finishPage(sayfa)
        }
    }

    // ------------------------------------------------------------------ Uyum raporu
    fun uyumRaporu(context: Context, v: UyumRaporuVerisi): File {
        val doc = PdfDocument()
        val s = Sayfalayici(doc, "CarettaGuard · ${v.otel.ad} uyum raporu · Oluşturma: ${simdiMetni()}")
        s.yeni()
        val c = { s.c }

        // Başlık bandı
        c().drawRect(0f, 0f, G.toFloat(), 96f, dolgu(LACIVERT))
        c().drawText("CarettaGuard", K, 40f, yazi(12f, TURKUAZ, true))
        c().drawText("Kapanış Kanıtı Uyum Raporu", K, 70f, yazi(22f, Color.WHITE, true))
        s.y = 124f
        c().drawText(v.otel.ad, K, s.y, yazi(15f, LACIVERT, true)); s.y += 18f
        c().drawText("Dönem: ${Tarih.goster(v.baslangic)} – ${Tarih.goster(v.bitis)} (${v.gunler.size} gün)   ·   Hazırlayan: ${v.hazirlayan.email}", K, s.y, yazi(10f, SOLUK))
        s.y += 26f

        // Özet kutuları
        val kutuG = (G - 2 * K - 2 * 12f) / 3f
        val ozet = listOf(
            "UYUM ORANI" to "%%%.1f".format(Locale("tr"), v.oran),
            "KANITLI GÜN" to "${v.kanitGunSayisi} / ${v.gunler.size}",
            "EKSİK GÜN" to "${v.gunler.size - v.kanitGunSayisi}"
        )
        ozet.forEachIndexed { i, (baslik, deger) ->
            val x = K + i * (kutuG + 12f)
            val r = RectF(x, s.y, x + kutuG, s.y + 64f)
            c().drawRoundRect(r, 10f, 10f, dolgu(KUM))
            c().drawText(baslik, x + 12f, s.y + 20f, yazi(8.5f, DENIZ, true))
            c().drawText(deger, x + 12f, s.y + 50f, yazi(20f, if (i == 0) oranRengi(v.oran) else LACIVERT, true))
        }
        s.y += 82f
        c().drawText("Hesaplama: kanıt yüklenen gün sayısı / dönemdeki toplam gün × 100. Sezon kuralı: 1 Mayıs–30 Eylül, 20:00–08:00 sahil giriş yasağı.",
            K, s.y, yazi(8.5f, SOLUK))
        s.y += 26f

        // Takvim (ay ay)
        baslik(s, "Günlük Kanıt Takvimi")
        aylikTakvim(s, v.gunler)
        s.y += 6f
        lejant(s)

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

        // Kapanış notu
        s.y += 14f; s.yerAc(40f)
        c().drawText("Bu rapor Travelife / Green Key gibi eko-sertifika başvurularında kapanış kuralına uyumun kanıtı olarak kullanılabilir.", K, s.y, yazi(8.5f, SOLUK))

        s.bitir()
        val f = dosya(context, "uyum_raporu_${v.bitis}.pdf")
        f.outputStream().use { doc.writeTo(it) }
        doc.close()
        return f
    }

    private fun oranRengi(oran: Double) = when { oran >= 80 -> BASARI; oran >= 50 -> Color.parseColor("#D9933A"); else -> MERCAN }

    private fun baslik(s: Sayfalayici, metin: String) {
        s.yerAc(30f)
        s.c.drawText(metin, K, s.y, yazi(13f, LACIVERT, true))
        s.y += 6f
        s.c.drawLine(K, s.y, K + 40f, s.y, cizgi(TURKUAZ, 2.5f))
        s.y += 16f
    }

    private val AYLAR = listOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")

    /** Dönemdeki her ay için 7 sütunlu mini takvim; 3 ay yan yana. Dönem dışı günler boş, kanıtlı yeşil, eksik mercan. */
    private fun aylikTakvim(s: Sayfalayici, gunler: List<Pair<String, Boolean>>) {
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
                    when (harita[tarih]) {
                        true -> s.c.drawRoundRect(r, 3f, 3f, dolgu(BASARI))
                        false -> s.c.drawRoundRect(r, 3f, 3f, dolgu(MERCAN))
                        null -> s.c.drawRoundRect(r, 3f, 3f, cizgi(KUM_CIZGI, 0.6f))
                    }
                    val p = yazi(6.5f, if (harita[tarih] != null) Color.WHITE else SOLUK)
                    s.c.drawText("$g", hx + 3f, hy + 9f, p)
                }
            }
            s.y += blokY + 8f
        }
    }

    private fun lejant(s: Sayfalayici) {
        s.yerAc(16f)
        var x = K
        listOf(BASARI to "Kanıt yüklendi", MERCAN to "Kanıt eksik", -1 to "Dönem dışı").forEach { (renk, ad) ->
            val r = RectF(x, s.y - 8f, x + 10f, s.y + 2f)
            if (renk == -1) s.c.drawRoundRect(r, 2f, 2f, cizgi(KUM_CIZGI)) else s.c.drawRoundRect(r, 2f, 2f, dolgu(renk))
            s.c.drawText(ad, x + 14f, s.y, yazi(8.5f, SOLUK)); x += 110f
        }
        s.y += 10f
    }
}
