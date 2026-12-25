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
    private val adapter = YuvaAdapter()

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
            val ozet = repo.yoneticiOzeti(user.otelId ?: return@launch) ?: return@launch
            val bb = _b ?: return@launch
            goster(bb, ozet)
        }
    }

    private fun goster(bb: FragmentYoneticiBinding, ozet: YoneticiOzeti) {
        val otel = ozet.otel
        bb.tvOtel.text = otel.ad
        val premium = UyelikKurallari.premiumMu(otel.uyelikDurumu)
        bb.tvUyelik.text = "Üyelik durumu: ${otel.uyelikDurumu.etiket}" + if (otel.uyelikDurumu == UyelikDurumu.DENEME) " · ${UyelikKurallari.DENEME_KOLTUK_SAYISI} deneme koltuğu" else ""
        bb.tvUyelik.setTextColor(renk(if (premium) R.color.basari else R.color.uyari))
        val pasifSayisi = ozet.calisanlar.count { !it.user.aktif }
        bb.tvKoltuk.text = "Koltuk: ${ozet.kullanilanKoltuk} / ${otel.koltukSayisi} kullanılıyor" + if (pasifSayisi > 0) " · $pasifSayisi pasif çalışan koltuk kullanmıyor" else ""
        bb.pbKoltuk.max = otel.koltukSayisi.coerceAtLeast(1)
        bb.pbKoltuk.setProgressCompat(ozet.kullanilanKoltuk, true)
        bb.pbKoltuk.setIndicatorColor(renk(if (ozet.kullanilanKoltuk >= otel.koltukSayisi) R.color.uyari else R.color.turkuaz_koyu))
        bb.tvDavet.text = "Davet kodu: ${otel.davetKodu}"
        bb.btnUyumRaporu.setOnClickListener { uyumRaporuAkisi(otel.id) }

        // Satın alma geçmişi
        bb.listeSatinAlma.removeAllViews()
        val tarih = SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr"))
        if (ozet.satinAlmalar.isEmpty()) bb.listeSatinAlma.addView(soluk("Henüz satın alma yok — otel deneme sürümünde."))
        ozet.satinAlmalar.forEach {
            bb.listeSatinAlma.addView(soluk("${tarih.format(Date(it.olusturulma))} · +${it.koltukSayisi} koltuk · ${it.toplamTutarUsd} USD · ${if (it.tamamlanma != null) "Tamamlandı ✓" else "Bekliyor"}"))
        }

        // Çalışanlar: aktif/pasif anahtarı
        bb.listeCalisan.removeAllViews()
        if (ozet.calisanlar.isEmpty()) bb.listeCalisan.addView(soluk("Henüz çalışan yok. Davet kodunu paylaşarak çalışan ekleyebilirsin."))
        ozet.calisanlar.forEach { satirVeri ->
            val u = satirVeri.user
            val satir = ItemCalisanBinding.inflate(layoutInflater, bb.listeCalisan, false)
            satir.tvEposta.text = u.email
            satir.tvAlt.text = "Son 30 günde ${satirVeri.kanitGunSayisi} gün kapanış kanıtı"
            satir.tvDurum.text = if (u.aktif) "Aktif" else "Pasif · giriş yapamaz"
            satir.tvDurum.setTextColor(renk(if (u.aktif) R.color.beyaz else R.color.metin))
            satir.tvDurum.background = pill(renk(if (u.aktif) R.color.adacayi else R.color.kum_koyu))
            satir.root.alpha = if (u.aktif) 1f else 0.75f
            satir.swAktif.isChecked = u.aktif
            satir.swAktif.setOnCheckedChangeListener { sw, yeni ->
                if (!sw.isPressed) return@setOnCheckedChangeListener   // yalnızca kullanıcının dokunuşu
                if (!yeni) {
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Çalışanı pasif yap")
                        .setMessage("${u.email} artık giriş yapamayacak ve koltuk kullanmayacak. Eklediği yuva kayıtları ve kapanış kanıtları silinmez. Devam edilsin mi?")
                        .setNegativeButton("Vazgeç") { _, _ -> sw.isChecked = true }
                        .setOnCancelListener { sw.isChecked = true }
                        .setPositiveButton("Pasif Yap") { _, _ -> durumDegistir(u.id, false) }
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
        bb.tvSupheOzet.text = "⚠️ $supheli kayıt doğrulama bekliyor — rozetli kartlar listenin başında."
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
            Snackbar.make(bb.root, hata ?: if (aktif) getString(R.string.calisan_aktif) else getString(R.string.calisan_pasif), Snackbar.LENGTH_LONG).show()
            yukle()   // hata olduysa anahtar eski haline döner
        }
    }

    /** Stripe ödeme sayfasının yerine geçen demo pencere: adet + toplam tutar, onaylayınca satın alma TAMAMLANDI olur. */
    private fun satinAlmaPenceresi() {
        val ctx = requireContext()
        val pad = (20 * resources.displayMetrics.density).toInt()
        val girdi = EditText(ctx).apply {
            inputType = InputType.TYPE_CLASS_NUMBER; setText("1"); setSelection(1)
            hint = "Koltuk sayısı (${UyelikKurallari.EN_AZ_KOLTUK}–${UyelikKurallari.EN_FAZLA_KOLTUK})"
        }
        val toplam = TextView(ctx).apply { textSize = 15f; setTextColor(renk(R.color.lacivert)); setPadding(0, pad / 2, 0, 0) }
        val not = TextView(ctx).apply {
            textSize = 12f; setTextColor(renk(R.color.metin_soluk)); setPadding(0, pad / 2, 0, 0)
            text = "Demo akış: gerçek ödeme alınmaz. Web sürümünde bu adımda Stripe ödeme sayfası açılır. Fiyat örnek amaçlıdır."
        }
        fun guncelle() {
            val adet = girdi.text.toString().toIntOrNull() ?: 0
            toplam.text = if (UyelikKurallari.gecerliAdetMi(adet))
                "Toplam: $adet × ${UyelikKurallari.KOLTUK_YILLIK_FIYAT_USD} USD = ${UyelikKurallari.toplamTutar(adet)} USD / yıl"
            else "Tek seferde ${UyelikKurallari.EN_AZ_KOLTUK}–${UyelikKurallari.EN_FAZLA_KOLTUK} koltuk alınabilir"
        }
        girdi.doAfterTextChanged { guncelle() }
        guncelle()
        val kutu = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad / 2, pad, 0); addView(girdi); addView(toplam); addView(not) }
        MaterialAlertDialogBuilder(ctx)
            .setTitle("Koltuk Satın Al")
            .setView(kutu)
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Demo Ödemeyi Tamamla") { _, _ ->
                val adet = girdi.text.toString().toIntOrNull() ?: 0
                viewLifecycleOwner.lifecycleScope.launch {
                    val hata = repo.koltukSatinAl(oturum.kullaniciId, adet)
                    val bb = _b ?: return@launch
                    Snackbar.make(bb.root, hata ?: "Ödeme tamamlandı · +$adet koltuk eklendi, üyelik aktif", Snackbar.LENGTH_LONG).show()
                    yukle()
                }
            }
            .show()
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
