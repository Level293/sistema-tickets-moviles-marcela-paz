package com.sistema.sistematicket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.model.TicketEvento
import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.repository.CambiosTicket
import com.sistema.sistematicket.repository.NuevoTicket
import com.sistema.sistematicket.repository.TicketRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TicketUiState(
    val tickets: List<Ticket> = emptyList(),
    val historial: Map<String, List<TicketEvento>> = emptyMap(),
    val cargando: Boolean = false,
    val remotoDisponible: Boolean = false,
    val mensaje: String? = null
)

class TicketViewModel(private val repository: TicketRepository) : ViewModel() {
    private val _estado = MutableStateFlow(TicketUiState())
    val estado: StateFlow<TicketUiState> = _estado.asStateFlow()
    private var usuario: Usuario? = null

    fun cargar(usuarioActual: Usuario) {
        usuario = usuarioActual
        viewModelScope.launch { cargarInterno() }
    }

    fun recargar() {
        if (usuario != null) viewModelScope.launch { cargarInterno() }
    }

    fun crear(nuevo: NuevoTicket) {
        val actual = usuario ?: return
        viewModelScope.launch {
            val resultado = repository.crear(actual, nuevo)
            _estado.value = _estado.value.copy(
                mensaje = if (resultado.remotoDisponible) "Ticket ${resultado.ticket?.codigo} creado y sincronizado"
                else "Ticket ${resultado.ticket?.codigo} guardado en este teléfono; se sincronizará cuando vuelva el servidor"
            )
            cargarInterno()
        }
    }

    fun actualizar(ticket: Ticket, cambios: CambiosTicket) {
        val actual = usuario ?: return
        viewModelScope.launch {
            val resultado = repository.actualizar(actual, ticket, cambios)
            _estado.value = _estado.value.copy(
                mensaje = when {
                    !resultado.ok -> "No se pudo actualizar el ticket"
                    resultado.remotoDisponible -> "Cambios guardados"
                    else -> "Cambios guardados en este teléfono; falta sincronizar"
                }
            )
            cargarInterno()
        }
    }

    fun eliminar(ticket: Ticket) {
        val actual = usuario ?: return
        viewModelScope.launch {
            val resultado = repository.eliminar(actual, ticket)
            _estado.value = _estado.value.copy(
                mensaje = if (resultado.ok) "Ticket eliminado" else "Conecta el servidor para eliminar este ticket"
            )
            cargarInterno()
        }
    }

    fun limpiarMensaje() {
        _estado.value = _estado.value.copy(mensaje = null)
    }

    private suspend fun cargarInterno() {
        val actual = usuario ?: return
        _estado.value = _estado.value.copy(cargando = true)
        val resultado = repository.listar(actual)
        val historial = mutableMapOf<String, List<TicketEvento>>()
        resultado.data.forEach { historial[it.codigo] = repository.historial(it.codigo) }
        _estado.value = TicketUiState(
            tickets = resultado.data,
            historial = historial,
            cargando = false,
            remotoDisponible = resultado.remotoDisponible,
            mensaje = if (resultado.remotoDisponible) _estado.value.mensaje
            else _estado.value.mensaje ?: "Sin conexión al servidor: mostrando datos guardados en el teléfono"
        )
    }
}
