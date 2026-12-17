package com.caretta.guard.ui.profil

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.databinding.FragmentProfilBinding
import com.caretta.guard.ui.auth.LoginActivity
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo
import kotlinx.coroutines.launch

class ProfilFragment : Fragment() {
    private var _b: FragmentProfilBinding? = null
    private val b get() = _b!!

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentProfilBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            val u = repo.kullaniciGetir(oturum.kullaniciId) ?: return@launch
            b.tvAd.text = u.ad
            b.tvEmail.text = u.email
            b.tvRol.text = u.rol.etiket
            b.tvBas.text = u.ad.take(1).uppercase()
        }
        b.btnCikis.setOnClickListener {
            oturum.cikisYap()
            startActivity(Intent(requireContext(), LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
