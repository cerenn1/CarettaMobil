package com.caretta.guard.ui.yuva

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import com.caretta.guard.R
import com.caretta.guard.databinding.DialogKonumSecBinding
import com.caretta.guard.domain.KonumKalitesi
import com.caretta.guard.util.KonumAlici
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

/** Tam ekran harita: kullanıcı dokunduğu noktayı seçer, "Konumu Kullan" ile koordinat forma döner. */
class KonumSecDialog : DialogFragment() {
    private var _b: DialogKonumSecBinding? = null
    private val b get() = _b!!
    private var secili: GeoPoint? = null
    private var isaret: Marker? = null
    private var buradasin: Marker? = null
    private val konumIzni = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.any { it }) konumumaGit(true)
        else b.tvKonumOzet.text = "Konum izni verilmedi — haritada yuvanın yerine dokunarak seçebilirsin."
    }

    override fun getTheme() = R.style.Tema_TamEkranDialog

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = DialogKonumSecBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val baslangic = GeoPoint(arguments?.getDouble(ARG_LAT, 36.75) ?: 36.75, arguments?.getDouble(ARG_LON, 30.9) ?: 30.9)
        val varMi = arguments?.getBoolean(ARG_VAR, false) == true
        b.mapSec.setTileSource(TileSourceFactory.MAPNIK)
        com.caretta.guard.ui.ortak.HaritaTemasi.uygula(b.mapSec)
        b.mapSec.setMultiTouchControls(true)
        b.mapSec.controller.setZoom(if (varMi) 14.0 else 9.0)
        b.mapSec.controller.setCenter(baslangic)
        if (varMi) noktaKoy(baslangic)
        // Formda henüz konum yoksa ve izin zaten verilmişse harita kullanıcının bulunduğu yerde açılır (izin burada sorulmaz)
        else if (KonumAlici.izinVarMi(requireContext())) konumumaGit(false)
        b.btnKonumum.setOnClickListener {
            if (KonumAlici.izinVarMi(requireContext())) konumumaGit(true) else konumIzni.launch(KonumAlici.IZINLER)
        }

        b.mapSec.overlays.add(0, MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean { noktaKoy(p); return true }
            override fun longPressHelper(p: GeoPoint) = false
        }))
        b.btnVazgec.setOnClickListener { dismiss() }
        b.btnKonumuKullan.setOnClickListener {
            val p = secili ?: return@setOnClickListener
            setFragmentResult(SONUC, bundleOf(ARG_LAT to p.latitude, ARG_LON to p.longitude))
            dismiss()
        }
    }

    /** Haritayı mevcut konuma taşır ve mavi "Buradasın" noktası koyar; seçim yine kullanıcının dokunuşuyla yapılır. */
    private fun konumumaGit(mesajGoster: Boolean) {
        b.btnKonumum.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            val sonuc = KonumAlici.mevcutKonum(requireContext())
            val bb = _b ?: return@launch
            bb.btnKonumum.isEnabled = true
            if (sonuc is KonumAlici.Sonuc.Basarili) {
                val p = GeoPoint(sonuc.konum.latitude, sonuc.konum.longitude)
                buradasin?.let { bb.mapSec.overlays.remove(it) }
                buradasin = Marker(bb.mapSec).apply {
                    position = p; setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = ContextCompat.getDrawable(requireContext(), R.drawable.bg_buradasin)
                    setOnMarkerClickListener { _, _ -> true }
                }
                bb.mapSec.overlays.add(buradasin)
                bb.mapSec.controller.setZoom(16.0)
                bb.mapSec.controller.animateTo(p)
                if (secili == null) bb.tvKonumOzet.text = "Mavi nokta bulunduğun yer (${KonumKalitesi.dogrulukMetni(sonuc.konum.accuracy)}). Yuvanın tam yerine dokun."
            } else if (mesajGoster) {
                bb.tvKonumOzet.text = when (sonuc) {
                    KonumAlici.Sonuc.KonumKapali -> "Cihazın konum servisi kapalı — haritada dokunarak seçebilirsin."
                    else -> "Konum alınamadı — haritada dokunarak seçebilirsin."
                }
            }
        }
    }

    private fun noktaKoy(p: GeoPoint) {
        secili = p
        isaret?.let { b.mapSec.overlays.remove(it) }
        isaret = Marker(b.mapSec).apply {
            position = p; setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            icon = DrawableCompat.wrap(ContextCompat.getDrawable(requireContext(), R.drawable.ic_isaret)!!.mutate()).also {
                DrawableCompat.setTint(it, ContextCompat.getColor(requireContext(), R.color.mercan)) }
            setOnMarkerClickListener { _, _ -> true }
        }
        b.mapSec.overlays.add(isaret)
        b.mapSec.invalidate()
        b.tvKonumOzet.text = "Seçilen konum: %.5f, %.5f".format(java.util.Locale.US, p.latitude, p.longitude)
        b.btnKonumuKullan.isEnabled = true
    }

    override fun onResume() { super.onResume(); _b?.mapSec?.onResume() }
    override fun onPause() { _b?.mapSec?.onPause(); super.onPause() }
    override fun onDestroyView() { _b?.mapSec?.onDetach(); super.onDestroyView(); _b = null }

    companion object {
        const val SONUC = "konum_sec_sonuc"
        const val ARG_LAT = "lat"; const val ARG_LON = "lon"; private const val ARG_VAR = "var"
        fun ac(lat: Double?, lon: Double?) = KonumSecDialog().apply {
            arguments = Bundle().apply {
                if (lat != null && lon != null) { putDouble(ARG_LAT, lat); putDouble(ARG_LON, lon); putBoolean(ARG_VAR, true) }
            }
        }
    }
}
