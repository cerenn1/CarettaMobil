package com.caretta.guard.ui.panel

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.caretta.guard.util.PdfUretici
import com.caretta.guard.ui.rapor.PdfOnizlemeDialog
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.caretta.guard.R
import com.caretta.guard.data.model.Rol
import com.caretta.guard.data.model.Rozet
import com.caretta.guard.data.repository.PanelOzeti
import com.caretta.guard.domain.RiskUyarisi
import com.caretta.guard.databinding.FragmentPanelBinding
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo
import com.caretta.guard.util.Tarih
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Web'deki "Ana Panel": Hesabım / Puan ve Rozet / Uyum Durumu (yalnız otel çalışanı) / Yuva Kayıtları kartları. */
class PanelFragment : Fragment() {
    private var _b: FragmentPanelBinding? = null
    private val b get() = _b!!
    private val vm: PanelViewModel by viewModels { PanelViewModel.Factory(repo, oturum.kullaniciId) }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentPanelBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        vm.ozet.observe(viewLifecycleOwner) { o -> if (o != null) goster(o) }
    }

    private fun renk(id: Int) = ContextCompat.getColor(requireContext(), id)

    /** Web'deki esikSinifi ile aynı eşikler: >=90 yüksek, >=70 orta, altı düşük. */
    private fun uyumRengi(oran: Double) = renk(if (oran >= 90) R.color.basari else if (oran >= 70) R.color.uyari else R.color.hata)

    private fun pill(renk: Int) = GradientDrawable().apply { cornerRadius = 999f; setColor(renk) }

    private fun goster(o: PanelOzeti) {
        b.tvEmailEtiket.text = o.user.email
        b.tvEmail.text = o.user.email
        b.tvRol.text = o.user.rol.etiket
        b.satirOtel.visibility = if (o.otel != null) View.VISIBLE else View.GONE
        b.tvOtel.text = o.otel?.ad.orEmpty()
        riskKarti(o)

        // Puan ve rozet
        b.tvPuan.text = "${o.toplamPuan} puan"
        if (o.rozet != null) {
            b.tvRozet.visibility = View.VISIBLE; b.tvRozetYok.visibility = View.GONE
            b.tvRozet.text = when (o.rozet) { Rozet.BRONZ -> "🥉 Bronz Rozet"; Rozet.GUMUS -> "🥈 Gümüş Rozet"; Rozet.ALTIN -> "🥇 Altın Rozet" }
            b.tvRozet.background = pill(android.graphics.Color.parseColor(when (o.rozet) { Rozet.BRONZ -> "#CD7F32"; Rozet.GUMUS -> "#9AA5AD"; Rozet.ALTIN -> "#D4A72C" }))
        } else {
            b.tvRozet.visibility = View.GONE; b.tvRozetYok.visibility = View.VISIBLE
            b.tvRozetYok.text = "Henüz rozet yok · Bronz rozete ${o.sonrakiRozeteKalan} kayıt kaldı"
        }
        b.kartPuan.setOnClickListener { PuanDetaySheet().show(childFragmentManager, "puanDetay") }

        // Uyum kartı sadece otel çalışanında
        val uyum = o.uyumOrani
        b.kartUyum.visibility = if (uyum != null && o.user.rol == Rol.OTEL_CALISANI) View.VISIBLE else View.GONE
        if (uyum != null) {
            b.tvUyumOran.text = "%" + "%.1f".format(uyum)
            b.tvUyumOran.setTextColor(uyumRengi(uyum))
            b.pbUyum.setProgressCompat(uyum.toInt(), true)
            b.pbUyum.setIndicatorColor(uyumRengi(uyum))
            b.tvUyumDetay.text = "${Tarih.goster(Tarih.gunOnce(29))} – ${Tarih.goster(Tarih.bugun())} · 30 günde ${o.kanitGunSayisi} gün kanıt"
            val yuklendi = o.bugunKanitVarMi == true
            b.tvBugun.text = if (yuklendi) "✓ Bugün kanıt yüklendi" else "⚠ Bugün kanıt bekleniyor"
            b.tvBugun.setTextColor(if (yuklendi) renk(R.color.beyaz) else renk(R.color.metin))
            b.tvBugun.background = pill(renk(if (yuklendi) R.color.adacayi else R.color.mercan))
        }

        // Yuva kayıtları
        b.tvYuvaSayi.text = o.yuvaKayitToplam.toString()
        val son = o.sonYuvaKaydi
        b.tvYuvaDetay.text = if (son != null) "Son kayıt: ${Tarih.goster(son.tarih)} · ${son.durum.etiket}"
        else "Sahada gözlemlediğin yuvaları kaydederek başla."
    }

    /** Risk uyarı kartı: maddeler önem sırasıyla; buton kullanıcıyı sorunu çözeceği sekmeye götürür. */
    private fun riskKarti(o: PanelOzeti) {
        val r = o.riskUyarisi
        b.kartRisk.visibility = if (r != null) View.VISIBLE else View.GONE
        if (r == null) return
        val kritik = r.seviye == RiskUyarisi.Seviye.KRITIK
        b.kartRisk.setBackgroundResource(if (kritik) R.drawable.bg_kart_risk_kritik else R.drawable.bg_kart_risk_uyari)
        b.tvRiskBaslik.text = (if (kritik) "⛔ " else "⚠ ") + r.baslik
        b.tvRiskBaslik.setTextColor(renk(if (kritik) R.color.hata else R.color.uyari))
        b.kutuRiskMadde.removeAllViews()
        r.maddeler.forEach { m ->
            b.kutuRiskMadde.addView(android.widget.TextView(requireContext()).apply {
                text = "• " + m.metin
                textSize = 14f
                setTextColor(renk(R.color.metin))
                setPadding(0, 4, 0, 4)
            })
        }
        // Yönetici + SLA sorunu → Kararlar; çalışan → Otel Paneli (kanıt yükleme); yönetici + kanıt sorunu → Yönetim
        val slaSorunu = r.maddeler.any { it.tur == RiskUyarisi.Tur.SLA }
        val (hedef, etiket) = when {
            o.user.rol == Rol.OTEL_YONETICISI && slaSorunu -> R.id.kararFragment to "Kararlara Git →"
            o.user.rol == Rol.OTEL_YONETICISI -> R.id.yoneticiFragment to "Yönetime Git →"
            else -> R.id.kapanisFragment to "Kanıt Yükle →"
        }
        b.btnRiskAksiyon.text = etiket
        b.btnRiskAksiyon.setOnClickListener {
            requireActivity().findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNav).selectedItemId = hedef
        }
    }

    override fun onResume() { super.onResume(); vm.yenile() }
    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
