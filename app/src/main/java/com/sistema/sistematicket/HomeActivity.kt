package com.sistema.sistematicket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.sistema.sistematicket.data.AppDatabase
import com.sistema.sistematicket.data.remote.NetworkModule
import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.ui.theme.HomeScreen
import com.sistema.sistematicket.ui.theme.MarcelaPazTicketTheme
import com.sistema.sistematicket.ui.theme.PantallaBase
import com.sistema.sistematicket.ui.theme.abrir
import com.sistema.sistematicket.utils.Sesion
import com.sistema.sistematicket.viewmodel.ExternalPostViewModel

class HomeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dao = AppDatabase.obtener(this).usuarioDao()
        val postViewModel = ViewModelProvider(this, viewModelFactory {
            initializer { ExternalPostViewModel(NetworkModule.externalPostApi) }
        })[ExternalPostViewModel::class.java]

        setContent {
            MarcelaPazTicketTheme {
                var usuario by remember { mutableStateOf<Usuario?>(null) }
                val postState by postViewModel.estado.collectAsState()
                LaunchedEffect(Unit) {
                    if (postState.post == null && !postState.cargando) postViewModel.cargar()
                }

                // busca al usuario que tiene la sesión iniciada
                LaunchedEffect(Unit) {
                    usuario = dao.buscarPorId(Sesion.obtener(this@HomeActivity))
                }

                PantallaBase("Inicio", HomeActivity::class.java) { padding ->
                    Box(Modifier.padding(padding)) {
                        HomeScreen(
                            nombre = usuario?.nombre ?: "",
                            postState = postState,
                            onActualizarPost = postViewModel::cargar,
                            onTickets = {
                                abrir(this@HomeActivity, TicketsActivity::class.java, true)
                            },
                            onDocumentos = {
                                abrir(this@HomeActivity, DocumentosActivity::class.java, true)
                            },
                            onPerfil = {
                                abrir(this@HomeActivity, PerfilActivity::class.java, true)
                            }
                        )
                    }
                }
            }
        }
    }
}
