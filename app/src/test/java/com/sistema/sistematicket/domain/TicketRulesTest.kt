package com.sistema.sistematicket.domain

import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.model.TicketRole
import com.sistema.sistematicket.model.TicketStatus
import com.sistema.sistematicket.model.Usuario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TicketRulesTest {
    @Test
    fun validaTodosLosCamposDelReporte() {
        val vacios = TicketRules.validar("", "", "", "")
        assertEquals("Escribe un título", vacios.titulo)
        assertEquals("Describe el problema", vacios.descripcion)
        assertEquals("Elige una categoría", vacios.categoria)
        assertEquals("Indica el lugar del problema", vacios.ubicacion)
        assertFalse(vacios.esValido)

        val cortos = TicketRules.validar("ABC", "Muy corto", "", "")
        assertEquals("Usa al menos 4 caracteres", cortos.titulo)
        assertEquals("Usa al menos 10 caracteres", cortos.descripcion)

        val valido = TicketRules.validar("Filtración", "Hay agua junto a la ventana", "Infraestructura", "Sala 4")
        assertTrue(valido.esValido)
    }

    @Test
    fun muestraTicketsSegunElPerfil() {
        val tickets = listOf(
            ticket("MPZ-1", 1, "Ana Pérez"),
            ticket("MPZ-2", 2, "Juan Soto", asignado = "Ana Pérez"),
            ticket("MPZ-3", 2, "Juan Soto", asignado = "Otro funcionario")
        )
        assertEquals(listOf("MPZ-1", "MPZ-2", "MPZ-3"),
            TicketRules.visibles(tickets, usuario(7, TicketRole.ADMIN_TI, "Encargada" )).map { it.codigo })
        assertEquals(listOf("MPZ-2"),
            TicketRules.visibles(tickets, usuario(8, TicketRole.MANTENCION, "ana pérez")).map { it.codigo })
        assertEquals(listOf("MPZ-1"),
            TicketRules.visibles(tickets, usuario(1, TicketRole.SOLICITANTE, "Ana Pérez")).map { it.codigo })
    }

    @Test
    fun aplicaPermisosDeEdicionYCierre() {
        val pendiente = ticket("MPZ-1", 1, "Ana Pérez")
        assertTrue(TicketRules.puedeGestionar(usuario(3, TicketRole.ADMIN_TI, "TI"), pendiente))
        assertTrue(TicketRules.puedeGestionar(usuario(4, TicketRole.MANTENCION, "Ana Pérez"),
            pendiente.copy(asignadoA = "Ana Pérez", estado = TicketStatus.ASIGNADO)))
        assertFalse(TicketRules.puedeGestionar(usuario(5, TicketRole.MANTENCION, "Otra persona"),
            pendiente.copy(asignadoA = "Ana Pérez", estado = TicketStatus.ASIGNADO)))
        assertFalse(TicketRules.puedeGestionar(usuario(1, TicketRole.SOLICITANTE, "Ana Pérez"), pendiente))
        assertTrue(TicketRules.puedeCancelar(usuario(1, TicketRole.SOLICITANTE, "Ana Pérez"), pendiente))
        assertFalse(TicketRules.puedeCancelar(usuario(2, TicketRole.SOLICITANTE, "Juan"), pendiente))
        assertFalse(TicketRules.puedeCancelar(usuario(1, TicketRole.SOLICITANTE, "Ana Pérez"),
            pendiente.copy(estado = TicketStatus.REVISADO)))
    }

    @Test
    fun restringeTransicionesYExigeResponsable() {
        val tecnico = usuario(7, TicketRole.ADMIN_TI, "TI")
        val auxiliar = usuario(8, TicketRole.MANTENCION, "Auxiliar Demo")
        val pendiente = ticket("MPZ-1", 1, "Ana Pérez")
        assertEquals("Indica un responsable",
            TicketRules.validarCambio(tecnico, pendiente, TicketStatus.ASIGNADO, "MEDIA", null))
        assertEquals("Elige una prioridad válida",
            TicketRules.validarCambio(tecnico, pendiente, TicketStatus.REVISADO, "INVALIDA", null))
        val asignado = pendiente.copy(estado = TicketStatus.ASIGNADO, asignadoA = auxiliar.nombre)
        assertEquals(null, TicketRules.validarCambio(auxiliar, asignado, TicketStatus.EN_PROCESO, "MEDIA", auxiliar.nombre))
        assertEquals("Elige un estado permitido",
            TicketRules.validarCambio(auxiliar, asignado, TicketStatus.CERRADO, "MEDIA", auxiliar.nombre))
        assertEquals("Solo TI puede cambiar la prioridad o el responsable",
            TicketRules.validarCambio(auxiliar, asignado, TicketStatus.EN_PROCESO, "URGENTE", auxiliar.nombre))
        val enProceso = asignado.copy(estado = TicketStatus.EN_PROCESO)
        assertEquals(null, TicketRules.validarCambio(auxiliar, enProceso, TicketStatus.SOLUCIONADO, "MEDIA", auxiliar.nombre))
        assertFalse(TicketRules.puedeGestionar(auxiliar, enProceso.copy(estado = TicketStatus.CERRADO)))
    }

    private fun usuario(id: Int, rol: String, nombre: String) = Usuario(id, nombre, "$id@escuela.cl", "Clave123", rol)

    private fun ticket(codigo: String, solicitanteId: Int, solicitante: String, asignado: String? = null) = Ticket(
        codigo = codigo, solicitanteCorreo = "$solicitanteId@escuela.cl", solicitanteNombre = solicitante,
        titulo = "Problema de prueba", descripcion = "Descripción de prueba del problema",
        categoria = "Infraestructura", ubicacion = "Sala 2", asignadoA = asignado,
        creadoEn = 1L, actualizadoEn = 1L
    )
}
