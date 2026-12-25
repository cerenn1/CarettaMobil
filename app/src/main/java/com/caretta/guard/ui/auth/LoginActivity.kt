package com.caretta.guard.ui.auth

import com.caretta.guard.ui.metin
import android.content.Intent
import android.os.Bundle
import androidx.annotation.StringRes
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.R
import com.caretta.guard.data.model.Bolgeler
import com.caretta.guard.data.model.Otel
import com.caretta.guard.data.model.Rol
import com.caretta.guard.data.repository.AuthSonuc
import com.caretta.guard.databinding.ActivityLoginBinding
import com.caretta.guard.ui.app
import com.caretta.guard.ui.main.MainActivity
import com.caretta.guard.ui.repo
import kotlinx.coroutines.launch

/**
 * Web sitesindeki açılış sayfası: hero + özellik kartları + "Kayıt Ol / Giriş Yap" sekmeli kart.
 * Üç hesap türü (Gözlemci / Otel Çalışanı / Otel Yöneticisi) için ayrı giriş arayüzü sunar.
 */
class LoginActivity : AppCompatActivity() {
    private lateinit var b: ActivityLoginBinding
    private var kayitModu = false
    private var secilenRol = Rol.KULLANICI
    private var oteller: List<Otel> = emptyList()

    /** Metinler strings.xml'den gelir (TR varsayılan, values-en İngilizce). */
    private class RolMetni(val emoji: String, @StringRes val baslik: Int, @StringRes val aciklama: Int, val demoEmail: String)
    private val rolMetinleri = mapOf(
        Rol.KULLANICI to RolMetni("🔭", R.string.rol_gozlemci, R.string.rol_gozlemci_alt, "demo@caretta.com"),
        Rol.OTEL_CALISANI to RolMetni("🏨", R.string.rol_calisan, R.string.rol_calisan_alt, "calisan@belek.com"),
        Rol.OTEL_YONETICISI to RolMetni("📊", R.string.rol_otel_yoneticisi, R.string.rol_yonetici_alt, "yonetici@belek.com")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.caretta.guard.ui.ortak.DilYoneticisi.varsayilaniUygula()   // ilk açılışta Türkçe (yalnızca bir kez)
        if (app.oturum.girisYapildiMi) { anaEkranaGec(); return }
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)
        // Kenardan kenara çizimde durum çubuğu logoyu kapatmasın: üst boşluk ekle.
        val ustBosluk = b.hero.paddingTop
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(b.root) { _, w ->
            val sb = w.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            b.hero.setPadding(b.hero.paddingLeft, ustBosluk + sb.top, b.hero.paddingRight, b.hero.paddingBottom)
            w
        }

        b.tabKayit.setOnClickListener { modSec(true) }
        b.tabGiris.setOnClickListener { modSec(false) }
        b.pillGozlemci.setOnClickListener { rolSec(Rol.KULLANICI) }
        b.pillCalisan.setOnClickListener { rolSec(Rol.OTEL_CALISANI) }
        b.pillYonetici.setOnClickListener { rolSec(Rol.OTEL_YONETICISI) }
        b.btnTema.text = com.caretta.guard.ui.ortak.TemaYoneticisi.kayitli(this).simge
        b.btnTema.setOnClickListener { com.caretta.guard.ui.ortak.TemaYoneticisi.secimPenceresi(this) }
        b.btnDil.text = com.caretta.guard.ui.ortak.DilYoneticisi.gecerli().uppercase()
        b.btnDil.setOnClickListener { com.caretta.guard.ui.ortak.DilYoneticisi.degistir() }
        // Alt bilgiye sürüm numarası (build.gradle'daki versionName) eklenir: APK'nın hangi sürüm olduğu ekrandan görülür.
        val surum = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull()
        if (surum != null) b.tvAltBilgi.append("\n" + getString(R.string.surum, surum))
        b.btnEtki.setOnClickListener { EtkiSheet().show(supportFragmentManager, "etki") }
        b.btnHeroKayit.setOnClickListener {
            modSec(true)
            b.scroll.post { b.scroll.smoothScrollTo(0, b.kartAuth.top - 16) }
        }
        b.btnGonder.setOnClickListener { gonder() }
        b.btnDemo.setOnClickListener {
            b.etEmail.setText(rolMetinleri.getValue(secilenRol).demoEmail)
            b.etSifre.setText("demo123")
        }

