package com.caretta.guard.domain

import com.caretta.guard.data.model.Rol
import com.caretta.guard.data.model.User

/**
 * Yöneticinin "Bölgedeki Yuva Kayıtları" listesinde kaydı kimin girdiğini gösteren etiket.
 *
 * Web'de bu alan herkes için sabit "Sahil Gönüllüsü" idi (kimlik sızmasın diye). Mobilde aynı gizlilik korunur,
 * tek fark: yönetici kendi otelinin çalışanlarını zaten Çalışanlar listesinde gördüğü için onların e-postası yazılır.
 * Başka otelin personeli ve gönüllüler yalnızca rol etiketiyle görünür; e-posta/isim asla gösterilmez.
 */
object KaydedenEtiketi {
    const val GONULLU = "Sahil Gönüllüsü"
    const val BASKA_OTEL = "Başka bir otelin personeli"

    fun hesapla(kaydeden: User?, yoneticininOtelId: Long): String = when {
        kaydeden == null -> GONULLU
        kaydeden.rol.otelRolumu && kaydeden.otelId == yoneticininOtelId -> "Ekibiniz · ${kaydeden.email}"
        kaydeden.rol.otelRolumu -> BASKA_OTEL
        else -> GONULLU
    }
}
