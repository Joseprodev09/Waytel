package co.baq360.waytel.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import co.baq360.waytel.R
import co.baq360.waytel.data.AjusteElemento
import co.baq360.waytel.data.Intervencion

/** Ventana de inicio de sesión del administrador (solo se abre desde el botón "Admin"). */
@Composable
fun DialogoLoginAdmin(alEntrar: (usuario: String, clave: String) -> Boolean, alCerrar: () -> Unit) {
    var usuario by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(stringResource(R.string.admin_login_titulo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.admin_login_texto), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = usuario,
                    onValueChange = { usuario = it; error = false },
                    label = { Text(stringResource(R.string.admin_usuario)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = clave,
                    onValueChange = { clave = it; error = false },
                    label = { Text(stringResource(R.string.admin_clave)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    isError = error,
                )
                if (error) Text(stringResource(R.string.admin_error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = { if (!alEntrar(usuario, clave)) error = true }) { Text(stringResource(R.string.admin_entrar)) }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text(stringResource(R.string.cerrar)) } },
    )
}

private val TIPOS = listOf("servicio", "clima", "restriccion", "evento")

/** Los 4 módulos de BAQ Pulso. */
enum class PestanaGestion(val titulo: Int) {
    PANEL(R.string.gestion_panel),
    SIMULADOR(R.string.gestion_simulador),
    SOLUCIONES(R.string.gestion_soluciones),
    TERRITORIO(R.string.gestion_territorio),
}

/**
 * BAQ Pulso · portal administrativo (con usuario y clave), conectado a la misma base de datos
 * que el portal ciudadano: Panel general, Simulador urbano, Gestión de soluciones y Gestión territorial.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaAdmin(
    estado: EstadoUi,
    vm: RutasViewModel,
    alSalir: () -> Unit,
    alVolver: () -> Unit,
) {
    var pestana by rememberSaveable { mutableStateOf(PestanaGestion.PANEL) }
    var seccion by rememberSaveable { mutableStateOf(SeccionTerritorio.ENCUENTRO) }
    var comparar by rememberSaveable { mutableStateOf<String?>(null) }
    var editandoInt by remember { mutableStateOf<Intervencion?>(null) }
    var editandoEl by remember { mutableStateOf<AjusteElemento?>(null) }
    var tipo by rememberSaveable { mutableStateOf("servicio") }
    var fuente by rememberSaveable { mutableStateOf("real") }
    var tituloEs by rememberSaveable { mutableStateOf("") }
    var textoEs by rememberSaveable { mutableStateOf("") }
    var tituloEn by rememberSaveable { mutableStateOf("") }
    var textoEn by rememberSaveable { mutableStateOf("") }
    var porBorrar by rememberSaveable { mutableStateOf<String?>(null) }
    val lang = idioma()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.admin_titulo), fontWeight = FontWeight.Bold)
                        Text("BAQ Pulso", style = MaterialTheme.typography.labelSmall)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = alVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver)) }
                },
                actions = {
                    TextButton(onClick = alSalir) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Text(" " + stringResource(R.string.admin_salir))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ColorPulso,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
            )
        },
    ) { relleno ->
      Column(Modifier.padding(relleno).fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = pestana.ordinal, edgePadding = 8.dp) {
            PestanaGestion.entries.forEach { p ->
                Tab(selected = pestana == p, onClick = { pestana = p }, text = { Text(stringResource(p.titulo)) })
            }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          when (pestana) {
            PestanaGestion.PANEL -> tabPanel(estado, vm::seleccionarEscenario) { pestana = it }
            PestanaGestion.SIMULADOR -> tabSimulador(
                estado,
                alSeleccionar = vm::seleccionarEscenario,
                alGuardar = vm::guardarEscenario,
                alDuplicar = vm::duplicarEscenario,
                alBorrar = vm::borrarEscenario,
                alUmbral = vm::setUmbral,
                alCrearIntervencion = { r -> estado.escenario?.let { editandoInt = intervencionDesde(it.id, r) } },
                comparar = comparar,
                alComparar = { comparar = it },
            )
            PestanaGestion.SOLUCIONES -> tabSoluciones(
                estado,
                alSeleccionar = vm::seleccionarEscenario,
                alNueva = { r -> estado.escenario?.let { editandoInt = intervencionDesde(it.id, r) } },
                alEditar = { editandoInt = it },
                alAvanzar = { vm.avanzarIntervencion(it) },
                alComunicar = { vm.comunicarIntervencion(it.id, avisoDeIntervencion(it)) },
                alBorrar = vm::borrarIntervencion,
            )
            PestanaGestion.TERRITORIO -> {
            tabTerritorio(estado, seccion, { seccion = it }, { editandoEl = it }, vm::guardarAjuste, vm::quitarAjuste)
            if (seccion == SeccionTerritorio.AVISOS) {
            seccionReportes(estado, vm::revisarReporte)
            tabContingencias(estado, vm::setEventoActivo, vm::alternarContingencia)
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.admin_nuevo), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                        Text(stringResource(R.string.admin_tipo), style = MaterialTheme.typography.labelMedium)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TIPOS.forEach { t ->
                                FilterChip(selected = tipo == t, onClick = { tipo = t }, label = { Text(nombreTipo(t)) })
                            }
                        }

                        Text(stringResource(R.string.admin_fuente), style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = fuente == "real", onClick = { fuente = "real" }, label = { Text(stringResource(R.string.fuente_real)) })
                            FilterChip(selected = fuente == "simulado", onClick = { fuente = "simulado" }, label = { Text(stringResource(R.string.fuente_simulado)) })
                        }

                        OutlinedTextField(tituloEs, { tituloEs = it }, label = { Text(stringResource(R.string.admin_titulo_es)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(textoEs, { textoEs = it }, label = { Text(stringResource(R.string.admin_texto_es)) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(tituloEn, { tituloEn = it }, label = { Text(stringResource(R.string.admin_titulo_en)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(textoEn, { textoEn = it }, label = { Text(stringResource(R.string.admin_texto_en)) }, minLines = 2, modifier = Modifier.fillMaxWidth())

                        Button(
                            onClick = {
                                vm.crearAviso(tipo, fuente, tituloEs, textoEs, tituloEn, textoEn)
                                tituloEs = ""; textoEs = ""; tituloEn = ""; textoEn = ""
                            },
                            enabled = tituloEs.isNotBlank() && textoEs.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = ColorPulso, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.admin_publicar)) }

                        Text(stringResource(R.string.admin_nota), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                Text(stringResource(R.string.admin_publicados), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (estado.avisosAdmin.isEmpty()) {
                item { Text(stringResource(R.string.admin_sin_avisos), style = MaterialTheme.typography.bodyMedium) }
            }
            items(estado.avisosAdmin, key = { it.id }) { a ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${nombreTipo(a.tipo)} · ${a.fecha}", style = MaterialTheme.typography.labelSmall, color = ColorPulso)
                            Text(a.titulo.enIdioma(lang) ?: "", fontWeight = FontWeight.SemiBold)
                            FuenteChip(a.fuente)
                        }
                        IconButton(onClick = { porBorrar = a.id }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.admin_borrar))
                        }
                    }
                }
            }
            }
            }
          }
        }
      }
    }

    editandoInt?.let { i ->
        DialogoIntervencion(i, alGuardar = {
            vm.guardarIntervencion(it)
            editandoInt = null
            pestana = PestanaGestion.SOLUCIONES
        }, alCerrar = { editandoInt = null })
    }
    editandoEl?.let { a ->
        DialogoElemento(a, alGuardar = {
            vm.guardarAjuste(it)
            editandoEl = null
        }, alCerrar = { editandoEl = null })
    }

    porBorrar?.let { id ->
        AlertDialog(
            onDismissRequest = { porBorrar = null },
            title = { Text(stringResource(R.string.admin_borrar)) },
            text = { Text(stringResource(R.string.admin_borrar_confirmar)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.borrarAviso(id)
                    porBorrar = null
                }) { Text(stringResource(R.string.admin_borrar)) }
            },
            dismissButton = { TextButton(onClick = { porBorrar = null }) { Text(stringResource(R.string.cerrar)) } },
        )
    }
}

@Composable
fun nombreTipo(tipo: String): String = stringResource(
    when (tipo) {
        "clima" -> R.string.aviso_clima
        "restriccion" -> R.string.aviso_restriccion
        "evento" -> R.string.aviso_evento
        else -> R.string.aviso_servicio
    },
)
