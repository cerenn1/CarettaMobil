package com.caretta.guard.ui.yuva

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.R
import com.caretta.guard.data.model.Bolgeler
import com.caretta.guard.data.model.YuvaDurumu
import com.caretta.guard.databinding.SheetYuvaFormBinding
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo
import com.caretta.guard.util.FotografHatasi
import com.caretta.guard.util.FotografYardimcisi
import com.caretta.guard.util.KonumAlici
import com.caretta.guard.domain.KonumKalitesi
import com.caretta.guard.util.Tarih
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/** Yuva ekleme / düzenleme formu. yuvaId verilirse mevcut kayıt düzenlenir, verilmezse yeni kayıt eklenir. */
class YuvaFormSheet : BottomSheetDialogFragment() {
    private var _b: SheetYuvaFormBinding? = null
    private val b get() = _b!!
    private var yuvaId: Long? = null
    private var durum = YuvaDurumu.AKTIF
    private var tarih = Tarih.bugun()
    private var fotoYol: String? = null   // kaydedilecek fotoğraf (özel klasörde, EXIF'i temizlenmiş)
    private var cekimUri: android.net.Uri? = null
    private val galeri = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) fotoSecildi(uri) }
    private val kamera = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.TakePicture()) { ok -> if (ok) cekimUri?.let { fotoSecildi(it) } }
    private var haritadan = false   // konum haritadan seçildiyse yeni kayıtta +5 bonus puan
    private val konumIzni = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { sonuc ->
        if (sonuc.values.any { it }) mevcutKonumuAl() else izinReddedildi()
    }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = SheetYuvaFormBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        yuvaId = arguments?.getLong(ARG_ID, -1L)?.takeIf { it != -1L }
        b.tvBaslik.text = if (yuvaId == null) "Yeni Yuva Kaydı" else "Kaydı Düzenle"
        b.btnKaydet.text = if (yuvaId == null) "Kaydı Ekle" else "Değişiklikleri Kaydet"

        // Hızlı konum: bölge seçince koordinatlar otomatik dolar (harita seçici ileride eklenecek).
        val adlar = listOf("Bölge seç (hızlı konum)…") + Bolgeler.liste.map { it.ad }
        b.spBolge.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, adlar)
        b.spBolge.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (pos == 0) return
                haritaBilgi(false)
                val bolge = Bolgeler.liste[pos - 1]
                b.etLat.setText("%.4f".format(java.util.Locale.US, bolge.lat))
                b.etLon.setText("%.4f".format(java.util.Locale.US, bolge.lon))
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        b.pillAktif.setOnClickListener { durumSec(YuvaDurumu.AKTIF) }
        b.pillCikis.setOnClickListener { durumSec(YuvaDurumu.CIKIS_YAPTI) }
        b.pillRisk.setOnClickListener { durumSec(YuvaDurumu.RISK_ALTINDA) }
        b.etTarih.setOnClickListener { tarihSec() }
        b.btnFotoGaleri.setOnClickListener { galeri.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        b.btnFotoCek.setOnClickListener {
            val klasor = java.io.File(requireContext().cacheDir, "foto").apply { mkdirs() }
            val uri = androidx.core.content.FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.fileprovider",
                java.io.File(klasor, "yuva_${System.currentTimeMillis()}.jpg"))
            cekimUri = uri; kamera.launch(uri)
        }
        b.btnFotoKaldir.setOnClickListener { fotoYol = null; fotoGoster() }
        parentFragmentManager.setFragmentResultListener(KonumSecDialog.SONUC, viewLifecycleOwner) { _, r ->
            b.etLat.setText("%.5f".format(java.util.Locale.US, r.getDouble(KonumSecDialog.ARG_LAT)))
            b.etLon.setText("%.5f".format(java.util.Locale.US, r.getDouble(KonumSecDialog.ARG_LON)))
            haritaBilgi(true)
        }
        b.btnMevcutKonum.setOnClickListener {
            if (KonumAlici.izinVarMi(requireContext())) mevcutKonumuAl() else konumIzni.launch(KonumAlici.IZINLER)
        }
        b.btnHaritadanSec.setOnClickListener {
            val lat = b.etLat.text.toString().replace(',', '.').toDoubleOrNull()
            val lon = b.etLon.text.toString().replace(',', '.').toDoubleOrNull()
            KonumSecDialog.ac(lat, lon).show(parentFragmentManager, "konumSec")
        }
        b.btnKaydet.setOnClickListener { kaydet() }

        val id = yuvaId
        if (id == null) {
            tarihGoster(); durumSec(YuvaDurumu.AKTIF)
        } else {
            viewLifecycleOwner.lifecycleScope.launch {
                val k = repo.yuvaGetir(id) ?: return@launch dismiss()
                b.etLat.setText("%.5f".format(java.util.Locale.US, k.latitude)); b.etLon.setText("%.5f".format(java.util.Locale.US, k.longitude))
                b.etNot.setText(k.notlar.orEmpty())
                tarih = k.tarih; tarihGoster(); durumSec(k.durum)
                fotoYol = k.fotografYolu; fotoGoster()
            }
        }
    }

    private fun fotoSecildi(uri: android.net.Uri) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val dosya = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { FotografYardimcisi.guvenliKaydet(requireContext(), uri, "yuva") }
                fotoYol = dosya.path; fotoGoster(); b.tvMesaj.text = ""
            } catch (e: FotografHatasi) { hata(e.message ?: "Fotoğraf eklenemedi") }
            java.io.File(requireContext().cacheDir, "foto").listFiles()?.forEach { it.delete() }
        }
    }

    private fun fotoGoster() {
        val dosya = fotoYol?.let { java.io.File(it) }?.takeIf { it.exists() }
        if (dosya == null) { fotoYol = null; b.ivFoto.setImageDrawable(null) } else b.ivFoto.setImageURI(android.net.Uri.fromFile(dosya))
        b.ivFoto.visibility = if (dosya != null) View.VISIBLE else View.GONE
        b.btnFotoKaldir.visibility = b.ivFoto.visibility
    }

    private fun haritaBilgi(secildi: Boolean) = konumBilgi(if (secildi) "✔ Konum haritadan seçildi" else null, secildi)

    /** Koordinatların nereden geldiğini gösteren satır; +5 bonus yalnızca haritadan seçimde verilir. */
    private fun konumBilgi(metin: String?, haritadanMi: Boolean) {
        haritadan = haritadanMi
        b.tvHaritaBilgi.visibility = if (metin != null) View.VISIBLE else View.GONE
        b.tvHaritaBilgi.text = metin.orEmpty()
        b.tvHaritaBilgi.setTextColor(ContextCompat.getColor(requireContext(), R.color.metin_soluk))
    }

    /** Konum hatası butonların hemen altında gösterilir (formun en altındaki mesaj alanı ekranda görünmeyebilir). */
    private fun konumHata(m: String) {   // koordinatlara dokunmaz → önceki haritadan seçim bonusu korunur
        b.tvHaritaBilgi.visibility = View.VISIBLE
        b.tvHaritaBilgi.text = m
        b.tvHaritaBilgi.setTextColor(ContextCompat.getColor(requireContext(), R.color.hata))
    }

    private fun mevcutKonumuAl() {
        b.btnMevcutKonum.isEnabled = false
        b.btnMevcutKonum.text = "Alınıyor…"
        b.tvHaritaBilgi.visibility = View.VISIBLE
        b.tvHaritaBilgi.text = "Konum alınıyor… (en fazla 15 sn)"
        b.tvHaritaBilgi.setTextColor(ContextCompat.getColor(requireContext(), R.color.metin_soluk))
        viewLifecycleOwner.lifecycleScope.launch {
            val sonuc = KonumAlici.mevcutKonum(requireContext())
            val bb = _b ?: return@launch
            bb.btnMevcutKonum.isEnabled = true
            bb.btnMevcutKonum.text = getString(R.string.konumum_gps)
            when (sonuc) {
                is KonumAlici.Sonuc.Basarili -> {
                    bb.etLat.setText("%.5f".format(java.util.Locale.US, sonuc.konum.latitude))
                    bb.etLon.setText("%.5f".format(java.util.Locale.US, sonuc.konum.longitude))
                    bb.spBolge.setSelection(0)
                    konumBilgi(KonumKalitesi.ozet(sonuc.konum.accuracy), false)
                }
                KonumAlici.Sonuc.KonumKapali -> konumHata("Cihazın konum servisi kapalı. Ayarlardan açabilir ya da haritadan seçebilirsin.")
                KonumAlici.Sonuc.ZamanAsimi -> konumHata("Konum 15 saniyede alınamadı. Açık alanda tekrar dene ya da haritadan seç.")
                KonumAlici.Sonuc.IzinYok -> izinReddedildi()
            }
        }
    }

    private fun izinReddedildi() {
        konumHata("Konum izni verilmedi. Bölge seçerek veya haritadan işaretleyerek devam edebilirsin.")
        // "Bir daha sorma" seçildiyse sistem artık soru penceresi açmaz → uygulama ayarlarına kısayol sun
        if (!shouldShowRequestPermissionRationale(android.Manifest.permission.ACCESS_FINE_LOCATION)) {
            Snackbar.make(b.root, "Konum iznini uygulama ayarlarından verebilirsin", Snackbar.LENGTH_LONG)
                .setAction("Ayarlar") {
                    startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.fromParts("package", requireContext().packageName, null)))
                }.show()
        }
    }

    private fun pill(tv: TextView, aktif: Boolean) {
        tv.setBackgroundResource(if (aktif) R.drawable.bg_sekme_aktif else R.drawable.bg_sekme_pasif)
        tv.setTextColor(ContextCompat.getColor(requireContext(), if (aktif) R.color.beyaz else R.color.deniz))
    }

    private fun durumSec(d: YuvaDurumu) {
        durum = d
        pill(b.pillAktif, d == YuvaDurumu.AKTIF); pill(b.pillCikis, d == YuvaDurumu.CIKIS_YAPTI); pill(b.pillRisk, d == YuvaDurumu.RISK_ALTINDA)
    }

    private fun tarihGoster() { b.etTarih.setText(Tarih.goster(tarih)) }

    private fun tarihSec() {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Gözlem tarihi")
            .setSelection(Tarih.tarihToUtcMilis(tarih))
            .setCalendarConstraints(CalendarConstraints.Builder().setValidator(DateValidatorPointBackward.now()).build())
            .build()
        picker.addOnPositiveButtonClickListener { tarih = Tarih.utcMilisToTarih(it); tarihGoster() }
        picker.show(parentFragmentManager, "tarih")
    }

    private fun hata(m: String) {
        b.tvMesaj.setTextColor(ContextCompat.getColor(requireContext(), R.color.hata))
        b.tvMesaj.text = m
    }

    private fun kaydet() {
        val lat = b.etLat.text.toString().replace(',', '.').toDoubleOrNull()
        val lon = b.etLon.text.toString().replace(',', '.').toDoubleOrNull()
        if (lat == null || lon == null) return hata("Konum gerekli: bir bölge seç veya enlem/boylam gir")
        if (lat !in -90.0..90.0) return hata("Enlem -90 ile 90 arasında olmalı")
        if (lon !in -180.0..180.0) return hata("Boylam -180 ile 180 arasında olmalı")
        if (tarih > Tarih.bugun()) return hata("Gelecek bir tarih girilemez")

        b.btnKaydet.isEnabled = false
        val yeni = yuvaId == null
        viewLifecycleOwner.lifecycleScope.launch {
            repo.yuvaKaydet(oturum.kullaniciId, yuvaId, lat, lon, tarih, durum, b.etNot.text.toString(), haritadan, fotoYol)
            val kok = requireActivity().findViewById<View>(android.R.id.content)
            dismiss()
            Snackbar.make(kok, if (yeni) (if (haritadan) "Kayıt eklendi · +10 puan, haritadan konum +5 bonus" else "Kayıt eklendi · +10 puan") else "Kayıt güncellendi", Snackbar.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }

    companion object {
        private const val ARG_ID = "yuva_id"
        fun yeni() = YuvaFormSheet()
        fun duzenle(id: Long) = YuvaFormSheet().apply { arguments = Bundle().apply { putLong(ARG_ID, id) } }
    }
}
