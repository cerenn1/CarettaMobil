package com.caretta.guard.ui.kapanis

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.R
import com.caretta.guard.databinding.FragmentKapanisBinding
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo
import com.caretta.guard.util.Tarih
import kotlinx.coroutines.launch

/** Web'deki "Otel Kapanış Kanıtı Paneli": halka uyum göstergesi + bugünün durumu. */
class KapanisFragment : Fragment() {
    private var _b: FragmentKapanisBinding? = null
    private val b get() = _b!!

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentKapanisBinding.inflate(i, c, false)
        return b.root
    }

    override fun onResume() {
        super.onResume()
        viewLifecycleOwner.lifecycleScope.launch {
            val o = repo.panelOzeti(oturum.kullaniciId) ?: return@launch
            val uyum = o.uyumOrani ?: return@launch
            val renk = ContextCompat.getColor(requireContext(), if (uyum >= 90) R.color.basari else if (uyum >= 70) R.color.uyari else R.color.hata)
            b.tvOtel.text = o.otel?.ad.orEmpty()
            b.gauge.setProgressCompat(uyum.toInt(), true)
            b.gauge.setIndicatorColor(renk)
            b.tvGauge.text = "%" + uyum.toInt()
            b.tvDetay.text = "${Tarih.goster(Tarih.gunOnce(29))} – ${Tarih.goster(Tarih.bugun())} · 30 günde ${o.kanitGunSayisi} gün kanıt"
            val yuklendi = o.bugunKanitVarMi == true
            b.tvBugun.text = if (yuklendi) "✓ Bugün kanıt yüklendi" else "⚠ Bugün kanıt bekleniyor"
            b.tvBugun.setTextColor(ContextCompat.getColor(requireContext(), if (yuklendi) R.color.beyaz else R.color.metin))
            b.tvBugun.background = GradientDrawable().apply {
                cornerRadius = 999f
                setColor(ContextCompat.getColor(requireContext(), if (yuklendi) R.color.adacayi else R.color.mercan))
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