        b.tvYeniOtelLink.setOnClickListener {
            val acik = b.grupYeniOtel.visibility == View.VISIBLE
            b.grupYeniOtel.visibility = if (acik) View.GONE else View.VISIBLE
            b.tvYeniOtelLink.text = if (acik) getString(R.string.yeni_otel_ekle) else getString(R.string.yeni_otel_vazgec)
        }
        // Bölge seçilince o bölgenin merkez koordinatı forma dolar; kullanıcı isterse elle düzeltebilir.
        b.spYeniOtelBolge.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, Bolgeler.liste.map { it.ad })
        b.spYeniOtelBolge.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                val n = Bolgeler.liste[pos]
                b.etYeniLat.setText(n.lat.toString()); b.etYeniLon.setText(n.lon.toString())
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        b.btnOtelEkle.setOnClickListener { otelEkle() }

        lifecycleScope.launch { otelListesiniYukle(null) }

        modSec(false)
        rolSec(Rol.KULLANICI)
    }

    private fun pill(tv: TextView, aktif: Boolean) {
        tv.setBackgroundResource(if (aktif) R.drawable.bg_sekme_aktif else R.drawable.bg_sekme_pasif)
        tv.setTextColor(ContextCompat.getColor(this, if (aktif) R.color.beyaz else R.color.deniz))
    }

    private fun modSec(kayit: Boolean) {
        kayitModu = kayit
        pill(b.tabKayit, kayit); pill(b.tabGiris, !kayit)
        b.tvFormBaslik.text = if (kayit) getString(R.string.kayit_ol) else getString(R.string.giris_yap)
        b.btnGonder.text = if (kayit) getString(R.string.kayit_ol) else getString(R.string.giris_yap)
        b.btnDemo.visibility = if (kayit) View.GONE else View.VISIBLE
        b.tvMesaj.text = ""
        otelAlaniniGuncelle()
    }

    private fun rolSec(rol: Rol) {
        secilenRol = rol
        pill(b.pillGozlemci, rol == Rol.KULLANICI)
        pill(b.pillCalisan, rol == Rol.OTEL_CALISANI)
        pill(b.pillYonetici, rol == Rol.OTEL_YONETICISI)
        val m = rolMetinleri.getValue(rol)
        b.tvRolEmoji.text = m.emoji
        b.tvRolBaslik.text = rolBasligi(m)
        b.tvRolAciklama.setText(m.aciklama)
        b.tvMesaj.text = ""
        otelAlaniniGuncelle()
    }

    /** Otel listesini yeniden çeker; secId verilirse o oteli seçili getirir. */
    private suspend fun otelListesiniYukle(secId: Long?) {
        app.seedHazir.await()
        oteller = repo.otelleriGetir()
        val adlar = listOf(getString(R.string.otel_sec)) + oteller.map { it.ad }
        b.spOtel.adapter = ArrayAdapter(this@LoginActivity, android.R.layout.simple_spinner_dropdown_item, adlar)
        val i = oteller.indexOfFirst { it.id == secId }
        if (i >= 0) b.spOtel.setSelection(i + 1)
    }

    /**
     * Web'deki getString(R.string.yeni_otel_ekle) akışı. Web'de bu istek giriş gerektiriyordu;
     * mobilde yalnızca Yönetici kaydında gösteriliyor (oteli platforma getiren kişi yöneticidir).
     */
    private fun otelEkle() {
        val lat = b.etYeniLat.text.toString().replace(',', '.').toDoubleOrNull()
        val lon = b.etYeniLon.text.toString().replace(',', '.').toDoubleOrNull()
        if (lat == null || lon == null) return hata(getString(R.string.hata_enlem_boylam))
        val bolge = Bolgeler.liste.getOrNull(b.spYeniOtelBolge.selectedItemPosition)?.ad ?: ""
        b.btnOtelEkle.isEnabled = false
        lifecycleScope.launch {
            val (otel, hataMesaji) = repo.otelEkle(b.etYeniOtelAd.text.toString(), bolge, lat, lon)
            b.btnOtelEkle.isEnabled = true
            if (otel == null) return@launch hata(hataMesaji?.let { metin(it) } ?: getString(R.string.hata_otel_eklenemedi))
            otelListesiniYukle(otel.id)
            b.etDavet.setText(otel.davetKodu)
            b.etYeniOtelAd.setText("")
            b.grupYeniOtel.visibility = View.GONE
            b.tvYeniOtelLink.text = getString(R.string.yeni_otel_ekle)
            b.tvMesaj.setTextColor(ContextCompat.getColor(this@LoginActivity, R.color.basari))
            b.tvMesaj.text = getString(R.string.otel_eklendi, otel.davetKodu)
        }
    }

    private fun otelAlaniniGuncelle() {
        b.grupOtel.visibility = if (kayitModu && secilenRol.otelRolumu) View.VISIBLE else View.GONE
        val yoneticiKaydi = kayitModu && secilenRol == Rol.OTEL_YONETICISI
        b.tvYeniOtelLink.visibility = if (yoneticiKaydi) View.VISIBLE else View.GONE
        if (!yoneticiKaydi) b.grupYeniOtel.visibility = View.GONE
        if (this::b.isInitialized) {
            val m = rolMetinleri.getValue(secilenRol)
            b.tvRolBaslik.text = rolBasligi(m)
        }
    }

    private fun rolBasligi(m: RolMetni) = getString(if (kayitModu) R.string.rol_kaydi else R.string.rol_girisi, getString(m.baslik))

    private fun hata(mesaj: String) {
        b.tvMesaj.setTextColor(ContextCompat.getColor(this, R.color.hata))
        b.tvMesaj.text = mesaj
        b.btnGonder.isEnabled = true
    }

    private fun gonder() {
        val email = b.etEmail.text.toString().trim()
        val sifre = b.etSifre.text.toString()
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) return hata(getString(R.string.hata_eposta))
        if (kayitModu && sifre.length < 8) return hata(getString(R.string.hata_sifre_kisa))
        if (!kayitModu && sifre.isEmpty()) return hata(getString(R.string.hata_sifre_bos))

        val otelId = if (kayitModu && secilenRol.otelRolumu) oteller.getOrNull(b.spOtel.selectedItemPosition - 1)?.id else null
        if (kayitModu && secilenRol.otelRolumu && otelId == null) return hata(getString(R.string.hata_otel_sec))

        b.btnGonder.isEnabled = false
        lifecycleScope.launch {
            app.seedHazir.await()
            val sonuc = if (kayitModu) repo.kayitOl(email, sifre, secilenRol, otelId, b.etDavet.text.toString())
            else repo.girisYap(email, sifre)
            when (sonuc) {
                is AuthSonuc.Hata -> hata(if (sonuc.metinId != 0) getString(sonuc.metinId, *sonuc.argumanlar.toTypedArray()) else sonuc.mesaj)
                is AuthSonuc.Basarili -> {
                    // Giriş sekmesinde seçilen hesap türü, gerçek hesapla uyuşmalı.
                    if (!kayitModu && sonuc.user.rol != secilenRol) {
                        hata(getString(R.string.hata_yanlis_rol, getString(rolMetinleri.getValue(sonuc.user.rol).baslik)))
                    } else {
                        app.oturum.kullaniciId = sonuc.user.id
                        anaEkranaGec()
                    }
                }
            }
        }
    }

    private fun anaEkranaGec() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }
}
