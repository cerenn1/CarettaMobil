package com.caretta.guard.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayInputStream
import java.io.File
import java.util.UUID

/** Fotoğraf doğrulanamazsa kullanıcıya gösterilecek mesajı taşır. */
class FotografHatasi(mesaj: String) : Exception(mesaj)

/**
 * Kapanış kanıtı fotoğrafını güvenle uygulama içine alır (web'deki yükleme kurallarının mobil karşılığı):
 *  - en çok 10 MB,
 *  - yalnızca gerçek JPEG/PNG içeriği (dosya imzası/magic byte kontrolü, uzantı/MIME'a güvenilmez),
 *  - dosya adı sunucuda değil cihazda UUID ile yeniden üretilir (kullanıcının dosya adı kullanılmaz),
 *  - görüntü yeniden kodlanarak EXIF meta verisi (GPS konumu, cihaz modeli) tamamen silinir.
 */
object FotografYardimcisi {
    const val MAKS_BAYT = 10 * 1024 * 1024
    private const val MAKS_KENAR = 1600

    /** @return uygulamanın özel klasörüne yazılmış temiz dosya. Arka plan iş parçacığında çağrılmalı. */
    fun guvenliKaydet(context: Context, uri: Uri, klasorAdi: String = "kapanis"): File {
        val bayt = context.contentResolver.openInputStream(uri)?.use { girdi ->
            // minSdk 24'te readNBytes yok: 10 MB + 1 bayta kadar elle oku, sınırı aşarsa reddet.
            val cikti = java.io.ByteArrayOutputStream()
            val tampon = ByteArray(64 * 1024)
            while (true) {
                val n = girdi.read(tampon)
                if (n < 0) break
                cikti.write(tampon, 0, n)
                if (cikti.size() > MAKS_BAYT) throw FotografHatasi("Fotoğraf en fazla 10 MB olabilir")
            }
            cikti.toByteArray()
        } ?: throw FotografHatasi("Fotoğraf okunamadı")

        val png = bayt.size > 8 && bayt[0] == 0x89.toByte() && bayt[1] == 0x50.toByte() && bayt[2] == 0x4E.toByte() && bayt[3] == 0x47.toByte()
        val jpeg = bayt.size > 3 && bayt[0] == 0xFF.toByte() && bayt[1] == 0xD8.toByte() && bayt[2] == 0xFF.toByte()
        if (!png && !jpeg) throw FotografHatasi("Yalnızca JPG veya PNG fotoğraf yüklenebilir")

        // Çözünürlüğü sınırla (bellek ve depolama için), sonra EXIF yönüne göre döndür.
        val sinirlar = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bayt, 0, bayt.size, sinirlar)
        if (sinirlar.outWidth <= 0 || sinirlar.outHeight <= 0) throw FotografHatasi("Geçerli bir görüntü dosyası değil")
        var ornek = 1
        while (maxOf(sinirlar.outWidth, sinirlar.outHeight) / ornek > MAKS_KENAR * 2) ornek *= 2
        var bitmap = BitmapFactory.decodeByteArray(bayt, 0, bayt.size, BitmapFactory.Options().apply { inSampleSize = ornek })
            ?: throw FotografHatasi("Geçerli bir görüntü dosyası değil")

        val dondur = if (jpeg) yonDerece(bayt) else 0
        val olcek = MAKS_KENAR.toFloat() / maxOf(bitmap.width, bitmap.height)
        if (dondur != 0 || olcek < 1f) {
            val m = Matrix().apply { if (olcek < 1f) postScale(olcek, olcek); if (dondur != 0) postRotate(dondur.toFloat()) }
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
        }

        val klasor = File(context.filesDir, klasorAdi).apply { mkdirs() }
        val dosya = File(klasor, UUID.randomUUID().toString() + if (png) ".png" else ".jpg")
        dosya.outputStream().use { bitmap.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 85, it) }
        return dosya
    }

    private fun yonDerece(bayt: ByteArray): Int = try {
        when (ExifInterface(ByteArrayInputStream(bayt)).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    } catch (e: Exception) { 0 }
}
