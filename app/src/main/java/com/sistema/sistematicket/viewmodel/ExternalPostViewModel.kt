package com.sistema.sistematicket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sistema.sistematicket.data.remote.ExternalPost
import com.sistema.sistematicket.data.remote.ExternalPostApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ExternalPostUiState(val post: ExternalPost? = null, val cargando: Boolean = false, val error: Boolean = false)

class ExternalPostViewModel(private val api: ExternalPostApiService) : ViewModel() {
    private val _estado = MutableStateFlow(ExternalPostUiState())
    val estado: StateFlow<ExternalPostUiState> = _estado.asStateFlow()

    fun cargar() {
        viewModelScope.launch {
            _estado.value = _estado.value.copy(cargando = true, error = false)
            try {
                _estado.value = ExternalPostUiState(post = api.obtener(), cargando = false)
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                _estado.value = _estado.value.copy(cargando = false, error = true)
            }
        }
    }
}
