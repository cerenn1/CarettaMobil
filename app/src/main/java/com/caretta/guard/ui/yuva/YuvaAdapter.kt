package com.caretta.guard.ui.yuva

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.caretta.guard.data.model.YuvaKaydi
import com.caretta.guard.databinding.ItemYuvaBinding
import com.caretta.guard.util.Tarih

class YuvaAdapter : ListAdapter<YuvaKaydi, YuvaAdapter.VH>(Fark) {
    class VH(val b: ItemYuvaBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(ItemYuvaBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, pos: Int) {
        val k = getItem(pos)
        h.b.tvBaslik.text = k.bolge ?: "Bilinmeyen bölge"
        h.b.tvTarih.text = Tarih.goster(k.tarih)
        h.b.tvKonum.text = "%.4f, %.4f".format(k.latitude, k.longitude)
        h.b.tvNot.text = k.notlar.orEmpty()
        h.b.chipDurum.text = k.durum.etiket
    }

    private object Fark : DiffUtil.ItemCallback<YuvaKaydi>() {
        override fun areItemsTheSame(a: YuvaKaydi, b: YuvaKaydi) = a.id == b.id
        override fun areContentsTheSame(a: YuvaKaydi, b: YuvaKaydi) = a == b
    }
}
