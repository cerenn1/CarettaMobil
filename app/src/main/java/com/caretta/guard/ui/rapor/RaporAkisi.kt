package com.caretta.guard.ui.rapor

import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo
import com.caretta.guard.util.PdfUretici
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Otel Paneli ve Yönetim ekranının ortak "Uyum Raporu (PDF)" akışı: dönem seç → üret → önizle/paylaş. */
fun Fragment.uyumRaporuAkisi(otelId: Long) {
    val donemler = listOf(30, 90, 365)
    MaterialAlertDialogBuilder(requireContext())
        .setTitle("Rapor dönemi")
        .setItems(donemler.map { "Son $it gün" }.toTypedArray()) { _, i ->
            viewLifecycleOwner.lifecycleScope.launch {
                val veri = repo.uyumRaporuVerisi(otelId, oturum.kullaniciId, donemler[i]) ?: return@launch
                val dosya = try {
                    withContext(Dispatchers.IO) { PdfUretici.uyumRaporu(requireContext(), veri) }
                } catch (e: Exception) {
                    android.util.Log.e("PdfUretici", "Uyum raporu oluşturulamadı", e)
                    Toast.makeText(requireContext(), "Rapor oluşturulamadı", Toast.LENGTH_SHORT).show(); return@launch
                }
                PdfOnizlemeDialog.ac(dosya, "Uyum Raporu · Son ${donemler[i]} gün").show(parentFragmentManager, "pdf")
            }
        }
        .setNegativeButton("Vazgeç", null)
        .show()
}
