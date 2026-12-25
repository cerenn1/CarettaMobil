package com.caretta.guard.bildirim

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.caretta.guard.R
import com.caretta.guard.ui.main.MainActivity

/**
 * Yerel bildirim yardımcıları (sunucu / Firebase yok; bildirimi cihazın kendisi üretir).
 * İki kanal var; kullanıcı Android ayarlarından her birini ayrı ayrı kapatabilir.
 */
object Bildirimler {
    const val KANAL_SLA = "sla_uyarilari"
    const val KANAL_HATIRLATMA = "gunluk_hatirlatmalar"
    /** Bildirime dokununca açılacak alt sekmenin id'si (ör. R.id.kararFragment). */
    const val EKSTRA_HEDEF = "hedef_sekme"

    const val ID_KANIT = 1
    const val ID_SEZON = 2
    fun idSla(ihlalId: Long) = 10_000 + ihlalId.toInt()

    /** Android 8+ kanalları zorunlu kılar; aynı id ile tekrar oluşturmak zararsızdır (uygulama her açılışta çağırır). */
    fun kanallariOlustur(c: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        c.getSystemService(NotificationManager::class.java).createNotificationChannels(listOf(
            NotificationChannel(KANAL_SLA, "İhlal müdahale süresi", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Kritik/Yüksek öncelikli ihlalin müdahale süresi dolmak üzereyken (yönetici)" },
            NotificationChannel(KANAL_HATIRLATMA, "Kanıt ve sezon hatırlatmaları", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "20:00'de kapanış kanıtı eksikse ve yuvalama sezonu yaklaşırken" }
        ))
    }

    /** Kanıt yüklenince bekleyen "kanıt eksik" bildirimi bildirim çubuğundan kaldırılır. */
    fun kanitBildiriminiKaldir(c: Context) = NotificationManagerCompat.from(c).cancel(ID_KANIT)

    fun izinVarMi(c: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(c).areNotificationsEnabled()

    @SuppressLint("MissingPermission")   // izinVarMi() kontrol ediyor
    fun goster(c: Context, id: Int, kanal: String, baslik: String, metin: String, hedefSekme: Int, ikon: Int) {
        if (!izinVarMi(c)) return
        val ac = Intent(c, MainActivity::class.java)
            .putExtra(EKSTRA_HEDEF, hedefSekme)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        // FLAG_IMMUTABLE: başka uygulama bu niyeti (intent) değiştiremez
        val pi = PendingIntent.getActivity(c, id, ac, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(c, kanal)
            .setSmallIcon(ikon)
            .setColor(ContextCompat.getColor(c, if (kanal == KANAL_SLA) R.color.hata else R.color.deniz))
            .setContentTitle(baslik)
            .setContentText(metin)
            .setStyle(NotificationCompat.BigTextStyle().bigText(metin))
            .setPriority(if (kanal == KANAL_SLA) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(if (kanal == KANAL_SLA) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(c).notify(id, n)
    }
}
