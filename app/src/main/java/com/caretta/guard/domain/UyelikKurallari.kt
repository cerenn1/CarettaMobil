package com.caretta.guard.domain

import com.caretta.guard.data.model.UyelikDurumu
import java.security.SecureRandom

/**
 * Koltuk bazlı üyelik kuralları (web: UyelikService + AuthService#rolVeOteliDogrula). Saf Kotlin → birim testli.
 *  - Yeni otel 1 deneme koltuğuyla başlar (web: VARSAYILAN_DENEME_KOLTUK_SAYISI = 1).
 *  - Çalışan kaydı ve pasif çalışanı yeniden aktif yapmak boş koltuk ister; yönetici koltuktan sayılmaz.
 *  - Tek seferde 1–100 koltuk alınabilir (web: @Min(1) @Max(100)).
 */
object UyelikKurallari {
    const val DENEME_KOLTUK_SAYISI = 1
    const val EN_AZ_KOLTUK = 1
    const val EN_FAZLA_KOLTUK = 100
    /** Demo fiyatı: gerçek ödeme alınmaz; web'de bu değer Stripe yapılandırmasından gelir. */
    const val KOLTUK_YILLIK_FIYAT_USD = 49

    fun bosKoltukVarMi(aktifCalisan: Int, satinAlinan: Int) = aktifCalisan < satinAlinan

    fun koltukSinirMesaji(aktifCalisan: Int, satinAlinan: Int) =
        "Koltuk sınırı doldu ($aktifCalisan/$satinAlinan). Yeni çalışan eklemek için otel yöneticisi koltuk satın almalı."

    fun premiumMu(durum: UyelikDurumu) = durum == UyelikDurumu.AKTIF

    fun gecerliAdetMi(adet: Int) = adet in EN_AZ_KOLTUK..EN_FAZLA_KOLTUK

    fun toplamTutar(adet: Int) = adet * KOLTUK_YILLIK_FIYAT_USD

    // Web'deki DavetKoduUretici ile aynı alfabe: karışan 0/O, 1/I harfleri yok. 32^8 ≈ 1,1 trilyon kombinasyon.
    const val DAVET_ALFABESI = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val DAVET_UZUNLUGU = 8
    private val rastgele = SecureRandom()

    fun davetKoduUret(): String = buildString { repeat(DAVET_UZUNLUGU) { append(DAVET_ALFABESI[rastgele.nextInt(DAVET_ALFABESI.length)]) } }
}
