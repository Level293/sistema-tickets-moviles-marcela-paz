package com.sistema.sistematicket.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sistema.sistematicket.model.Documento
import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.model.TicketEvento
import com.sistema.sistematicket.model.Usuario

// defino entidades
@Database(
    entities = [Usuario::class, Documento::class, Ticket::class, TicketEvento::class],
    version = 3
)
abstract class AppDatabase : RoomDatabase() {

    // Proporciono acceso a las operaciones de los DAO de usuario y documentos
    abstract fun usuarioDao(): UsuarioDAO
    abstract fun documentoDao(): DocumentoDAO
    abstract fun ticketDao(): TicketDAO
    abstract fun ticketEventoDao(): TicketEventoDAO

    companion object {
        private var instancia: AppDatabase? = null

        // Creo la base la primera vez y la reutiliza en todas las pantallas
        fun obtener(contexto: Context): AppDatabase {
            if (instancia == null) {
                instancia = Room.databaseBuilder(
                    contexto.applicationContext,
                    AppDatabase::class.java,
                    "marcela_paz_ticket.db"
                ).addMigrations(MIGRATION_2_3).fallbackToDestructiveMigration().build()
            }
            return instancia!!
        }
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE usuarios ADD COLUMN rol TEXT NOT NULL DEFAULT 'SOLICITANTE'")
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS tickets (
                        codigo TEXT NOT NULL PRIMARY KEY,
                        solicitanteCorreo TEXT NOT NULL,
                        solicitanteNombre TEXT NOT NULL,
                        titulo TEXT NOT NULL,
                        descripcion TEXT NOT NULL,
                        categoria TEXT NOT NULL,
                        ubicacion TEXT NOT NULL,
                        fotoBase64 TEXT,
                        prioridad TEXT NOT NULL,
                        estado TEXT NOT NULL,
                        asignadoA TEXT,
                        comentario TEXT NOT NULL,
                        creadoEn INTEGER NOT NULL,
                        actualizadoEn INTEGER NOT NULL,
                        sincronizado INTEGER NOT NULL,
                        evidenciaBase64 TEXT
                    )""".trimIndent()
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_tickets_solicitanteCorreo ON tickets(solicitanteCorreo)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_tickets_estado ON tickets(estado)")
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS ticket_eventos (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        ticketCodigo TEXT NOT NULL,
                        estado TEXT NOT NULL,
                        descripcion TEXT NOT NULL,
                        autor TEXT NOT NULL,
                        fecha INTEGER NOT NULL
                    )""".trimIndent()
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_ticket_eventos_ticketCodigo ON ticket_eventos(ticketCodigo)")
            }
        }
    }
}
