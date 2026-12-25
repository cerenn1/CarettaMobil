package com.caretta.guard.ui.yonetici

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.caretta.guard.R
import com.caretta.guard.data.model.UyelikDurumu
import com.caretta.guard.data.repository.YoneticiOzeti
import com.caretta.guard.databinding.FragmentYoneticiBinding
import com.caretta.guard.databinding.ItemCalisanBinding
import com.caretta.guard.domain.UyelikKurallari
import com.caretta.guard.ui.metin
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.rapor.uyumRaporuAkisi
import com.caretta.guard.ui.repo
import com.caretta.guard.ui.yuva.YuvaAdapter
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Web'deki "Otel Yöneticisi Paneli": üyelik/koltuk/davet kodu + demo koltuk satın alma, çalışanlar (aktif/pasif), 7 km bölgesel yuva kayıtları. */
class YoneticiFragment : Fragment() {
    private var _b: FragmentYoneticiBinding? = null
    private val b get() = _b!!
    private val adapter = YuvaAdapter { kararaGonder(it) }   // karta dokununca: Kararlar'a gönder

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentYoneticiBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.rvBolgesel.layoutManager = LinearLayoutManager(requireContext())
        b.rvBolgesel.adapter = adapter
        b.btnKoltukSatinAl.setOnClickListener { satinAlmaPenceresi() }
    }

    override fun onResume() { super.onResume(); yukle() }

    private fun renk(id: Int) = ContextCompat.getColor(requireContext(), id)
    private fun pill(arka: Int) = GradientDrawable().apply { cornerRadius = 999f; setColor(arka) }

    private fun yukle() {
        viewLifecycleOwner.lifecycleScope.launch {
            val user = repo.kullaniciGetir(oturum.kullaniciId) ?: return@launch
            val otelId = user.otelId ?: return@launch
            val r = repo   // arka plan iş parçacığında requireActivity() çağrılmasın diye önceden alınır
            val ozet = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { r.yoneticiOzeti(otelId) } ?: return@launch
            val bb = _b ?: return@launch
            goster(bb, ozet)
            bildirimdekiKaydiAc(ozet)
        }
    }

    /**
     * Yuva kaydını Kararlar'a taşır: yönetici ihlal türünü seçer, kaydın tarihi/notu/fotoğrafıyla yeni bir ihlal bildirimi
     * açılır (risk skoru ve müdahale süresi mevcut kurallarla hesaplanır). Karar, her zamanki gibi Kararlar ekranında verilir.
     * Aynı kayıt karar beklerken ikinci kez gönderilmez (nottaki "[Yuva kaydı #id]" etiketiyle kontrol edilir).
     */
    private fun kararaGonder(k: com.caretta.guard.data.model.YuvaKaydi) {
        val kategoriler = com.caretta.guard.data.model.IhlalKategorisi.entries
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.karara_gonder_baslik)
            .setItems(kategoriler.map { it.etiket }.toTypedArray()) { _, i -> if (kategoriler[i] == com.caretta.guard.data.model.IhlalKategorisi.DIGER) digerNotuSor(k) else kararaGonderOnayla(k, kategoriler[i]) }
            .setNegativeButton(R.string.btn_vazgec, null)
            .show()
    }

    /** "Diğer" seçilince kısa bir açıklama notu istenir (boş bırakılabilir). */
    private fun digerNotuSor(k: com.caretta.guard.data.model.YuvaKaydi) {
        val et = android.widget.EditText(requireContext()).apply {
            hint = com.caretta.guard.ui.ortak.DilYoneticisi.sec("Kısa not (örn. ne gördünüz?)", "Short note (e.g. what did you see?)")
            maxLines = 3; filters = arrayOf(android.text.InputFilter.LengthFilter(200))
        }
        val kutu = android.widget.FrameLayout(requireContext()).apply { val p = (20 * resources.displayMetrics.density).toInt(); setPadding(p, p / 2, p, 0); addView(et) }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(com.caretta.guard.ui.ortak.DilYoneticisi.sec("Diğer — kısa not ekleyin", "Other — add a short note"))
            .setView(kutu)
            .setPositiveButton(android.R.string.ok) { _, _ -> kararaGonderOnayla(k, com.caretta.guard.data.model.IhlalKategorisi.DIGER, et.text.toString().trim()) }
            .setNegativeButton(R.string.btn_vazgec, null)
            .show()
    }

    private fun kararaGonderOnayla(k: com.caretta.guard.data.model.YuvaKaydi, kat: com.caretta.guard.data.model.IhlalKategorisi, ekNot: String = "") {
        viewLifecycleOwner.lifecycleScope.launch {
            val user = repo.kullaniciGetir(oturum.kullaniciId) ?: return@launch
            val otelId = user.otelId ?: return@launch
            val etiket = "[Yuva kaydı #${k.id}]"
            val zatenVar = repo.bekleyenIhlaller(otelId).any { it.notlar?.contains(etiket) == true }
            val bb = _b ?: return@launch
            val mesaj = if (zatenVar) getString(R.string.karara_gonder_zaten) else {
                val not = listOfNotNull(etiket, ekNot.takeIf { it.isNotBlank() }, k.bolge, k.notlar?.takeIf { it.isNotBlank() }).joinToString(" · ")
                val saat = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                val b = repo.ihlalBildir(oturum.kullaniciId, otelId, kat, k.tarih, saat, not, k.fotografYolu)
                getString(R.string.karara_gonderildi, b.riskSkoru, b.oncelik.etiket)
            }
            Snackbar.make(bb.root, mesaj, Snackbar.LENGTH_LONG)
                .setAction(R.string.btn_kararlara_git) {
                    requireActivity().findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNav).selectedItemId = R.id.kararFragment
                }.show()
        }
    }

    /** "Riskli yuva kaydı" bildirimine dokunarak gelindiyse o kaydın özetini gösterir (bir kez; sonra ekstra silinir). */
    private fun bildirimdekiKaydiAc(ozet: YoneticiOzeti) {
        val niyet = activity?.intent ?: return
        val id = niyet.getLongExtra(com.caretta.guard.bildirim.Bildirimler.EKSTRA_YUVA, -1L)
        if (id < 0) return
        niyet.removeExtra(com.caretta.guard.bildirim.Bildirimler.EKSTRA_YUVA)
        val k = ozet.bolgeselKayitlar.firstOrNull { it.id == id }
            ?.takeIf { it.durum == com.caretta.guard.data.model.YuvaDurumu.RISK_ALTINDA }
        val d = MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.risk_detay_baslik)
        if (k == null) {
            d.setMessage(R.string.risk_detay_bulunamadi)
        } else {
            d.setMessage(getString(R.string.risk_detay_metin, k.bolge ?: "—", com.caretta.guard.util.Tarih.goster(k.tarih),
                String.format(Locale.US, "%.5f, %.5f", k.latitude, k.longitude),
                ozet.kaydedenEtiketleri[k.id] ?: "—", k.notlar ?: "—") +
                if (k.fotografYolu.isNullOrBlank()) getString(R.string.risk_detay_foto_yok) else "")
            if (!k.fotografYolu.isNullOrBlank())
                d.setNeutralButton(R.string.btn_fotografi_gor) { _, _ -> com.caretta.guard.ui.ortak.FotoBuyutucu.goster(requireContext(), k.fotografYolu) }
            // Kayıt listede: oraya kaydır
            val sira = ozet.bolgeselKayitlar.indexOf(k)
            _b?.root?.postDelayed({
                val bb = _b ?: return@postDelayed
                bb.rvBolgesel.layoutManager?.findViewByPosition(sira)?.let { v -> bb.root.smoothScrollTo(0, bb.rvBolgesel.top + v.top) }
            }, 300)
        }
        d.setPositiveButton(R.string.btn_kapat, null).show()
    }

    private fun goster(bb: FragmentYoneticiBinding, ozet: YoneticiOzeti) {
        val otel = ozet.otel
        bb.tvOtel.text = otel.ad
        val premium = UyelikKurallari.premiumMu(otel.uyelikDurumu)
        bb.tvUyelik.text = getString(R.string.yonetici_uyelik, getString(when (otel.uyelikDurumu) {
            UyelikDurumu.DENEME -> R.string.uyelik_deneme
            UyelikDurumu.AKTIF -> R.string.uyelik_aktif
            UyelikDurumu.PASIF -> R.string.uyelik_pasif
        })) +
            if (otel.uyelikDurumu == UyelikDurumu.DENEME) getString(R.string.yonetici_deneme_koltugu, UyelikKurallari.DENEME_KOLTUK_SAYISI) else ""
        bb.tvUyelik.setTextColor(renk(if (premium) R.color.basari else R.color.uyari))
        val pasifSayisi = ozet.calisanlar.count { !it.user.aktif }
        bb.tvKoltuk.text = getString(R.string.yonetici_koltuk, ozet.kullanilanKoltuk, otel.koltukSayisi) +
            if (pasifSayisi > 0) getString(R.string.yonetici_pasif_koltuk, pasifSayisi) else ""
        bb.pbKoltuk.max = otel.koltukSayisi.coerceAtLeast(1)
        bb.pbKoltuk.setProgressCompat(ozet.kullanilanKoltuk, true)
        bb.pbKoltuk.setIndicatorColor(renk(if (ozet.kullanilanKoltuk >= otel.koltukSayisi) R.color.uyari else R.color.turkuaz_koyu))
        bb.tvDavet.text = getString(R.string.yonetici_davet, otel.davetKodu) + getString(R.string.davet_kopyala_ipucu)
        // Eski Java sürümündeki "Kopyala" butonunun karşılığı: koda dokununca panoya kopyalanır (çalışana iletmek için)
        bb.tvDavet.setOnClickListener {
            val pano = requireContext().getSystemService(android.content.ClipboardManager::class.java)
            pano?.setPrimaryClip(android.content.ClipData.newPlainText(getString(R.string.otel_davet_kodu), otel.davetKodu))
            Snackbar.make(bb.root, getString(R.string.davet_kopyalandi, otel.davetKodu), Snackbar.LENGTH_SHORT).show()
        }
        bb.btnUyumRaporu.setOnClickListener { uyumRaporuAkisi(otel.id) }

        // Satın alma geçmişi
        bb.listeSatinAlma.removeAllViews()
        val tarih = SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr"))
        if (ozet.satinAlmalar.isEmpty()) bb.listeSatinAlma.addView(soluk(getString(R.string.satin_alma_yok)))
        ozet.satinAlmalar.forEach {
            bb.listeSatinAlma.addView(soluk(getString(R.string.satin_alma_satir, tarih.format(Date(it.olusturulma)), it.koltukSayisi, it.toplamTutarUsd,
                getString(if (it.tamamlanma != null) R.string.satin_alma_tamam else R.string.satin_alma_bekliyor))))
        }

        // Çalışanlar: aktif/pasif anahtarı
        bb.listeCalisan.removeAllViews()
        if (ozet.calisanlar.isEmpty()) bb.listeCalisan.addView(soluk(getString(R.string.calisan_yok)))
        ozet.calisanlar.forEach { satirVeri ->
            val u = satirVeri.user
            val satir = ItemCalisanBinding.inflate(layoutInflater, bb.listeCalisan, false)
            satir.tvEposta.text = u.email
            satir.tvAlt.text = getString(R.string.calisan_kanit_sayisi, satirVeri.kanitGunSayisi)
            satir.tvDurum.text = getString(if (u.aktif) R.string.calisan_durum_aktif else R.string.calisan_durum_pasif)
            satir.tvDurum.setTextColor(renk(if (u.aktif) R.color.beyaz else R.color.metin))
            satir.tvDurum.background = pill(renk(if (u.aktif) R.color.adacayi else R.color.kum_koyu))
            satir.root.alpha = if (u.aktif) 1f else 0.75f
            satir.swAktif.isChecked = u.aktif
            satir.swAktif.setOnCheckedChangeListener { sw, yeni ->
                if (!sw.isPressed) return@setOnCheckedChangeListener   // yalnızca kullanıcının dokunuşu
                if (!yeni) {
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.pasif_yap_baslik)
                        .setMessage(getString(R.string.pasif_yap_mesaj, u.email))
                        .setNegativeButton(R.string.btn_vazgec) { _, _ -> sw.isChecked = true }
                        .setOnCancelListener { sw.isChecked = true }
                        .setPositiveButton(R.string.btn_pasif_yap) { _, _ -> durumDegistir(u.id, false) }
                        .show()
                } else durumDegistir(u.id, true)
            }
            bb.listeCalisan.addView(satir.root)
        }
        adapter.kaydedenEtiketi = { ozet.kaydedenEtiketleri[it.id] }
        adapter.supheRozetleri = ozet.supheRozetleri
        // Etiket/rozet değişince aynı kayıtlar da yeniden çizilsin (DiffUtil yalnızca kayıt değişimini görür)
        adapter.submitList(ozet.bolgeselKayitlar) { adapter.notifyDataSetChanged() }
        val supheli = ozet.supheRozetleri.count { it.value.isNotEmpty() }
        bb.tvSupheOzet.text = getString(R.string.supheli_ozet, supheli)
        bb.tvSupheOzet.visibility = if (supheli > 0) View.VISIBLE else View.GONE
        com.caretta.guard.ui.ortak.BosDurum.goster(bb.bosBolgesel, ozet.bolgeselKayitlar.isEmpty(), R.string.bos_bolge, R.string.bos_bolge_metin)
    }

    private fun soluk(metin: String) = TextView(requireContext()).apply {
        text = metin; textSize = 13f; setTextColor(renk(R.color.metin_soluk)); setPadding(0, 4, 0, 4)
    }

    private fun durumDegistir(calisanId: Long, aktif: Boolean) {
        viewLifecycleOwner.lifecycleScope.launch {
            val hata = repo.calisanDurumuDegistir(oturum.kullaniciId, calisanId, aktif)
            val bb = _b ?: return@launch
            Snackbar.make(bb.root, hata?.let { requireContext().metin(it) } ?: if (aktif) getString(R.string.calisan_aktif) else getString(R.string.calisan_pasif), Snackbar.LENGTH_LONG).show()
            yukle()   // hata olduysa anahtar eski haline döner
        }
    }

    /** Stripe ödeme sayfasının yerine geçen demo pencere: adet + toplam tutar, onaylayınca satın alma TAMAMLANDI olur. */
    private fun satinAlmaPenceresi() {
        val ctx = requireContext()
        val pad = (20 * resources.displayMetrics.density).toInt()
        val girdi = EditText(ctx).apply {
            inputType = InputType.TYPE_CLASS_NUMBER; setText("1"); setSelection(1)
            hint = getString(R.string.koltuk_ipucu, UyelikKurallari.EN_AZ_KOLTUK, UyelikKurallari.EN_FAZLA_KOLTUK)
        }
        val toplam = TextView(ctx).apply { textSize = 15f; setTextColor(renk(R.color.lacivert)); setPadding(0, pad / 2, 0, 0) }
        val not = TextView(ctx).apply {
            textSize = 12f; setTextColor(renk(R.color.metin_soluk)); setPadding(0, pad / 2, 0, 0)
            text = getString(R.string.koltuk_demo_notu)
        }
        fun guncelle() {
            val adet = girdi.text.toString().toIntOrNull() ?: 0
            toplam.text = if (UyelikKurallari.gecerliAdetMi(adet))
                getString(R.string.koltuk_toplam, adet, UyelikKurallari.KOLTUK_YILLIK_FIYAT_USD, UyelikKurallari.toplamTutar(adet))
            else getString(R.string.hata_koltuk_adet, UyelikKurallari.EN_AZ_KOLTUK, UyelikKurallari.EN_FAZLA_KOLTUK)
        }
        girdi.doAfterTextChanged { guncelle() }
        guncelle()
        val kutu = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad / 2, pad, 0); addView(girdi); addView(toplam); addView(not) }
        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.koltuk_baslik)
            .setView(kutu)
            .setNegativeButton(R.string.btn_vazgec, null)
            .setPositiveButton(R.string.btn_demo_odeme) { _, _ ->
                val adet = girdi.text.toString().toIntOrNull() ?: 0
                viewLifecycleOwner.lifecycleScope.launch {
                    val hata = repo.koltukSatinAl(oturum.kullaniciId, adet)
                    val bb = _b ?: return@launch
                    Snackbar.make(bb.root, hata?.let { requireContext().metin(it) } ?: getString(R.string.odeme_tamam, adet), Snackbar.LENGTH_LONG).show()
                    yukle()
                }
            }
            .show()
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
