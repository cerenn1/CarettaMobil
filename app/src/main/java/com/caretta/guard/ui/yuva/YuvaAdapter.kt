package com.caretta.guard.ui.yuva

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.caretta.guard.R
import com.caretta.guard.data.model.YuvaDurumu
import com.caretta.guard.data.model.YuvaKaydi
import com.caretta.guard.databinding.ItemYuvaBinding
import com.caretta.guard.domain.SupheRozeti
import com.caretta.guard.ui.ortak.SupheRozetGorunumu
import com.caretta.guard.util.Tarih

/** Web'deki .yuva-card: durum rengine göre sol şerit, durum rozeti, mevsim rozeti, konum ve not. */
class YuvaAdapter(private val onTikla: ((YuvaKaydi) -> Unit)? = null) : ListAdapter<YuvaKaydi, YuvaAdapter.VH>(Fark) {
    class VH(val b: ItemYuvaBinding) : RecyclerView.ViewHolder(b.root)

    /** Yönetici listesinde "kim kaydetti" satırı; null dönerse (veya atanmazsa) satır gizli kalır. */
    var kaydedenEtiketi: ((YuvaKaydi) -> String?)? = null
    /** Yönetici listesinde şüpheli kayıt rozetleri (kayıt id → rozetler). */
    var supheRozetleri: Map<Long, List<SupheRozeti>> = emptyMap()

    override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(ItemYuvaBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, pos: Int) {
        val k = getItem(pos)
        h.b.kok.setOnClickListener(onTikla?.let { tikla -> View.OnClickListener { tikla(k) } })
        h.b.kok.isClickable = onTikla != null
        h.b.vSerit.setBackgroundColor(h.itemView.context.getColor(when (k.durum) {
            YuvaDurumu.AKTIF -> R.color.turkuaz
            YuvaDurumu.RISK_ALTINDA -> R.color.mercan
            YuvaDurumu.CIKIS_YAPTI -> R.color.adacayi
        }))
        h.b.tvDurum.text = h.itemView.context.getString(when (k.durum) {
            com.caretta.guard.data.model.YuvaDurumu.AKTIF -> com.caretta.guard.R.string.durum_aktif
            com.caretta.guard.data.model.YuvaDurumu.CIKIS_YAPTI -> com.caretta.guard.R.string.durum_cikis
            com.caretta.guard.data.model.YuvaDurumu.RISK_ALTINDA -> com.caretta.guard.R.string.durum_risk
        }).uppercase()
        h.b.tvTarih.text = Tarih.goster(k.tarih)
        val sezonda = Tarih.sezondaMi(k.tarih)
        h.b.tvMevsim.text = h.itemView.context.getString(if (sezonda) com.caretta.guard.R.string.sezon_ici else com.caretta.guard.R.string.sezon_disi)
        h.b.tvMevsim.setBackgroundResource(if (sezonda) R.drawable.bg_mevsim_sezonda else R.drawable.bg_mevsim_disi)
        h.b.tvMevsim.setTextColor(h.itemView.context.getColor(if (sezonda) R.color.deniz else R.color.metin_soluk))
        h.b.tvKonum.text = "📍 ${k.bolge?.let { if (it == "Özel konum") com.caretta.guard.ui.ortak.DilYoneticisi.sec(it, "Custom location") else it } ?: com.caretta.guard.ui.ortak.DilYoneticisi.sec("Konum", "Location")} · %.4f, %.4f".format(k.latitude, k.longitude)
        h.b.tvNot.text = k.notlar.orEmpty()
        h.b.tvNot.visibility = if (k.notlar.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
        val kaydeden = kaydedenEtiketi?.invoke(k)
        h.b.tvKaydeden.text = kaydeden?.let { "👤 Kaydeden: $it" }
        h.b.tvKaydeden.visibility = if (kaydeden != null) View.VISIBLE else View.GONE
        SupheRozetGorunumu.uygula(h.b.tvSuphe, supheRozetleri[k.id].orEmpty())
        // Kanıt fotoğrafı varsa küçültülmüş (1/4 çözünürlük) halde kartta göster
        val kucuk = k.fotografYolu?.let { yol ->
            java.io.File(yol).takeIf { it.exists() }?.let { android.graphics.BitmapFactory.decodeFile(it.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = 4 }) }
        }
        h.b.ivFoto.setImageBitmap(kucuk)
        h.b.ivFoto.visibility = if (kucuk != null) View.VISIBLE else View.GONE
        // Dokununca tam ekran büyütülür (yönetici kanıtı incelerken)
        h.b.ivFoto.setOnClickListener { v -> com.caretta.guard.ui.ortak.FotoBuyutucu.goster(v.context, k.fotografYolu) }
    }

    private object Fark : DiffUtil.ItemCallback<YuvaKaydi>() {
        override fun areItemsTheSame(a: YuvaKaydi, b: YuvaKaydi) = a.id == b.id
        override fun areContentsTheSame(a: YuvaKaydi, b: YuvaKaydi) = a == b
    }
}
