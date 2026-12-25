package com.caretta.guard.ui

import android.app.Activity
import androidx.fragment.app.Fragment
import com.caretta.guard.CarettaApp
import com.caretta.guard.data.repository.CarettaRepository
import com.caretta.guard.data.repository.Metin
import com.caretta.guard.data.repository.OturumYoneticisi

val Activity.app get() = application as CarettaApp
val Fragment.app get() = requireActivity().application as CarettaApp
val Activity.repo: CarettaRepository get() = app.repository
val Fragment.repo: CarettaRepository get() = app.repository
val Fragment.oturum: OturumYoneticisi get() = app.oturum

/** Depodan gelen mesajı cihaz dilinde metne çevirir. */
fun android.content.Context.metin(m: Metin): String = getString(m.id, *m.argumanlar.toTypedArray())
