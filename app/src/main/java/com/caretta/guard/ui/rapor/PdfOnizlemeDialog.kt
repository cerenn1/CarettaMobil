package com.caretta.guard.ui.rapor

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.FileProvider
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.R
import com.caretta.guard.databinding.DialogPdfOnizlemeBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Üretilen PDF'in sayfalarını (Android PdfRenderer ile) gösterir; "Paylaş" sistem paylaşım menüsünü açar. */
class PdfOnizlemeDialog : DialogFragment() {
    private var _b: DialogPdfOnizlemeBinding? = null
    private val b get() = _b!!

    override fun getTheme() = R.style.Tema_TamEkranDialog

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = DialogPdfOnizlemeBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val dosya = File(requireArguments().getString(ARG_YOL)!!)
        b.tvPdfBaslik.text = requireArguments().getString(ARG_BASLIK)
        b.btnPdfKapat.setOnClickListener { dismiss() }
        b.btnPdfPaylas.setOnClickListener { paylas(dosya) }

        val genislik = resources.displayMetrics.widthPixels
        b.tvPdfBilgi.text = "Sayfalar hazırlanıyor…"
        viewLifecycleOwner.lifecycleScope.launch {
            val sayfalar = withContext(Dispatchers.IO) { ciz(dosya, genislik) }
            b.tvPdfBilgi.text = "${dosya.name} · ${sayfalar.size} sayfa · ${dosya.length() / 1024} KB"
            sayfalar.forEach { bmp ->
                b.kutuSayfalar.addView(ImageView(requireContext()).apply {
                    setImageBitmap(bmp); adjustViewBounds = true; elevation = 4f
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 16 }
                })
            }
        }
    }

    /** Her PDF sayfasını ekran genişliğinde bir bitmap'e çizer. */
    private fun ciz(dosya: File, genislik: Int): List<Bitmap> =
        ParcelFileDescriptor.open(dosya, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { r ->
                (0 until r.pageCount).map { i ->
                    r.openPage(i).use { p ->
                        val yukseklik = genislik * p.height / p.width
                        Bitmap.createBitmap(genislik, yukseklik, Bitmap.Config.ARGB_8888).also {
                            it.eraseColor(Color.WHITE)
                            p.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        }
                    }
                }
            }
        }

    private fun paylas(dosya: File) {
        val uri = FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.fileprovider", dosya)
        val niyet = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, b.tvPdfBaslik.text.toString())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(niyet, "PDF'i paylaş"))
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }

    companion object {
        private const val ARG_YOL = "yol"; private const val ARG_BASLIK = "baslik"
        fun ac(dosya: File, baslik: String) = PdfOnizlemeDialog().apply {
            arguments = Bundle().apply { putString(ARG_YOL, dosya.path); putString(ARG_BASLIK, baslik) }
        }
    }
}
