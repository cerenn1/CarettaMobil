package com.caretta.guard.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.caretta.guard.R
import com.caretta.guard.data.model.Rol
import com.caretta.guard.databinding.ActivityMainBinding
import com.caretta.guard.ui.app
import com.caretta.guard.ui.auth.LoginActivity
import com.caretta.guard.ui.repo
import kotlinx.coroutines.launch

/**
 * Ana kabuk. Web'deki gibi alt sekmeler HESAP TÜRÜNE göre belirlenir:
 *  - Gözlemci:        Ana Sayfa, Kayıtlarım
 *  - Otel Çalışanı:   Ana Sayfa, Kayıtlarım, Otel Paneli
 *  - Otel Yöneticisi: Ana Sayfa, Kayıtlarım, Yönetim
 */
class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!app.oturum.girisYapildiMi) {
            startActivity(Intent(this, LoginActivity::class.java)); finish(); return
        }
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        // Kenardan kenara çizimde durum çubuğu logoyu kapatmasın: üst boşluk ekle.
        val ustBosluk = b.header.paddingTop
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(b.root) { _, w ->
            val sb = w.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            b.header.setPadding(b.header.paddingLeft, ustBosluk + sb.top, b.header.paddingRight, b.header.paddingBottom)
            w
        }

        b.btnCikis.setOnClickListener {
            app.oturum.cikisYap()
            startActivity(Intent(this, LoginActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        }
        val navHost = supportFragmentManager.findFragmentById(b.navHost.id) as NavHostFragment
        b.bottomNav.setupWithNavController(navHost.navController)

        // Rol gelene kadar role özel sekmeleri gizle.
        b.bottomNav.menu.findItem(R.id.ihlalFragment).isVisible = false
        b.bottomNav.menu.findItem(R.id.kapanisFragment).isVisible = false
        b.bottomNav.menu.findItem(R.id.yoneticiFragment).isVisible = false
        lifecycleScope.launch {
            val user = repo.kullaniciGetir(app.oturum.kullaniciId)
            if (user == null) { b.btnCikis.performClick(); return@launch }
            b.bottomNav.menu.findItem(R.id.ihlalFragment).isVisible = user.rol == Rol.KULLANICI
            b.bottomNav.menu.findItem(R.id.kapanisFragment).isVisible = user.rol == Rol.OTEL_CALISANI && user.otelId != null
            b.bottomNav.menu.findItem(R.id.yoneticiFragment).isVisible = user.rol == Rol.OTEL_YONETICISI && user.otelId != null
        }
    }
}
