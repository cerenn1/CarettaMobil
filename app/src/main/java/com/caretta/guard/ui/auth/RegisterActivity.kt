package com.caretta.guard.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.data.model.Rol
import com.caretta.guard.data.repository.AuthSonuc
import com.caretta.guard.databinding.ActivityRegisterBinding
import com.caretta.guard.ui.app
import com.caretta.guard.ui.main.MainActivity
import com.caretta.guard.ui.repo
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {
    private lateinit var b: ActivityRegisterBinding

    private val rolSecimi: Rol
        get() = when (b.rgRol.checkedRadioButtonId) {
            b.rbCalisan.id -> Rol.OTEL_CALISANI
            b.rbYonetici.id -> Rol.OTEL_YONETICISI
            else -> Rol.KULLANICI
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.toolbar.setNavigationOnClickListener { finish() }

        // Otel rollerinde davet kodu alanı görünür (web'deki akışla aynı).
        b.rgRol.setOnCheckedChangeListener { _, _ ->
            b.tilDavet.visibility = if (rolSecimi.otelRolumu) View.VISIBLE else View.GONE
        }
        b.btnKayit.setOnClickListener { kayitDene() }
    }

    private fun kayitDene() {
        val ad = b.etAd.text.toString().trim()
        val email = b.etEmail.text.toString().trim()
        val sifre = b.etSifre.text.toString()
        val davet = b.etDavet.text.toString().trim()
        val rol = rolSecimi

        b.tilAd.error = if (ad.length < 2) "Ad en az 2 karakter olmalı" else null
        b.tilEmail.error = if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) "Geçerli bir e-posta girin" else null
        b.tilSifre.error = if (sifre.length < 6) "Şifre en az 6 karakter olmalı" else null
        b.tilDavet.error = if (rol.otelRolumu && davet.isEmpty()) "Otel davet kodu gerekli" else null
        if (listOf(b.tilAd, b.tilEmail, b.tilSifre, b.tilDavet).any { it.error != null }) return

        b.btnKayit.isEnabled = false
        lifecycleScope.launch {
            app.seedHazir.await()
            when (val sonuc = repo.kayitOl(ad, email, sifre, rol, davet)) {
                is AuthSonuc.Basarili -> {
                    app.oturum.kullaniciId = sonuc.user.id
                    startActivity(Intent(this@RegisterActivity, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                }
                is AuthSonuc.Hata -> {
                    b.btnKayit.isEnabled = true
                    Snackbar.make(b.root, sonuc.mesaj, Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }
}
