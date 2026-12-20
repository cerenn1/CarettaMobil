package com.caretta.guard.domain

import com.caretta.guard.data.model.UyelikDurumu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UyelikKurallariTest {
    @Test fun koltukSiniri() {
        assertTrue(UyelikKurallari.bosKoltukVarMi(aktifCalisan = 0, satinAlinan = 1))
        assertFalse(UyelikKurallari.bosKoltukVarMi(aktifCalisan = 1, satinAlinan = 1))
        assertTrue(UyelikKurallari.koltukSinirMesaji(3, 3).contains("(3/3)"))
    }

    @Test fun adetVeTutar() {
        assertFalse(UyelikKurallari.gecerliAdetMi(0))
        assertTrue(UyelikKurallari.gecerliAdetMi(100))
        assertFalse(UyelikKurallari.gecerliAdetMi(101))
        assertEquals(3 * UyelikKurallari.KOLTUK_YILLIK_FIYAT_USD, UyelikKurallari.toplamTutar(3))
    }

    @Test fun premiumYalnizcaAktifUyelikte() {
        assertTrue(UyelikKurallari.premiumMu(UyelikDurumu.AKTIF))
        assertFalse(UyelikKurallari.premiumMu(UyelikDurumu.DENEME))
    }

    @Test fun davetKoduBicimi() {
        repeat(50) {
            val k = UyelikKurallari.davetKoduUret()
            assertEquals(8, k.length)
            assertTrue(k.all { it in UyelikKurallari.DAVET_ALFABESI })
        }
    }
}
