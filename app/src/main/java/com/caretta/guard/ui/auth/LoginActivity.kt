package com.caretta.guard.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.data.repository.AuthSonuc
import com.caretta.guard.databinding.ActivityLoginBinding
import com.caretta.guard.ui.app
import com.caretta.guard.ui.main.MainActivity
import com.caretta.guard.ui.repo
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var b: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Oturum zaten açıksa giriş ekranını atla.
        if (app.oturum.girisYapildiMi) { anaEkranaGec(); return }
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.btnGiris.setOnClickListener { girisDene() }
        b.btnKayitGit.setOnClickListener { startActivity(Intent(this, RegisterActivity::class.java)) }
        b.btnDemo.setOnClickListener {
            b.etEmail.setText("demo@caretta.com")
            b.etSifre.setText("demo123")
        }
    }

    private fun girisDene() {
        val email = b.etEmail.text.toString().trim()
        val sifre = b.etSifre.text.toString()
        b.tilEmail.error = if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) "Geçerli bir e-posta girin" else null
        b.tilSifre.error = if (sifre.isEmpty()) "Şifre boş olamaz" else null
        if (b.tilEmail.error != null || b.tilSifre.error != null) return

        b.btnGiris.isEnabled = false
        lifecycleScope.launch {
            app.seedHazir.await() // ilk açılışta demo veri yüklenene kadar bekle
            when (val sonuc = repo.girisYap(email, sifre)) {
                is AuthSonuc.Basarili -> { app.oturum.kullaniciId = sonuc.user.id; anaEkranaGec() }
                is AuthSonuc.Hata -> {
                    b.btnGiris.isEnabled = true
                    Snackbar.make(b.root, sonuc.mesaj, Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun anaEkranaGec() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
