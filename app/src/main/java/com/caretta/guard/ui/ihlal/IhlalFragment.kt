package com.caretta.guard.ui.ihlal

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.caretta.guard.R
import com.caretta.guard.data.model.IhlalKategorisi
import com.caretta.guard.data.model.Otel
import com.caretta.guard.databinding.FragmentIhlalBinding
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo
import com.caretta.guard.util.Tarih
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import com.caretta.guard.util.FotografHatasi
import com.caretta.guard.util.FotografYardimcisi

/** Gözlemci: ihlal bildirir; seçimler değiştikçe risk skoru ve öncelik canlı önizlenir. */
class IhlalFragment : Fragment() {
    private var _b: FragmentIhlalBinding? = null
    private val b get() = _b!!
    private var oteller: List<Otel> = emptyList()
    private var tarih = Tarih.bugun()
    private var fotoYol: String? = null   // EXIF'i temizlenmiş, uygulamanın özel klasöründeki fotoğraf
    private var cekimUri: android.net.Uri? = null
    private val galeri = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) fotoSecildi(uri) }
    private val kamera = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) cekimUri?.let { fotoSecildi(it) } }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentIhlalBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = IhlalAdapter()
        b.rvIhlal.layoutManager = LinearLayoutManager(requireContext())
        b.rvIhlal.adapter = adapter

        b.spKategori.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, IhlalKategorisi.entries.map { it.etiket })
        b.spSaat.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, (0..23).map { "%02d:00".format(it) })
        b.spSaat.setSelection(22)   // yasak aralığın tipik ihlal saati
        b.etTarih.setText(Tarih.goster(tarih))
        b.etTarih.setOnClickListener { tarihSec() }

        val degisti = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { onizle() }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        b.spOtel.onItemSelectedListener = degisti; b.spKategori.onItemSelectedListener = degisti; b.spSaat.onItemSelectedListener = degisti
        b.btnBildir.setOnClickListener { bildir() }
        b.btnFotoGaleri.setOnClickListener { galeri.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        b.btnFotoCek.setOnClickListener {
            val klasor = java.io.File(requireContext().cacheDir, "foto").apply { mkdirs() }
            val uri = FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.fileprovider",
                java.io.File(klasor, "ihlal_${System.currentTimeMillis()}.jpg"))
            cekimUri = uri; kamera.launch(uri)
        }
        b.btnFotoKaldir.setOnClickListener { fotoYol = null; fotoGoster() }

        viewLifecycleOwner.lifecycleScope.launch {
            oteller = repo.otelleriGetir()
            val ad = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, oteller.map { "${it.ad} · ${it.bolge}" })
            b.spOtel.adapter = ad
        }
        repo.benimIhlallerim(oturum.kullaniciId).observe(viewLifecycleOwner) { liste ->
            viewLifecycleOwner.lifecycleScope.launch {
                adapter.otelAdlari = repo.otelleriGetir().associate { it.id to it.ad }
                adapter.submitList(liste) { adapter.notifyDataSetChanged() }
            }
            com.caretta.guard.ui.ortak.BosDurum.goster(b.bosDurum, liste.isEmpty(), R.string.bos_bildirim, R.string.bos_bildirim_metin)
        }
    }

    private fun secilenOtel(): Otel? = oteller.getOrNull(b.spOtel.selectedItemPosition)
    private fun secilenKategori() = IhlalKategorisi.entries[b.spKategori.selectedItemPosition.coerceAtLeast(0)]

    private fun onizle() {
        val otel = secilenOtel() ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val s = repo.ihlalOnizleme(otel.id, secilenKategori(), b.spSaat.selectedItemPosition)
            if (_b == null) return@launch
            b.tvOnizlemeBaslik.text = "${s.skor} / 100 · ${s.oncelik.etiket} öncelik"
            b.tvOnizlemeBaslik.setTextColor(ContextCompat.getColor(requireContext(), s.oncelik.renk()))
            b.tvOnizlemeDetay.text = "Kategori ${s.kategoriPuani} + Saat ${s.saatPuani} + Tekrar ${s.tekrarPuani} · otel müdahale süresi ${s.oncelik.slaSaat} sa"
        }
    }

    private fun tarihSec() {
        val picker = MaterialDatePicker.Builder.datePicker().setTitleText("Olay tarihi")
            .setSelection(Tarih.tarihToUtcMilis(tarih))
            .setCalendarConstraints(CalendarConstraints.Builder().setValidator(DateValidatorPointBackward.now()).build()).build()
        picker.addOnPositiveButtonClickListener { tarih = Tarih.utcMilisToTarih(it); b.etTarih.setText(Tarih.goster(tarih)) }
        picker.show(childFragmentManager, "ihlal_tarih")
    }

    /** Yuva formundakiyle aynı güvenli akış: boyut + dosya imzası kontrolü, EXIF temizliği, UUID ad. */
    private fun fotoSecildi(uri: android.net.Uri) {
        viewLifecycleOwner.lifecycleScope.launch {
            val ctx = requireContext().applicationContext
            try {
                val dosya = withContext(Dispatchers.IO) { FotografYardimcisi.guvenliKaydet(ctx, uri, "ihlal") }
                if (_b == null) return@launch
                fotoYol = dosya.path; fotoGoster(); b.tvMesaj.text = ""
            } catch (e: FotografHatasi) {
                _b?.tvMesaj?.text = e.message ?: getString(R.string.foto_hata_eklenemedi)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {   // beklenmeyen hata: uygulama kapanmasın
                android.util.Log.e("IhlalFragment", "Fotoğraf eklenemedi", e)
                _b?.tvMesaj?.text = getString(R.string.foto_hata_eklenemedi)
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

    private fun bildir() {
        val otel = secilenOtel() ?: return
        if (tarih > Tarih.bugun()) { b.tvMesaj.text = getString(R.string.hata_gelecek_tarih); return }
        b.btnBildir.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            val sonuc = repo.ihlalBildir(oturum.kullaniciId, otel.id, secilenKategori(), tarih, b.spSaat.selectedItemPosition, b.etNot.text.toString(), fotoYol)
            if (_b == null) return@launch
            b.btnBildir.isEnabled = true
            b.etNot.setText(""); b.tvMesaj.text = ""
            fotoYol = null; fotoGoster()
            onizle()
            com.caretta.guard.ui.ortak.Onay.goster(requireActivity())
            Snackbar.make(b.root, "Bildirildi · risk ${sonuc.riskSkoru} (${sonuc.oncelik.etiket})", Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
