package com.caretta.guard.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.R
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

    private class RolMetni(val emoji: String, val baslik: String, val aciklama: String, val demoEmail: String)
    private val rolMetinleri = mapOf(
        Rol.KULLANICI to RolMetni("🔭", "Gözlemci", "Sahada yuva kaydı ekle, puan ve rozet kazan.", "demo@caretta.com"),
        Rol.OTEL_CALISANI to RolMetni("🏨", "Otel Çalışanı", "Günlük kapanış kanıtını yükle, uyum oranını izle.", "calisan@belek.com"),
        Rol.OTEL_YONETICISI to RolMetni("📊", "Otel Yöneticisi", "Çalışanları, üyeliği ve bölgesel kayıtları yönet.", "yonetici@belek.com")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
        b.btnHeroKayit.setOnClickListener {
            modSec(true)
            b.scroll.post { b.scroll.smoothScrollTo(0, b.kartAuth.top - 16) }
        }
        b.btnGonder.setOnClickListener { gonder() }
        b.btnDemo.setOnClickListener {
            b.etEmail.setText(rolMetinleri.getValue(secilenRol).demoEmail)
            b.etSifre.setText("demo123")
        }

        lifecycleScope.launch {
            app.seedHazir.await()
            oteller = repo.otelleriGetir()
            val adlar = listOf("Otel seç...") + oteller.map { it.ad }
            b.spOtel.adapter = ArrayAdapter(this@LoginActivity, android.R.layout.simple_spinner_dropdown_item, adlar)
        }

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
        b.tvFormBaslik.text = if (kayit) "Kayıt Ol" else "Giriş Yap"
        b.btnGonder.text = if (kayit) "Kayıt Ol" else "Giriş Yap"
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
        b.tvRolBaslik.text = m.baslik + if (kayitModu) " Kaydı" else " Girişi"
        b.tvRolAciklama.text = m.aciklama
        b.tvMesaj.text = ""
        otelAlaniniGuncelle()
    }

    private fun otelAlaniniGuncelle() {
        b.grupOtel.visibility = if (kayitModu && secilenRol.otelRolumu) View.VISIBLE else View.GONE
        if (this::b.isInitialized) {
            val m = rolMetinleri.getValue(secilenRol)
            b.tvRolBaslik.text = m.baslik + if (kayitModu) " Kaydı" else " Girişi"
        }
    }

    private fun hata(mesaj: String) {
        b.tvMesaj.setTextColor(ContextCompat.getColor(this, R.color.hata))
        b.tvMesaj.text = mesaj
        b.btnGonder.isEnabled = true
    }

    private fun gonder() {
        val email = b.etEmail.text.toString().trim()
        val sifre = b.etSifre.text.toString()
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) return hata("Geçerli bir e-posta girin")
        if (kayitModu && sifre.length < 8) return hata("Şifre en az 8 karakter olmalı")
        if (!kayitModu && sifre.isEmpty()) return hata("Şifre boş olamaz")

        val otelId = if (kayitModu && secilenRol.otelRolumu) oteller.getOrNull(b.spOtel.selectedItemPosition - 1)?.id else null
        if (kayitModu && secilenRol.otelRolumu && otelId == null) return hata("Lütfen bir otel seçin")

        b.btnGonder.isEnabled = false
        lifecycleScope.launch {
            app.seedHazir.await()
            val sonuc = if (kayitModu) repo.kayitOl(email, sifre, secilenRol, otelId, b.etDavet.text.toString())
            else repo.girisYap(email, sifre)
            when (sonuc) {
                is AuthSonuc.Hata -> hata(sonuc.mesaj)
                is AuthSonuc.Basarili -> {
                    // Giriş sekmesinde seçilen hesap türü, gerçek hesapla uyuşmalı.
                    if (!kayitModu && sonuc.user.rol != secilenRol) {
                        hata("Bu hesap \"${sonuc.user.rol.etiket}\" türünde. Lütfen doğru hesap türünü seçin.")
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
