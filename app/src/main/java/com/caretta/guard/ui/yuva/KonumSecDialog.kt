package com.caretta.guard.ui.yuva

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.R
import com.caretta.guard.databinding.DialogKonumSecBinding
import com.caretta.guard.domain.KonumKalitesi
import com.caretta.guard.util.KonumAlici
import com.caretta.guard.util.haversineKm
import kotlinx.coroutines.launch
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

/**
 * Tam ekran harita: kullanıcı dokunduğu noktayı seçer, "Konumu Kullan" ile koordinat forma döner.
 *
 * Konum izni varsa kullanıcının gerçek yeri her zaman mavi nokta + GPS hata payı halkasıyla çizilir (web'deki
 * "harita GPS konumunda açılır" davranışının karşılığı). Böylece seçilen kırmızı işaretin, bulunduğun yere göre
 * nerede olduğu görülür ve aradaki mesafe yazılır. Formda "GPS ile konumum"a basıldığında bu ekran GPS noktasıyla
 * açılır: kullanıcı konumun doğru olduğunu harita üzerinde teyit eder ya da yuvanın gerçek yerine dokunur.
 */
class KonumSecDialog : DialogFragment() {
    private var _b: DialogKonumSecBinding? = null
    private val b get() = _b!!
    private var secili: GeoPoint? = null
    private var isaret: Marker? = null
    private var buradasin: Marker? = null
    private var halka: Polygon? = null
    private var benimKonum: GeoPoint? = null
    private var benimDogruluk: Float? = null
    private val konumIzni = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.any { it }) konumumaGit(true)
        else _b?.tvKonumOzet?.text = getString(R.string.konum_sec_izin_yok)
    }

    override fun getTheme() = R.style.Tema_TamEkranDialog

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = DialogKonumSecBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val baslangic = GeoPoint(arguments?.getDouble(ARG_LAT, 36.75) ?: 36.75, arguments?.getDouble(ARG_LON, 30.9) ?: 30.9)
        val varMi = arguments?.getBoolean(ARG_VAR, false) == true
        val gpsDogruluk = arguments?.getFloat(ARG_GPS_DOGRULUK, -1f)?.takeIf { it > 0f }
        b.mapSec.setTileSource(TileSourceFactory.MAPNIK)
        com.caretta.guard.ui.ortak.HaritaTemasi.uygula(b.mapSec)
        b.mapSec.setMultiTouchControls(true)
        b.mapSec.controller.setZoom(if (gpsDogruluk != null) 17.0 else if (varMi) 14.0 else 9.0)
        b.mapSec.controller.setCenter(baslangic)
        b.mapSec.overlays.add(MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean { noktaKoy(p); return true }
            override fun longPressHelper(p: GeoPoint) = false
        }))

        when {
            // Formdan GPS ölçümüyle gelindi: konum zaten biliniyor, yeniden ölçmeden mavi nokta + halka çizilir
            gpsDogruluk != null -> {
                benimKonumuCiz(baslangic, gpsDogruluk)
                noktaKoy(baslangic)
                b.tvKonumOzet.text = getString(R.string.konum_sec_gps_kontrol, KonumKalitesi.dogrulukMetni(gpsDogruluk))
            }
            varMi -> {
                noktaKoy(baslangic)
                if (KonumAlici.izinVarMi(requireContext())) konumumaGit(mesajGoster = false, haritayiTasi = false)
            }
            // Formda henüz konum yoksa ve izin zaten verilmişse harita kullanıcının bulunduğu yerde açılır (izin burada sorulmaz)
            KonumAlici.izinVarMi(requireContext()) -> konumumaGit(false)
        }
        b.btnKonumum.setOnClickListener {
            if (KonumAlici.izinVarMi(requireContext())) konumumaGit(true) else konumIzni.launch(KonumAlici.IZINLER)
        }
        b.btnVazgec.setOnClickListener { dismiss() }
        b.btnKonumuKullan.setOnClickListener {
            val p = secili ?: return@setOnClickListener
            setFragmentResult(SONUC, bundleOf(ARG_LAT to p.latitude, ARG_LON to p.longitude))
            dismiss()
        }
    }

    /** Mevcut konumu ölçer, mavi nokta + doğruluk halkası çizer; seçim yine kullanıcının dokunuşuyla yapılır. */
    private fun konumumaGit(mesajGoster: Boolean, haritayiTasi: Boolean = true) {
        b.btnKonumum.isEnabled = false
        val oncekiMetin = b.tvKonumOzet.text
        if (mesajGoster) b.tvKonumOzet.text = getString(R.string.konum_aliniyor)   // 15 sn'ye kadar sürebilir: kullanıcı beklediğini bilsin
        val ctx = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            // İzin bu arada geri alınırsa / sağlayıcı hata verirse çökme yerine "alınamadı" mesajı
            val sonuc = try { KonumAlici.mevcutKonum(ctx, canliOlcum = mesajGoster) }
                catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (e: Exception) { KonumAlici.Sonuc.ZamanAsimi }
            val bb = _b ?: return@launch
            bb.btnKonumum.isEnabled = true
            if (sonuc is KonumAlici.Sonuc.Basarili) {
                val p = GeoPoint(sonuc.konum.latitude, sonuc.konum.longitude)
                benimKonumuCiz(p, sonuc.konum.accuracy)
                if (haritayiTasi) {
                    bb.mapSec.controller.setZoom(17.0)
                    bb.mapSec.controller.animateTo(p)
                }
                // "Konumum"a basıldı ve henüz seçim yoksa işaret bulunduğun yere konur (mesafe 0, "Konumu Kullan" açılır)
                if (secili == null && mesajGoster) noktaKoy(p)
                if (secili == null) bb.tvKonumOzet.text = getString(R.string.konum_sec_mavi, KonumKalitesi.dogrulukMetni(sonuc.konum.accuracy))
                else ozetiYaz()
            } else if (mesajGoster) {
                bb.tvKonumOzet.text = getString(when (sonuc) {
                    KonumAlici.Sonuc.KonumKapali -> R.string.konum_sec_kapali
                    KonumAlici.Sonuc.IzinYok -> R.string.konum_sec_izin_yok
                    else -> R.string.konum_sec_alinamadi
                })
            } else bb.tvKonumOzet.text = oncekiMetin
        }
    }

    /** "Buradasın" mavi noktası ve GPS hata payını gösteren yarı saydam halka (yarıçap = doğruluk, metre). */
    private fun benimKonumuCiz(p: GeoPoint, dogruluk: Float) {
        benimKonum = p; benimDogruluk = dogruluk
        halka?.let { b.mapSec.overlays.remove(it) }
        buradasin?.let { b.mapSec.overlays.remove(it) }
        halka = Polygon(b.mapSec).apply {
            points = Polygon.pointsAsCircle(p, dogruluk.coerceAtLeast(5f).toDouble())
            fillPaint.color = Color.argb(50, 47, 128, 237)
            outlinePaint.color = Color.argb(160, 47, 128, 237)
            outlinePaint.strokeWidth = 3f
            setOnClickListener { _, _, _ -> false }   // dokunuş haritaya geçsin (nokta seçimi engellenmesin)
        }
        buradasin = Marker(b.mapSec).apply {
            position = p; setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = ContextCompat.getDrawable(requireContext(), R.drawable.bg_buradasin)
            setOnMarkerClickListener { _, _ -> true }
        }
        // Halka ve mavi nokta, seçilen kırmızı işaretin altında kalsın
        val idx = isaret?.let { b.mapSec.overlays.indexOf(it) }?.takeIf { it >= 0 } ?: b.mapSec.overlays.size
        b.mapSec.overlays.add(idx, buradasin)
        b.mapSec.overlays.add(idx, halka)
        b.mapSec.invalidate()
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
        ozetiYaz()
        b.btnKonumuKullan.isEnabled = true
    }

    /** Seçilen koordinat + (konumun biliniyorsa) bulunduğun yere uzaklık; uzaksa kullanıcı yanlış yere dokunduğunu fark eder. */
    private fun ozetiYaz() {
        val p = secili ?: return
        var metin = getString(R.string.konum_sec_secilen, p.latitude, p.longitude)
        benimKonum?.let { ben ->
            val metre = haversineKm(ben.latitude, ben.longitude, p.latitude, p.longitude) * 1000
            if (metre >= 1) metin += getString(R.string.konum_sec_mesafe, KonumKalitesi.mesafeMetni(metre, resources.configuration.locales[0]))
        }
        if (KonumAlici.yalnizcaYaklasikMi(requireContext())) metin += "\n" + getString(R.string.konum_kaba_uyari)
        b.tvKonumOzet.text = metin
    }

    override fun onResume() { super.onResume(); _b?.mapSec?.onResume() }
    override fun onPause() { _b?.mapSec?.onPause(); super.onPause() }
    override fun onDestroyView() { _b?.mapSec?.onDetach(); super.onDestroyView(); _b = null }

    companion object {
        const val SONUC = "konum_sec_sonuc"
        const val ARG_LAT = "lat"; const val ARG_LON = "lon"; private const val ARG_VAR = "var"
        private const val ARG_GPS_DOGRULUK = "gps_dogruluk"

        fun ac(lat: Double?, lon: Double?) = KonumSecDialog().apply {
            arguments = Bundle().apply {
                if (lat != null && lon != null) { putDouble(ARG_LAT, lat); putDouble(ARG_LON, lon); putBoolean(ARG_VAR, true) }
            }
        }

        /** GPS ölçümünü haritada teyit ettirmek için: kırmızı işaret GPS noktasında, mavi halka ölçümün hata payı. */
        fun gpsKontrol(lat: Double, lon: Double, dogruluk: Float) = KonumSecDialog().apply {
            arguments = Bundle().apply {
                putDouble(ARG_LAT, lat); putDouble(ARG_LON, lon); putBoolean(ARG_VAR, true); putFloat(ARG_GPS_DOGRULUK, dogruluk)
            }
        }
    }
}
