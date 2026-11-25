package com.sistema.sistematicket.repository

import com.sistema.sistematicket.data.TicketDAO
import com.sistema.sistematicket.data.TicketEventoDAO
import com.sistema.sistematicket.data.remote.TicketApiService
import com.sistema.sistematicket.data.remote.TicketDto
import com.sistema.sistematicket.data.remote.TicketEventoDto
import com.sistema.sistematicket.model.TicketEvento
import com.sistema.sistematicket.model.TicketRole
import com.sistema.sistematicket.model.Usuario
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class TicketRepositoryTest {
    private val ticketDao = mockk<TicketDAO>(relaxed = true)
    private val eventoDao = mockk<TicketEventoDAO>(relaxed = true)
    private val api = mockk<TicketApiService>()
    private val repository = TicketRepository(
        ticketDao, eventoDao, api,
        ahora = { 1_800_000_000_000L },
        nuevoSufijo = { "ABC123" }
    )
    private val solicitante = Usuario(1, "Ana Pérez", "ana@escuela.cl", "Clave123", TicketRole.SOLICITANTE)
    private val admin = solicitante.copy(nombre = "TI Demo", rol = TicketRole.ADMIN_TI)

    @Test
    fun guardaYConfirmaTicketCuandoElServicioResponde() = runBlocking {
        coEvery { eventoDao.listar(any()) } returns emptyList()
        coEvery { api.crear(any()) } answers { firstArg<TicketDto>() }

        val resultado = repository.crear(solicitante,
            NuevoTicket("Filtración", "Agua junto a la ventana", "Infraestructura", "Sala 4", null))

        assertTrue(resultado.ok)
        assertTrue(resultado.remotoDisponible)
        assertTrue(resultado.ticket?.codigo?.startsWith("MPZ-") == true)
        assertTrue(resultado.ticket?.codigo?.endsWith("-ABC123") == true)
        coVerify { ticketDao.guardar(match { it.sincronizado }) }
    }

    @Test
    fun mantieneElTicketEnElTelefonoSiElServidorNoResponde() = runBlocking {
        coEvery { eventoDao.listar(any()) } returns emptyList()
        coEvery { api.crear(any()) } throws IOException("sin conexión")

        val resultado = repository.crear(solicitante,
            NuevoTicket("Silla dañada", "La silla tiene una pata suelta", "Mobiliario", "Biblioteca", null))

        assertTrue(resultado.ok)
        assertFalse(resultado.remotoDisponible)
        assertFalse(resultado.ticket!!.sincronizado)
        coVerify { ticketDao.guardar(match { !it.sincronizado }) }
    }

    @Test
    fun ocultaTicketsDeOtrosSolicitantes() = runBlocking {
        val uno = ticketDaoItem("MPZ-1", 1)
        val otro = ticketDaoItem("MPZ-2", 2)
        coEvery { ticketDao.listarPendientes() } returns emptyList()
        coEvery { ticketDao.listarTodos() } returns listOf(uno, otro)
        coEvery { api.listar(solicitanteCorreo = solicitante.correo, asignadoA = null) } throws IOException("sin conexión")

        val resultado = repository.listar(solicitante)

        assertEquals(listOf("MPZ-1"), resultado.data.map { it.codigo })
        assertFalse(resultado.remotoDisponible)
    }

    @Test
    fun bloqueaLaEdicionDeUnSolicitante() = runBlocking {
        val ticket = ticketDaoItem("MPZ-1", 1)
        val resultado = repository.actualizar(solicitante, ticket,
            CambiosTicket("CERRADO", "ALTA", null, "Cambio no permitido"))

        assertFalse(resultado.ok)
        coVerify(exactly = 0) { api.actualizar(any(), any()) }
    }

    @Test
    fun asignaConPrioridadYEvidencia() = runBlocking {
        val ticket = ticketDaoItem("MPZ-1", 1)
        val evento = TicketEvento(ticketCodigo = ticket.codigo, estado = "PENDIENTE",
            descripcion = "Ticket creado", autor = solicitante.nombre, fecha = 1L)
        coEvery { eventoDao.listar(ticket.codigo) } returns listOf(evento)
        coEvery { api.actualizar(ticket.codigo, any()) } answers { secondArg<TicketDto>() }

        val resultado = repository.actualizar(admin, ticket,
            CambiosTicket("ASIGNADO", "URGENTE", " Auxiliar ", "Revisar durante la mañana", "foto"))

        assertTrue(resultado.remotoDisponible)
        assertEquals("Auxiliar", resultado.ticket?.asignadoA)
        assertEquals("foto", resultado.ticket?.evidenciaBase64)
        assertEquals(listOf(evento), repository.historial(ticket.codigo))
        coVerify { eventoDao.insertar(match<TicketEvento> { it.descripcion.contains("Evidencia de reparación") }) }
        coVerify { api.actualizar(ticket.codigo, match { it.historial.single().autor == solicitante.nombre }) }
    }

    @Test
    fun guardaCancelacionLocalSiLaApiFalla() = runBlocking {
        val ticket = ticketDaoItem("MPZ-1", 1)
        coEvery { api.actualizar(ticket.codigo, any()) } throws IOException("sin conexión")
        val resultado = repository.actualizar(solicitante, ticket,
            CambiosTicket("CANCELADO", "MEDIA", null, "Cancelado por el solicitante"))
        assertTrue(resultado.ok)
        assertFalse(resultado.remotoDisponible)
        assertEquals("CANCELADO", resultado.ticket?.estado)
    }

    @Test
    fun conservaCambiosPendientesSiLaSubidaFalla() = runBlocking {
        val pendiente = ticketDaoItem("MPZ-1", 1).copy(estado = "REVISADO", sincronizado = false)
        val remoto = TicketDto(pendiente.codigo, solicitante.correo, solicitante.nombre, pendiente.titulo,
            pendiente.descripcion, pendiente.categoria, pendiente.ubicacion, creadoEn = 1, actualizadoEn = 1,
            historial = listOf(TicketEventoDto(estado = "PENDIENTE", descripcion = "Inicio", autor = "Ana", fecha = 1)))
        coEvery { ticketDao.listarPendientes() } returns listOf(pendiente)
        coEvery { ticketDao.listarTodos() } returns listOf(pendiente)
        coEvery { api.crear(any()) } throws IOException("sin conexión")
        coEvery { api.listar(solicitante.correo, null) } returns listOf(remoto)

        val resultado = repository.listar(solicitante)
        assertTrue(resultado.remotoDisponible)
        assertEquals("REVISADO", resultado.data.single().estado)
        coVerify(exactly = 0) { ticketDao.guardar(any()) }
    }

    @Test
    fun reintentaSincronizarYRetiraTicketsEliminadosEnServidor() = runBlocking {
        val pendiente = ticketDaoItem("MPZ-1", 1).copy(sincronizado = false)
        val eliminado = ticketDaoItem("MPZ-2", 2)
        val remoto = TicketDto(pendiente.codigo, solicitante.correo, solicitante.nombre, pendiente.titulo,
            pendiente.descripcion, pendiente.categoria, pendiente.ubicacion, creadoEn = 1, actualizadoEn = 1)
        coEvery { ticketDao.listarPendientes() } returnsMany listOf(listOf(pendiente), emptyList())
        coEvery { ticketDao.listarTodos() } returns listOf(pendiente.copy(sincronizado = true), eliminado)
        coEvery { api.crear(any()) } returns remoto
        coEvery { api.listar(null, null) } returns listOf(remoto)

        assertEquals(listOf(pendiente.codigo), repository.listar(admin).data.map { it.codigo })
        coVerify { ticketDao.eliminar(eliminado) }
        coVerify { eventoDao.eliminarDeTicket(eliminado.codigo) }
    }

    @Test
    fun compruebaPermisoYConfirmaElBorradoRemoto() = runBlocking {
        val ticket = ticketDaoItem("MPZ-1", 1)
        assertFalse(repository.eliminar(solicitante, ticket).ok)
        coEvery { api.eliminar(ticket.codigo) } throws IOException("sin conexión")
        assertFalse(repository.eliminar(admin, ticket).ok)
        coVerify(exactly = 0) { ticketDao.eliminar(any()) }
        coEvery { api.eliminar(ticket.codigo) } returns Unit
        assertTrue(repository.eliminar(admin, ticket).ok)
        coVerify { ticketDao.eliminar(ticket) }
    }

    private fun ticketDaoItem(codigo: String, solicitanteId: Int) = com.sistema.sistematicket.model.Ticket(
        codigo = codigo, solicitanteCorreo = if (solicitanteId == 1) solicitante.correo else "otra@escuela.cl", solicitanteNombre = "Ana",
        titulo = "Ticket", descripcion = "Descripción larga para probar el ticket",
        categoria = "Mobiliario", ubicacion = "Sala 1", creadoEn = 1L, actualizadoEn = 1L,
        sincronizado = true
    )
}
