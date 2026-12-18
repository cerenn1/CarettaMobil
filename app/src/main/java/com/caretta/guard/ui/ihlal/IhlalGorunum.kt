package com.caretta.guard.ui.ihlal

import com.caretta.guard.R
import com.caretta.guard.data.model.Oncelik

/** Önceliğin renk kaynağı: Kritik kırmızı, Yüksek mercan, Orta sarı, Düşük yeşil. */
fun Oncelik.renk(): Int = when (this) {
    Oncelik.KRITIK -> R.color.hata
    Oncelik.YUKSEK -> R.color.mercan
    Oncelik.ORTA -> R.color.uyari
    Oncelik.DUSUK -> R.color.basari
}
