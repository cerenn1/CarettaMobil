package com.caretta.guard.ui.panel

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
import com.caretta.guard.data.model.KullaniciPuani
import com.caretta.guard.data.model.Rozet
import com.caretta.guard.data.repository.LiderSatiri
import com.caretta.guard.databinding.SheetPuanDetayBinding
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.rapor.PdfOnizlemeDialog
import com.caretta.guard.ui.repo
import com.caretta.guard.util.PdfUretici
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Web'deki "Puan ve Rozet Detayı" modalının mobil karşılığı + liderlik tablosu (ilk 10 + kendi sıran) ve son puan hareketleri. */
class PuanDetaySheet : BottomSheetDialogFragment() {
    private var _b: SheetPuanDetayBinding? = null
    private val b get() = _b!!

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = SheetPuanDetayBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            val uid = oturum.kullaniciId
            val r = repo   // arka plan iş parçacığında requireActivity() çağrılmasın diye önceden alınır
            val ozet = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { r.panelOzeti(uid) } ?: return@launch dismiss()
            val detay = repo.puanDetayi(oturum.kullaniciId)

            // Özet + sonraki rozete ilerleme
            b.tvToplam.text = "${ozet.toplamPuan} puan"
            b.tvRozetCip.text = ozet.rozet?.let { "${rozetEmoji(it)} ${it.etiket}" } ?: "Rozet yok"
            b.tvRozetCip.background = hap(ozet.rozet?.let(::rozetRengi) ?: renk(R.color.metin_soluk))
            val sonraki = ozet.sonrakiRozet
            if (sonraki == null) {
                b.pbRozet.setProgressCompat(100, true)
                b.tvIlerleme.text = "En üst seviyeye ulaştın 🎉"
            } else {
                val onceki = ozet.rozet?.esikYuvaKaydi ?: 0
                val yuzde = ((ozet.yuvaKayitToplam - onceki) * 100 / (sonraki.esikYuvaKaydi - onceki)).coerceIn(0, 100)
                b.pbRozet.setProgressCompat(yuzde, true)
                b.tvIlerleme.text = "${sonraki.etiket} rozete ${ozet.sonrakiRozeteKalan} kayıt kaldı · ${ozet.yuvaKayitToplam}/${sonraki.esikYuvaKaydi} kayıt"
            }

            // Rozet basamakları
            Rozet.entries.forEachIndexed { i, r ->
                val kazanildi = ozet.yuvaKayitToplam >= r.esikYuvaKaydi
                b.kutuBasamak.addView(TextView(requireContext()).apply {
                    text = "${if (kazanildi) "✓" else "○"} ${r.etiket}\n${r.esikYuvaKaydi} kayıt"
                    gravity = Gravity.CENTER; textSize = 13f; setPadding(8, 16, 8, 16)
                    setTypeface(typeface, if (kazanildi) Typeface.BOLD else Typeface.NORMAL)
                    setTextColor(if (kazanildi) Color.WHITE else renk(R.color.metin_soluk))
                    background = GradientDrawable().apply {
                        cornerRadius = 24f
                        if (kazanildi) setColor(rozetRengi(r)) else { setColor(Color.TRANSPARENT); setStroke(3, renk(R.color.kum_cizgi)) }
                    }
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { if (i > 0) marginStart = 16 }
                })
            }

            // Son puan hareketleri
            if (detay.sonHareketler.isEmpty()) b.kutuHareket.addView(soluk("Henüz puan hareketi yok."))
            detay.sonHareketler.forEach { b.kutuHareket.addView(hareketSatiri(it)) }

            // Liderlik tablosu
            b.tvLiderAlt.text = "Tüm roller tek sıralamada · ${detay.toplamKatilimci} katılımcı"
            detay.ilkler.forEach { b.kutuLider.addView(liderSatiri(it, it.kullaniciId == oturum.kullaniciId)) }
            val kendi = detay.kendi
            when {
                kendi == null -> b.kutuLider.addView(soluk("Sıralamaya girmek için ilk puanını kazan (ör. bir yuva kaydı ekle)."))
                detay.ilkler.none { it.kullaniciId == kendi.kullaniciId } -> {
                    b.kutuLider.addView(soluk("⋯").apply { gravity = Gravity.CENTER })
                    b.kutuLider.addView(liderSatiri(kendi, true))
                }
            }

