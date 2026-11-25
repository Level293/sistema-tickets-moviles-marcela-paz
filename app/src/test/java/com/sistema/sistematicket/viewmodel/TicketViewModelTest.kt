package com.sistema.sistematicket.viewmodel

import com.sistema.sistematicket.data.remote.ExternalPost
import com.sistema.sistematicket.data.remote.ExternalPostApiService
import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.repository.CambiosTicket
import com.sistema.sistematicket.repository.NuevoTicket
import com.sistema.sistematicket.repository.RepositoryResult
import com.sistema.sistematicket.repository.TicketOperationResult
import com.sistema.sistematicket.repository.TicketRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TicketViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = mockk<TicketRepository>()
    private val usuario = Usuario(1, "Ana Demo", "ana@example.test", "Clave123")
    private val ticket = Ticket("MPZ-1", usuario.correo, usuario.nombre, "Mesa rota",
        "Pata de la mesa suelta", "Mobiliario", "Sala 4", creadoEn = 1, actualizadoEn = 1)

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun cargaDatosLocalesYActualizaCuandoVuelveElServicio() = runTest {
        val model = TicketViewModel(repository)
        coEvery { repository.listar(usuario) } returns RepositoryResult(listOf(ticket), false)
        coEvery { repository.historial(ticket.codigo) } returns emptyList()
        model.cargar(usuario)
        advanceUntilIdle()
        assertEquals(listOf(ticket), model.estado.value.tickets)
        assertFalse(model.estado.value.remotoDisponible)
        assertTrue(model.estado.value.mensaje.orEmpty().contains("Sin conexión"))

        model.limpiarMensaje()
        coEvery { repository.listar(usuario) } returns RepositoryResult(listOf(ticket), true)
        model.recargar()
        advanceUntilIdle()
        assertTrue(model.estado.value.remotoDisponible)
        assertEquals(null, model.estado.value.mensaje)
    }

    @Test
    fun informaResultadoDeCrearEditarYEliminar() = runTest {
        val model = TicketViewModel(repository)
        val nuevo = NuevoTicket(ticket.titulo, ticket.descripcion, ticket.categoria, ticket.ubicacion, null)
        val cambios = CambiosTicket("CANCELADO", "MEDIA", null, "Cancelado")
        coEvery { repository.listar(usuario) } returns RepositoryResult(emptyList(), true)
        coEvery { repository.crear(usuario, nuevo) } returns TicketOperationResult(ticket, true, false)
        coEvery { repository.actualizar(usuario, ticket, cambios) } returns TicketOperationResult(ticket, true, true)
        coEvery { repository.eliminar(usuario, ticket) } returns TicketOperationResult(ok = false, remotoDisponible = false)
        model.cargar(usuario)
        advanceUntilIdle()

        model.crear(nuevo)
        advanceUntilIdle()
        assertTrue(model.estado.value.mensaje.orEmpty().contains("MPZ-1 guardado"))
        model.actualizar(ticket, cambios)
        advanceUntilIdle()
        assertEquals("Cambios guardados", model.estado.value.mensaje)
        model.eliminar(ticket)
        advanceUntilIdle()
        assertTrue(model.estado.value.mensaje.orEmpty().contains("Conecta el servidor"))
    }

    @Test
    fun laApiExternaMuestraErrorYPermiteReintentar() = runTest {
        val api = mockk<ExternalPostApiService>()
        val model = ExternalPostViewModel(api)
        coEvery { api.obtener() } throws IOException("sin conexión")
        model.cargar()
        advanceUntilIdle()
        assertTrue(model.estado.value.error)

        val post = ExternalPost(1, 1, "Título", "Contenido")
        coEvery { api.obtener() } returns post
        model.cargar()
        advanceUntilIdle()
        assertEquals(post, model.estado.value.post)
        assertFalse(model.estado.value.error)
    }
}
