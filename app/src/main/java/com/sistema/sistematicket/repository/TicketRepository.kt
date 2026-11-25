package com.sistema.sistematicket.repository

import com.sistema.sistematicket.data.TicketDAO
import com.sistema.sistematicket.data.TicketEventoDAO
import com.sistema.sistematicket.data.remote.TicketApiService
import com.sistema.sistematicket.data.remote.TicketDto
import com.sistema.sistematicket.data.remote.TicketEventoDto
import com.sistema.sistematicket.domain.TicketRules
import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.model.TicketEvento
import com.sistema.sistematicket.model.TicketRole
import com.sistema.sistematicket.model.TicketStatus
import com.sistema.sistematicket.model.Usuario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class RepositoryResult<T>(val data: T, val remotoDisponible: Boolean)
data class TicketOperationResult(val ticket: Ticket? = null, val ok: Boolean, val remotoDisponible: Boolean)
data class NuevoTicket(
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val ubicacion: String,
    val fotoBase64: String?
)
data class CambiosTicket(
    val estado: String,
    val prioridad: String,
    val asignadoA: String?,
    val comentario: String,
    val evidenciaBase64: String? = null
)

class TicketRepository(
    private val tickets: TicketDAO,
    private val eventos: TicketEventoDAO,
    private val api: TicketApiService,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val ahora: () -> Long = System::currentTimeMillis,
    private val nuevoSufijo: () -> String = { UUID.randomUUID().toString().take(6).uppercase(Locale.ROOT) }
) {
    suspend fun listar(usuario: Usuario): RepositoryResult<List<Ticket>> = withContext(dispatcher) {
        var codigosRemotos: Set<String>? = null
        try {
            sincronizarPendientes(usuario)
            val remotos = when (usuario.rol) {
                TicketRole.ADMIN_TI -> api.listar()
                TicketRole.MANTENCION -> api.listar(asignadoA = usuario.nombre)
                else -> api.listar(solicitanteCorreo = usuario.correo)
            }
            val pendientes = tickets.listarPendientes().mapTo(mutableSetOf()) { it.codigo }
            remotos.filterNot { it.codigo in pendientes }.forEach { guardarRemoto(it) }
            codigosRemotos = remotos.mapTo(mutableSetOf()) { it.codigo }
            // Una vista parcial no confirma si un ticket desapareció o cambió de responsable.
            if (usuario.rol == TicketRole.ADMIN_TI) {
                tickets.listarTodos().filter { it.sincronizado && it.codigo !in codigosRemotos }.forEach {
                    tickets.eliminar(it)
                    eventos.eliminarDeTicket(it.codigo)
                }
            }
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (_: Exception) {
            // La lista local permite seguir trabajando si el servidor no responde.
        }
        val visibles = TicketRules.visibles(tickets.listarTodos(), usuario).filter {
            codigosRemotos == null || !it.sincronizado || it.codigo in codigosRemotos
        }
        RepositoryResult(visibles, codigosRemotos != null)
    }

    suspend fun historial(codigo: String): List<TicketEvento> = withContext(dispatcher) {
        eventos.listar(codigo)
    }

    suspend fun crear(usuario: Usuario, nuevo: NuevoTicket): TicketOperationResult = withContext(dispatcher) {
        val fecha = ahora()
        val codigo = "MPZ-${SimpleDateFormat("yyMMdd-HHmmss", Locale.ROOT).format(Date(fecha))}-${nuevoSufijo()}"
        val ticket = Ticket(
            codigo = codigo,
            solicitanteCorreo = usuario.correo,
            solicitanteNombre = usuario.nombre,
            titulo = nuevo.titulo.trim(),
            descripcion = nuevo.descripcion.trim(),
            categoria = nuevo.categoria,
            ubicacion = nuevo.ubicacion.trim(),
            fotoBase64 = nuevo.fotoBase64,
            creadoEn = fecha,
            actualizadoEn = fecha
        )
        tickets.guardar(ticket)
        eventos.insertar(TicketEvento(ticketCodigo = codigo, estado = ticket.estado,
            descripcion = "Ticket creado", autor = usuario.nombre, fecha = fecha))
        try {
            val guardado = api.crear(ticket.aDto(eventos.listar(codigo)))
            guardarRemoto(guardado)
            TicketOperationResult(guardado.aTicket(sincronizado = true), ok = true, remotoDisponible = true)
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (_: Exception) {
            TicketOperationResult(ticket, ok = true, remotoDisponible = false)
        }
    }

    suspend fun actualizar(usuario: Usuario, original: Ticket, cambios: CambiosTicket): TicketOperationResult =
        withContext(dispatcher) {
            val responsable = cambios.asignadoA?.trim()?.takeIf(String::isNotEmpty)
            if (TicketRules.validarCambio(usuario, original, cambios.estado, cambios.prioridad, responsable) != null) {
                return@withContext TicketOperationResult(ok = false, remotoDisponible = false)
            }
            val fecha = ahora()
            val ticket = original.copy(
                estado = cambios.estado,
                prioridad = cambios.prioridad,
                asignadoA = responsable,
                comentario = cambios.comentario.trim(),
                evidenciaBase64 = if (usuario.rol == TicketRole.SOLICITANTE) original.evidenciaBase64 else cambios.evidenciaBase64,
                actualizadoEn = fecha,
                sincronizado = false
            )
            tickets.guardar(ticket)
            val detalle = buildList {
                if (original.estado != ticket.estado) add("Estado: ${TicketStatus.etiqueta(ticket.estado)}")
                if (original.prioridad != ticket.prioridad) add("Prioridad: ${ticket.prioridad.lowercase()}")
                if (original.asignadoA != ticket.asignadoA) add("Asignado a: ${ticket.asignadoA ?: "Sin asignar"}")
                if (original.comentario != ticket.comentario && ticket.comentario.isNotBlank()) add(ticket.comentario)
                if (original.evidenciaBase64 != ticket.evidenciaBase64) {
                    add(if (ticket.evidenciaBase64 == null) "Evidencia retirada" else "Evidencia de reparación adjunta")
                }
            }.joinToString(" · ").ifBlank { "Ticket actualizado" }
            eventos.insertar(TicketEvento(ticketCodigo = ticket.codigo, estado = ticket.estado,
                descripcion = detalle, autor = usuario.nombre, fecha = fecha))
            try {
                val guardado = api.actualizar(ticket.codigo, ticket.aDto(eventos.listar(ticket.codigo)))
                guardarRemoto(guardado)
                TicketOperationResult(guardado.aTicket(sincronizado = true), ok = true, remotoDisponible = true)
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                TicketOperationResult(ticket, ok = true, remotoDisponible = false)
            }
        }

    suspend fun eliminar(usuario: Usuario, ticket: Ticket): TicketOperationResult = withContext(dispatcher) {
        if (usuario.rol != TicketRole.ADMIN_TI) return@withContext TicketOperationResult(ok = false, remotoDisponible = false)
        try {
            api.eliminar(ticket.codigo)
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (error: Exception) {
            if (error !is HttpException || error.code() != 404) {
                return@withContext TicketOperationResult(ticket, ok = false, remotoDisponible = false)
            }
        }
        tickets.eliminar(ticket)
        eventos.eliminarDeTicket(ticket.codigo)
        TicketOperationResult(ok = true, remotoDisponible = true)
    }

    private suspend fun sincronizarPendientes(usuario: Usuario) {
        TicketRules.visibles(tickets.listarPendientes(), usuario).forEach { pendiente ->
            try {
                guardarRemoto(api.crear(pendiente.aDto(eventos.listar(pendiente.codigo))))
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                // Conserva el cambio local para el siguiente intento.
                return
            }
        }
    }

    private suspend fun guardarRemoto(dto: TicketDto) {
        val ticket = dto.aTicket(sincronizado = true)
        tickets.guardar(ticket)
        eventos.eliminarDeTicket(ticket.codigo)
        val historial = dto.historial.map {
            TicketEvento(ticketCodigo = dto.codigo, estado = it.estado, descripcion = it.descripcion,
                autor = it.autor, fecha = it.fecha)
        }
        if (historial.isNotEmpty()) eventos.insertar(historial)
    }
}

private fun Ticket.aDto(historial: List<TicketEvento>) = TicketDto(
    codigo, solicitanteCorreo, solicitanteNombre, titulo, descripcion, categoria, ubicacion,
    fotoBase64, prioridad, estado, asignadoA, comentario, creadoEn, actualizadoEn,
    historial.map { TicketEventoDto(estado = it.estado, descripcion = it.descripcion, autor = it.autor, fecha = it.fecha) },
    evidenciaBase64
)

private fun TicketDto.aTicket(sincronizado: Boolean) = Ticket(
    codigo, solicitanteCorreo, solicitanteNombre, titulo, descripcion, categoria, ubicacion,
    fotoBase64, prioridad, estado, asignadoA, comentario, creadoEn, actualizadoEn, sincronizado, evidenciaBase64
)
