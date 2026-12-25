package com.caretta.guard.ui.ihlal

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.caretta.guard.data.model.IhlalBildirimi
import com.caretta.guard.data.model.IhlalDurumu
import com.caretta.guard.databinding.FragmentKararBinding
import com.caretta.guard.domain.SlaHesaplayici
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Otel yöneticisinin karar ekranı: bildirimler öncelik + SLA durumuna göre sıralanır, karta dokunup karar verilir. */
class KararFragment : Fragment() {
    private var _b: FragmentKararBinding? = null
    private val b get() = _b!!
    private var liste: List<IhlalBildirimi> = emptyList()
    private lateinit var adapter: IhlalAdapter
    private var otelId: Long? = null

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentKararBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = IhlalAdapter { KararSheet.ac(it.id).show(childFragmentManager, "karar") }
        b.rvIhlal.layoutManager = LinearLayoutManager(requireContext())
        b.rvIhlal.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            val user = repo.kullaniciGetir(oturum.kullaniciId) ?: return@launch
            val otel = user.otelId?.let { repo.otelGetir(it) } ?: return@launch
            otelId = otel.id
            b.tvOtelAdi.text = "${otel.ad} · ${otel.bolge}"
            repo.otelIhlalleri(otel.id).observe(viewLifecycleOwner) { liste = it; yenile() }
            // SLA sayaçları canlı kalsın: dakikada bir kartlar ve sayaçlar yeniden çizilir.
            while (true) { delay(60_000); yenile() }
        }
    }

    /** Bekleyenler önce: süresi aşılanlar, sonra risk skoru yüksek olanlar, sonra eski olanlar; karara bağlılar en altta (yeniden eskiye). */
    private fun yenile() {
        if (_b == null) return
        val simdi = System.currentTimeMillis()
        val bekleyen = liste.filter { it.durum == IhlalDurumu.BEKLIYOR }
            .sortedWith(
                compareByDescending<IhlalBildirimi> { SlaHesaplayici.asildiMi(it.olusturulma, it.oncelik, simdi) }
                    .thenByDescending { it.riskSkoru }.thenBy { it.olusturulma }
            )
        val bitmis = liste.filter { it.durum == IhlalDurumu.KARARLANDI }.sortedByDescending { it.kararZamani }
        val sirali = bekleyen + bitmis
        viewLifecycleOwner.lifecycleScope.launch {
            val rozetler = repo.ihlalSupheRozetleri(sirali)
            if (_b == null) return@launch
            adapter.supheRozetleri = rozetler
            adapter.submitList(sirali) { adapter.notifyDataSetChanged() }
            // Özet yalnızca karar bekleyenler için: karara bağlanmışların rozeti tarihçe bilgisidir
            val supheli = bekleyen.count { rozetler[it.id].orEmpty().isNotEmpty() }
            b.tvSupheOzet.text = "⚠️ Karar bekleyen $supheli bildirimde şüphe rozeti var — karar vermeden önce yerinde doğrulayın."
            b.tvSupheOzet.visibility = if (supheli > 0) View.VISIBLE else View.GONE
        }
        b.tvBekleyen.text = bekleyen.size.toString()
        b.tvAsilan.text = bekleyen.count { SlaHesaplayici.asildiMi(it.olusturulma, it.oncelik, simdi) }.toString()
        com.caretta.guard.ui.ortak.BosDurum.goster(b.bosDurum, liste.isEmpty(), com.caretta.guard.R.string.bos_ihlal_otel, com.caretta.guard.R.string.bos_ihlal_otel_metin)
        analizGuncelle()
    }

    private fun analizGuncelle() {
        val id = otelId ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val r = repo   // arka plan iş parçacığında requireActivity() çağrılmasın diye önceden alınır
            val ozet = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { r.kararDestekOzeti(id) }
            if (_b != null) KararDestekCizici.ciz(b.kutuAnaliz, ozet)
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
