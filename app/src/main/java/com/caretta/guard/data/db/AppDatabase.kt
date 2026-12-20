package com.caretta.guard.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.caretta.guard.data.model.*

@Database(
    entities = [Otel::class, User::class, YuvaKaydi::class, KapanisKaniti::class, KullaniciPuani::class, IhlalBildirimi::class, KoltukSatinAlma::class],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun otelDao(): OtelDao
    abstract fun userDao(): UserDao
    abstract fun yuvaKaydiDao(): YuvaKaydiDao
    abstract fun kapanisKanitiDao(): KapanisKanitiDao
    abstract fun kullaniciPuaniDao(): KullaniciPuaniDao
    abstract fun ihlalBildirimiDao(): IhlalBildirimiDao
    abstract fun koltukSatinAlmaDao(): KoltukSatinAlmaDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun getir(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "caretta_guard.db"
            )
                // Geliştirme aşaması: şema değişince yerel veri silinip demo veri yeniden yüklenir (bkz. PROJE_DURUMU.md 5.2b).
                .fallbackToDestructiveMigration(true)
                .build().also { instance = it }
        }
    }
}
