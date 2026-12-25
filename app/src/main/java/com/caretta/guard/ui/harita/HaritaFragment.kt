package com.caretta.guard.ui.harita

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.fragment.app.Fragment
import com.caretta.guard.R
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.data.model.Otel
import com.caretta.guard.data.model.Rol
import com.caretta.guard.data.model.YuvaDurumu
import kotlinx.coroutines.launch
import com.caretta.guard.data.model.YuvaKaydi
import com.caretta.guard.databinding.FragmentHaritaBinding
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo
import com.caretta.guard.util.Tarih
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker

/** Kullanıcının tüm yuva kayıtlarını OpenStreetMap üzerinde, duruma göre renkli işaretçilerle gösterir. */
class HaritaFragment : Fragment() {
    private var _b: FragmentHaritaBinding? = null
    private val b get() = _b!!

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentHaritaBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.map.setTileSource(TileSourceFactory.MAPNIK)
        com.caretta.guard.ui.ortak.HaritaTemasi.uygula(b.map)
        b.map.setMultiTouchControls(true)
        b.map.minZoomLevel = 4.0
        // Antalya kıyısı: kayıt yoksa harita buradan açılır.
        b.map.controller.setZoom(9.0)
        b.map.controller.setCenter(GeoPoint(36.75, 30.9))
        // Harita bir kaydırma kapsayıcısı içinde değil ama yine de dokunuşları kendisine alsın.
        b.map.setOnTouchListener { v, _ -> v.parent.requestDisallowInterceptTouchEvent(true); false }
        // Otel personelinde otel işaretçisi ve çevredeki (7 km) kayıtlar da gösterilir; gözlemcide yalnızca kendi kayıtları.
        viewLifecycleOwner.lifecycleScope.launch {
            otel = repo.kullaniciGetir(oturum.kullaniciId)?.takeIf { it.rol != Rol.KULLANICI }?.otelId?.let { repo.otelGetir(it) }
            cevre = otel?.let { repo.otelCevresiKayitlari(it) }.orEmpty()
            repo.yuvaKayitlari(oturum.kullaniciId).observe(viewLifecycleOwner) { kendi = it; cizIsaretciler() }
        }
    }

    private var otel: Otel? = null
    private var cevre: List<YuvaKaydi> = emptyList()
    private var kendi: List<YuvaKaydi> = emptyList()

    private fun cizIsaretciler() {
        if (_b == null) return
        val liste = (kendi + cevre).distinctBy { it.id }
        b.map.overlays.clear()
        otel?.let { o ->
            b.map.overlays.add(Marker(b.map).apply {
                position = GeoPoint(o.latitude, o.longitude); setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = DrawableCompat.wrap(ContextCompat.getDrawable(requireContext(), R.drawable.ic_isaret)!!.mutate()).also {
                    DrawableCompat.setTint(it, ContextCompat.getColor(requireContext(), R.color.deniz_koyu_sabit)) }
                title = "🏨 ${o.ad}"; snippet = "${o.bolge} · otelinizin konumu"
            })
        }
        liste.forEach { k ->
            b.map.overlays.add(Marker(b.map).apply {
                position = GeoPoint(k.latitude, k.longitude)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = isaret(k.durum)
                title = "${k.durum.etiket} · ${Tarih.goster(k.tarih)}"
                snippet = listOfNotNull(k.bolge, k.notlar).joinToString("\n")
            })
        }
        b.map.invalidate()
        b.tvHaritaOzet.text = if (liste.isEmpty()) "Henüz haritada gösterilecek kayıt yok." else "${liste.size} kayıt" + (if (otel != null) " · otel çevresi (7 km)" else "") + " · işaretçiye dokun"
        if (liste.isNotEmpty()) {
            b.map.post {
                if (liste.size == 1) {
                    b.map.controller.setZoom(14.0); b.map.controller.setCenter(GeoPoint(liste[0].latitude, liste[0].longitude))
                } else {
                    val kutu = BoundingBox.fromGeoPoints(liste.map { GeoPoint(it.latitude, it.longitude) })
                    b.map.zoomToBoundingBox(kutu, false, 120)
                }
            }
        }
    }

    /** Duruma göre renklendirilmiş iğne: Aktif turkuaz, Çıkış Yaptı yeşil, Risk Altında kırmızı. */
    private fun isaret(d: YuvaDurumu) = DrawableCompat.wrap(ContextCompat.getDrawable(requireContext(), R.drawable.ic_isaret)!!.mutate()).also {
        DrawableCompat.setTint(it, ContextCompat.getColor(requireContext(), when (d) {
            YuvaDurumu.AKTIF -> R.color.turkuaz_koyu
            YuvaDurumu.CIKIS_YAPTI -> R.color.basari
            YuvaDurumu.RISK_ALTINDA -> R.color.hata
        }))
    }

    override fun onResume() { super.onResume(); b.map.onResume() }
    override fun onPause() { b.map.onPause(); super.onPause() }
    override fun onDestroyView() { b.map.onDetach(); super.onDestroyView(); _b = null }
}
