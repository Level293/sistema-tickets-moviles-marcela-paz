package com.sistema.sistematicket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.sistema.sistematicket.data.AppDatabase
import com.sistema.sistematicket.data.remote.NetworkModule
import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.repository.TicketRepository
import com.sistema.sistematicket.ui.theme.MarcelaPazTicketTheme
import com.sistema.sistematicket.ui.theme.PantallaBase
import com.sistema.sistematicket.ui.theme.TicketsScreen
import com.sistema.sistematicket.utils.Sesion
import com.sistema.sistematicket.viewmodel.TicketViewModel

class TicketsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.obtener(this)
        val viewModel = ViewModelProvider(this, viewModelFactory {
            initializer { TicketViewModel(TicketRepository(db.ticketDao(), db.ticketEventoDao(), NetworkModule.ticketApi)) }
        })[TicketViewModel::class.java]
        val usuarioDao = db.usuarioDao()

        setContent {
            MarcelaPazTicketTheme {
                var usuario by remember { mutableStateOf<Usuario?>(null) }
                val estado by viewModel.estado.collectAsState()
                LaunchedEffect(Unit) {
                    usuario = usuarioDao.buscarPorId(Sesion.obtener(this@TicketsActivity))
                }
                LaunchedEffect(usuario?.id) {
                    usuario?.let(viewModel::cargar)
                }

                PantallaBase("Tickets", TicketsActivity::class.java) { padding ->
                    Box(Modifier.padding(padding)) {
                        usuario?.let {
                            TicketsScreen(
                                usuario = it,
                                estado = estado,
                                onRecargar = viewModel::recargar,
                                onCrear = viewModel::crear,
                                onActualizar = viewModel::actualizar,
                                onEliminar = viewModel::eliminar,
                                onLimpiarMensaje = viewModel::limpiarMensaje
                            )
                        }
                    }
                }
            }
        }
    }
}
