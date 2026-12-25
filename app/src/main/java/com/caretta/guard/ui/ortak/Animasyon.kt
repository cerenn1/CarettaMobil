package com.caretta.guard.ui.ortak

import android.animation.ValueAnimator
import android.provider.Settings
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.TextView
import com.caretta.guard.R

/**
 * Küçük, kütüphanesiz arayüz animasyonları. Cihazda "animasyonları kapat" (erişilebilirlik) açıksa
 * hepsi atlanır ve son değer doğrudan gösterilir.
 */
object Animasyon {
    private fun kapali(v: View): Boolean =
        Settings.Global.getFloat(v.context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

    /** Görünümü saydamdan belirtir ve 16dp aşağıdan yerine kaydırır. [gecikme] ile kartlar sırayla gelir. */
    fun belir(v: View, gecikme: Long = 0) {
        if (kapali(v)) { v.alpha = 1f; v.translationY = 0f; return }
        v.alpha = 0f
        v.translationY = 16f * v.resources.displayMetrics.density
        v.animate().alpha(1f).translationY(0f).setStartDelay(gecikme).setDuration(350).setInterpolator(DecelerateInterpolator()).start()
    }

    /**
     * Sayıyı 0'dan hedefe doğru sayarak yazar (örn. "%93,3", "120 puan"). [bicim] her ara değeri metne çevirir.
     * Aynı TextView'da önceki sayım sürüyorsa iptal edilir.
     */
    fun say(tv: TextView, hedef: Double, sure: Long = 900, bicim: (Double) -> String) {
        (tv.getTag(R.id.anim_sayac) as? ValueAnimator)?.cancel()
        if (kapali(tv) || hedef <= 0.0) { tv.text = bicim(hedef); return }
        val a = ValueAnimator.ofFloat(0f, hedef.toFloat()).apply {
            duration = sure
            interpolator = DecelerateInterpolator()
            addUpdateListener { tv.text = bicim((it.animatedValue as Float).toDouble()) }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) { tv.text = bicim(hedef) }
            })
        }
        tv.setTag(R.id.anim_sayac, a)
        a.start()
    }
}
