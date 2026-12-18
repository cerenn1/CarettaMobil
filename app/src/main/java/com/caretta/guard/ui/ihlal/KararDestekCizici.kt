package com.caretta.guard.ui.ihlal

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.caretta.guard.R
import com.caretta.guard.data.repository.KararDestekOzeti
import com.caretta.guard.databinding.ItemBarBinding
import com.caretta.guard.domain.SlaHesaplayici

/** Karar destek özetini (kategori dağılımı, sık ihlal saatleri, müdahale süresi, öneri) bir kapsayıcıya çizer. */
object KararDestekCizici {

    fun ciz(kutu: LinearLayout, o: KararDestekOzeti) {
        kutu.removeAllViews()
        val c = kutu.context
        if (o.toplam == 0) return
        baslik(kutu, "Karar destek özeti", ustBosluk = 20)

        // Müdahale performansı
        satir(kutu, "Ortalama müdahale süresi", o.ortalamaMudahaleMs?.let { SlaHesaplayici.sureMetni(it) } ?: "—")
        satir(kutu, "SLA'ya uyum", o.slaUyumOrani?.let { "%$it" } ?: "—",
            renk = o.slaUyumOrani?.let { if (it >= 80) R.color.basari else if (it >= 50) R.color.uyari else R.color.hata })
        satir(kutu, "Toplam bildirim", o.toplam.toString())

        // Kategori dağılımı
        baslik(kutu, "Kategori dağılımı")
        val kMax = o.kategoriDagilimi.maxOfOrNull { it.second } ?: 1
        o.kategoriDagilimi.forEach { (k, n) -> cubuk(kutu, c, k.etiket, n, kMax) }

        // Sık ihlal saatleri
        baslik(kutu, "Sık ihlal saatleri")
        val sMax = o.saatDilimleri.maxOf { it.second }.coerceAtLeast(1)
        o.saatDilimleri.forEach { (ad, n) -> cubuk(kutu, c, ad, n, sMax) }

        // Karar dağılımı
        if (o.kararDagilimi.isNotEmpty()) {
            baslik(kutu, "Verilen kararlar")
            val dMax = o.kararDagilimi.maxOf { it.second }
            o.kararDagilimi.forEach { (k, n) -> cubuk(kutu, c, k.etiket, n, dMax) }
        }

        // Kural tabanlı öneri: en sık kategori + en yoğun saat dilimi + SLA durumu
        val enKategori = o.kategoriDagilimi.firstOrNull()?.first?.etiket
        val enSaat = o.saatDilimleri.maxByOrNull { it.second }?.takeIf { it.second > 0 }?.first
        val oneri = buildString {
            if (enKategori != null && enSaat != null) append("En sık ihlal \"$enKategori\"; en yoğun saat dilimi $enSaat. Bu aralıkta devriye ve ışık denetimini artırmanız önerilir.")
            if (o.slaAsilan > 0) append("\n⚠ ${o.slaAsilan} bildirimin müdahale süresi doldu; önce bunlara karar verin.")
        }
        if (oneri.isNotEmpty()) {
            val tv = TextView(c).apply {
                text = "💡 $oneri"; textSize = 13f; setTextColor(ContextCompat.getColor(c, R.color.lacivert))
                setBackgroundResource(R.drawable.bg_kart_kum); setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12))
            }
            kutu.addView(tv, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(c, 16) })
        }
    }

    private fun baslik(kutu: LinearLayout, metin: String, ustBosluk: Int = 18) {
        val c = kutu.context
        val tv = TextView(c).apply { text = metin.uppercase(); textSize = 12f; letterSpacing = 0.06f; setTextColor(ContextCompat.getColor(c, R.color.deniz)); setTypeface(typeface, android.graphics.Typeface.BOLD) }
        kutu.addView(tv, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(c, ustBosluk) })
    }

    private fun satir(kutu: LinearLayout, ad: String, deger: String, renk: Int? = null) {
        val c = kutu.context
        val satir = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(c, 6), 0, 0) }
        satir.addView(TextView(c).apply { text = ad; textSize = 14f; setTextColor(ContextCompat.getColor(c, R.color.metin_soluk)) }, LinearLayout.LayoutParams(0, -2, 1f))
        satir.addView(TextView(c).apply {
            text = deger; textSize = 15f; setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(ContextCompat.getColor(c, renk ?: R.color.lacivert))
        })
        kutu.addView(satir, LinearLayout.LayoutParams(-1, -2))
    }

    private fun cubuk(kutu: LinearLayout, c: Context, ad: String, sayi: Int, max: Int) {
        val b = ItemBarBinding.inflate(LayoutInflater.from(c), kutu, false)
        b.tvAd.text = ad; b.tvSayi.text = sayi.toString()
        (b.vDolu.layoutParams as LinearLayout.LayoutParams).weight = sayi.toFloat()
        (b.vBos.layoutParams as LinearLayout.LayoutParams).weight = (max - sayi).toFloat()
        b.vDolu.visibility = if (sayi == 0) View.INVISIBLE else View.VISIBLE
        kutu.addView(b.root)
    }

    private fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()
}
