package com.caretta.guard.ui.ortak

import android.content.res.Configuration
import org.osmdroid.views.MapView
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter

/**
 * Koyu temada harita karolarının renklerini bir renk matrisiyle ters çevirir (gece haritası); beyaz zemin
 * tam siyaha değil koyu griye döner, göz yormaz.
 * Ek kütüphane veya başka bir karo sunucusu gerekmez; işaretçiler (yuva/otel) etkilenmez.
 */
object HaritaTemasi {
    private val GECE = ColorMatrixColorFilter(ColorMatrix(floatArrayOf(
        -0.85f, 0f, 0f, 0f, 235f,
        0f, -0.85f, 0f, 0f, 235f,
        0f, 0f, -0.85f, 0f, 240f,
        0f, 0f, 0f, 1f, 0f,
    )))

    fun uygula(map: MapView) {
        val koyu = (map.context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        map.overlayManager.tilesOverlay.setColorFilter(if (koyu) GECE else null)
    }
}
