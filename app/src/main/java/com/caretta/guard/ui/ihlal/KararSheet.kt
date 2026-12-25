package com.caretta.guard.ui.ihlal

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.R
import com.caretta.guard.data.model.Karar
import com.caretta.guard.databinding.SheetKararBinding
import com.caretta.guard.domain.SlaHesaplayici
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo
import com.caretta.guard.util.Tarih
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/** Yönetici bir ihlale karar verir: Geçici Kapatma, Kalıcı Önlem / Bakım Talebi veya Gerekçeli Red (gerekçe zorunlu). */
class KararSheet : BottomSheetDialogFragment() {
    private var _b: SheetKararBinding? = null
    private val b get() = _b!!
    private var karar = Karar.GECICI_KAPATMA

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = SheetKararBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val id = requireArguments().getLong(ARG_ID)
        b.pillKapatma.setOnClickListener { sec(Karar.GECICI_KAPATMA) }
        b.pillBakim.setOnClickListener { sec(Karar.KALICI_ONLEM_BAKIM) }
        b.pillRed.setOnClickListener { sec(Karar.GEREKCELI_RED) }
        sec(Karar.GECICI_KAPATMA)

        viewLifecycleOwner.lifecycleScope.launch {
            val ihlal = repo.ihlalGetir(id) ?: return@launch dismiss()
            b.tvOzet.text = "${ihlal.kategori.etiket} · risk ${ihlal.riskSkoru} (${ihlal.oncelik.etiket})"
            b.tvOzetDetay.text = "${Tarih.goster(ihlal.olayTarihi)} · %02d:00".format(ihlal.olaySaati) + ihlal.notlar?.let { "\n$it" }.orEmpty()
            val kalan = SlaHesaplayici.kalanMs(ihlal.olusturulma, ihlal.oncelik, System.currentTimeMillis())
            b.tvSla.text = if (kalan < 0) "⚠ Müdahale süresi ${SlaHesaplayici.sureMetni(kalan)} önce doldu" else "⏱ Müdahale için kalan süre ${SlaHesaplayici.sureMetni(kalan)}"
            b.tvSla.setTextColor(ContextCompat.getColor(requireContext(), if (kalan < 0) R.color.hata else R.color.deniz))
            kanitFotografiniGoster(ihlal.fotografYolu)
        }
        b.btnKaydet.setOnClickListener { kaydet(id) }
    }

    /** Yönetici karar verirken bildirimdeki kanıt fotoğrafını görür; yoksa/okunamazsa çökmeden açıkça yazılır. */
    private suspend fun kanitFotografiniGoster(yol: String?) {
        val kucuk = if (yol.isNullOrBlank()) null
            else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.caretta.guard.ui.ortak.FotoBuyutucu.coz(yol, 800) }
        val bb = _b ?: return
        if (kucuk == null) {
            bb.ivKanit.visibility = View.GONE
            bb.tvKanitDurum.text = getString(if (yol.isNullOrBlank()) R.string.foto_kanit_yok else R.string.foto_dosya_yok)
        } else {
            bb.ivKanit.setImageBitmap(kucuk)
            bb.ivKanit.visibility = View.VISIBLE
            bb.ivKanit.setOnClickListener { com.caretta.guard.ui.ortak.FotoBuyutucu.goster(requireContext(), yol) }
            bb.tvKanitDurum.text = getString(R.string.foto_buyut_ipucu)
        }
    }

    private fun pill(tv: TextView, aktif: Boolean) {
        tv.setBackgroundResource(if (aktif) R.drawable.bg_sekme_aktif else R.drawable.bg_sekme_pasif)
        tv.setTextColor(ContextCompat.getColor(requireContext(), if (aktif) R.color.beyaz else R.color.deniz))
    }

    private fun sec(k: Karar) {
        karar = k
        pill(b.pillKapatma, k == Karar.GECICI_KAPATMA); pill(b.pillBakim, k == Karar.KALICI_ONLEM_BAKIM); pill(b.pillRed, k == Karar.GEREKCELI_RED)
        b.tvAciklama.text = when (k) {
            Karar.GECICI_KAPATMA -> "İlgili alan/uygulama sorun giderilene kadar geçici olarak kapatılır (ör. ışıkların söndürülmesi, ekipmanın kaldırılması)."
            Karar.KALICI_ONLEM_BAKIM -> "Sorunun tekrarını önlemek için kalıcı önlem veya bakım talebi açılır (ör. ışıklandırma değişimi, bariyer)."
            Karar.GEREKCELI_RED -> "Bildirim doğrulanamadı ya da kapsam dışı. Gerekçeyi yazmak zorunludur; gerekçe kayıtlarda saklanır."
        }
        b.tvGerekceEtiket.text = if (k.gerekceZorunlu) "Gerekçe (zorunlu, en az 10 karakter)" else "Not (opsiyonel)"
        b.tvMesaj.text = ""
    }

    private fun kaydet(id: Long) {
        b.btnKaydet.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            val hata = repo.ihlalKararVer(id, karar, b.etGerekce.text.toString(), oturum.kullaniciId)
            if (_b == null) return@launch
            if (hata != null) {
                b.btnKaydet.isEnabled = true
                b.tvMesaj.setTextColor(ContextCompat.getColor(requireContext(), R.color.hata)); b.tvMesaj.text = hata
                return@launch
            }
            val kok = requireActivity().findViewById<View>(android.R.id.content)
            dismiss()
            Snackbar.make(kok, "Karar kaydedildi: ${karar.etiket}", Snackbar.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }

    companion object {
        private const val ARG_ID = "ihlal_id"
        fun ac(id: Long) = KararSheet().apply { arguments = Bundle().apply { putLong(ARG_ID, id) } }
    }
}
