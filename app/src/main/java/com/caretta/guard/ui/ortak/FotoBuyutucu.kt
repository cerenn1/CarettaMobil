package com.caretta.guard.ui.ortak

import android.app.Dialog
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Kayıt/ihlal kanıt fotoğrafını tam ekran gösterir (yönetici incelerken büyütüp bakabilsin).
 * Fotoğraf ekran boyutuna yakın örneklenerek arka planda çözülür; dosya yoksa/okunamazsa çökmeden kısa bir mesaj gösterilir.
 */
object FotoBuyutucu {
    /** Dosyayı en uzun kenarı ~[maksKenar] piksel olacak şekilde çözer. Arka plan iş parçacığında çağrılmalı. */
    fun coz(yol: String?, maksKenar: Int = 1600): Bitmap? = try {
        val dosya = yol?.let { File(it) }?.takeIf { it.exists() }
        if (dosya == null) null else {
            val sinir = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(dosya.path, sinir)
            var ornek = 1
            while (maxOf(sinir.outWidth, sinir.outHeight) / (ornek * 2) >= maksKenar) ornek *= 2
            BitmapFactory.decodeFile(dosya.path, BitmapFactory.Options().apply { inSampleSize = ornek })
        }
    } catch (e: Exception) { null } catch (e: OutOfMemoryError) { null }

    fun goster(c: Context, yol: String?) {
        val aktivite = aktiviteBul(c) ?: return
        aktivite.lifecycleScope.launch {
            val bmp = withContext(Dispatchers.IO) { coz(yol) }
            if (aktivite.isFinishing || aktivite.isDestroyed) return@launch
            if (bmp == null) {
                Toast.makeText(aktivite, R.string.foto_dosya_yok, Toast.LENGTH_SHORT).show()
                return@launch
            }
            val d = Dialog(aktivite, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
            val iv = ImageView(aktivite).apply {
                setImageBitmap(bmp)
                scaleType = ImageView.ScaleType.FIT_CENTER
                setBackgroundColor(Color.BLACK)
                contentDescription = aktivite.getString(R.string.foto_buyuk_aciklama)
                setOnClickListener { d.dismiss() }   // dokununca kapanır
            }
            d.setContentView(iv, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            d.show()
            Toast.makeText(aktivite, R.string.foto_kapat_ipucu, Toast.LENGTH_SHORT).show()
        }
    }

    private fun aktiviteBul(c: Context): FragmentActivity? {
        var x: Context? = c
        while (x is ContextWrapper) { if (x is FragmentActivity) return x; x = x.baseContext }
        return null
    }
}
