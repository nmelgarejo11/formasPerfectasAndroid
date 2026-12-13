// Ruta: app/src/main/java/com/spa/appointments/ui/admin/horarios/HorariosScreen.kt
package com.spa.appointments.ui.admin.horarios

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.spa.appointments.domain.model.BloqueoResponse
import com.spa.appointments.domain.model.ProfesionalAdmin
import com.spa.appointments.ui.admin.profesionales.ProfesionalesAdminViewModel
import com.spa.appointments.ui.components.SinPermisoContent
import kotlinx.coroutines.launch

// ─── Screen Principal ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HorariosScreen(
    idProfesional: Int,
    profesional:   ProfesionalAdmin?,
    onBack:        () -> Unit,
    viewModel:     HorariosViewModel          = hiltViewModel(),
    profViewModel: ProfesionalesAdminViewModel = hiltViewModel()
) {
    val diasHorario by viewModel.diasHorario.collectAsState()
    val bloqueos    by viewModel.bloqueos.collectAsState()
    val uiState     by viewModel.uiState.collectAsState()

    var idSedeSeleccionada  by remember { mutableStateOf(1) }
    var showCopiarDialog    by remember { mutableStateOf(false) }
    var showBloqueoDialog   by remember { mutableStateOf(false) }
    var showEliminarBloqueo by remember { mutableStateOf<BloqueoResponse?>(null) }

    val profesionales    by profViewModel.profesionales.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var snackbarEsError   by remember { mutableStateOf(false) }
    // Scope propio: resetState() cambia uiState y cancelaría un showSnackbar lanzado dentro del LaunchedEffect
    val snackbarScope     = rememberCoroutineScope()

    LaunchedEffect(idProfesional) {
        viewModel.cargar(idProfesional)
        profViewModel.cargarDatos()
    }

    LaunchedEffect(uiState) {
        when (val s = uiState) {
            is HorariosUiState.Success -> {
                showCopiarDialog  = false
                showBloqueoDialog = false
                viewModel.resetState()
                s.mensaje?.let { msg ->
                    snackbarScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarEsError = false
                        snackbarHostState.showSnackbar(msg, withDismissAction = true)
                    }
                }
            }
            is HorariosUiState.Error -> {
                viewModel.resetState()
                snackbarScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarEsError = true
                    snackbarHostState.showSnackbar(
                        message           = s.mensaje,
                        withDismissAction = true,
                        duration          = SnackbarDuration.Long
                    )
                }
            }
            else -> Unit
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text       = "Horarios",
                                style      = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (profesional != null) {
                                Text(
                                    text  = "${profesional.nombre} ${profesional.apellido}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                        }
                    },
                    actions = {
                        IconButton(onClick = { showCopiarDialog = true }) {
                            Icon(Icons.Default.CopyAll, "Copiar horario", tint = MaterialTheme.colorScheme.primary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )

                // 🎨 Canvas: Acento decorativo debajo de la TopAppBar
                val primaryColor   = MaterialTheme.colorScheme.primary
                val secondaryColor = MaterialTheme.colorScheme.secondary
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                ) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.4f),
                                secondaryColor.copy(alpha = 0.2f),
                                primaryColor.copy(alpha = 0.05f)
                            )
                        )
                    )
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color     = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
        },
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData             = data,
                    containerColor           = if (snackbarEsError) MaterialTheme.colorScheme.errorContainer
                                               else MaterialTheme.colorScheme.inverseSurface,
                    contentColor             = if (snackbarEsError) MaterialTheme.colorScheme.onErrorContainer
                                               else MaterialTheme.colorScheme.inverseOnSurface,
                    dismissActionContentColor = if (snackbarEsError) MaterialTheme.colorScheme.onErrorContainer
                                               else MaterialTheme.colorScheme.inverseOnSurface
                )
            }
        }
    ) { padding ->

        when {
            uiState is HorariosUiState.Forbidden -> {
                SinPermisoContent(
                    modifier = Modifier.padding(padding),
                    onVolver = onBack
                )
            }
            uiState is HorariosUiState.Loading && diasHorario.isEmpty() -> {
                Box(
                    modifier         = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator(
                            color       = MaterialTheme.colorScheme.primary,
                            trackColor  = MaterialTheme.colorScheme.primaryContainer,
                            strokeWidth = 3.dp,
                            modifier    = Modifier.size(36.dp)
                        )
                        Text(
                            "Cargando horarios…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    // ── Card: Horario semanal M3 ─────────────────────────────
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape    = RoundedCornerShape(18.dp),
                        colors   = CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier          = Modifier.padding(bottom = 12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        Icons.Default.CalendarMonth, null,
                                        modifier = Modifier.padding(8.dp).size(20.dp),
                                        tint     = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text       = "Horario semanal",
                                    style      = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            HorizontalDivider(
                                color    = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                diasHorario.forEach { dia ->
                                    DiaHorarioRow(
                                        dia             = dia,
                                        onToggle        = { viewModel.toggleDia(dia.diaSemana, it) },
                                        onHoras1        = { inicio, fin -> viewModel.actualizarHora1(dia.diaSemana, inicio, fin) },
                                        onToggleFranja2 = { viewModel.toggleFranja2(dia.diaSemana, it) },
                                        onHoras2        = { inicio, fin -> viewModel.actualizarHora2(dia.diaSemana, inicio, fin) }
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            val todosValidos = diasHorario.all { !it.activo || it.esValido }

                            Button(
                                onClick  = {
                                    viewModel.guardarHorario(idProfesional, idSedeSeleccionada)
                                },
                                enabled  = uiState !is HorariosUiState.Loading && todosValidos,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape    = RoundedCornerShape(12.dp)
                            ) {
                                if (uiState is HorariosUiState.Loading) {
                                    CircularProgressIndicator(
                                        modifier    = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color       = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(Icons.Default.Save, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Guardar horario", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // ── Card: Bloqueos M3 ────────────────────────────────────
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape    = RoundedCornerShape(18.dp),
                        colors   = CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier          = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Icon(
                                        Icons.Default.EventBusy, null,
                                        modifier = Modifier.padding(8.dp).size(20.dp),
                                        tint     = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text       = "Bloqueos y ausencias",
                                    style      = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier   = Modifier.weight(1f)
                                )
                                FilledTonalButton(
                                    onClick = { showBloqueoDialog = true },
                                    shape   = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Agregar", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }

                            HorizontalDivider(
                                color    = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                modifier = Modifier.padding(vertical = 12.dp)
                            )

                            if (bloqueos.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Row(
                                        modifier          = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.CheckCircleOutline, null,
                                            modifier = Modifier.size(18.dp),
                                            tint     = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text  = "Sin bloqueos activos para este profesional",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    bloqueos.forEachIndexed { index, bloqueo ->
                                        BloqueoRow(
                                            bloqueo    = bloqueo,
                                            onEliminar = { showEliminarBloqueo = bloqueo }
                                        )
                                        if (index < bloqueos.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }

    // ── Diálogos ──────────────────────────────────────────────────────────────

    if (showCopiarDialog) {
        CopiarHorarioDialog(
            idProfesionalDestino = idProfesional,
            guardando            = uiState is HorariosUiState.Loading,
            profesionales        = profesionales,
            onCopiar             = { idOrigen ->
                viewModel.copiarHorario(idProfesional, idOrigen, idSedeSeleccionada)
            },
            onDismiss = { showCopiarDialog = false }
        )
    }

    if (showBloqueoDialog) {
        BloqueoDialog(
            guardando = uiState is HorariosUiState.Loading,
            onGuardar = { fechaInicio, fechaFin, motivo ->
                viewModel.crearBloqueo(idProfesional, fechaInicio, fechaFin, motivo)
            },
            onDismiss = { showBloqueoDialog = false }
        )
    }

    showEliminarBloqueo?.let { bloqueo ->
        AlertDialog(
            onDismissRequest = { showEliminarBloqueo = null },
            shape            = RoundedCornerShape(28.dp),
            containerColor   = MaterialTheme.colorScheme.surfaceContainerHigh,
            icon  = {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Icon(
                        Icons.Default.DeleteForever, null,
                        tint     = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp).size(26.dp)
                    )
                }
            },
            title = { Text("Eliminar bloqueo", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
            text  = {
                Text(
                    text      = "¿Eliminar el bloqueo \"${bloqueo.motivo}\"? Esta acción no se puede deshacer.",
                    style     = MaterialTheme.typography.bodyMedium,
                    color     = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.eliminarBloqueo(idProfesional, bloqueo.id)
                        showEliminarBloqueo = null
                    },
                    shape    = RoundedCornerShape(12.dp),
                    colors   = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Eliminar bloqueo", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                OutlinedButton(
                    onClick  = { showEliminarBloqueo = null },
                    shape    = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Cancelar") }
            }
        )
    }
}

// ─── Fila de día ──────────────────────────────────────────────────────────────

@Composable
private fun DiaHorarioRow(
    dia:             DiaHorario,
    onToggle:        (Boolean) -> Unit,
    onHoras1:        (inicio: String, fin: String) -> Unit,
    onToggleFranja2: (Boolean) -> Unit,
    onHoras2:        (inicio: String, fin: String) -> Unit
) {
    var showTimePicker by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(14.dp),
        color    = if (dia.activo)
            MaterialTheme.colorScheme.surfaceContainer
        else
            MaterialTheme.colorScheme.surfaceContainerLowest,
        border   = BorderStroke(
            1.dp,
            if (dia.activo)
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            else
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Header Row: Checkbox + Nombre del Día + Badge de Estado
            Row(
                modifier          = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked         = dia.activo,
                    onCheckedChange = onToggle
                )
                Text(
                    text       = dia.nombreDia,
                    style      = MaterialTheme.typography.titleMedium,
                    fontWeight = if (dia.activo) FontWeight.Bold else FontWeight.Normal,
                    color      = if (dia.activo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines   = 1,
                    modifier   = Modifier.weight(1f)
                )

                if (dia.activo) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (dia.tieneFranja2)
                            MaterialTheme.colorScheme.secondaryContainer
                        else
                            MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text     = if (dia.tieneFranja2) "Horario partido" else "Jornada continua",
                            style    = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color    = if (dia.tieneFranja2)
                                MaterialTheme.colorScheme.onSecondaryContainer
                            else
                                MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Si el día está activo, mostramos las franjas horarias perfectamente alineadas
            if (dia.activo) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                )
                Spacer(Modifier.height(8.dp))

                Column(
                    modifier            = Modifier.fillMaxWidth().padding(start = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Franja 1
                    Row(
                        modifier          = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text       = "Franja 1",
                            style      = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color      = MaterialTheme.colorScheme.primary,
                            modifier   = Modifier.width(65.dp)
                        )

                        Spacer(Modifier.width(8.dp))

                        FilledTonalButton(
                            onClick        = { showTimePicker = "inicio1" },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier       = Modifier.height(34.dp),
                            shape          = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                formatearHora12h(dia.horaInicio),
                                style      = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            "–",
                            style    = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color    = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )

                        FilledTonalButton(
                            onClick        = { showTimePicker = "fin1" },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier       = Modifier.height(34.dp),
                            shape          = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                formatearHora12h(dia.horaFin),
                                style      = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Franja 2
                    if (dia.tieneFranja2) {
                        Row(
                            modifier          = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text       = "Franja 2",
                                style      = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color      = MaterialTheme.colorScheme.secondary,
                                modifier   = Modifier.width(65.dp)
                            )

                            Spacer(Modifier.width(8.dp))

                            FilledTonalButton(
                                onClick        = { showTimePicker = "inicio2" },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier       = Modifier.height(34.dp),
                                shape          = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    formatearHora12h(dia.horaInicio2),
                                    style      = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                "–",
                                style    = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color    = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )

                            FilledTonalButton(
                                onClick        = { showTimePicker = "fin2" },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier       = Modifier.height(34.dp),
                                shape          = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    formatearHora12h(dia.horaFin2),
                                    style      = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(Modifier.weight(1f))

                            IconButton(
                                onClick  = { onToggleFranja2(false) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Quitar franja 2",
                                    tint               = MaterialTheme.colorScheme.error,
                                    modifier           = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else {
                        // Botón para agregar Franja 2
                        OutlinedButton(
                            onClick        = { onToggleFranja2(true) },
                            shape          = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            border         = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier       = Modifier.height(30.dp)
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = null,
                                modifier           = Modifier.size(14.dp),
                                tint               = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "+ Añadir 2da franja (almuerzo)",
                                style      = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color      = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (dia.activo && !dia.esValido && dia.mensajeError != null) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier          = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.ErrorOutline, null,
                            tint     = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text       = dia.mensajeError!!,
                            color      = MaterialTheme.colorScheme.onErrorContainer,
                            style      = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    if (showTimePicker != null) {
        val horaActual = when (showTimePicker) {
            "inicio1" -> dia.horaInicio
            "fin1"    -> dia.horaFin
            "inicio2" -> dia.horaInicio2
            "fin2"    -> dia.horaFin2
            else      -> "08:00"
        }
        val titulo = when (showTimePicker) {
            "inicio1" -> "Franja 1: Hora de inicio"
            "fin1"    -> "Franja 1: Hora de fin"
            "inicio2" -> "Franja 2: Hora de inicio"
            "fin2"    -> "Franja 2: Hora de fin"
            else      -> "Hora"
        }

        HoraPickerDialog(
            horaActual = horaActual,
            titulo     = titulo,
            onConfirm  = { hora ->
                when (showTimePicker) {
                    "inicio1" -> onHoras1(hora, dia.horaFin)
                    "fin1"    -> onHoras1(dia.horaInicio, hora)
                    "inicio2" -> onHoras2(hora, dia.horaFin2)
                    "fin2"    -> onHoras2(dia.horaInicio2, hora)
                }
                showTimePicker = null
            },
            onDismiss = { showTimePicker = null }
        )
    }
}

// ─── Fila de bloqueo ──────────────────────────────────────────────────────────

@Composable
private fun BloqueoRow(
    bloqueo:    BloqueoResponse,
    onEliminar: () -> Unit
) {
    Row(
        modifier          = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Block, null,
                    modifier = Modifier.size(18.dp),
                    tint     = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text       = bloqueo.motivo,
                style      = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color      = MaterialTheme.colorScheme.onSurface
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.DateRange, null,
                    modifier = Modifier.size(12.dp),
                    tint     = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text  = formatearRangoBloqueo(bloqueo.fechaInicio, bloqueo.fechaFin),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        IconButton(
            onClick  = onEliminar,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                Icons.Default.DeleteOutline, "Eliminar",
                modifier = Modifier.size(18.dp),
                tint     = MaterialTheme.colorScheme.error
            )
        }
    }
}

private fun extraerFecha(fechaStr: String): String {
    if (fechaStr.isBlank()) return ""
    val limpia = fechaStr.trim()
    return when {
        limpia.contains("T") -> limpia.substringBefore("T")
        limpia.contains(" ") -> limpia.substringBefore(" ")
        else -> limpia.take(10)
    }
}

private fun extraerHora12h(fechaStr: String): String {
    if (fechaStr.isBlank()) return ""
    val limpia = fechaStr.trim()
    val horaParte = when {
        limpia.contains("T") -> limpia.substringAfter("T")
        limpia.contains(" ") -> limpia.substringAfter(" ")
        limpia.contains(":") -> limpia
        else -> return ""
    }
    return try {
        val partes = horaParte.split(":")
        if (partes.size < 2) return ""
        val h = partes[0].toInt()
        val m = partes[1].take(2)
        val amPm = if (h >= 12) "PM" else "AM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        String.format(java.util.Locale.US, "%02d:%s %s", h12, m, amPm)
    } catch (_: Exception) {
        ""
    }
}

private fun formatearRangoBloqueo(fechaInicioIso: String, fechaFinIso: String): String {
    val dateInicio = extraerFecha(fechaInicioIso)
    val timeInicio = extraerHora12h(fechaInicioIso)

    val dateFin = extraerFecha(fechaFinIso)
    val timeFin = extraerHora12h(fechaFinIso)

    return if (dateInicio.isNotBlank() && dateInicio == dateFin) {
        if (timeInicio.isNotBlank() && timeFin.isNotBlank()) {
            "$dateInicio ($timeInicio - $timeFin)"
        } else {
            dateInicio
        }
    } else {
        val inicioStr = if (timeInicio.isNotBlank()) "$dateInicio $timeInicio" else dateInicio
        val finStr = if (timeFin.isNotBlank()) "$dateFin $timeFin" else dateFin
        if (finStr.isNotBlank() && finStr != inicioStr) {
            "$inicioStr → $finStr"
        } else {
            inicioStr
        }
    }
}

private fun formatearHora12h(horaStr: String): String = extraerHora12h(horaStr)
