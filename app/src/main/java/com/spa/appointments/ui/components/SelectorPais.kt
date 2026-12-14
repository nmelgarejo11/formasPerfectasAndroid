package com.spa.appointments.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.spa.appointments.core.utils.PhoneUtils
import java.text.Normalizer

private fun sinTildes(s: String) =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

/**
 * Botón con bandera + indicativo que abre un diálogo con buscador de países
 * (por nombre, indicativo o código ISO). Pensado como `leadingIcon` de un campo de teléfono.
 */
@Composable
fun SelectorPais(
    region: String,
    onRegionChange: (String) -> Unit,
    enabled: Boolean = true
) {
    var abierto by remember { mutableStateOf(false) }
    var busqueda by remember { mutableStateOf("") }

    TextButton(
        onClick = { busqueda = ""; abierto = true },
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 8.dp)
    ) { Text(PhoneUtils.pais(region).etiqueta) }

    if (abierto) {
        val filtrados = remember(busqueda) {
            val q = sinTildes(busqueda.trim()).removePrefix("+")
            if (q.isEmpty()) PhoneUtils.paises
            else PhoneUtils.paises.filter {
                sinTildes(it.nombre).contains(q) ||
                    it.codigo.toString().startsWith(q) ||
                    it.region.lowercase() == q
            }
        }

        AlertDialog(
            onDismissRequest = { abierto = false },
            title = { Text("Selecciona el país") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = busqueda,
                        onValueChange = { busqueda = it },
                        placeholder = { Text("Buscar país o indicativo") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                    )
                    if (filtrados.isEmpty()) {
                        Text(
                            "Sin resultados",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(filtrados, key = { it.region }) { p ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onRegionChange(p.region); abierto = false }
                                    .padding(vertical = 12.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    "${p.bandera}  ${p.nombre}",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (p.region == region) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "+${p.codigo}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { abierto = false }) { Text("Cerrar") } }
        )
    }
}
