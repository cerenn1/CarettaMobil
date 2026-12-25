package com.caretta.guard.ui.ortak

import android.view.View
import androidx.annotation.StringRes
import com.caretta.guard.databinding.GorunumBosDurumBinding

/**
 * Listeler boşken gösterilen ortak görünüm. Görünür hale gelirken hafifçe belirip yukarı kayar;
 * eylem verilirse (örn. "+ Yeni Kayıt", "Filtreyi temizle") altında bir düğme çıkar.
 */
object BosDurum {
    fun goster(
        bb: GorunumBosDurumBinding, gorunur: Boolean,
        @StringRes baslik: Int = 0, @StringRes metin: Int = 0,
        @StringRes eylem: Int = 0, tik: (() -> Unit)? = null,
    ) {
        val kok = bb.root
        if (!gorunur) { kok.visibility = View.GONE; return }
        if (baslik != 0) bb.tvBosBaslik.setText(baslik)
        if (metin != 0) bb.tvBosMetin.setText(metin)
        bb.btnBosEylem.visibility = if (eylem != 0 && tik != null) View.VISIBLE else View.GONE
        if (eylem != 0) bb.btnBosEylem.setText(eylem)
        bb.btnBosEylem.setOnClickListener { tik?.invoke() }
        if (kok.visibility != View.VISIBLE) {
            kok.visibility = View.VISIBLE
            Animasyon.belir(kok)
        }
    }
}
