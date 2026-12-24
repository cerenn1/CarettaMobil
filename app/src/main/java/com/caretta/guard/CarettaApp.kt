package com.caretta.guard

import android.app.Application
import com.caretta.guard.data.db.AppDatabase
import com.caretta.guard.data.repository.CarettaRepository
import com.caretta.guard.data.repository.OturumYoneticisi
import com.caretta.guard.data.seed.SeedData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration

/** Uygulama açılırken bir kez çalışır: veritabanını, repository'yi ve oturumu hazırlar, demo veriyi yükler. */
class CarettaApp : Application() {
    lateinit var repository: CarettaRepository
        private set
    lateinit var oturum: OturumYoneticisi
        private set
    val seedHazir = kotlinx.coroutines.CompletableDeferred<Unit>()

    override fun onCreate() {
        super.onCreate()
        com.caretta.guard.ui.ortak.TemaYoneticisi.uygula(this)   // kayıtlı açık/koyu tema tercihi, ilk ekran çizilmeden
        // OSMDroid: OpenStreetMap kullanım şartı gereği kimlik (user agent) zorunlu; önbellek uygulamanın kendi alanında.
        Configuration.getInstance().apply {
            userAgentValue = packageName
            osmdroidBasePath = java.io.File(cacheDir, "osmdroid")
            osmdroidTileCache = java.io.File(cacheDir, "osmdroid/tiles")
        }
        com.caretta.guard.bildirim.Bildirimler.kanallariOlustur(this)
        val db = AppDatabase.getir(this)
        repository = CarettaRepository(db)
        oturum = OturumYoneticisi(this)
        CoroutineScope(Dispatchers.IO).launch {
            SeedData.yukle(db, java.io.File(filesDir, "ihlal"))
            seedHazir.complete(Unit)
        }
    }
}
