package com.caretta.guard.ui.yuva

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.caretta.guard.R
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import com.caretta.guard.databinding.FragmentYuvaBinding
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo

class YuvaFragment : Fragment() {
    private var _b: FragmentYuvaBinding? = null
    private val b get() = _b!!
    private val vm: YuvaViewModel by viewModels { YuvaViewModel.Factory(repo, oturum.kullaniciId) }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentYuvaBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = YuvaAdapter { YuvaFormSheet.duzenle(it.id).show(childFragmentManager, "yuva_form") }
        b.rvYuva.layoutManager = LinearLayoutManager(requireContext())
        b.rvYuva.adapter = adapter
        ItemTouchHelper(kaydirmaIleSil(adapter)).attachToRecyclerView(b.rvYuva)
        b.fabEkle.setOnClickListener { YuvaFormSheet.yeni().show(childFragmentManager, "yuva_form") }
        vm.kayitlar.observe(viewLifecycleOwner) { liste ->
            val buyudu = liste.size > adapter.itemCount
            adapter.submitList(liste) { if (buyudu) b.rvYuva.scrollToPosition(0) }
            b.tvBos.visibility = if (liste.isEmpty()) View.VISIBLE else View.GONE
            b.tvSayac.text = "${liste.size} kayıt"
        }
    }

    /** Kartı sola/sağa kaydırınca siler; Snackbar'daki "Geri Al" kaydı (ve puanı) geri getirir. */
    private fun kaydirmaIleSil(adapter: YuvaAdapter) = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
        private val boya = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(requireContext(), R.color.hata) }
        private val yazi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ContextCompat.getColor(requireContext(), R.color.beyaz); textSize = 15f * resources.displayMetrics.scaledDensity
            isFakeBoldText = true
        }

        override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, t: RecyclerView.ViewHolder) = false

        override fun onSwiped(vh: RecyclerView.ViewHolder, yon: Int) {
            val kayit = adapter.currentList.getOrNull(vh.bindingAdapterPosition) ?: return
            viewLifecycleOwner.lifecycleScope.launch {
                repo.yuvaSil(kayit)
                Snackbar.make(b.root, "Kayıt silindi", Snackbar.LENGTH_LONG)
                    .setAnchorView(b.fabEkle)
                    .setAction("Geri Al") { viewLifecycleOwner.lifecycleScope.launch { repo.yuvaGeriAl(kayit) } }
                    .show()
            }
        }

        override fun onChildDraw(c: Canvas, rv: RecyclerView, vh: RecyclerView.ViewHolder, dX: Float, dY: Float, aksiyon: Int, aktif: Boolean) {
            val v = vh.itemView
            val d = resources.displayMetrics.density
            val alt = v.bottom - 10 * d // kartın alt boşluğu (layout_marginBottom=10dp) kırmızıya taşmasın
            if (dX != 0f) {
                val r = if (dX > 0) RectF(v.left.toFloat(), v.top.toFloat(), v.left + dX, alt) else RectF(v.right + dX, v.top.toFloat(), v.right.toFloat(), alt)
                c.drawRoundRect(r, 14 * d, 14 * d, boya)
                val metin = "🗑 Sil"
                val y = (v.top + alt) / 2f - (yazi.descent() + yazi.ascent()) / 2f
                val x = if (dX > 0) v.left + 20 * d else v.right - 20 * d - yazi.measureText(metin)
                c.save(); c.clipRect(r); c.drawText(metin, x, y, yazi); c.restore()
            }
            super.onChildDraw(c, rv, vh, dX, dY, aksiyon, aktif)
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
