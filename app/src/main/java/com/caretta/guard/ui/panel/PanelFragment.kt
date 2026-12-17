package com.caretta.guard.ui.panel

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.caretta.guard.data.model.YuvaDurumu
import com.caretta.guard.databinding.FragmentPanelBinding
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo

class PanelFragment : Fragment() {
    private var _b: FragmentPanelBinding? = null
    private val b get() = _b!!
    private val vm: PanelViewModel by viewModels { PanelViewModel.Factory(repo, oturum.kullaniciId) }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentPanelBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        vm.ozet.observe(viewLifecycleOwner) { o ->
            if (o == null) return@observe
            b.tvSelam.text = "Merhaba, ${o.user.ad.substringBefore(" ")}"
            b.tvRol.text = o.user.rol.etiket + (o.otel?.let { " • ${it.ad}" } ?: "")
            b.tvYuvaSayisi.text = o.yuvaKayitToplam.toString()
            b.tvPuan.text = o.toplamPuan.toString()
            b.tvRozet.text = o.rozet?.etiket ?: "Henüz yok"
            b.tvRozetHedef.text = when {
                o.sonrakiRozet == null -> "En yüksek rozete ulaştınız 🎉"
                else -> "${o.sonrakiRozet.etiket} rozete ${o.sonrakiRozeteKalan} kayıt kaldı"
            }
            // Durum dağılımı (basit yatay çubuklar; Faz 3'te geliştirilecek)
            val toplam = maxOf(1, o.yuvaKayitToplam)
            fun cubuk(d: YuvaDurumu) = (o.durumDagilimi[d] ?: 0)
            b.pbAktif.progress = cubuk(YuvaDurumu.AKTIF) * 100 / toplam
            b.pbCikis.progress = cubuk(YuvaDurumu.CIKIS_YAPTI) * 100 / toplam
            b.pbRisk.progress = cubuk(YuvaDurumu.RISK_ALTINDA) * 100 / toplam
            b.tvAktif.text = "Aktif: ${cubuk(YuvaDurumu.AKTIF)}"
            b.tvCikis.text = "Çıkış yaptı: ${cubuk(YuvaDurumu.CIKIS_YAPTI)}"
            b.tvRisk.text = "Risk altında: ${cubuk(YuvaDurumu.RISK_ALTINDA)}"

            val uyum = o.uyumOrani
            b.kartUyum.visibility = if (uyum == null) View.GONE else View.VISIBLE
            if (uyum != null) {
                b.tvUyum.text = "%" + uyum.toInt()
                b.pbUyum.progress = uyum.toInt()
                b.tvUyumAlt.text = "Son 30 günde ${o.kanitGunSayisi} gün kanıt yüklendi" +
                    if (o.bugunKanitVarMi == true) " • bugün ✓" else " • bugün henüz yüklenmedi"
            }
        }
    }

    override fun onResume() { super.onResume(); vm.yenile() }
    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
