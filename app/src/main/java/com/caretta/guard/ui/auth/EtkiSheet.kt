package com.caretta.guard.ui.auth

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.R
import com.caretta.guard.databinding.SheetEtkiBinding
import com.caretta.guard.domain.KapsamAlani
import com.caretta.guard.ui.repo
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlinx.coroutines.launch

/** Web'deki "Etkimiz / Kapsam Alanımız" bölümü: giriş gerektirmez, açılış (giriş) ekranından açılır. */
class EtkiSheet : BottomSheetDialogFragment() {
    private var _b: SheetEtkiBinding? = null
    private val b get() = _b!!

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = SheetEtkiBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // 1) Resmi kumsallar (sabit liste)
        KapsamAlani.ilBazinda().forEach { (il, kumsallar) ->
            b.kutuKumsal.addView(TextView(requireContext()).apply {
                text = "$il · ${kumsallar.joinToString(", ")}"
                textSize = 14f; setTextColor(renk(R.color.metin)); setPadding(0, 6, 0, 6)
            })
        }
        b.tvKumsalKaynak.text = "Kaynak: ${KapsamAlani.RESMI_VERI_KAYNAGI}"

        // 2) Mavi Bayrak (ayrı sertifika, sabit veri)
        b.tvMaviBaslik.text = "🚩 ${KapsamAlani.MAVI_BAYRAK_YILI} Mavi Bayrak Sayıları"
        b.tvMaviSayilar.text = KapsamAlani.MAVI_BAYRAK.entries.joinToString("\n") { "${it.key}: ${it.value} plaj" }
        b.tvMaviKaynak.text = "Kaynak: ${KapsamAlani.MAVI_BAYRAK_KAYNAGI}"

        // 3) Platformun kendi verisi (Room'dan anlık)
        viewLifecycleOwner.lifecycleScope.launch {
            val k = try { repo.platformKapsami() } catch (e: Exception) {
                b.kutuBolge.addView(soluk("Platform verisi şu an yüklenemedi.")); return@launch
            }
            b.tvToplamKayit.text = k.toplamYuvaKaydi.toString()
            b.tvAktifOtel.text = k.aktifOtel.toString()
            if (k.bolgeler.isEmpty()) b.kutuBolge.addView(soluk("Henüz kayıt yok."))
            val enCok = k.bolgeler.maxOfOrNull { it.sayi } ?: 1
            k.bolgeler.forEach { b.kutuBolge.addView(bolgeSatiri(it, enCok)) }
        }
    }

    private fun bolgeSatiri(s: KapsamAlani.BolgeSayisi, enCok: Int): View = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.VERTICAL; setPadding(0, 8, 0, 8)
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            addView(TextView(context).apply {
                text = s.bolge + (s.il?.let { " ($it)" } ?: "")
                textSize = 14f; setTextColor(renk(R.color.metin))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(TextView(context).apply { text = s.sayi.toString(); textSize = 15f; setTypeface(typeface, Typeface.BOLD); setTextColor(renk(R.color.deniz)) })
        })
        addView(LinearProgressIndicator(context).apply {
            max = enCok; progress = s.sayi
            trackThickness = 14; trackCornerRadius = 7; trackStopIndicatorSize = 0; indicatorTrackGapSize = 0
            setIndicatorColor(renk(R.color.deniz)); trackColor = renk(R.color.kum_cizgi)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 6 }
        })
    }

    private fun soluk(metin: String) = TextView(requireContext()).apply { text = metin; textSize = 13f; setTextColor(renk(R.color.metin_soluk)) }
    private fun renk(id: Int) = ContextCompat.getColor(requireContext(), id)

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
