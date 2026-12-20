package com.caretta.guard.ui.ortak

import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.caretta.guard.R
import com.caretta.guard.data.model.YuvaDurumu

/**
 * Ek kütüphane olmadan yatay "yığılmış çubuk" grafik: her dilim, sayısı kadar ağırlıkla
 * genişleyen renkli bir View; altında renk + sayı + yüzde lejantı. Ekran okuyucu için
 * tüm dağılım tek cümle olarak contentDescription'a yazılır.
 */
object DagilimCubugu {
    data class Dilim(val etiket: String, val sayi: Int, val renk: Int)

    fun ciz(cubuk: LinearLayout, lejant: LinearLayout, dilimler: List<Dilim>, bosMetin: String) {
        val ctx = cubuk.context
        cubuk.removeAllViews(); lejant.removeAllViews()
        val toplam = dilimler.sumOf { it.sayi }
        val yuvarlak = GradientDrawable().apply { cornerRadius = 999f; setColor(ContextCompat.getColor(ctx, R.color.kum_cizgi)) }
        cubuk.background = yuvarlak
        cubuk.clipToOutline = true
        if (toplam == 0) {
            lejant.addView(TextView(ctx).apply { text = bosMetin; textSize = 13f; setTextColor(ContextCompat.getColor(ctx, R.color.metin_soluk)) })
            cubuk.contentDescription = bosMetin
            return
        }
        dilimler.filter { it.sayi > 0 }.forEach { d ->
            cubuk.addView(View(ctx).apply {
                setBackgroundColor(d.renk)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, d.sayi.toFloat())
            })
        }
        dilimler.forEach { d ->
            // Baştaki nokta dilim rengiyle boyanır, metin normal renkte kalır
            val metin = android.text.SpannableString("● ${d.etiket}  ${d.sayi}  (%${d.sayi * 100 / toplam})")
            metin.setSpan(android.text.style.ForegroundColorSpan(d.renk), 0, 1, 0)
            lejant.addView(TextView(ctx).apply {
                text = metin; textSize = 13f; setPadding(0, 4, 0, 4)
                setTextColor(ContextCompat.getColor(ctx, R.color.metin))
            })
        }
        cubuk.contentDescription = dilimler.joinToString(", ") { "${it.etiket} ${it.sayi}" } + ", toplam $toplam"
    }

    /** Yuva durumları — kayıt kartlarındaki şerit renkleriyle aynı. */
    fun yuvaDilimleri(ctx: android.content.Context, dagilim: Map<YuvaDurumu, Int>) = YuvaDurumu.entries.map {
        Dilim(it.etiket, dagilim[it] ?: 0, ContextCompat.getColor(ctx, when (it) {
            YuvaDurumu.AKTIF -> R.color.turkuaz
            YuvaDurumu.RISK_ALTINDA -> R.color.mercan
            YuvaDurumu.CIKIS_YAPTI -> R.color.adacayi
        }))
    }
}
