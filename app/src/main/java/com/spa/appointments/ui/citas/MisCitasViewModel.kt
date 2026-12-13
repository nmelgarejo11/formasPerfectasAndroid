package com.spa.appointments.ui.citas

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spa.appointments.core.utils.ApiErrorMapper
import com.spa.appointments.data.repository.CitasRepository
import com.spa.appointments.data.repository.ClienteRepository
import com.spa.appointments.domain.model.AsignarCitaGrupalRequest
import com.spa.appointments.domain.model.Cita
import com.spa.appointments.domain.model.Cliente
import com.spa.appointments.domain.model.CrearCitaRequest
import com.spa.appointments.domain.model.EstadoCita
import com.spa.appointments.domain.model.MetodoPago
import com.spa.appointments.domain.model.Profesional
import com.spa.appointments.domain.model.ServicioDetalle
import com.spa.appointments.domain.model.SlotDisponible
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

enum class ModoVistaCitas {
    LISTA,
    CALENDARIO_DIA
}

sealed class MisCitasUiState {
    object Loading                            : MisCitasUiState()
    object Empty                              : MisCitasUiState()
    data class Success(val citas: List<Cita>) : MisCitasUiState()
    data class Error(val mensaje: String)     : MisCitasUiState()
}

sealed class AccionUiState {
    object Idle                                : AccionUiState()
    object Loading                             : AccionUiState()
    data class Success(val mensaje: String)    : AccionUiState()
    data class Error(val mensaje: String)      : AccionUiState()
}

data class FiltrosMisCitas(
    val nombreCliente     : String? = null,
    val fechaDesde        : String? = null,
    val fechaHasta        : String? = null,
    val idProfesional     : Int?    = null,
    val nombreProfesional : String? = null,
    val idEstado          : Int?    = null,
    val nombreEstado      : String? = null,
    val esFiltroManual    : Boolean = false
) {
    val activo: Boolean get() = esFiltroManual
}

