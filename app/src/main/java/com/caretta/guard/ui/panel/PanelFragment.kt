package com.caretta.guard.ui.panel

import com.caretta.guard.ui.ortak.DilYoneticisi
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.caretta.guard.util.PdfUretici
import com.caretta.guard.ui.rapor.PdfOnizlemeDialog
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.caretta.guard.R
import com.caretta.guard.data.model.Rol
import com.caretta.guard.data.model.Rozet
import com.caretta.guard.data.repository.PanelOzeti
import com.caretta.guard.domain.RiskUyarisi
import com.caretta.guard.domain.SezonTakvimi
import com.caretta.guard.domain.BolgeselKarsilastirma
import com.caretta.guard.ui.ortak.DagilimCubugu
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.util.Calendar
import com.caretta.guard.databinding.FragmentPanelBinding
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo
import com.caretta.guard.util.Tarih
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Web'deki "Ana Panel": Hesabım / Puan ve Rozet / Uyum Durumu (yalnız otel çalışanı) / Yuva Kayıtları kartları. */
class PanelFragment : Fragment() {
    private var _b: FragmentPanelBinding? = null
    /** İlk veri gösteriminde kartlar sırayla belirir ve sayılar sayarak dolar; her görünüm oluşturulduğunda sıfırlanır. */
    private var ilkGosterim = true
    private val b get() = _b!!
    private val vm: PanelViewModel by viewModels { PanelViewModel.Factory(repo, oturum.kullaniciId) }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentPanelBinding.inflate(i, c, false)
        ilkGosterim = true
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        vm.ozet.observe(viewLifecycleOwner) { o -> if (o != null) goster(o) }
        // Sezon / gece yasağı geri sayımı: ekran görünürken dakikada bir tazelenir
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) { sezonKarti(); delay(60_000) }
            }
        }
    }

    private fun sezonKarti() {
        val c = Calendar.getInstance()
        val d = SezonTakvimi.hesapla(Tarih.bugun(), c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
        b.tvSezonGun.text = S("${d.gunKalan} gün", "${d.gunKalan} days")
        if (d.sezonda) {
            b.tvSezonBaslik.text = S("🐢 Yuvalama sezonu sürüyor", "🐢 Nesting season in progress")
            b.tvSezonGunAlt.text = S("sezonun bitişine kaldı (30 Eylül)", "until season ends (30 September)")
            b.pbSezon.visibility = View.VISIBLE
            b.pbSezon.setProgressCompat(d.ilerlemeYuzde, true)
            val sure = SezonTakvimi.sureMetni(d.yasakDegisimeDakika)
            b.tvYasak.text = if (d.yasakSaatinde) S("🌙 Sahil yasağı şu an geçerli · bitişine $sure", "🌙 Beach ban in effect · ends in $sure") else S("☀️ Sahil açık · gece yasağına $sure", "☀️ Beach open · night ban in $sure")
            b.tvYasak.setTextColor(renk(R.color.beyaz))
            b.tvYasak.background = pill(renk(if (d.yasakSaatinde) R.color.deniz_koyu_sabit else R.color.adacayi))
            b.tvYasak.visibility = View.VISIBLE
            b.tvSezonNot.text = S("Sezonun %${d.ilerlemeYuzde}'i geride kaldı. Gece 20:00–08:00 arası sahile giriş yasak, sahile bakan ışıklar kısılmalı.", "${d.ilerlemeYuzde}% of the season is over. Beach entry is banned 20:00–08:00; beach-facing lights must be dimmed.")
        } else {
            b.tvSezonBaslik.text = S("🐢 Yuvalama sezonu dışı", "🐢 Off nesting season")
            b.tvSezonGunAlt.text = S("sezonun başlamasına kaldı (1 Mayıs)", "until the season starts (1 May)")
            b.pbSezon.visibility = View.GONE
            b.tvYasak.visibility = View.GONE
            b.tvSezonNot.text = S("Sezon 1 Mayıs – 30 Eylül. Sezon boyunca her gece 20:00–08:00 arası sahil giriş yasağı ve ışık kısıtlaması uygulanır; 7 gün önce bildirimle hatırlatılır.", "Season: 1 May – 30 September. Every night 20:00–08:00 a beach entry ban and light restriction apply; you are reminded 7 days before.")
        }
    }

    private fun karsilastirmaKarti(o: PanelOzeti) {
        val otelRolu = o.otel != null && o.uyumOrani != null
        b.kartKarsilastirma.visibility = if (otelRolu) View.VISIBLE else View.GONE
        if (!otelRolu) return
        val benim = o.uyumOrani!!
        val k = o.karsilastirma
        b.kutuKarsilastirmaCubuk.removeAllViews()
        if (k == null) {
            b.tvKarsilastirma.text = S("Karşılaştırma için en az 3 başka otelin son 30 günlük verisi gerekiyor. Siz: %${"%.1f".format(benim)}", "Comparison needs 30-day data from at least 3 other hotels. You: ${"%.1f".format(benim)}%")
            b.tvKarsilastirmaFark.visibility = View.GONE
            return
        }
        val ort = "%.1f".format(k.ortalama)
        b.tvKarsilastirma.text = when (k.kapsam) {
            BolgeselKarsilastirma.Kapsam.BOLGE -> S("Bölgenizdeki (${o.otelIli}) otellerin ortalaması %$ort, siz %${"%.1f".format(benim)}.", "Hotels in your region (${o.otelIli}) average $ort%, you ${"%.1f".format(benim)}%.")
            BolgeselKarsilastirma.Kapsam.PLATFORM -> S("Bölgenizde (${o.otelIli}) karşılaştırma için yeterli otel yok. Platformdaki otellerin ortalaması %$ort, siz %${"%.1f".format(benim)}.", "Not enough hotels in your region (${o.otelIli}). Platform average $ort%, you ${"%.1f".format(benim)}%.")
        }
        b.kutuKarsilastirmaCubuk.addView(oranCubugu("Siz", benim, uyumRengi(benim)))
        b.kutuKarsilastirmaCubuk.addView(oranCubugu(if (k.kapsam == BolgeselKarsilastirma.Kapsam.BOLGE) S("Bölge ortalaması", "Regional average") else S("Platform ortalaması", "Platform average"), k.ortalama, renk(R.color.metin_soluk)))
        val fark = "%.1f".format(kotlin.math.abs(k.fark))
        b.tvKarsilastirmaFark.visibility = View.VISIBLE
        b.tvKarsilastirmaFark.text = when {
            k.fark >= 0.05 -> S("▲ Ortalamanın $fark puan üstündesiniz · ${k.toplamOtel} otel içinde ${k.sira}. sıra", "▲ $fark points above average · rank ${k.sira} of ${k.toplamOtel} hotels")
            k.fark <= -0.05 -> S("▼ Ortalamanın $fark puan altındasınız · ${k.toplamOtel} otel içinde ${k.sira}. sıra", "▼ $fark points below average · rank ${k.sira} of ${k.toplamOtel} hotels")
            else -> S("= Ortalamayla aynı seviyedesiniz · ${k.toplamOtel} otel içinde ${k.sira}. sıra", "= At the average · rank ${k.sira} of ${k.toplamOtel} hotels")
        }
        b.tvKarsilastirmaFark.setTextColor(renk(if (k.fark >= 0) R.color.basari else R.color.hata))
    }

    private fun oranCubugu(etiket: String, oran: Double, cubukRengi: Int): View = android.widget.LinearLayout(requireContext()).apply {
        orientation = android.widget.LinearLayout.VERTICAL; setPadding(0, 4, 0, 4)
        addView(android.widget.TextView(context).apply { text = "$etiket · %${"%.1f".format(oran)}"; textSize = 13f; setTextColor(renk(R.color.metin)) })
        addView(com.google.android.material.progressindicator.LinearProgressIndicator(context).apply {
            max = 1000; progress = (oran * 10).toInt()
            trackThickness = 24; trackCornerRadius = 12; trackStopIndicatorSize = 0; indicatorTrackGapSize = 0
            setIndicatorColor(cubukRengi); trackColor = renk(R.color.yuzey)
            contentDescription = "$etiket yüzde ${"%.1f".format(oran)}"
        })
    }

    private fun renk(id: Int) = ContextCompat.getColor(requireContext(), id)

    /** Web'deki esikSinifi ile aynı eşikler: >=90 yüksek, >=70 orta, altı düşük. */
    private fun uyumRengi(oran: Double) = renk(if (oran >= 90) R.color.basari else if (oran >= 70) R.color.uyari else R.color.hata)

    private fun pill(renk: Int) = GradientDrawable().apply { cornerRadius = 999f; setColor(renk) }

    private fun goster(o: PanelOzeti) {
        b.tvEmailEtiket.text = o.user.email
        b.tvEmail.text = o.user.email
        b.tvRol.text = o.user.rol.etiket
        b.satirOtel.visibility = if (o.otel != null) View.VISIBLE else View.GONE
        b.tvOtel.text = o.otel?.ad.orEmpty()
        riskKarti(o)

        // Puan ve rozet
        if (ilkGosterim) com.caretta.guard.ui.ortak.Animasyon.say(b.tvPuan, o.toplamPuan.toDouble()) { "${it.toInt()} puan" }
        else b.tvPuan.text = "${o.toplamPuan} puan"
        if (o.rozet != null) {
            b.tvRozet.visibility = View.VISIBLE; b.tvRozetYok.visibility = View.GONE
            b.tvRozet.text = when (o.rozet) { Rozet.BRONZ -> S("🥉 Bronz Rozet", "🥉 Bronze Badge"); Rozet.GUMUS -> S("🥈 Gümüş Rozet", "🥈 Silver Badge"); Rozet.ALTIN -> S("🥇 Altın Rozet", "🥇 Gold Badge") }
            b.tvRozet.background = pill(android.graphics.Color.parseColor(when (o.rozet) { Rozet.BRONZ -> "#CD7F32"; Rozet.GUMUS -> "#9AA5AD"; Rozet.ALTIN -> "#D4A72C" }))
        } else {
            b.tvRozet.visibility = View.GONE; b.tvRozetYok.visibility = View.VISIBLE
            b.tvRozetYok.text = S("Henüz rozet yok · Bronz rozete ${o.sonrakiRozeteKalan} kayıt kaldı", "No badge yet · ${o.sonrakiRozeteKalan} records to Bronze")
        }
        b.kartPuan.setOnClickListener { PuanDetaySheet().show(childFragmentManager, "puanDetay") }

        // Uyum kartı sadece otel çalışanında
        val uyum = o.uyumOrani
        b.kartUyum.visibility = if (uyum != null && o.user.rol == Rol.OTEL_CALISANI) View.VISIBLE else View.GONE
        if (uyum != null) {
            if (ilkGosterim) com.caretta.guard.ui.ortak.Animasyon.say(b.tvUyumOran, uyum) { "%" + "%.1f".format(it) }
            else b.tvUyumOran.text = "%" + "%.1f".format(uyum)
            b.tvUyumOran.setTextColor(uyumRengi(uyum))
            b.pbUyum.setProgressCompat(uyum.toInt(), true)
            b.pbUyum.setIndicatorColor(uyumRengi(uyum))
            b.tvUyumDetay.text = "${Tarih.goster(Tarih.gunOnce(29))} – ${Tarih.goster(Tarih.bugun())} · " + S("30 günde ${o.kanitGunSayisi} gün kanıt", "proof on ${o.kanitGunSayisi} of 30 days")
            val yuklendi = o.bugunKanitVarMi == true
            b.tvBugun.text = if (yuklendi) S("✓ Bugün kanıt yüklendi", "✓ Today's proof uploaded") else S("⚠ Bugün kanıt bekleniyor", "⚠ Today's proof pending")
            b.tvBugun.setTextColor(if (yuklendi) renk(R.color.beyaz) else renk(R.color.metin))
            b.tvBugun.background = pill(renk(if (yuklendi) R.color.adacayi else R.color.mercan))
        }

        karsilastirmaKarti(o)

        // Yuva kayıtları + durum dağılımı grafikleri
        DagilimCubugu.ciz(b.cubukBenim, b.lejantBenim, DagilimCubugu.yuvaDilimleri(requireContext(), o.durumDagilimi), S("Henüz kaydın yok — grafik ilk kayıtla oluşur.", "No records yet — the chart appears with your first record."))
        b.grupCevre.visibility = if (o.cevreDagilimi != null) View.VISIBLE else View.GONE
        o.cevreDagilimi?.let { DagilimCubugu.ciz(b.cubukCevre, b.lejantCevre, DagilimCubugu.yuvaDilimleri(requireContext(), it), S("Otelin 7 km çevresinde henüz kayıt yok.", "No records within 7 km of the hotel yet.")) }
        if (ilkGosterim) com.caretta.guard.ui.ortak.Animasyon.say(b.tvYuvaSayi, o.yuvaKayitToplam.toDouble(), 600) { it.toInt().toString() }
        else b.tvYuvaSayi.text = o.yuvaKayitToplam.toString()
        val son = o.sonYuvaKaydi
        b.tvYuvaDetay.text = if (son != null) S("Son kayıt: ", "Last record: ") + "${Tarih.goster(son.tarih)} · ${son.durum.etiket}"
        else S("Sahada gözlemlediğin yuvaları kaydederek başla.", "Start by recording nests you observe in the field.")
        if (ilkGosterim) kartlariSiraylaGetir()
        ilkGosterim = false
    }

    /** İlk açılışta panel kartları yukarıdan aşağı, 70 ms arayla belirir (sonraki yenilemelerde tekrarlanmaz). */
    private fun kartlariSiraylaGetir() {
        val kap = (b.root as ViewGroup).getChildAt(0) as? ViewGroup ?: return
        var sira = 0
        for (i in 0 until kap.childCount) {
            val v = kap.getChildAt(i)
            if (v.visibility == View.VISIBLE && v is ViewGroup) com.caretta.guard.ui.ortak.Animasyon.belir(v, 70L * sira++)
        }
    }

    /** Risk uyarı kartı: maddeler önem sırasıyla; buton kullanıcıyı sorunu çözeceği sekmeye götürür. */
    private fun riskKarti(o: PanelOzeti) {
        val r = o.riskUyarisi
        b.kartRisk.visibility = if (r != null) View.VISIBLE else View.GONE
        if (r == null) return
        val kritik = r.seviye == RiskUyarisi.Seviye.KRITIK
        b.kartRisk.setBackgroundResource(if (kritik) R.drawable.bg_kart_risk_kritik else R.drawable.bg_kart_risk_uyari)
        b.tvRiskBaslik.text = (if (kritik) "⛔ " else "⚠ ") + r.baslik
        b.tvRiskBaslik.setTextColor(renk(if (kritik) R.color.hata else R.color.uyari))
        b.kutuRiskMadde.removeAllViews()
        r.maddeler.forEach { m ->
            b.kutuRiskMadde.addView(android.widget.TextView(requireContext()).apply {
                text = "• " + m.metin
                textSize = 14f
                setTextColor(renk(R.color.metin))
                setPadding(0, 4, 0, 4)
            })
        }
        // Yönetici + SLA sorunu → Kararlar; çalışan → Otel Paneli (kanıt yükleme); yönetici + kanıt sorunu → Yönetim
        val slaSorunu = r.maddeler.any { it.tur == RiskUyarisi.Tur.SLA }
        val (hedef, etiket) = when {
            o.user.rol == Rol.OTEL_YONETICISI && slaSorunu -> R.id.kararFragment to getString(R.string.btn_kararlara_git)
            o.user.rol == Rol.OTEL_YONETICISI -> R.id.yoneticiFragment to getString(R.string.btn_yonetime_git)
            else -> R.id.kapanisFragment to getString(R.string.btn_kanit_yukle_git)
        }
        b.btnRiskAksiyon.text = etiket
        b.btnRiskAksiyon.setOnClickListener {
            requireActivity().findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNav).selectedItemId = hedef
        }
    }

    override fun onResume() { super.onResume(); vm.yenile() }
    override fun onDestroyView() { super.onDestroyView(); _b = null }
}

private fun S(tr: String, en: String) = DilYoneticisi.sec(tr, en)
