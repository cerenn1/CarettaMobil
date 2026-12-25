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
    val r = repo; val uid = oturum.kullaniciId   // veri arka planda toplanır; fragment'a oradan dokunulmaz
    val donemler = listOf(30, 90, 365)
    val secenekler = donemler.map { getString(R.string.rapor_son_gun, it) } + getString(R.string.rapor_ozel_aralik)
    MaterialAlertDialogBuilder(requireContext())
        .setTitle(R.string.rapor_donemi)
        .setItems(secenekler.toTypedArray()) { _, i ->
            if (i < donemler.size) {
                raporUret(getString(R.string.rapor_baslik_son, donemler[i])) { r.uyumRaporuVerisi(otelId, uid, donemler[i]) }
            } else {
                ozelAralikSec(otelId)
            }
        }
        .setNegativeButton(R.string.btn_vazgec, null)
        .show()
}

/** Başlangıç–bitiş seçici: gelecek günler seçilemez; en fazla 365 gün (web ile aynı sınır). */
private fun Fragment.ozelAralikSec(otelId: Long) {
    val r = repo; val uid = oturum.kullaniciId   // veri arka planda toplanır; fragment'a oradan dokunulmaz
    val kisit = CalendarConstraints.Builder().setValidator(DateValidatorPointBackward.now()).build()
    val secici = MaterialDatePicker.Builder.dateRangePicker()
        .setTitleText(getString(R.string.rapor_araligi_baslik, RaporDonemi.MAKS_GUN))
        .setCalendarConstraints(kisit)
        .build()
    secici.addOnPositiveButtonClickListener { aralik ->
        val bas = Tarih.utcMilisToTarih(aralik.first ?: return@addOnPositiveButtonClickListener)
        val bit = Tarih.utcMilisToTarih(aralik.second ?: return@addOnPositiveButtonClickListener)
        val bugun = Tarih.bugun()
        if (RaporDonemi.dogrula(bas, bit, bugun) != null) {
            // Kural tek yerde (RaporDonemi); burada yalnızca hangi kuralın bozulduğuna göre cihaz dilinde mesaj seçilir
            val mesaj = when {
                bit < bas -> getString(R.string.hata_aralik_ters)
                bit > bugun -> getString(R.string.hata_aralik_gelecek)
                else -> getString(R.string.hata_aralik_uzun, RaporDonemi.MAKS_GUN)
            }
            Toast.makeText(requireContext(), mesaj, Toast.LENGTH_LONG).show(); return@addOnPositiveButtonClickListener
        }
        raporUret(getString(R.string.rapor_baslik_aralik, Tarih.goster(bas), Tarih.goster(bit))) { r.uyumRaporuVerisi(otelId, uid, bas, bit) }
    }
    secici.show(parentFragmentManager, "raporAralik")
}

private fun Fragment.raporUret(baslik: String, veriGetir: suspend () -> UyumRaporuVerisi?) {
    viewLifecycleOwner.lifecycleScope.launch {
        // Rapor verisi (365 güne kadar gün gün hesap) ana iş parçacığını kilitlemesin: arka planda toplanır
        val veri = withContext(Dispatchers.Default) { veriGetir() } ?: return@launch
        val dosya = try {
            withContext(Dispatchers.IO) { PdfUretici.uyumRaporu(requireContext(), veri) }
        } catch (e: Exception) {
            android.util.Log.e("PdfUretici", "Uyum raporu oluşturulamadı", e)
            Toast.makeText(requireContext(), getString(R.string.hata_rapor), Toast.LENGTH_SHORT).show(); return@launch
        }
        PdfOnizlemeDialog.ac(dosya, baslik).show(parentFragmentManager, "pdf")
    }
}
