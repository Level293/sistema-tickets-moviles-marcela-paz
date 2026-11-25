package com.sistema.sistematicket

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sistema.sistematicket.model.TicketRole
import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.repository.CambiosTicket
import com.sistema.sistematicket.repository.NuevoTicket
import com.sistema.sistematicket.ui.theme.MarcelaPazTicketTheme
import com.sistema.sistematicket.ui.theme.TicketsScreen
import com.sistema.sistematicket.viewmodel.TicketUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TicketsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun solicitanteAbreYValidaElFormularioDeReporte() {
        val usuario = Usuario(1, "Ana Pérez", "ana@escuela.cl", "Clave123", TicketRole.SOLICITANTE)
        composeRule.setContent {
            MarcelaPazTicketTheme {
                TicketsScreen(usuario, TicketUiState(), {}, {}, { _: com.sistema.sistematicket.model.Ticket, _: CambiosTicket -> }, {}, {})
            }
        }

        composeRule.onNodeWithText("Solicitudes de mantención").assertExists()
        composeRule.onNodeWithText("Crear ticket").performClick()
        composeRule.onNodeWithText("Nuevo reporte").assertExists()
        composeRule.onNodeWithText("Enviar ticket").performClick()
        composeRule.onNodeWithText("Escribe un título").assertExists()
        composeRule.onNodeWithText("Elige una categoría").assertExists()
    }
}
