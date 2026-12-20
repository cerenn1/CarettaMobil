package com.caretta.guard.ui.ortak

import android.view.View
import android.widget.TextView
import com.caretta.guard.domain.SupheRozeti

/** Yuva ve ihlal kartlarında ortak: rozet yoksa satır gizli, varsa her rozet ayrı satırda. */
object SupheRozetGorunumu {
    fun uygula(tv: TextView, rozetler: List<SupheRozeti>) {
        tv.text = rozetler.joinToString("\n") { it.metin }
        tv.visibility = if (rozetler.isEmpty()) View.GONE else View.VISIBLE
        tv.contentDescription = rozetler.joinToString(". ") { "${it.metin}: ${it.aciklama}" }
    }
}