            b.btnSertifika.setOnClickListener {
                b.btnSertifika.isEnabled = false
                viewLifecycleOwner.lifecycleScope.launch {
                    val dosya = try {
                        withContext(Dispatchers.IO) { PdfUretici.katkiSertifikasi(requireContext(), ozet) }
                    } catch (e: Exception) {
                        android.util.Log.e("PdfUretici", getString(R.string.hata_sertifika), e)
                        android.widget.Toast.makeText(requireContext(), getString(R.string.hata_sertifika), android.widget.Toast.LENGTH_SHORT).show()
                        b.btnSertifika.isEnabled = true; return@launch
                    }
                    PdfOnizlemeDialog.ac(dosya, "Katkı Sertifikası").show(parentFragmentManager, "pdf")
                    dismiss()
                }
            }
        }
    }

    private fun liderSatiri(s: LiderSatiri, ben: Boolean): View = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        setPadding(24, 18, 24, 18)
        background = GradientDrawable().apply { cornerRadius = 20f; setColor(if (ben) renk(R.color.kart_turkuaz_son) else Color.TRANSPARENT); if (ben) setStroke(3, renk(R.color.turkuaz)) }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 6 }
        val madalya = when (s.sira) { 1 -> "🥇"; 2 -> "🥈"; 3 -> "🥉"; else -> "#${s.sira}" }
        addView(TextView(context).apply { text = madalya; textSize = 15f; setTypeface(typeface, Typeface.BOLD); setTextColor(renk(R.color.deniz)); minWidth = 96 })
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            addView(TextView(context).apply {
                text = s.ad + if (ben) " (sen)" else ""
                textSize = 15f; setTypeface(typeface, Typeface.BOLD); setTextColor(renk(R.color.metin))
            })
            addView(TextView(context).apply {
                text = (if (ben) s.email else maskele(s.email)) + (s.rozet?.let { " · ${rozetEmoji(it)} ${it.etiket}" } ?: "")
                textSize = 12f; setTextColor(renk(R.color.metin_soluk))
            })
        })
        addView(TextView(context).apply { text = "${s.puan} puan"; textSize = 14f; setTypeface(typeface, Typeface.BOLD); setTextColor(renk(R.color.lacivert)) })
    }

    private fun hareketSatiri(p: KullaniciPuani): View = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.HORIZONTAL; setPadding(4, 10, 4, 10)
        addView(TextView(context).apply {
            text = "${sebepEtiketi(p.sebep)}\n${SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr")).format(Date(p.olusturulma))}"
            textSize = 13f; setTextColor(renk(R.color.metin))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        addView(TextView(context).apply {
            text = (if (p.puan > 0) "+" else "") + p.puan
            textSize = 15f; setTypeface(typeface, Typeface.BOLD)
            setTextColor(renk(if (p.puan > 0) R.color.basari else R.color.hata))
        })
    }

    private fun soluk(metin: String) = TextView(requireContext()).apply { text = metin; textSize = 13f; setTextColor(renk(R.color.metin_soluk)); setPadding(4, 8, 4, 8) }
    private fun renk(id: Int) = ContextCompat.getColor(requireContext(), id)
    private fun hap(renk: Int) = GradientDrawable().apply { cornerRadius = 999f; setColor(renk) }

    override fun onDestroyView() { super.onDestroyView(); _b = null }

    companion object {
        fun rozetEmoji(r: Rozet) = when (r) { Rozet.BRONZ -> "🥉"; Rozet.GUMUS -> "🥈"; Rozet.ALTIN -> "🥇" }
        fun rozetRengi(r: Rozet) = Color.parseColor(when (r) { Rozet.BRONZ -> "#CD7F32"; Rozet.GUMUS -> "#9AA5AD"; Rozet.ALTIN -> "#D4A72C" })

        /** Başkalarının e-postası tam gösterilmez: "gonullu1@caretta.com" → "gon***@caretta.com". */
        fun maskele(email: String): String {
            val at = email.indexOf('@')
            if (at <= 0) return email
            return email.take(minOf(3, at)) + "***" + email.substring(at)
        }

        fun sebepEtiketi(sebep: String) = when (sebep) {
            "YUVA_KAYDI_EKLENDI" -> "Yuva kaydı eklendi"
            "HARITADAN_KONUM_SECILDI" -> "Haritadan konum bonusu"
            "KAPANIS_KANITI_YUKLENDI" -> "Kapanış kanıtı yüklendi"
            "YUVA_KAYDI_SILINDI" -> "Yuva kaydı silindi"
            "HARITA_BONUSU_GERI_ALINDI" -> "Harita bonusu geri alındı"
            "YUVA_KAYDI_GERI_ALINDI" -> "Silinen kayıt geri alındı"
            else -> sebep.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
        }
    }
}
