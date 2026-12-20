package com.caretta.guard.domain

import com.caretta.guard.data.model.Rol
import com.caretta.guard.data.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class KaydedenEtiketiTest {
    private fun u(email: String, rol: Rol, otelId: Long?) = User(email = email, ad = "x", sifreHash = "h", tuz = "t", rol = rol, otelId = otelId)

    @Test fun kendiOtelininCalisaniEpostasiylaGorunur() {
        assertEquals("Ekibiniz · a@belek.com", KaydedenEtiketi.hesapla(u("a@belek.com", Rol.OTEL_CALISANI, 1), 1))
    }

    @Test fun baskaOtelinPersoneliAnonimKalir() {
        val e = KaydedenEtiketi.hesapla(u("b@side.com", Rol.OTEL_YONETICISI, 2), 1)
        assertEquals(KaydedenEtiketi.BASKA_OTEL, e)
        assertFalse(e.contains("@"))
    }

    @Test fun gonulluVeBilinmeyenSabitEtiketAlir() {
        assertEquals(KaydedenEtiketi.GONULLU, KaydedenEtiketi.hesapla(u("g@caretta.com", Rol.KULLANICI, null), 1))
        assertEquals(KaydedenEtiketi.GONULLU, KaydedenEtiketi.hesapla(null, 1))
    }
}
