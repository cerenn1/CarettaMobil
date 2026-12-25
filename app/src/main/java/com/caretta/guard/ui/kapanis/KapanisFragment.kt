package com.caretta.guard.ui.kapanis

import com.caretta.guard.ui.ortak.DilYoneticisi
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.R
import com.caretta.guard.databinding.FragmentKapanisBinding
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo
import com.caretta.guard.ui.rapor.uyumRaporuAkisi
import com.caretta.guard.util.FotografHatasi
import com.caretta.guard.util.FotografYardimcisi
import com.caretta.guard.util.Tarih
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Web'deki "Otel Kapanış Kanıtı Paneli": halka uyum göstergesi + bugünün kanıtını kamera/galeriyle yükleme. */
class KapanisFragment : Fragment() {
    private var _b: FragmentKapanisBinding? = null
    private val b get() = _b!!

    private var otelId: Long? = null
    private var secilenUri: Uri? = null
    private var cekimUri: Uri? = null

    // Galeriden seçim: sistemin fotoğraf seçicisi (izin gerektirmez).
    private val galeri = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) fotografSecildi(uri) }

    // Kamera: fotoğraf FileProvider üzerinden geçici dosyaya yazılır (CAMERA izni gerekmez).
    private val kamera = registerForActivityResult(ActivityResultContracts.TakePicture()) { basarili ->
        if (basarili) cekimUri?.let { fotografSecildi(it) }
    }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentKapanisBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.btnGaleri.setOnClickListener { galeri.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        b.btnCek.setOnClickListener {
            val klasor = File(requireContext().cacheDir, "foto").apply { mkdirs() }
            val dosya = File(klasor, "cekim_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.fileprovider", dosya)
            cekimUri = uri
            kamera.launch(uri)
        }
        b.btnYukle.setOnClickListener { yukle() }
        b.btnUyumRaporu.setOnClickListener { otelId?.let { uyumRaporuAkisi(it) } }
        yuklemeDurumuGuncelle()
    }

    /** Önizleme küçültülerek ve arka planda çözülür: yüksek çözünürlüklü fotoğraf belleği doldurup uygulamayı kapatmasın. */
    private fun fotografSecildi(uri: Uri) {
        viewLifecycleOwner.lifecycleScope.launch {
            val ctx = requireContext().applicationContext
            val onizleme = withContext(Dispatchers.IO) { FotografYardimcisi.onizleme(ctx, uri) }
            val bb = _b ?: return@launch
            if (onizleme == null) {
                secilenUri = null
                mesaj(getString(R.string.foto_hata_okunamadi), true)
            } else {
                secilenUri = uri
                bb.ivOnizleme.setImageBitmap(onizleme)
                bb.tvOnizlemeBos.visibility = View.GONE
                mesaj("", false)
            }
            yuklemeDurumuGuncelle()
        }
    }

    private fun yuklemeDurumuGuncelle() {
        b.btnYukle.isEnabled = secilenUri != null && otelId != null && b.grupSecim.isEnabled
        solukGoster(b.btnYukle)
    }

    /** Kapalı buton soluk görünür: kullanıcı butonun neden tepki vermediğini anlasın (bugün kanıt zaten yüklüyse). */
    private fun solukGoster(v: View) { v.alpha = if (v.isEnabled) 1f else 0.45f }

    private fun mesaj(m: String, hata: Boolean) {
        b.tvMesaj.setTextColor(ContextCompat.getColor(requireContext(), if (hata) R.color.hata else R.color.basari))
        b.tvMesaj.text = m
    }

    private fun yukle() {
        val uri = secilenUri ?: return mesaj(getString(R.string.hata_foto_sec), true)
        val otel = otelId ?: return
        b.btnYukle.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Doğrulama + EXIF temizliği + yeniden adlandırma ağır iş: arka planda.
                val ctx = requireContext().applicationContext
                val dosya = withContext(Dispatchers.IO) { FotografYardimcisi.guvenliKaydet(ctx, uri) }
                if (repo.kapanisKanitiYukle(oturum.kullaniciId, otel, dosya.absolutePath)) {
                    secilenUri = null
                    // Bugünün kanıtı geldi: çubukta bekleyen "kanıt eksik" bildirimi kalkar; 20:00 alarmı da kanıtı görüp sessiz kalır
                    com.caretta.guard.bildirim.Bildirimler.kanitBildiriminiKaldir(requireContext().applicationContext)
                    com.caretta.guard.ui.ortak.Onay.goster(requireActivity())
                    Snackbar.make(b.root, getString(R.string.kanit_yuklendi), Snackbar.LENGTH_LONG).show()
                    yenile()
                } else {
                    dosya.delete()
                    mesaj(getString(R.string.hata_kanit_var), true)
                }
            } catch (e: FotografHatasi) {
                if (_b == null) return@launch
                mesaj(e.message ?: getString(R.string.foto_hata_yuklenemedi), true)
                yuklemeDurumuGuncelle()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {   // beklenmeyen her hata: uygulama kapanmasın, kullanıcı tekrar deneyebilsin
                android.util.Log.e("KapanisFragment", "Kanıt yüklenemedi", e)
                if (_b == null) return@launch
                mesaj(getString(R.string.foto_hata_yuklenemedi), true)
                yuklemeDurumuGuncelle()
            }
            context?.let { File(it.cacheDir, "foto").listFiles()?.forEach { f -> f.delete() } }
        }
    }

    override fun onResume() { super.onResume(); yenile() }

    private fun yenile() {
        viewLifecycleOwner.lifecycleScope.launch {
            val uid = oturum.kullaniciId
            val r = repo   // arka plan iş parçacığında requireActivity() çağrılmasın diye önceden alınır
            val o = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { r.panelOzeti(uid) } ?: return@launch
            val uyum = o.uyumOrani ?: return@launch
            otelId = o.otel?.id
            val renk = ContextCompat.getColor(requireContext(), if (uyum >= 90) R.color.basari else if (uyum >= 70) R.color.uyari else R.color.hata)
            b.tvOtel.text = o.otel?.ad.orEmpty()
            b.gauge.setProgressCompat(uyum.toInt(), true)
            b.gauge.setIndicatorColor(renk)
            com.caretta.guard.ui.ortak.Animasyon.say(b.tvGauge, uyum.toInt().toDouble()) { "%" + it.toInt() }
            b.tvDetay.text = "${Tarih.goster(Tarih.gunOnce(29))} – ${Tarih.goster(Tarih.bugun())} · " + S("${o.takipGunSayisi} takip gününde ${o.kanitGunSayisi} gün kanıt", "proof on ${o.kanitGunSayisi} of ${o.takipGunSayisi} tracked days") +
                (o.otel?.katilimTarihi?.takeIf { it > Tarih.gunOnce(29) }?.let { "\n" + S("(Otel ${Tarih.goster(it)} tarihinde katıldı; önceki günler sayılmaz)", "(Hotel joined on ${Tarih.goster(it)}; earlier days are not counted)") } ?: "")
            val yuklendi = o.bugunKanitVarMi == true
            b.tvBugun.text = if (yuklendi) S("✓ Bugün kanıt yüklendi", "✓ Today's proof uploaded") else S("⚠ Bugün kanıt bekleniyor", "⚠ Today's proof pending")
            b.tvBugun.setTextColor(ContextCompat.getColor(requireContext(), if (yuklendi) R.color.beyaz else R.color.metin))
            b.tvBugun.background = GradientDrawable().apply {
                cornerRadius = 999f
                setColor(ContextCompat.getColor(requireContext(), if (yuklendi) R.color.adacayi else R.color.mercan))
            }

            // Bugün zaten kanıt varsa: yeni yükleme kapalı, varsa yüklenen fotoğraf gösterilir.
            b.grupSecim.isEnabled = !yuklendi
            b.btnCek.isEnabled = !yuklendi; b.btnGaleri.isEnabled = !yuklendi
            solukGoster(b.btnCek); solukGoster(b.btnGaleri)
            if (yuklendi) {
                val yol = otelId?.let { repo.bugunKaniti(it)?.fotografUri }
                if (yol != null && File(yol).exists()) { b.ivOnizleme.setImageURI(Uri.fromFile(File(yol))); b.tvOnizlemeBos.visibility = View.GONE }
                else { b.ivOnizleme.setImageDrawable(null); b.tvOnizlemeBos.visibility = View.VISIBLE; b.tvOnizlemeBos.text = S("Bugünün kanıtı kayıtlı (fotoğrafsız demo kaydı)", "Today's proof recorded (demo entry without photo)") }
                mesaj(getString(R.string.kanit_zaten_yuklu), false)
            } else if (secilenUri == null) {
                b.ivOnizleme.setImageDrawable(null); b.tvOnizlemeBos.visibility = View.VISIBLE; b.tvOnizlemeBos.text = getString(R.string.foto_secilmedi)
            }
            yuklemeDurumuGuncelle()
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}

private fun S(tr: String, en: String) = DilYoneticisi.sec(tr, en)
