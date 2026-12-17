package com.caretta.guard.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.caretta.guard.databinding.ActivityMainBinding
import com.caretta.guard.ui.app
import com.caretta.guard.ui.auth.LoginActivity

/** Alt gezinme çubuğuna sahip ana kabuk; ekranlar Navigation Component ile fragment olarak değişir. */
class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!app.oturum.girisYapildiMi) {
            startActivity(Intent(this, LoginActivity::class.java)); finish(); return
        }
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        val navHost = supportFragmentManager.findFragmentById(b.navHost.id) as NavHostFragment
        b.bottomNav.setupWithNavController(navHost.navController)
    }
}