@HiltViewModel
class MisCitasViewModel @Inject constructor(
    private val repo: CitasRepository,
    private val clienteRepo: ClienteRepository
) : ViewModel() {

    private val _uiState      = MutableStateFlow<MisCitasUiState>(MisCitasUiState.Loading)
    val uiState: StateFlow<MisCitasUiState> = _uiState.asStateFlow()

    private val _accionState  = MutableStateFlow<AccionUiState>(AccionUiState.Idle)
    val accionState: StateFlow<AccionUiState> = _accionState.asStateFlow()

    private val _metodosPago  = MutableStateFlow<List<MetodoPago>>(emptyList())
    val metodosPago: StateFlow<List<MetodoPago>> = _metodosPago.asStateFlow()

    private val _estados      = MutableStateFlow<List<EstadoCita>>(emptyList())
    val estados: StateFlow<List<EstadoCita>> = _estados.asStateFlow()

    private val _filtros      = MutableStateFlow(FiltrosMisCitas())
    val filtros: StateFlow<FiltrosMisCitas> = _filtros.asStateFlow()

    private val _mostrarFiltros = MutableStateFlow(false)
    val mostrarFiltros: StateFlow<Boolean> = _mostrarFiltros.asStateFlow()

    private val _profesionales = MutableStateFlow<List<Profesional>>(emptyList())
    val profesionales: StateFlow<List<Profesional>> = _profesionales.asStateFlow()

    private val _servicios = MutableStateFlow<List<com.spa.appointments.domain.model.Servicio>>(emptyList())
    val servicios: StateFlow<List<com.spa.appointments.domain.model.Servicio>> = _servicios.asStateFlow()

    // ── Lote 2: Modo de Vista Calendario / Lista ─────────────────────────────
    private val _modoVista = MutableStateFlow(ModoVistaCitas.CALENDARIO_DIA)
    val modoVista: StateFlow<ModoVistaCitas> = _modoVista.asStateFlow()

    private val _fechaCalendario = MutableStateFlow(LocalDate.now())
    val fechaCalendario: StateFlow<LocalDate> = _fechaCalendario.asStateFlow()

    // ── Lote 2: Reagendamiento Directo y Disponibilidad ──────────────────────
    private val _slotsDisponibles = MutableStateFlow<List<SlotDisponible>>(emptyList())
    val slotsDisponibles: StateFlow<List<SlotDisponible>> = _slotsDisponibles.asStateFlow()

    private val _cargandoSlots = MutableStateFlow(false)
    val cargandoSlots: StateFlow<Boolean> = _cargandoSlots.asStateFlow()

    // ── Lote 2: Búsqueda de Clientes Existentes para Grupal ─────────────────
    private val _clientesEncontrados = MutableStateFlow<List<Cliente>>(emptyList())
    val clientesEncontrados: StateFlow<List<Cliente>> = _clientesEncontrados.asStateFlow()

    companion object {
        fun hoyIso(): String = LocalDate.now().toString()
        fun filtroHoy() = FiltrosMisCitas(fechaDesde = hoyIso(), fechaHasta = hoyIso())
    }

    init {
        cargarEstados()
        cargarMetodosPago()
        cargarProfesionales()
        cargarServicios()
        _filtros.value = filtroHoy()
        cargar()
    }

    fun toggleModoVista() {
        _modoVista.update {
            if (it == ModoVistaCitas.LISTA) ModoVistaCitas.CALENDARIO_DIA else ModoVistaCitas.LISTA
        }
    }

    fun setFechaCalendario(nuevaFecha: LocalDate) {
        _fechaCalendario.value = nuevaFecha
        val fechaIso = nuevaFecha.toString()
        _filtros.update { it.copy(fechaDesde = fechaIso, fechaHasta = fechaIso) }
        cargar()
    }

    fun seleccionarProfesional(id: Int?, nombre: String?) {
        _filtros.update { actual ->
            actual.copy(
                idProfesional = id,
                nombreProfesional = nombre,
                esFiltroManual = id != null || actual.nombreCliente != null || actual.idEstado != null
            )
        }
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = MisCitasUiState.Loading
            try {
                val f     = _filtros.value
                val citas = repo.getCitasActivas(
                    nombreCliente = f.nombreCliente,
                    fechaDesde    = f.fechaDesde,
                    fechaHasta    = f.fechaHasta,
                    idProfesional = f.idProfesional,
                    idEstado      = f.idEstado
                )
                _uiState.value = if (citas.isEmpty()) MisCitasUiState.Empty
                else MisCitasUiState.Success(citas)
            } catch (e: Exception) {
                _uiState.value = MisCitasUiState.Error(
                    e.localizedMessage ?: "Error al cargar las citas"
                )
            }
        }
    }

    private fun cargarEstados() {
        viewModelScope.launch {
            runCatching { repo.getEstadosCita("ACTIVAS") }
                .onSuccess { _estados.value = it }
        }
    }

    fun cargarMetodosPago() {
        viewModelScope.launch {
            runCatching { repo.getMetodosPago() }
                .onSuccess { _metodosPago.value = it }
        }
    }

    fun toggleFiltros() { _mostrarFiltros.update { !it } }

    fun aplicarFiltros(nuevos: FiltrosMisCitas) {
        _filtros.value        = nuevos.copy(esFiltroManual = true)
        _mostrarFiltros.value = false
        cargar()
    }

    fun limpiarFiltros() {
        _filtros.value = filtroHoy()
        _fechaCalendario.value = LocalDate.now()
        cargar()
    }

    fun cancelarCita(idCita: Int) {
        viewModelScope.launch {
            _accionState.value = AccionUiState.Loading
            try {
                val resp = repo.cancelarCita(idCita)
                if (resp.ok) { _accionState.value = AccionUiState.Success(resp.mensaje); cargar() }
                else           _accionState.value = AccionUiState.Error(resp.mensaje)
            } catch (e: Exception) {
                _accionState.value = AccionUiState.Error(
                    e.localizedMessage ?: "Error al cancelar la cita"
                )
            }
        }
    }

    // Reagendamiento / Modificación Directa
    fun reagendarCitaDirecto(
        idCita: Int,
        idProfesional: Int,
        fechaHoraInicio: String,
        fechaHoraFin: String,
        idServicio: Int? = null,
        ignorarOcupacion: Boolean = false
    ) {
        viewModelScope.launch {
            _accionState.value = AccionUiState.Loading
            try {
                val resp = repo.reagendarCitaDirecto(idCita, idProfesional, fechaHoraInicio, fechaHoraFin, idServicio, ignorarOcupacion)
                if (resp.ok) {
                    _accionState.value = AccionUiState.Success(resp.mensaje)
                    cargar()
                } else {
                    _accionState.value = AccionUiState.Error(resp.mensaje)
                }
            } catch (e: Exception) {
                _accionState.value = AccionUiState.Error(
                    e.localizedMessage ?: "Error al modificar la cita"
                )
            }
        }
    }

    fun cargarServicios() {
        viewModelScope.launch {
            runCatching { repo.getServicios() }
                .onSuccess { _servicios.value = it }
        }
    }

    fun cargarDisponibilidad(idProfesional: Int, idSede: Int, fecha: String, duracion: Int, idCitaExcluir: Int? = null) {
        viewModelScope.launch {
            _cargandoSlots.value = true
            try {
                val slots = repo.getDisponibilidad(idProfesional, idSede, fecha, duracion, idCitaExcluir)
                _slotsDisponibles.value = slots
            } catch (e: Exception) {
                _slotsDisponibles.value = emptyList()
            } finally {
                _cargandoSlots.value = false
            }
        }
    }

    fun buscarClientes(busqueda: String) {
        viewModelScope.launch {
            try {
                val lista = clienteRepo.buscarClientes(busqueda)
                _clientesEncontrados.value = lista
            } catch (e: Exception) {
                _clientesEncontrados.value = emptyList()
            }
        }
    }

    fun finalizarCita(
        idCita: Int,
        idMetodoPago: Int? = null,
        idMetodoPagoDetalle: Int? = null,
        precioFinal: Double? = null,
        observaciones: String? = null,
        pagos: List<com.spa.appointments.domain.model.PagoItemRequest>? = null
    ) {
        viewModelScope.launch {
            _accionState.value = AccionUiState.Loading
            try {
                val resp = repo.finalizarCita(idCita, idMetodoPago, idMetodoPagoDetalle, precioFinal, observaciones, pagos)
                if (resp.ok) { _accionState.value = AccionUiState.Success(resp.mensaje); cargar() }
                else           _accionState.value = AccionUiState.Error(resp.mensaje)
            } catch (e: Exception) {
                _accionState.value = AccionUiState.Error(
                    ApiErrorMapper.parsearMensajeError(e)
                )
            }
        }
    }

    fun registrarCitaPasada(
        idSede: Int,
        idCliente: Int,
        serviciosConProfesional: List<Pair<com.spa.appointments.domain.model.Servicio, Profesional>>,
        duracionTotalMinutos: Int,
        fechaHoraInicioIso: String,
        fechaHoraFinIso: String,
        idMetodoPago: Int,
        idMetodoPagoDetalle: Int?,
        precioFinal: Double,
        notas: String?
    ) {
        if (serviciosConProfesional.isEmpty()) return

        viewModelScope.launch {
            _accionState.value = AccionUiState.Loading
            var creadasSinFinalizar = 0
            try {
                // Una cita independiente por profesional (una persona atendida por cada uno),
                // todas desde la misma hora y cada una con su propia duración.
                val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME
                val plan = planificarCitasPasadas(
                    items       = serviciosConProfesional,
                    inicio      = LocalDateTime.parse(fechaHoraInicioIso, isoFormatter),
                    finIndicado = LocalDateTime.parse(fechaHoraFinIso, isoFormatter),
                    precioFinal = precioFinal
                )
                var creadasExito = 0

                for (cita in plan) {
                    val prof = cita.profesional
                    val serviciosDetalle = cita.servicios.map { serv ->
                        ServicioDetalle(
                            idServicio = serv.id,
                            precio = serv.precioBase,
                            duracion = serv.duracionMinutos
                        )
                    }

                    val reqCrear = CrearCitaRequest(
                        idSede = if (prof.idSede > 0) prof.idSede else idSede,
                        idCliente = idCliente,
                        idProfesional = prof.id,
                        fechaInicio = isoFormatter.format(cita.inicio),
                        fechaFin = isoFormatter.format(cita.fin),
                        notas = notas,
                        cantidadPersonas = 1,
                        responsableNombre = null,
                        responsableTelefono = null,
                        responsableEmail = null,
                        servicios = serviciosDetalle,
                        ignorarOcupacion = true
                    )

                    val respCrear = repo.crearCita(reqCrear)
                    if (respCrear.idCita > 0) {
                        creadasSinFinalizar++
                        repo.finalizarCita(
                            idCita = respCrear.idCita,
                            idMetodoPago = idMetodoPago,
                            idMetodoPagoDetalle = idMetodoPagoDetalle,
                            precioFinal = cita.precio,
                            observaciones = notas ?: "Cita pasada"
                        )
                        creadasSinFinalizar--
                        creadasExito++
                    }
                }

                if (creadasExito > 0) {
                    _accionState.value = AccionUiState.Success("Cita(s) de fecha pasada registrada(s) y finalizada(s) con éxito.")
                    cargar()
                } else {
                    _accionState.value = AccionUiState.Error("No se pudo registrar la cita pasada.")
                }
            } catch (e: Exception) {
                Log.e("MisCitasVM", "Error al registrar cita pasada", e)
                val detalle = ApiErrorMapper.parsearMensajeError(e)
                _accionState.value = AccionUiState.Error(
                    if (creadasSinFinalizar > 0)
                        "La cita se creó pero no se pudo finalizar: $detalle. Finalízala desde la lista en lugar de registrarla de nuevo."
                    else
                        "No se pudo registrar la cita pasada: $detalle"
                )
                if (creadasSinFinalizar > 0) cargar()
            }
        }
    }

    fun resetAccion() { _accionState.value = AccionUiState.Idle }

    fun abrirWhatsApp(idCita: Int, context: android.content.Context, cita: Cita? = null) {
        viewModelScope.launch {
            try {
                val citaObjetivo = cita ?: (_uiState.value as? MisCitasUiState.Success)?.citas?.find { it.id == idCita }
                val info    = repo.getWhatsAppCita(idCita)
                val numero  = formatearTelefonoWhatsApp(info.telefono)
                val mensajeProcesado = procesarMensajeWhatsApp(info.mensaje, citaObjetivo)
                val encoded = java.net.URLEncoder.encode(mensajeProcesado, "UTF-8")
                val uri     = android.net.Uri.parse("https://wa.me/$numero?text=$encoded")
                val intent  = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                context.startActivity(intent)
            } catch (e: Exception) {
                _accionState.value = AccionUiState.Error(
                    e.localizedMessage ?: "No se pudo abrir WhatsApp"
                )
            }
        }
    }

    internal fun procesarMensajeWhatsApp(mensajeRaw: String, cita: Cita?): String {
        if (cita == null || mensajeRaw.isBlank()) return mensajeRaw

        val nombreCompleto = cita.nombreCliente?.trim() ?: ""
        val partesNombre = if (nombreCompleto.isNotBlank()) nombreCompleto.split("\\s+".toRegex()) else emptyList()
        val primerNombre = partesNombre.firstOrNull() ?: ""
        val apellido = if (partesNombre.size > 1) partesNombre.drop(1).joinToString(" ") else ""

        val fecha = formatearFechaWhatsApp(cita.fechaHoraInicio)
        val hora = formatearHoraWhatsApp(cita.fechaHoraInicio)
        val duracionMin = calcularDuracionMinutosWhatsApp(cita.fechaHoraInicio, cita.fechaHoraFin)
        val duracionTexto = formatearDuracionTextoWhatsApp(duracionMin)
        val asistentesTexto = cita.cantidadPersonas?.let { if (it > 1) "$it personas" else "1 persona" } ?: "1 persona"

        return mensajeRaw
            .replace("{NombreCliente}", nombreCompleto)
            .replace("{Nombre}", primerNombre)
            .replace("{Apellido}", apellido)
            .replace("{Fecha}", fecha)
            .replace("{Hora}", hora)
            .replace("{Duracion}", duracionTexto)
            .replace("{Asistentes}", asistentesTexto)
    }

    private fun formatearFechaWhatsApp(fechaIso: String): String = try {
        if (fechaIso.length >= 10) {
            val p = fechaIso.substring(0, 10).split("-")
            "${p[2]}/${p[1]}/${p[0]}"
        } else fechaIso
    } catch (e: Exception) {
        fechaIso
    }

    private fun formatearHoraWhatsApp(fechaIso: String): String = try {
        if (fechaIso.isBlank()) {
            ""
        } else {
            val horaStr = if (fechaIso.contains("T")) fechaIso.substring(11, 16) else fechaIso.take(5)
            val partes  = horaStr.trim().split(":")
            val h       = partes[0].toInt()
            val m       = partes[1]
            val amPm    = if (h >= 12) "PM" else "AM"
            val h12     = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            String.format(java.util.Locale.US, "%02d:%s %s", h12, m, amPm)
        }
    } catch (e: Exception) {
        fechaIso
    }

    private fun calcularDuracionMinutosWhatsApp(inicioIso: String, finIso: String): Int {
        return try {
            val cleanInicio = if (inicioIso.length == 16) "$inicioIso:00" else inicioIso
            val cleanFin = if (finIso.length == 16) "$finIso:00" else finIso
            val i = java.time.LocalDateTime.parse(cleanInicio)
            val f = java.time.LocalDateTime.parse(cleanFin)
            java.time.Duration.between(i, f).toMinutes().toInt().coerceAtLeast(0)
        } catch (e: Exception) { 0 }
    }

    private fun formatearDuracionTextoWhatsApp(minutos: Int): String {
        if (minutos <= 0) return ""
        val horas = minutos / 60
        val minRestantes = minutos % 60
        return when {
            horas > 0 && minRestantes > 0 -> "$horas hr ${minRestantes} min"
            horas > 0 -> "$horas hr"
            else -> "$minRestantes min"
        }
    }

    private fun formatearTelefonoWhatsApp(rawPhone: String): String {
        val digitsOnly = rawPhone.replace(Regex("[^\\d]"), "")
        return when {
            // Número colombiano de 10 dígitos que inicia con 3 (ej. 3204318493 -> 573204318493)
            digitsOnly.length == 10 && digitsOnly.startsWith("3") -> "57$digitsOnly"

            // Número de 10 dígitos que inicia con 0 (ej. 03204318493 -> 573204318493)
            digitsOnly.length == 10 && digitsOnly.startsWith("0") -> "57${digitsOnly.substring(1)}"

            // Número de 11 dígitos que inicia con 03 (ej. 03204318493 -> 573204318493)
            digitsOnly.length == 11 && digitsOnly.startsWith("03") -> "57${digitsOnly.substring(1)}"

            // Ya tiene código de país Colombia (12 dígitos iniciando con 57)
            digitsOnly.length == 12 && digitsOnly.startsWith("57") -> digitsOnly

            // Caso por defecto
            digitsOnly.isNotBlank() -> digitsOnly
            else -> ""
        }
    }

    fun asignarCitaGrupal(idCita: Int, idsProfesionales: List<Int>?, fechaHoraInicio: String?, fechaHoraFin: String?) {
        viewModelScope.launch {
            _accionState.value = AccionUiState.Loading
            try {
                val resp = repo.asignarCitaGrupal(
                    idCita,
                    AsignarCitaGrupalRequest(
                        fechaHoraInicio  = fechaHoraInicio,
                        fechaHoraFin     = fechaHoraFin,
                        idsProfesionales = idsProfesionales?.ifEmpty { null }
                    )
                )
                if (resp.ok) { _accionState.value = AccionUiState.Success(resp.mensaje); cargar() }
                else           _accionState.value = AccionUiState.Error(resp.mensaje)
            } catch (e: Exception) {
                _accionState.value = AccionUiState.Error(e.localizedMessage ?: "Error al asignar la cita")
            }
        }
    }

    fun cargarProfesionales(idSede: Int? = null, idServicio: Int? = null) {
        viewModelScope.launch {
            runCatching { repo.getProfesionales(idSede = idSede, idServicio = idServicio) }
                .onSuccess { _profesionales.value = it }
        }
    }

    suspend fun obtenerProfesionalesPorServicio(idServicio: Int): List<Profesional> {
        return try {
            repo.getProfesionales(idSede = null, idServicio = idServicio)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
