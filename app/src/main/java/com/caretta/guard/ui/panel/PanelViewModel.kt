package com.caretta.guard.ui.panel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.caretta.guard.data.repository.CarettaRepository
import com.caretta.guard.data.repository.PanelOzeti
import kotlinx.coroutines.launch

class PanelViewModel(private val repo: CarettaRepository, private val userId: Long) : ViewModel() {
    private val _ozet = MutableLiveData<PanelOzeti?>()
    val ozet: LiveData<PanelOzeti?> = _ozet

    fun yenile() { viewModelScope.launch { _ozet.value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { repo.panelOzeti(userId) } } }

    class Factory(private val repo: CarettaRepository, private val userId: Long) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = PanelViewModel(repo, userId) as T
    }
}
