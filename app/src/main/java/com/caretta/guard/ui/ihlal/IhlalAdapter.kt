package com.caretta.guard.ui.ihlal

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import android.content.res.ColorStateList
import com.caretta.guard.R
import com.caretta.guard.data.model.IhlalBildirimi
import com.caretta.guard.data.model.IhlalDurumu
import com.caretta.guard.databinding.ItemIhlalBinding
import com.caretta.guard.domain.SlaHesaplayici
import com.caretta.guard.domain.SupheRozeti
import com.caretta.guard.ui.ortak.SupheRozetGorunumu
import com.caretta.guard.util.Tarih

/**
 * İhlal kartları (gözlemcinin kendi bildirimleri ve yöneticinin karar listesi ortak kullanır).
 * `otelAdlari` doluysa kartta otel adı da gösterilir. SLA satırı "şimdi"ye göre çizilir;
 * yönetici ekranı dakikada bir notifyDataSetChanged() ile tazeler.
 */
class IhlalAdapter(private val onTikla: ((IhlalBildirimi) -> Unit)? = null) :
    ListAdapter<IhlalBildirimi, IhlalAdapter.VH>(Fark) {

    var otelAdlari: Map<Long, String> = emptyMap()
    /** Yalnızca yönetici ekranında doldurulur: ihlal id → şüphe rozetleri. */
    var supheRozetleri: Map<Long, List<SupheRozeti>> = emptyMap()
    class VH(val b: ItemIhlalBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(ItemIhlalBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, pos: Int) {
        val k = getItem(pos); val c = h.itemView.context
        val renk = ContextCompat.getColor(c, k.oncelik.renk())
        h.b.kok.setOnClickListener(onTikla?.takeIf { k.durum == IhlalDurumu.BEKLIYOR }?.let { t -> View.OnClickListener { t(k) } })
        h.b.kok.isClickable = onTikla != null && k.durum == IhlalDurumu.BEKLIYOR
        h.b.vSerit.setBackgroundColor(renk)
        h.b.tvOncelik.text = k.oncelik.etiket.uppercase()
        ViewCompat.setBackgroundTintList(h.b.tvOncelik, ColorStateList.valueOf(renk))
        h.b.tvSkor.text = "Risk skoru ${k.riskSkoru}"
        h.b.tvZaman.text = "${Tarih.goster(k.olayTarihi)} · %02d:00".format(k.olaySaati)
        h.b.tvKategori.text = k.kategori.etiket
        h.b.tvOtel.text = otelAdlari[k.otelId].orEmpty()
        h.b.tvOtel.visibility = if (otelAdlari.isEmpty()) View.GONE else View.VISIBLE
        h.b.tvNot.text = k.notlar.orEmpty()
        h.b.tvNot.visibility = if (k.notlar.isNullOrBlank()) View.GONE else View.VISIBLE
        val kucuk = k.fotografYolu?.let { yol ->
            java.io.File(yol).takeIf { it.exists() }?.let { android.graphics.BitmapFactory.decodeFile(it.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = 4 }) }
        }
        h.b.ivFoto.setImageBitmap(kucuk)
        h.b.ivFoto.visibility = if (kucuk != null) View.VISIBLE else View.GONE
        // Dokununca tam ekran büyütülür (yönetici kanıtı incelerken)
        h.b.ivFoto.setOnClickListener { v -> com.caretta.guard.ui.ortak.FotoBuyutucu.goster(v.context, k.fotografYolu) }
        SupheRozetGorunumu.uygula(h.b.tvSuphe, supheRozetleri[k.id].orEmpty())

        if (k.durum == IhlalDurumu.BEKLIYOR) {
            val kalan = SlaHesaplayici.kalanMs(k.olusturulma, k.oncelik, System.currentTimeMillis())
            val asildi = kalan < 0
            h.b.tvSla.text = if (asildi) "⚠ SÜRE AŞILDI · ${SlaHesaplayici.sureMetni(kalan)} gecikti" else "⏱ Kalan süre ${SlaHesaplayici.sureMetni(kalan)} · müdahale ${k.oncelik.slaSaat} sa"
            h.b.tvSla.setBackgroundResource(if (asildi) R.drawable.bg_sekme_aktif else R.drawable.bg_sekme_pasif)
            ViewCompat.setBackgroundTintList(h.b.tvSla, if (asildi) ColorStateList.valueOf(ContextCompat.getColor(c, R.color.hata)) else null)
            h.b.tvSla.setTextColor(ContextCompat.getColor(c, if (asildi) R.color.beyaz else R.color.deniz))
            h.b.tvGerekce.visibility = View.GONE
        } else {
            val sure = k.kararZamani!! - k.olusturulma
            val icinde = SlaHesaplayici.slaIcindeMi(k.olusturulma, k.oncelik, k.kararZamani)
            h.b.tvSla.text = "✔ ${k.karar!!.etiket} · ${SlaHesaplayici.sureMetni(sure)} içinde" + if (icinde) "" else " (SLA aşıldı)"
            h.b.tvSla.setBackgroundResource(R.drawable.bg_sekme_pasif)
            ViewCompat.setBackgroundTintList(h.b.tvSla, null)
            h.b.tvSla.setTextColor(ContextCompat.getColor(c, if (icinde) R.color.basari else R.color.hata))
            h.b.tvGerekce.text = k.kararGerekcesi?.let { "Gerekçe: $it" }.orEmpty()
            h.b.tvGerekce.visibility = if (k.kararGerekcesi.isNullOrBlank()) View.GONE else View.VISIBLE
        }
    }

    private object Fark : DiffUtil.ItemCallback<IhlalBildirimi>() {
        override fun areItemsTheSame(a: IhlalBildirimi, b: IhlalBildirimi) = a.id == b.id
        override fun areContentsTheSame(a: IhlalBildirimi, b: IhlalBildirimi) = a == b
    }
}
