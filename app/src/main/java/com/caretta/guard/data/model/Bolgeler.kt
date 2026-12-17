package com.caretta.guard.data.model

import com.caretta.guard.util.haversineKm

class BolgeNoktasi(val ad: String, val lat: Double, val lon: Double)

/** Antalya kıyı şeridindeki yuvalama bölgeleri: seed verisi ve yuva formundaki "hızlı konum" seçimi için ortak liste. */
object Bolgeler {
    val liste = listOf(
        BolgeNoktasi("Belek", 36.8620, 31.0550),
        BolgeNoktasi("Side", 36.7670, 31.3900),
        BolgeNoktasi("Kemer", 36.5980, 30.5600),
        BolgeNoktasi("Kumluca-Adrasan", 36.3000, 30.5000),
        BolgeNoktasi("Patara", 36.2600, 29.3100),
        BolgeNoktasi("Dalyan-İztuzu", 36.7900, 28.6200)
    )

    /** Koordinata 25 km içindeki en yakın bölgenin adı; yoksa null. */
    fun enYakinAdi(lat: Double, lon: Double): String? =
        liste.minByOrNull { haversineKm(lat, lon, it.lat, it.lon) }
            ?.takeIf { haversineKm(lat, lon, it.lat, it.lon) <= 25.0 }?.ad
}
