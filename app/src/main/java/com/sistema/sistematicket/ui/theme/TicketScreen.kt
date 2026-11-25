package com.sistema.sistematicket.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.sistema.sistematicket.domain.TicketRules
import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.model.TicketCategory
import com.sistema.sistematicket.model.TicketEvento
import com.sistema.sistematicket.model.TicketPriority
import com.sistema.sistematicket.model.TicketRole
import com.sistema.sistematicket.model.TicketStatus
import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.repository.CambiosTicket
import com.sistema.sistematicket.repository.NuevoTicket
import com.sistema.sistematicket.utils.TicketPhotoUtils
import com.sistema.sistematicket.utils.crearArchivoFoto
import com.sistema.sistematicket.utils.uriDeArchivo
import com.sistema.sistematicket.viewmodel.TicketUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TicketsScreen(
    usuario: Usuario,
    estado: TicketUiState,
    onRecargar: () -> Unit,
    onCrear: (NuevoTicket) -> Unit,
    onActualizar: (Ticket, CambiosTicket) -> Unit,
    onEliminar: (Ticket) -> Unit,
    onLimpiarMensaje: () -> Unit
) {
    var consulta by rememberSaveable { mutableStateOf("") }
    var filtroEstado by rememberSaveable { mutableStateOf("Todos") }
    var filtroCategoria by rememberSaveable { mutableStateOf("Todas") }
    var filtroPrioridad by rememberSaveable { mutableStateOf("Todas") }
    var filtroFecha by rememberSaveable { mutableStateOf("Todas") }
    var formularioAbierto by rememberSaveable { mutableStateOf(false) }
    var seleccionado by remember { mutableStateOf<Ticket?>(null) }
    var porEliminar by remember { mutableStateOf<Ticket?>(null) }

    val visibles = remember(estado.tickets, usuario, consulta, filtroEstado, filtroCategoria, filtroPrioridad, filtroFecha) {
        val texto = consulta.trim()
        val desde = when (filtroFecha) {
            "Hoy" -> System.currentTimeMillis() - 24L * 60 * 60 * 1000
            "7 días" -> System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
            "30 días" -> System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
            else -> 0L
        }
        TicketRules.visibles(estado.tickets, usuario).filter { ticket ->
            val coincideTexto = texto.isBlank() || listOf(
                ticket.codigo, ticket.titulo, ticket.categoria, ticket.ubicacion,
                ticket.asignadoA.orEmpty(), ticket.solicitanteNombre
            ).any { it.contains(texto, ignoreCase = true) }
            val coincideEstado = filtroEstado == "Todos" || ticket.estado == filtroEstado
            val coincideCategoria = filtroCategoria == "Todas" || ticket.categoria == filtroCategoria
            val coincidePrioridad = filtroPrioridad == "Todas" || ticket.prioridad == filtroPrioridad
            val coincideFecha = ticket.creadoEn >= desde
            coincideTexto && coincideEstado && coincideCategoria && coincidePrioridad && coincideFecha
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Solicitudes de mantención", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (usuario.rol == TicketRole.ADMIN_TI) "Bandeja de administración"
                    else if (usuario.rol == TicketRole.MANTENCION) "Tickets asignados a ti"
                    else "Sigue el avance de tus reportes",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            IconButton(onClick = onRecargar, enabled = !estado.cargando) {
                Icon(Icons.Filled.Refresh, contentDescription = "Actualizar")
            }
        }

        if (estado.cargando) CircularProgressIndicator(modifier = Modifier.size(24.dp))
        if (estado.mensaje != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Row(Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(estado.mensaje, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = onLimpiarMensaje) { Text("Ocultar") }
                }
            }
        }

        OutlinedTextField(
            value = consulta,
            onValueChange = { consulta = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Buscar por ticket, lugar o responsable") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) }
        )

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = filtroEstado == "Todos", onClick = { filtroEstado = "Todos" },
                label = { Text("Todos") }, leadingIcon = { Icon(Icons.Filled.Tune, contentDescription = null) })
            listOf(TicketStatus.PENDIENTE, TicketStatus.EN_PROCESO, TicketStatus.SOLUCIONADO, TicketStatus.CERRADO)
                .forEach { estadoFiltro ->
                    FilterChip(selected = filtroEstado == estadoFiltro,
                        onClick = { filtroEstado = if (filtroEstado == estadoFiltro) "Todos" else estadoFiltro },
                        label = { Text(TicketStatus.etiqueta(estadoFiltro)) })
                }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuSelector("Categoría", filtroCategoria, listOf("Todas") + TicketCategory.todas,
                modifier = Modifier.weight(1f)) { filtroCategoria = it }
            MenuSelector("Prioridad", filtroPrioridad, listOf("Todas") + TicketPriority.todas,
                TicketPriority::etiqueta, modifier = Modifier.weight(1f)) { filtroPrioridad = it }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Todas", "Hoy", "7 días", "30 días").forEach { periodo ->
                FilterChip(selected = filtroFecha == periodo, onClick = { filtroFecha = periodo }, label = { Text(periodo) })
            }
        }

        if (usuario.rol == TicketRole.SOLICITANTE) {
            Button(onClick = { formularioAbierto = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Crear ticket")
            }
        }

        if (visibles.isEmpty() && !estado.cargando) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (consulta.isBlank() && filtroEstado == "Todos") "Aún no hay tickets para mostrar" else "No hay resultados")
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visibles, key = { it.codigo }) { ticket ->
                    TarjetaTicket(ticket = ticket, onClick = { seleccionado = ticket })
                }
            }
        }
    }

    if (formularioAbierto) {
        CrearTicketDialog(onDismiss = { formularioAbierto = false }, onGuardar = {
            onCrear(it)
            formularioAbierto = false
        })
    }

    seleccionado?.let { ticket ->
        DetalleTicketDialog(
            ticket = ticket,
            historial = estado.historial[ticket.codigo].orEmpty(),
            usuario = usuario,
            onCerrar = { seleccionado = null },
            onGuardar = { cambios -> onActualizar(ticket, cambios); seleccionado = null },
            onCancelar = { cambios -> onActualizar(ticket, cambios); seleccionado = null },
            onEliminar = { seleccionado = null; porEliminar = ticket }
        )
    }

    porEliminar?.let { ticket ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("Eliminar ticket") },
            text = { Text("Se eliminará ${ticket.codigo} y su historial. Esta acción no se puede deshacer.") },
            confirmButton = { TextButton(onClick = { onEliminar(ticket); porEliminar = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Volver") } }
        )
    }
}

