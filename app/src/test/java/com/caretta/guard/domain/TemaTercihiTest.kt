package com.caretta.guard.domain

import androidx.appcompat.app.AppCompatDelegate
import com.caretta.guard.ui.ortak.TemaYoneticisi.Tercih
import org.junit.Assert.assertEquals
import org.junit.Test

class TemaTercihiTest {
    @Test fun tercihlerDogruGeceModunaEslenir() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, Tercih.ACIK.mod)
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, Tercih.KOYU.mod)
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, Tercih.SISTEM.mod)
    }

    @Test fun kayitliDegerOkunur_bozukDegerSistemeDuser() {
        assertEquals(Tercih.KOYU, Tercih.adiyla("KOYU"))
        assertEquals(Tercih.SISTEM, Tercih.adiyla(null))
        assertEquals(Tercih.SISTEM, Tercih.adiyla("MOR"))
    }
}
