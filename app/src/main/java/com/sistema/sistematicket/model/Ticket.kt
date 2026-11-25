package com.sistema.sistematicket.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object TicketRole {
    const val SOLICITANTE = "SOLICITANTE"
    const val ADMIN_TI = "ADMIN_TI"
    const val MANTENCION = "MANTENCION"
}

object TicketStatus {
    const val PENDIENTE = "PENDIENTE"
    const val REVISADO = "REVISADO"
    const val ASIGNADO = "ASIGNADO"
    const val EN_PROCESO = "EN_PROCESO"
    const val SOLUCIONADO = "SOLUCIONADO"
    const val CERRADO = "CERRADO"
    const val CANCELADO = "CANCELADO"

    val todos = listOf(PENDIENTE, REVISADO, ASIGNADO, EN_PROCESO, SOLUCIONADO, CERRADO, CANCELADO)

    fun etiqueta(estado: String): String = when (estado) {
        PENDIENTE -> "Pendiente"
        REVISADO -> "Revisado"
        ASIGNADO -> "Asignado"
        EN_PROCESO -> "En proceso"
        SOLUCIONADO -> "Solucionado"
        CERRADO -> "Cerrado"
        CANCELADO -> "Cancelado"
        else -> estado.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
    }
}

object TicketCategory {
    val todas = listOf("Infraestructura", "Tecnología", "Mobiliario", "Otra")
}

object TicketPriority {
    val todas = listOf("BAJA", "MEDIA", "ALTA", "URGENTE")

    fun etiqueta(prioridad: String): String = when (prioridad) {
        "BAJA" -> "Baja"
        "MEDIA" -> "Media"
        "ALTA" -> "Alta"
        "URGENTE" -> "Urgente"
        else -> prioridad
    }
}

@Entity(tableName = "tickets", indices = [Index("solicitanteCorreo"), Index("estado")])
data class Ticket(
    @PrimaryKey val codigo: String,
    val solicitanteCorreo: String,
    val solicitanteNombre: String,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val ubicacion: String,
    val fotoBase64: String? = null,
    val prioridad: String = "MEDIA",
    val estado: String = TicketStatus.PENDIENTE,
    val asignadoA: String? = null,
    val comentario: String = "",
    val creadoEn: Long,
    val actualizadoEn: Long,
    val sincronizado: Boolean = false,
    val evidenciaBase64: String? = null
)

@Entity(
    tableName = "ticket_eventos",
    indices = [Index("ticketCodigo")]
)
data class TicketEvento(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ticketCodigo: String,
    val estado: String,
    val descripcion: String,
    val autor: String,
    val fecha: Long
)