@Composable
private fun TarjetaTicket(ticket: Ticket, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(ticket.codigo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f))
                Text(TicketStatus.etiqueta(ticket.estado), style = MaterialTheme.typography.labelMedium)
            }
            Text(ticket.titulo, style = MaterialTheme.typography.titleMedium)
            Text("${ticket.categoria} · ${ticket.ubicacion}", style = MaterialTheme.typography.bodyMedium)
            if (ticket.asignadoA != null) Text("Responsable: ${ticket.asignadoA}", style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Prioridad ${TicketPriority.etiqueta(ticket.prioridad)}", style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f))
                Text(if (ticket.sincronizado) "En servidor" else "Solo en este teléfono", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun CrearTicketDialog(onDismiss: () -> Unit, onGuardar: (NuevoTicket) -> Unit) {
    val context = LocalContext.current
    var titulo by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf("") }
    var ubicacion by rememberSaveable { mutableStateOf("") }
    var fotoBase64 by remember { mutableStateOf<String?>(null) }
    var errores by remember { mutableStateOf(com.sistema.sistematicket.domain.TicketFormErrors()) }
    var cargandoFoto by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = { Text("Nuevo reporte") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(titulo, { titulo = it; errores = TicketRules.validar(it, descripcion, categoria, ubicacion) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Título") }, isError = errores.titulo != null,
                    supportingText = { errores.titulo?.let { Text(it) } }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                MenuSelector("Categoría", categoria.ifBlank { "Selecciona una categoría" }, TicketCategory.todas) {
                    categoria = it; errores = TicketRules.validar(titulo, descripcion, it, ubicacion)
                }
                errores.categoria?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                OutlinedTextField(ubicacion, { ubicacion = it; errores = TicketRules.validar(titulo, descripcion, categoria, it) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Ubicación") }, isError = errores.ubicacion != null,
                    supportingText = { errores.ubicacion?.let { Text(it) } }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
                OutlinedTextField(descripcion, { descripcion = it; errores = TicketRules.validar(titulo, it, categoria, ubicacion) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Describe el problema") },
                    isError = errores.descripcion != null, supportingText = { errores.descripcion?.let { Text(it) } },
                    minLines = 3, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                AdjuntarFoto(fotoBase64, cargandoFoto, { cargandoFoto = it }, { fotoBase64 = it })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                errores = TicketRules.validar(titulo, descripcion, categoria, ubicacion)
                if (errores.esValido && !cargandoFoto) {
                    onGuardar(NuevoTicket(titulo, descripcion, categoria, ubicacion, fotoBase64))
                } else if (errores.esValido && cargandoFoto) {
                    Toast.makeText(context, "Espera a que termine de preparar la foto", Toast.LENGTH_SHORT).show()
                }
            }) { Text("Enviar ticket") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun DetalleTicketDialog(
    ticket: Ticket,
    historial: List<TicketEvento>,
    usuario: Usuario,
    onCerrar: () -> Unit,
    onGuardar: (CambiosTicket) -> Unit,
    onCancelar: (CambiosTicket) -> Unit,
    onEliminar: () -> Unit
) {
    var estado by remember(ticket.codigo) { mutableStateOf(ticket.estado) }
    var prioridad by remember(ticket.codigo) { mutableStateOf(ticket.prioridad) }
    var asignado by remember(ticket.codigo) { mutableStateOf(ticket.asignadoA.orEmpty()) }
    var comentario by remember(ticket.codigo) { mutableStateOf(ticket.comentario) }
    var evidencia by remember(ticket.codigo) { mutableStateOf(ticket.evidenciaBase64) }
    var cargandoFoto by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val puedeGestionar = TicketRules.puedeGestionar(usuario, ticket)
    val puedeCancelar = TicketRules.puedeCancelar(usuario, ticket)

    AlertDialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = { Text(ticket.codigo) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 620.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(ticket.titulo, style = MaterialTheme.typography.titleMedium)
                Text("${ticket.categoria} · ${ticket.ubicacion}")
                Text("Reportado por ${ticket.solicitanteNombre} · ${fecha(ticket.creadoEn)}", style = MaterialTheme.typography.bodySmall)
                Text(ticket.descripcion)
                FotoTicket(ticket.fotoBase64, Modifier.fillMaxWidth().heightIn(max = 180.dp))
                if (ticket.evidenciaBase64 != null) {
                    Text("Evidencia de la reparación", style = MaterialTheme.typography.titleSmall)
                    FotoTicket(ticket.evidenciaBase64, Modifier.fillMaxWidth().heightIn(max = 180.dp))
                }
                Text("Estado: ${TicketStatus.etiqueta(ticket.estado)} · Prioridad: ${TicketPriority.etiqueta(ticket.prioridad)}")
                if (ticket.asignadoA != null) Text("Responsable: ${ticket.asignadoA}")
                if (ticket.comentario.isNotBlank()) Text("Comentario actual: ${ticket.comentario}")

                if (puedeGestionar) {
                    Text("Actualizar solicitud", style = MaterialTheme.typography.titleSmall)
                    val estadosPermitidos = TicketRules.estadosPermitidos(usuario, ticket)
                    MenuSelector("Estado", TicketStatus.etiqueta(estado), estadosPermitidos, TicketStatus::etiqueta) { estado = it }
                    if (usuario.rol == TicketRole.ADMIN_TI) {
                        MenuSelector("Prioridad", TicketPriority.etiqueta(prioridad), TicketPriority.todas,
                            TicketPriority::etiqueta) { prioridad = it }
                        OutlinedTextField(asignado, { asignado = it }, modifier = Modifier.fillMaxWidth(),
                            label = { Text("Asignar a funcionario") }, singleLine = true)
                    }
                    OutlinedTextField(comentario, { comentario = it }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("Acción, materiales o comentario") }, minLines = 2)
                    if (estado in listOf(TicketStatus.EN_PROCESO, TicketStatus.SOLUCIONADO)) {
                        Text("Foto de la reparación")
                        AdjuntarFoto(evidencia, cargandoFoto, { cargandoFoto = it }, { evidencia = it })
                    }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }

                if (historial.isNotEmpty()) {
                    Text("Historial", style = MaterialTheme.typography.titleSmall)
                    historial.forEach { evento ->
                        Text("${fecha(evento.fecha)} · ${evento.autor}: ${evento.descripcion}",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            if (puedeGestionar) TextButton(enabled = !cargandoFoto, onClick = {
                val responsable = asignado.trim().ifBlank { null }
                error = TicketRules.validarCambio(usuario, ticket, estado, prioridad, responsable)
                    ?: when {
                        asignado.length > 120 -> "El nombre del responsable admite hasta 120 caracteres"
                        comentario.length > 1500 -> "El comentario admite hasta 1500 caracteres"
                        else -> null
                    }
                if (error == null) onGuardar(CambiosTicket(estado, prioridad, responsable, comentario, evidencia))
            }) { Text("Guardar cambios") }
            else if (puedeCancelar) TextButton(onClick = {
                onCancelar(CambiosTicket(TicketStatus.CANCELADO, prioridad, asignado, "Cancelado por el solicitante"))
            }) { Text("Cancelar ticket") }
            else TextButton(onClick = onCerrar) { Text("Listo") }
        },
        dismissButton = {
            Row {
                if (usuario.rol == TicketRole.ADMIN_TI) TextButton(onClick = onEliminar) { Text("Eliminar") }
                TextButton(onClick = onCerrar) { Text("Cerrar") }
            }
        }
    )
}

@Composable
private fun MenuSelector(
    titulo: String,
    valor: String,
    opciones: List<String>,
    etiqueta: (String) -> String = { it },
    modifier: Modifier = Modifier,
    onSeleccionar: (String) -> Unit
) {
    var abierto by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(onClick = { abierto = true }, modifier = Modifier.fillMaxWidth()) {
            Text("$titulo: $valor", modifier = Modifier.weight(1f))
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { opcion ->
                DropdownMenuItem(text = { Text(etiqueta(opcion)) }, onClick = {
                    onSeleccionar(opcion)
                    abierto = false
                })
            }
        }
    }
}

@Composable
private fun AdjuntarFoto(foto: String?, cargando: Boolean, onCarga: (Boolean) -> Unit, onFoto: (String?) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    var rutaCamara by rememberSaveable { mutableStateOf<String?>(null) }

    fun leer(uri: Uri?, archivo: java.io.File? = null) {
        if (uri == null) return
        onCarga(true)
        error = null
        scope.launch {
            val imagen = try {
                withContext(Dispatchers.IO) { TicketPhotoUtils.comprimir(context, uri) }
            } catch (_: java.io.IOException) {
                null
            } catch (_: SecurityException) {
                null
            } finally {
                archivo?.delete()
                onCarga(false)
            }
            if (imagen != null) onFoto(imagen) else error = "No se pudo leer la foto"
        }
    }

    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { leer(it) }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { exito ->
        val archivo = rutaCamara?.let { java.io.File(it) }
        rutaCamara = null
        if (exito && archivo != null) leer(uriDeArchivo(context, archivo), archivo)
        else archivo?.delete()
    }

    Text("Foto opcional. Evita incluir rostros o datos personales.", style = MaterialTheme.typography.bodySmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { galeria.launch("image/*") }, enabled = !cargando,
            modifier = Modifier.weight(1f)) { Text("Elegir foto") }
        FilledTonalButton(onClick = {
            val archivo = crearArchivoFoto(context)
            rutaCamara = archivo.absolutePath
            try {
                camara.launch(uriDeArchivo(context, archivo))
            } catch (_: android.content.ActivityNotFoundException) {
                rutaCamara = null
                archivo.delete()
                error = "No hay una aplicación de cámara disponible"
            }
        }, enabled = !cargando, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.CameraAlt, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Cámara")
        }
    }
    if (cargando) Text("Preparando foto…")
    else if (foto != null) TextButton(onClick = { onFoto(null) }) { Text("Quitar foto adjunta") }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}

@Composable
private fun FotoTicket(base64: String?, modifier: Modifier = Modifier) {
    val bitmap = remember(base64) { TicketPhotoUtils.decodificar(base64) }
    if (bitmap != null) {
        Image(bitmap.asImageBitmap(), contentDescription = "Fotografía del problema",
            modifier = modifier, contentScale = ContentScale.Crop)
    }
}

private fun fecha(milisegundos: Long): String =
    SimpleDateFormat("dd-MM-yyyy HH:mm", Locale("es", "CL")).format(Date(milisegundos))
