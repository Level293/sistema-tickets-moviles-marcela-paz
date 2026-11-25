package com.sistema.sistematicket.domain

import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.model.TicketCategory
import com.sistema.sistematicket.model.TicketPriority
import com.sistema.sistematicket.model.TicketRole
import com.sistema.sistematicket.model.TicketStatus
import com.sistema.sistematicket.model.Usuario

data class TicketFormErrors(
    val titulo: String? = null,
    val descripcion: String? = null,
    val categoria: String? = null,
    val ubicacion: String? = null
) {
    val esValido: Boolean get() = titulo == null && descripcion == null && categoria == null && ubicacion == null
}

object TicketRules {
    fun validar(titulo: String, descripcion: String, categoria: String, ubicacion: String): TicketFormErrors =
        TicketFormErrors(
            titulo = when {
                titulo.isBlank() -> "Escribe un título"
                titulo.trim().length < 4 -> "Usa al menos 4 caracteres"
                titulo.trim().length > 120 -> "Usa hasta 120 caracteres"
                else -> null
            },
            descripcion = when {
                descripcion.isBlank() -> "Describe el problema"
                descripcion.trim().length < 10 -> "Usa al menos 10 caracteres"
                descripcion.trim().length > 3000 -> "Usa hasta 3000 caracteres"
                else -> null
            },
            categoria = if (categoria in TicketCategory.todas) null else "Elige una categoría",
            ubicacion = when {
                ubicacion.isBlank() -> "Indica el lugar del problema"
                ubicacion.trim().length > 120 -> "Usa hasta 120 caracteres"
                else -> null
            }
        )

    fun visibles(tickets: List<Ticket>, usuario: Usuario): List<Ticket> = when (usuario.rol) {
        TicketRole.ADMIN_TI -> tickets
        TicketRole.MANTENCION -> tickets.filter {
            it.asignadoA?.trim()?.equals(usuario.nombre.trim(), ignoreCase = true) == true
        }
        else -> tickets.filter { it.solicitanteCorreo.equals(usuario.correo, ignoreCase = true) }
    }

    fun puedeGestionar(usuario: Usuario, ticket: Ticket): Boolean = when (usuario.rol) {
        TicketRole.ADMIN_TI -> true
        TicketRole.MANTENCION -> ticket.asignadoA?.trim()?.equals(usuario.nombre.trim(), ignoreCase = true) == true &&
            ticket.estado in listOf(TicketStatus.ASIGNADO, TicketStatus.EN_PROCESO)
        else -> false
    }

    fun puedeCancelar(usuario: Usuario, ticket: Ticket): Boolean =
        usuario.rol == TicketRole.SOLICITANTE &&
            ticket.solicitanteCorreo.equals(usuario.correo, ignoreCase = true) &&
            ticket.estado == TicketStatus.PENDIENTE

    fun estadosPermitidos(usuario: Usuario, ticket: Ticket): List<String> = when (usuario.rol) {
        TicketRole.ADMIN_TI -> TicketStatus.todos
        TicketRole.MANTENCION -> when (ticket.estado) {
            TicketStatus.ASIGNADO -> listOf(TicketStatus.ASIGNADO, TicketStatus.EN_PROCESO)
            TicketStatus.EN_PROCESO -> listOf(TicketStatus.EN_PROCESO, TicketStatus.SOLUCIONADO)
            else -> emptyList()
        }
        else -> listOf(TicketStatus.CANCELADO)
    }

    fun validarCambio(usuario: Usuario, ticket: Ticket, estado: String, prioridad: String, responsable: String?): String? {
        val puedeGestionar = puedeGestionar(usuario, ticket)
        val puedeCancelar = puedeCancelar(usuario, ticket) && estado == TicketStatus.CANCELADO
        return when {
            !puedeGestionar && !puedeCancelar -> "Tu perfil no puede hacer este cambio"
            estado !in estadosPermitidos(usuario, ticket) -> "Elige un estado permitido"
            prioridad !in TicketPriority.todas -> "Elige una prioridad válida"
            usuario.rol != TicketRole.ADMIN_TI && (prioridad != ticket.prioridad || responsable != ticket.asignadoA) ->
                "Solo TI puede cambiar la prioridad o el responsable"
            estado in listOf(TicketStatus.ASIGNADO, TicketStatus.EN_PROCESO, TicketStatus.SOLUCIONADO) &&
                responsable.isNullOrBlank() -> "Indica un responsable"
            else -> null
        }
    }
}
