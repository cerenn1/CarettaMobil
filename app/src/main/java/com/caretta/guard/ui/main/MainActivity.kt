package com.caretta.guard.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.caretta.guard.R
import com.caretta.guard.bildirim.Bildirimler
import com.caretta.guard.bildirim.HatirlatmaZamanlayici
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
    private val bildirimIzni = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.caretta.guard.ui.ortak.DilYoneticisi.varsayilaniUygula()   // ilk açılışta Türkçe (yalnızca bir kez)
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

        b.btnTema.text = com.caretta.guard.ui.ortak.TemaYoneticisi.kayitli(this).simge
        b.btnTema.setOnClickListener { com.caretta.guard.ui.ortak.TemaYoneticisi.secimPenceresi(this) }
        b.btnDil.text = com.caretta.guard.ui.ortak.DilYoneticisi.gecerli().uppercase()
        b.btnDil.setOnClickListener { com.caretta.guard.ui.ortak.DilYoneticisi.degistir() }
        b.btnCikis.setOnClickListener {
            HatirlatmaZamanlayici.iptal(this)
            app.oturum.cikisYap()
            startActivity(Intent(this, LoginActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        }
        val navHost = supportFragmentManager.findFragmentById(b.navHost.id) as NavHostFragment

        // Alt menü rol belli olunca kurulur (her rolün menüsü ayrı dosya; en çok 5 öğe).
        lifecycleScope.launch {
            val user = repo.kullaniciGetir(app.oturum.kullaniciId)
            if (user == null) { b.btnCikis.performClick(); return@launch }
            // Web'deki JwtAuthFilter#isEnabled karşılığı: oturum açıkken pasif yapılan çalışan uygulamayı açınca çıkış yapılır
            if (!user.aktif) {
                android.widget.Toast.makeText(this@MainActivity, getString(R.string.hata_pasif_kisa), android.widget.Toast.LENGTH_LONG).show()
                b.btnCikis.performClick(); return@launch
            }
            val menu = when {
                user.rol == Rol.OTEL_CALISANI && user.otelId != null -> R.menu.menu_calisan
                user.rol == Rol.OTEL_YONETICISI && user.otelId != null -> R.menu.menu_yonetici
                else -> R.menu.menu_kullanici
            }
            b.bottomNav.inflateMenu(menu)
            b.bottomNav.setupWithNavController(navHost.navController)

            // Bildirime dokunarak gelindiyse ilgili sekmeye geç (menüde varsa)
            val hedef = intent.getIntExtra(Bildirimler.EKSTRA_HEDEF, 0)
            if (hedef != 0 && b.bottomNav.menu.findItem(hedef) != null) b.bottomNav.selectedItemId = hedef

            if (user.rol.otelRolumu) {
                bildirimIzniIste()
                HatirlatmaZamanlayici.planla(applicationContext)
            }
        }
    }

    /** Android 13+: bildirim izni bir kez sorulur (reddedilirse tekrar tekrar rahatsız edilmez). */
    private fun bildirimIzniIste() {
        if (android.os.Build.VERSION.SDK_INT < 33 || Bildirimler.izinVarMi(this)) return
        val p = getSharedPreferences("bildirimler", MODE_PRIVATE)
        if (p.getBoolean("izin_soruldu", false)) return
        p.edit().putBoolean("izin_soruldu", true).apply()
        bildirimIzni.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
}
