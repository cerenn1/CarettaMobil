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
import kotlinx.coroutines.launch

/** Gözlemci: ihlal bildirir; seçimler değiştikçe risk skoru ve öncelik canlı önizlenir. */
class IhlalFragment : Fragment() {
    private var _b: FragmentIhlalBinding? = null
    private val b get() = _b!!
    private var oteller: List<Otel> = emptyList()
    private var tarih = Tarih.bugun()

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
            b.tvBos.visibility = if (liste.isEmpty()) View.VISIBLE else View.GONE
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

    private fun bildir() {
        val otel = secilenOtel() ?: return
        if (tarih > Tarih.bugun()) { b.tvMesaj.text = "Gelecek bir tarih girilemez"; return }
        b.btnBildir.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            val sonuc = repo.ihlalBildir(oturum.kullaniciId, otel.id, secilenKategori(), tarih, b.spSaat.selectedItemPosition, b.etNot.text.toString())
            if (_b == null) return@launch
            b.btnBildir.isEnabled = true
            b.etNot.setText(""); b.tvMesaj.text = ""
            onizle()
            Snackbar.make(b.root, "Bildirildi · risk ${sonuc.riskSkoru} (${sonuc.oncelik.etiket})", Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
