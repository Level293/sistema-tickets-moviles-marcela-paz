package com.sistema.sistematicket.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sistema.sistematicket.model.Ticket

@Dao
interface TicketDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(ticket: Ticket)

    @Update
    suspend fun actualizar(ticket: Ticket): Int

    @Delete
    suspend fun eliminar(ticket: Ticket)

    @Query("SELECT * FROM tickets ORDER BY creadoEn DESC")
    suspend fun listarTodos(): List<Ticket>

    @Query("SELECT * FROM tickets WHERE solicitanteCorreo = :correo ORDER BY creadoEn DESC")
    suspend fun listarSolicitante(correo: String): List<Ticket>

    @Query("SELECT * FROM tickets WHERE asignadoA = :responsable COLLATE NOCASE ORDER BY creadoEn DESC")
    suspend fun listarAsignados(responsable: String): List<Ticket>

    @Query("SELECT * FROM tickets WHERE sincronizado = 0 ORDER BY creadoEn ASC")
    suspend fun listarPendientes(): List<Ticket>

    @Query("SELECT * FROM tickets WHERE codigo = :codigo LIMIT 1")
    suspend fun buscar(codigo: String): Ticket?
}

@Dao
interface TicketEventoDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(evento: com.sistema.sistematicket.model.TicketEvento)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(eventos: List<com.sistema.sistematicket.model.TicketEvento>)

    @Query("SELECT * FROM ticket_eventos WHERE ticketCodigo = :codigo ORDER BY fecha DESC")
    suspend fun listar(codigo: String): List<com.sistema.sistematicket.model.TicketEvento>

    @Query("DELETE FROM ticket_eventos WHERE ticketCodigo = :codigo")
    suspend fun eliminarDeTicket(codigo: String)
}
