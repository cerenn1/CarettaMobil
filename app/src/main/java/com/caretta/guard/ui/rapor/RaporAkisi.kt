package com.caretta.guard.ui.rapor

import com.caretta.guard.R
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.data.repository.UyumRaporuVerisi
import com.caretta.guard.domain.RaporDonemi
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo
import com.caretta.guard.util.PdfUretici
import com.caretta.guard.util.Tarih
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Otel Paneli ve Yönetim ekranının ortak "Uyum Raporu (PDF)" akışı: dönem seç (hazır ya da özel aralık) → üret → önizle/paylaş. */
fun Fragment.uyumRaporuAkisi(otelId: Long) {
    val donemler = listOf(30, 90, 365)
    val secenekler = donemler.map { "Son $it gün" } + "📅 Özel tarih aralığı…"
    MaterialAlertDialogBuilder(requireContext())
        .setTitle("Rapor dönemi")
        .setItems(secenekler.toTypedArray()) { _, i ->
            if (i < donemler.size) {
                raporUret("Uyum Raporu · Son ${donemler[i]} gün") { repo.uyumRaporuVerisi(otelId, oturum.kullaniciId, donemler[i]) }
            } else {
                ozelAralikSec(otelId)
            }
        }
        .setNegativeButton("Vazgeç", null)
        .show()
}

/** Başlangıç–bitiş seçici: gelecek günler seçilemez; en fazla 365 gün (web ile aynı sınır). */
private fun Fragment.ozelAralikSec(otelId: Long) {
    val kisit = CalendarConstraints.Builder().setValidator(DateValidatorPointBackward.now()).build()
    val secici = MaterialDatePicker.Builder.dateRangePicker()
        .setTitleText("Rapor aralığı (en fazla ${RaporDonemi.MAKS_GUN} gün)")
        .setCalendarConstraints(kisit)
        .build()
    secici.addOnPositiveButtonClickListener { aralik ->
        val bas = Tarih.utcMilisToTarih(aralik.first ?: return@addOnPositiveButtonClickListener)
        val bit = Tarih.utcMilisToTarih(aralik.second ?: return@addOnPositiveButtonClickListener)
        val hata = RaporDonemi.dogrula(bas, bit, Tarih.bugun())
        if (hata != null) { Toast.makeText(requireContext(), hata, Toast.LENGTH_LONG).show(); return@addOnPositiveButtonClickListener }
        raporUret("Uyum Raporu · ${Tarih.goster(bas)} – ${Tarih.goster(bit)}") { repo.uyumRaporuVerisi(otelId, oturum.kullaniciId, bas, bit) }
    }
    secici.show(parentFragmentManager, "raporAralik")
}

private fun Fragment.raporUret(baslik: String, veriGetir: suspend () -> UyumRaporuVerisi?) {
    viewLifecycleOwner.lifecycleScope.launch {
        val veri = veriGetir() ?: return@launch
        val dosya = try {
            withContext(Dispatchers.IO) { PdfUretici.uyumRaporu(requireContext(), veri) }
        } catch (e: Exception) {
            android.util.Log.e("PdfUretici", "Uyum raporu oluşturulamadı", e)
            Toast.makeText(requireContext(), getString(R.string.hata_rapor), Toast.LENGTH_SHORT).show(); return@launch
        }
        PdfOnizlemeDialog.ac(dosya, baslik).show(parentFragmentManager, "pdf")
    }
}
