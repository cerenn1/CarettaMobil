package com.caretta.guard.ui.ortak

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.caretta.guard.R

/**
 * Başarılı bir işlemden sonra (kanıt yükleme, kayıt ekleme, bildirim) kısa onay:
 * telefon hafifçe titrer ve ekranın ortasında yeşil bir ✓ yaylanarak belirip kaybolur.
 * Titreşim için izin gerekmez; sistemin "dokunma geri bildirimi" ayarına uyar.
 */
object Onay {
    fun goster(a: Activity) {
        val kok = a.findViewById<ViewGroup>(android.R.id.content) ?: return
        titret(kok)
        val d = a.resources.displayMetrics.density
        val boyut = (96 * d).toInt()
        val isaret = TextView(a).apply {
            text = "✓"
            textSize = 48f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(a, R.color.beyaz))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(ContextCompat.getColor(a, R.color.basari)) }
            elevation = 12 * d
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            layoutParams = FrameLayout.LayoutParams(boyut, boyut, Gravity.CENTER)
            scaleX = 0f; scaleY = 0f
        }
        kok.addView(isaret)
        isaret.animate().scaleX(1f).scaleY(1f).setDuration(380).setInterpolator(OvershootInterpolator(2.2f)).withEndAction {
            isaret.animate().alpha(0f).setStartDelay(650).setDuration(300).withEndAction { kok.removeView(isaret) }.start()
        }.start()
    }

    fun titret(v: View) {
        val tur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS
        v.performHapticFeedback(tur)
    }
}
