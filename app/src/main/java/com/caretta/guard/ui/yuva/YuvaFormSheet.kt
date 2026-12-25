package com.caretta.guard.ui.yuva

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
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
    private var koordinatYaziliyor = false   // koordinatı kod yazıyorsa true; elle düzenlemeyi ayırt etmek için
    private val konumIzni = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { sonuc ->
        if (sonuc.values.any { it }) mevcutKonumuAl() else izinReddedildi()
    }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = SheetYuvaFormBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        yuvaId = arguments?.getLong(ARG_ID, -1L)?.takeIf { it != -1L }
        b.tvBaslik.text = getString(if (yuvaId == null) R.string.form_yeni_baslik else R.string.form_duzenle_baslik)
        b.btnKaydet.text = getString(if (yuvaId == null) R.string.btn_kaydi_ekle else R.string.btn_degisiklikleri_kaydet)

        // Hızlı konum: bölge seçince koordinatlar otomatik dolar (harita seçici ileride eklenecek).
        val adlar = listOf(getString(R.string.bolge_sec_hizli)) + Bolgeler.liste.map { it.ad }
        b.spBolge.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, adlar)
        b.spBolge.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (pos == 0) return
                haritaBilgi(false)
                val bolge = Bolgeler.liste[pos - 1]
                koordinatYaz(bolge.lat, bolge.lon, 4)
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
            koordinatYaz(r.getDouble(KonumSecDialog.ARG_LAT), r.getDouble(KonumSecDialog.ARG_LON))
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
        // Koordinat elle değiştirilirse artık "haritadan seçilmiş" sayılmaz (+5 bonus yalnızca haritadaki seçime)
        val elleDuzenlendi = { if (!koordinatYaziliyor && haritadan) konumBilgi(null, false) }
        b.etLat.doAfterTextChanged { elleDuzenlendi() }
        b.etLon.doAfterTextChanged { elleDuzenlendi() }

        val id = yuvaId
        if (id == null) {
            tarihGoster(); durumSec(YuvaDurumu.AKTIF)
        } else {
            viewLifecycleOwner.lifecycleScope.launch {
                val k = repo.yuvaGetir(id) ?: return@launch dismiss()
                koordinatYaz(k.latitude, k.longitude)
                b.etNot.setText(k.notlar.orEmpty())
                tarih = k.tarih; tarihGoster(); durumSec(k.durum)
                fotoYol = k.fotografYolu; fotoGoster()
            }
        }
    }

    private fun fotoSecildi(uri: android.net.Uri) {
        viewLifecycleOwner.lifecycleScope.launch {
            val ctx = requireContext().applicationContext
            try {
                val dosya = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { FotografYardimcisi.guvenliKaydet(ctx, uri, "yuva") }
                if (_b == null) return@launch
                fotoYol = dosya.path; fotoGoster(); b.tvMesaj.text = ""
            } catch (e: FotografHatasi) {
                if (_b != null) hata(e.message ?: getString(R.string.foto_hata_eklenemedi))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {   // beklenmeyen hata: uygulama kapanmasın
                android.util.Log.e("YuvaFormSheet", "Fotoğraf eklenemedi", e)
                if (_b != null) hata(getString(R.string.foto_hata_eklenemedi))
            }
            java.io.File(ctx.cacheDir, "foto").listFiles()?.forEach { it.delete() }
        }
    }

    private fun fotoGoster() {
        val dosya = fotoYol?.let { java.io.File(it) }?.takeIf { it.exists() }
        if (dosya == null) { fotoYol = null; b.ivFoto.setImageDrawable(null) } else b.ivFoto.setImageURI(android.net.Uri.fromFile(dosya))
        b.ivFoto.visibility = if (dosya != null) View.VISIBLE else View.GONE
        b.btnFotoKaldir.visibility = b.ivFoto.visibility
    }

    /** Koordinat alanlarını koddan doldurur (elle düzenleme sayılmaz). */
    private fun koordinatYaz(lat: Double, lon: Double, basamak: Int = 5) {
        koordinatYaziliyor = true
        b.etLat.setText("%.${basamak}f".format(java.util.Locale.US, lat))
        b.etLon.setText("%.${basamak}f".format(java.util.Locale.US, lon))
        koordinatYaziliyor = false
    }

    private fun haritaBilgi(secildi: Boolean) = konumBilgi(if (secildi) getString(R.string.konum_haritadan_secildi) else null, secildi)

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
        b.btnMevcutKonum.text = getString(R.string.konum_aliniyor_kisa)
        b.tvHaritaBilgi.visibility = View.VISIBLE
        b.tvHaritaBilgi.text = getString(R.string.konum_aliniyor)
        b.tvHaritaBilgi.setTextColor(ContextCompat.getColor(requireContext(), R.color.metin_soluk))
        val ctx = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            val sonuc = try { KonumAlici.mevcutKonum(ctx, canliOlcum = true) }
                catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (e: Exception) { KonumAlici.Sonuc.ZamanAsimi }   // çökmek yerine "konum alınamadı"
            val bb = _b ?: return@launch
            bb.btnMevcutKonum.isEnabled = true
            bb.btnMevcutKonum.text = getString(R.string.konumum_gps)
            when (sonuc) {
                is KonumAlici.Sonuc.Basarili -> {
                    koordinatYaz(sonuc.konum.latitude, sonuc.konum.longitude)
                    bb.spBolge.setSelection(0)
                    konumBilgi(KonumKalitesi.ozet(sonuc.konum.accuracy), false)
                    // Web'deki gibi GPS noktası haritada gösterilir: kullanıcı gerçekten orada olup olmadığını görüp teyit eder
                    if (isAdded && !parentFragmentManager.isStateSaved)
                        KonumSecDialog.gpsKontrol(sonuc.konum.latitude, sonuc.konum.longitude, sonuc.konum.accuracy).show(parentFragmentManager, "konumSec")
                }
                KonumAlici.Sonuc.KonumKapali -> konumHata(getString(R.string.hata_konum_kapali))
                KonumAlici.Sonuc.ZamanAsimi -> konumHata(getString(R.string.hata_konum_zaman))
                KonumAlici.Sonuc.IzinYok -> izinReddedildi()
            }
        }
    }

    private fun izinReddedildi() {
        konumHata(getString(R.string.hata_konum_izin))
        // "Bir daha sorma" seçildiyse sistem artık soru penceresi açmaz → uygulama ayarlarına kısayol sun
        if (!shouldShowRequestPermissionRationale(android.Manifest.permission.ACCESS_FINE_LOCATION)) {
            Snackbar.make(b.root, getString(R.string.hata_konum_ayar), Snackbar.LENGTH_LONG)
                .setAction(getString(R.string.btn_ayarlar)) {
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
            .setTitleText(getString(R.string.gozlem_tarihi))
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
        if (lat == null || lon == null) return hata(getString(R.string.hata_konum_gerekli))
        if (lat !in -90.0..90.0) return hata(getString(R.string.hata_enlem_aralik))
        if (lon !in -180.0..180.0) return hata(getString(R.string.hata_boylam_aralik))
        if (tarih > Tarih.bugun()) return hata(getString(R.string.hata_gelecek_tarih))

        b.btnKaydet.isEnabled = false
        val yeni = yuvaId == null
        viewLifecycleOwner.lifecycleScope.launch {
            val riskOlayi = repo.yuvaKaydet(oturum.kullaniciId, yuvaId, lat, lon, tarih, durum, b.etNot.text.toString(), haritadan, fotoYol)
            // "Risk Altında" kayıt: ilgili otel yöneticisine bildirim kuyruğa alınır (yönetici uygulamayı açınca düşer)
            riskOlayi?.let { com.caretta.guard.bildirim.RiskBildirimKuyrugu.ekle(requireContext().applicationContext, it) }
            // Kayıt hiçbir otelin 7 km kapsamında değilse yönetici panellerinde görünmez: kullanıcı bunu bilsin
            val kapsamDisi = repo.yoneticiKapsami(oturum.kullaniciId, lat, lon).isEmpty()
            val kok = requireActivity().findViewById<View>(android.R.id.content)
            if (yeni) com.caretta.guard.ui.ortak.Onay.goster(requireActivity())
            dismiss()
            val mesaj = if (yeni) (if (haritadan) getString(R.string.kayit_eklendi_bonus) else getString(R.string.kayit_eklendi)) else getString(R.string.kayit_guncellendi)
            Snackbar.make(kok, if (kapsamDisi) mesaj + getString(R.string.kayit_kapsam_disi) else mesaj,
                if (kapsamDisi) Snackbar.LENGTH_LONG else Snackbar.LENGTH_SHORT).apply { if (kapsamDisi) setTextMaxLines(4) }.show()
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }

    companion object {
        private const val ARG_ID = "yuva_id"
        fun yeni() = YuvaFormSheet()
        fun duzenle(id: Long) = YuvaFormSheet().apply { arguments = Bundle().apply { putLong(ARG_ID, id) } }
    }
}
