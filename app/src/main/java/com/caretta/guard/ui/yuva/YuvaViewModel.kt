package com.caretta.guard.ui.yuva

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.caretta.guard.data.model.YuvaKaydi
import com.caretta.guard.data.repository.CarettaRepository

class YuvaViewModel(repo: CarettaRepository, userId: Long) : ViewModel() {
    val kayitlar: LiveData<List<YuvaKaydi>> = repo.yuvaKayitlari(userId)

    class Factory(private val repo: CarettaRepository, private val userId: Long) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = YuvaViewModel(repo, userId) as T
    }
}
