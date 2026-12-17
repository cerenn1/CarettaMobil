package com.caretta.guard.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.caretta.guard.data.model.*

@Database(
    entities = [Otel::class, User::class, YuvaKaydi::class, KapanisKaniti::class, KullaniciPuani::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun otelDao(): OtelDao
    abstract fun userDao(): UserDao
    abstract fun yuvaKaydiDao(): YuvaKaydiDao
    abstract fun kapanisKanitiDao(): KapanisKanitiDao
    abstract fun kullaniciPuaniDao(): KullaniciPuaniDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun getir(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "caretta_guard.db"
            ).build().also { instance = it }
        }
    }
}
