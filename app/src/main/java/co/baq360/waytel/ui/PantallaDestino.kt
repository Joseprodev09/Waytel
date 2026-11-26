package co.baq360.waytel.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import co.baq360.waytel.R
import co.baq360.waytel.data.Destino
import co.baq360.waytel.data.Geo
import co.baq360.waytel.data.TipoDestino
import java.text.Normalizer
import java.util.Locale

/** Lista de hoteles y lugares turísticos con buscador; los más cercanos salen primero. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDestino(estado: EstadoUi, alElegir: (Destino) -> Unit, alVolver: () -> Unit) {
    var texto by rememberSaveable { mutableStateOf("") }
    var filtro by rememberSaveable { mutableStateOf<TipoDestino?>(null) }
    val origen = estado.origen?.pos
    val todos = estado.red?.destinos.orEmpty()
    val buscado = sinTildes(texto)
    val lista = todos
        .filter { filtro == null || it.tipo == filtro }
        .filter { buscado.isEmpty() || sinTildes(it.nombre).contains(buscado) }
        .sortedBy { d -> origen?.let { Geo.distancia(it, d.pos) } ?: 0.0 }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.a_donde)) },
                navigationIcon = {
                    IconButton(onClick = alVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                },
            )
        },
    ) { relleno ->
        Column(Modifier.padding(relleno).fillMaxSize()) {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.buscar_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filtro == null, onClick = { filtro = null }, label = { Text(stringResource(R.string.filtro_todos)) })
                FilterChip(
                    selected = filtro == TipoDestino.HOTEL,
                    onClick = { filtro = TipoDestino.HOTEL },
                    label = { Text(stringResource(R.string.filtro_hoteles)) },
                    leadingIcon = { Icon(Icons.Filled.Hotel, contentDescription = null) },
                )
                FilterChip(
                    selected = filtro == TipoDestino.LUGAR,
                    onClick = { filtro = TipoDestino.LUGAR },
                    label = { Text(stringResource(R.string.filtro_lugares)) },
                    leadingIcon = { Icon(Icons.Filled.Place, contentDescription = null) },
                )
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                items(lista, key = { "${it.tipo}-${it.nombre}" }) { d ->
                    val km = origen?.let { Geo.distancia(it, d.pos) / 1000.0 }
                    val detalle = when {
                        d.tipo == TipoDestino.HOTEL -> d.detalle ?: stringResource(R.string.hotel)
                        d.detalle == "estadio" -> stringResource(R.string.tipo_estadio)
                        d.detalle == "naturaleza" -> stringResource(R.string.tipo_naturaleza)
                        d.detalle == "comercio" -> stringResource(R.string.tipo_comercio)
                        else -> stringResource(R.string.tipo_lugar)
                    }
                    ListItem(
                        headlineContent = { Text(d.nombre) },
                        supportingContent = { Text(detalle) },
                        leadingContent = {
                            Icon(
                                when {
                                    d.tipo == TipoDestino.HOTEL -> Icons.Filled.Hotel
                                    d.detalle == "estadio" -> Icons.Filled.SportsSoccer
                                    else -> Icons.Filled.Place
                                },
                                contentDescription = null,
                                tint = if (d.tipo == TipoDestino.HOTEL) AzulCaminata else ColorEncuentro,
                            )
                        },
                        trailingContent = {
                            Column(horizontalAlignment = Alignment.End) {
                                estado.red?.corredorDe(d.pos)?.let { CodigoCorredor(it) }
                                if (km != null) {
                                    Text(stringResource(R.string.a_km, String.format(Locale.getDefault(), "%.1f", km)), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        },
                        modifier = Modifier.clickable { alElegir(d) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

private fun sinTildes(s: String): String =
    Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").trim()
