package com.caretta.guard.ui.yuva

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.caretta.guard.data.model.YuvaDurumu
import com.caretta.guard.data.model.YuvaKaydi
import com.caretta.guard.data.repository.CarettaRepository
import java.util.Locale

enum class Siralama(val etiket: String, @androidx.annotation.StringRes val metinId: Int) {
    YENIDEN_ESKIYE("Yeni → Eski", com.caretta.guard.R.string.siralama_yeni),
    ESKIDEN_YENIYE("Eski → Yeni", com.caretta.guard.R.string.siralama_eski),
    DURUMA_GORE("Duruma göre", com.caretta.guard.R.string.siralama_durum);

    fun sonraki() = entries[(ordinal + 1) % entries.size]
}

/** Ekranda gösterilecek sonuç: filtrelenmiş liste + filtre uygulanmamış toplam sayı. */
data class YuvaSonuc(val liste: List<YuvaKaydi>, val toplam: Int, val filtreVar: Boolean)

class YuvaViewModel(repo: CarettaRepository, userId: Long) : ViewModel() {
    private val tumu: LiveData<List<YuvaKaydi>> = repo.yuvaKayitlari(userId)
    private val arama = MutableLiveData("")
    private val durum = MutableLiveData<YuvaDurumu?>(null) // null = Tümü
    val siralama = MutableLiveData(Siralama.YENIDEN_ESKIYE)

    /** Üç kaynaktan biri değişince liste baştan hesaplanır (arama + durum filtresi + sıralama). */
    val sonuc = MediatorLiveData<YuvaSonuc>().apply {
        val yenile = { hesapla()?.let { value = it } }
        addSource(tumu) { yenile() }
        addSource(arama) { yenile() }
        addSource(durum) { yenile() }
        addSource(siralama) { yenile() }
    }

    fun aramaYap(metin: String) { if (arama.value != metin) arama.value = metin }
    fun durumSec(d: YuvaDurumu?) { if (durum.value != d) durum.value = d }
    fun siralamaDegistir() { siralama.value = (siralama.value ?: Siralama.YENIDEN_ESKIYE).sonraki() }

    private fun hesapla(): YuvaSonuc? {
        val hepsi = tumu.value ?: return null
        val q = arama.value.orEmpty().trim().lowercase(TR)
        val d = durum.value
        var l = hepsi.filter { k ->
            (d == null || k.durum == d) && (q.isEmpty() || aranabilir(k).contains(q))
        }
        l = when (siralama.value ?: Siralama.YENIDEN_ESKIYE) {
            Siralama.YENIDEN_ESKIYE -> l.sortedWith(compareByDescending<YuvaKaydi> { it.tarih }.thenByDescending { it.id })
            Siralama.ESKIDEN_YENIYE -> l.sortedWith(compareBy<YuvaKaydi> { it.tarih }.thenBy { it.id })
            Siralama.DURUMA_GORE -> l.sortedWith(compareByDescending<YuvaKaydi> { it.durum.ordinal == 2 }.thenBy { it.durum.ordinal }.thenByDescending { it.tarih })
        }
        return YuvaSonuc(l, hepsi.size, d != null || q.isNotEmpty())
    }

    /** Aranan metin; not, bölge, durum adı, tarih ve koordinatlarda aranır. */
    private fun aranabilir(k: YuvaKaydi) =
        listOfNotNull(k.notlar, k.bolge, k.durum.etiket, k.tarih, "%.4f %.4f".format(Locale.US, k.latitude, k.longitude))
            .joinToString(" ").lowercase(TR)

    class Factory(private val repo: CarettaRepository, private val userId: Long) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = YuvaViewModel(repo, userId) as T
    }

    private companion object { val TR: Locale = Locale.forLanguageTag("tr-TR") }
}
