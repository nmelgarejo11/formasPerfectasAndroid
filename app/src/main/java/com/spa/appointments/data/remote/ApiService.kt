package com.spa.appointments.data.remote

import com.spa.appointments.domain.model.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.MultipartBody
import okhttp3.ResponseBody

interface ApiService {

    // ── Auth ──────────────────────────────────────
    @POST("Auth/Login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    // ── Menú ──────────────────────────────────────
    @GET("menu/menu")
    suspend fun obtenerMenu(): MenuResponse

    // ── Servicios ─────────────────────────────────
    @GET("Servicios")
    suspend fun getServicios(): List<Servicio>

    // ── Profesionales ─────────────────────────────
    @GET("Profesionales")
    suspend fun getProfesionales(
        @Query("idSede")      idSede: Int? = null,
        @Query("idServicio")  idServicio: Int? = null
    ): List<Profesional>

    @GET("Profesionales/{idProfesional}/servicios")
    suspend fun getServiciosPorProfesional(
        @Path("idProfesional") idProfesional: Int
    ): List<Servicio>

    // ── Disponibilidad ────────────────────────────
    @GET("Agenda/disponibilidad")
    suspend fun getDisponibilidad(
        @Query("idProfesional") idProfesional: Int,
        @Query("idSede")        idSede: Int,
        @Query("fecha")         fecha: String,
        @Query("duracion")      duracion: Int,
        @Query("idCitaExcluir") idCitaExcluir: Int? = null
    ): List<SlotDisponible>

    // ── Citas ─────────────────────────────────────
    @POST("Citas")
    suspend fun crearCita(@Body request: CrearCitaRequest): CrearCitaResponse

    @POST("Citas/grupo")
    suspend fun crearCitasGrupales(@Body request: CrearCitasGrupalesRequest): CrearCitaResponse

    @GET("Citas/activas")
    suspend fun getCitasActivas(
        @Query("nombreCliente")  nombreCliente:  String? = null,
        @Query("fechaDesde")     fechaDesde:     String? = null,
        @Query("fechaHasta")     fechaHasta:     String? = null,
        @Query("idProfesional")  idProfesional:  Int?    = null,
        @Query("idEstado")       idEstado:       Int?    = null
    ): List<Cita>


    @POST("Citas/{id}/asignar-grupal")
    suspend fun asignarCitaGrupal(
        @Path("id") idCita: Int,
        @Body request: AsignarCitaGrupalRequest
    ): AccionCitaResponse

    @GET("Citas/historial")
    suspend fun getCitasHistorial(
        @Query("nombreCliente")  nombreCliente:  String? = null,
        @Query("fechaDesde")     fechaDesde:     String? = null,
        @Query("fechaHasta")     fechaHasta:     String? = null,
        @Query("idProfesional")  idProfesional:  Int?    = null,
        @Query("idEstado")       idEstado:       Int?    = null
    ): List<Cita>

    @PUT("Citas/cancelar")
    suspend fun cancelarCita(@Body request: AccionCitaCancelarRequest): AccionCitaResponse

    @PUT("Citas/reagendar")
    suspend fun reagendarCita(@Body request: AccionCitaReagendarRequest): AccionCitaResponse

    @PUT("Citas/{id}/reagendar-directo")
    suspend fun reagendarCitaDirecto(
        @Path("id") idCita: Int,
        @Body request: ReagendarCitaDirectoRequest
    ): AccionCitaResponse

    @PUT("Citas/{id}/cambiar-estado")
    suspend fun cambiarEstadoCita(
        @Path("id") idCita: Int,
        @Body request: CambiarEstadoCitaRequest
    ): AccionCitaResponse

    @GET("Citas/estados")
    suspend fun getEstadosCita(
        @Query("grupo") grupo: String? = null
    ): List<EstadoCita>

    // ── Financiero ────────────────────────────────
    @GET("Financiero/resumen")
    suspend fun getResumenFinanciero(
        @Query("fechaDesde") fechaDesde: String,
        @Query("fechaHasta") fechaHasta: String
    ): ResumenFinanciero

    @GET("Financiero/ingresos-dia")
    suspend fun getIngresosPorDia(
        @Query("fechaDesde") fechaDesde: String,
        @Query("fechaHasta") fechaHasta: String
    ): List<IngresoDia>

    @GET("Financiero/ingresos-mes")
    suspend fun getIngresosPorMes(
        @Query("anio") anio: Int
    ): List<IngresoMes>

    @GET("Financiero/servicios-vendidos")
    suspend fun getServiciosVendidos(
        @Query("fechaDesde") fechaDesde: String,
        @Query("fechaHasta") fechaHasta: String,
        @Query("top")        top: Int = 5
    ): List<ServicioVendido>

    @GET("Financiero/profesionales-ranking")
    suspend fun getProfesionalesRanking(
        @Query("fechaDesde") fechaDesde: String,
        @Query("fechaHasta") fechaHasta: String,
        @Query("top")        top: Int = 5
    ): List<ProfesionalRanking>

    // ── Licencia ──────────────────────────────────
    @GET("Licencia/validar")
    suspend fun validarLicencia(): LicenciaResponse

    // Sin token — endpoint público
    @GET("Contacto")
    suspend fun getContactoSoporte(): ContactoSoporte

    // ── Tema ──────────────────────────────────────
    @GET("Tema")
    suspend fun getTemaEmpresa(): TemaEmpresa

    @POST("Tema")
    suspend fun actualizarTema(@Body request: TemaEmpresaRequest): Response<ResponseBody>

    // ── Notificaciones ────────────────────────────
    @POST("Notificaciones/registrar-token")
    suspend fun registrarFcmToken(@Body request: FcmTokenRequest)

    // ── Clientes ──────────────────────────────────────
    @GET("Clientes/buscar")
    suspend fun buscarClientes(
        @Query("busqueda") busqueda: String? = null,
        @Query("pagina") pagina: Int = 1,
        @Query("tamanoPagina") tamanoPagina: Int = 20
    ): List<Cliente>

    @POST("Clientes")
    suspend fun crearCliente(@Body request: CrearClienteRequest): Cliente

    @GET("Clientes/{id}")
    suspend fun obtenerCliente(@Path("id") id: Int): Cliente

    @PUT("Clientes/{id}")
    suspend fun actualizarCliente(
        @Path("id") id: Int,
        @Body request: ActualizarClienteRequest
    )

    @DELETE("Clientes/{id}")
    suspend fun desactivarCliente(@Path("id") id: Int)

    // ── Perfil ──────────────────────────────────────
    @GET("Perfil")
    suspend fun obtenerPerfil(): Response<Perfil>

    @POST("Perfil")
    suspend fun actualizarPerfil(@Body request: ActualizarPerfilRequest): Response<ResponseBody>

    @Multipart
    @POST("Perfil/foto")
    suspend fun subirFoto(
        @Part foto: MultipartBody.Part
    ): Response<FotoResponse>

    // Reagendamiento
    @GET("Reagendamiento/pendientes")
    suspend fun getPendientesReagendamiento(): List<CitaPendiente>

    @PUT("Reagendamiento/{id}/aprobar")
    suspend fun aprobarReagendamiento(
        @Path("id") id: Int,
        @Body request: AprobarReagendamientoRequest
    )

    @PUT("Reagendamiento/{id}/rechazar")
    suspend fun rechazarReagendamiento(
        @Path("id") id: Int,
        @Body request: RechazarReagendamientoRequest
    )
    // ── Admin Catálogos ───────────────────────────────
    @GET("categorias")
    suspend fun getCategorias(): List<CategoriaAdmin>

    @POST("categorias")
    suspend fun crearCategoria(@Body request: CategoriaRequest): IdResponse

    @PUT("categorias/{id}")
    suspend fun editarCategoria(
        @Path("id") id: Int,
        @Body request: CategoriaRequest
    )

    @PATCH("categorias/{id}/estado")
    suspend fun toggleEstadoCategoria(@Path("id") id: Int): EstadoResponse

    @GET("admin/servicios")
    suspend fun getServiciosAdmin(): List<ServicioAdmin>

    @POST("admin/servicios")
    suspend fun crearServicio(@Body request: ServicioRequest): IdResponse

    @PUT("admin/servicios/{id}")
    suspend fun editarServicio(
        @Path("id") id: Int,
        @Body request: ServicioRequest
    )

    @POST("admin/servicios/copiar-mensaje-whatsapp")
    suspend fun copiarMensajeWhatsApp(
        @Body request: CopiarMensajeRequest
    ): ResponseBody

    @PATCH("admin/servicios/{id}/estado")
    suspend fun toggleEstadoServicio(@Path("id") id: Int): EstadoResponse

    @GET("admin/servicios/{id}/precios-rangos")
    suspend fun getPreciosRangosServicio(@Path("id") idServicio: Int): List<ServicioPrecioRango>

    @POST("admin/servicios/precios-rangos")
    suspend fun guardarPrecioRango(@Body request: GuardarPrecioRangoRequest): ResponseBody

    @DELETE("admin/servicios/precios-rangos/{idRango}")
    suspend fun eliminarPrecioRango(@Path("idRango") idRango: Int): ResponseBody

    // ── Admin Profesionales ───────────────────────────────────
    @GET("admin/profesionales")
    suspend fun getProfesionalesAdmin(): List<ProfesionalAdmin>

    @POST("admin/profesionales")
    suspend fun crearProfesional(@Body request: ProfesionalRequest): IdResponse

    @PUT("admin/profesionales/{id}")
    suspend fun editarProfesional(
        @Path("id") id: Int,
        @Body request: ProfesionalRequest
    )

    @PATCH("admin/profesionales/{id}/estado")
    suspend fun toggleEstadoProfesional(@Path("id") id: Int): EstadoResponse

    @Multipart
    @POST("admin/profesionales/{id}/foto")
    suspend fun subirFotoProfesional(
        @Path("id") id: Int,
        @Part foto: MultipartBody.Part
    ): FotoResponse

    @GET("admin/profesionales/cargos")
    suspend fun getCargos(): List<CargoAdmin>

    @GET("admin/profesionales/sedes")
    suspend fun getSedesEmpresa(): List<SedeAdmin>

    @GET("admin/profesionales/{id}/sedes")
    suspend fun getSedesProfesional(@Path("id") id: Int): List<Int>

    @PUT("admin/profesionales/{id}/sedes")
    suspend fun guardarSedesProfesional(
        @Path("id") id: Int,
        @Body request: GuardarSedesRequest
    )

    @GET("admin/profesionales/{id}/servicios")
    suspend fun getServiciosProfesional(@Path("id") id: Int): List<ServicioProfesionalResponse>

    @PUT("admin/profesionales/{id}/servicios")
    suspend fun guardarServiciosProfesional(
        @Path("id") id: Int,
        @Body request: GuardarServiciosRequest
    )

    // ── Admin Horarios ────────────────────────────────────────
    @GET("admin/horarios/{idProfesional}")
    suspend fun getHorario(@Path("idProfesional") idProfesional: Int): List<HorarioItem>

    @PUT("admin/horarios/{idProfesional}")
    suspend fun guardarHorario(
        @Path("idProfesional") idProfesional: Int,
        @Body request: GuardarHorarioRequest
    )

    @POST("admin/horarios/{idProfesional}/copiar")
    suspend fun copiarHorario(
        @Path("idProfesional") idProfesional: Int,
        @Body request: CopiarHorarioRequest
    )

    @GET("admin/horarios/{idProfesional}/bloqueos")
    suspend fun getBloqueos(@Path("idProfesional") idProfesional: Int): List<BloqueoResponse>

    @POST("admin/horarios/{idProfesional}/bloqueos")
    suspend fun crearBloqueo(
        @Path("idProfesional") idProfesional: Int,
        @Body request: BloqueoRequest
    )

    @DELETE("admin/horarios/{idProfesional}/bloqueos/{id}")
    suspend fun eliminarBloqueo(
        @Path("idProfesional") idProfesional: Int,
        @Path("id") id: Int
    )

    @GET("Citas/metodos-pago")
    suspend fun getMetodosPago(): List<MetodoPago>

    @PUT("Citas/finalizar")
    suspend fun finalizarCita(@Body request: FinalizarCitaRequest): FinalizarCitaResponse

    @GET("Citas/{idCita}/whatsapp")
    suspend fun getWhatsAppCita(
        @Path("idCita") idCita: Int
    ): Response<WhatsAppCitaResponse>


    // Gastos
    @POST("financiero/gastos")
    suspend fun registrarGasto(@Body request: GastoRequest): Response<GastoResultado>

    @PUT("financiero/gastos/{id}")
    suspend fun actualizarGasto(@Path("id") id: Int, @Body request: GastoRequest): Response<GastoResultado>

    @GET("financiero/gastos")
    suspend fun listarGastos(
        @Query("idSede") idSede: Int?,
        @Query("fechaDesde") fechaDesde: String?,
        @Query("fechaHasta") fechaHasta: String?
    ): Response<List<GastoResponse>>

    @DELETE("financiero/gastos/{id}")
    suspend fun eliminarGasto(@Path("id") id: Int): Response<GastoResultado>

    @GET("admin/profesionales/sedes")
    suspend fun getSedes(): Response<List<Sede>>

    @GET("financiero/cierre-caja")
    suspend fun getCierreCaja(
        @Query("idSede") idSede: Int,
        @Query("fecha")  fecha : String? = null
    ): CierreCajaResponse

    @GET("financiero/ingresos-vs-gastos")
    suspend fun getIngresosVsGastos(
        @Query("idSede")      idSede      : Int,
        @Query("fechaInicio") fechaInicio : String,
        @Query("fechaFin")    fechaFin    : String
    ): IngresosVsGastosResponse

    @GET("Financiero/ingresos-vs-gastos/exportar-excel")
    @Streaming
    suspend fun exportarIngresosVsGastosExcel(
        @Query("idSede")      idSede      : Int,
        @Query("fechaInicio") fechaInicio : String,
        @Query("fechaFin")    fechaFin    : String
    ): Response<ResponseBody>

    // Admin metodo pago
    @GET("MetodoPago")
    suspend fun listarMetodosPago(): Response<List<MetodoPagoAdmin>>

    @GET("MetodoPago/{id}")
    suspend fun obtenerMetodoPago(@Path("id") id: Int): Response<MetodoPagoAdmin>

    @POST("MetodoPago")
    suspend fun crearMetodoPago(@Body request: CrearMetodoPagoRequest): Response<IdResponse>

    @PUT("MetodoPago/{id}")
    suspend fun actualizarMetodoPago(
        @Path("id") id: Int,
        @Body request: ActualizarMetodoPagoRequest
    ): Response<Unit>

    // Detalles
    @GET("MetodoPago/{id}/detalles")
    suspend fun listarDetalles(@Path("id") idMetodoPago: Int): Response<List<MetodoPagoDetalleAdmin>>

    @POST("MetodoPago/{id}/detalles")
    suspend fun crearDetalle(
        @Path("id") idMetodoPago: Int,
        @Body request: CrearDetalleRequest
    ): Response<IdResponse>

    @PUT("MetodoPago/detalles/{idDetalle}")
    suspend fun actualizarDetalle(
        @Path("idDetalle") idDetalle: Int,
        @Body request: ActualizarDetalleRequest
    ): Response<Unit>


    @POST("Administracion/usuario")
    suspend fun crearUsuario(@Body req: CrearUsuarioRequest): Response<Unit>

    @POST("Administracion/perfil")
    suspend fun crearPerfil(@Body req: CrearPerfilRequest): Response<Unit>

    @GET("Administracion/submodulos")
    suspend fun obtenerSubModulos(): Response<List<SubModuloAdmin>>

    @GET("Administracion/cargos")
    suspend fun obtenerCargos(): Response<List<Cargo>>

    @POST("Administracion/cargo")
    suspend fun crearCargo(@Body req: CrearCargoRequest): Response<Unit>

    @PATCH("Administracion/cargo/{id}/estado")
    suspend fun cambiarEstadoCargo(
        @Path("id") id: Int,
        @Query("estado") estado: Boolean
    ): Response<Unit>

    @GET("Administracion/perfiles")
    suspend fun obtenerPerfiles(): Response<List<ConsultaPerfil>>

    @GET("Administracion/usuarios")
    suspend fun obtenerUsuarios(): Response<List<Usuario>>

    @PATCH("Administracion/usuario/perfil")
    suspend fun cambiarPerfilUsuario(@Body req: CambiarPerfilRequest): Response<Unit>

    @GET("Administracion/submodulos/perfil/{idPerfil}")
    suspend fun getSubModulosPorPerfil(
        @Path("idPerfil") idPerfil: Int
    ): Response<List<SubModuloAsignadoDto>>

    // Asignar
    @POST("Administracion/submodulos/asignar")
    suspend fun asignarSubModulo(
        @Body req: AsignarSubModuloRequest
    ): Response<Unit>

    // Quitar
    @POST("Administracion/submodulos/quitar")
    suspend fun quitarSubModulo(
        @Body req: AsignarSubModuloRequest
    ): Response<Unit>

    //IA
    @POST("IA/extraer-datos-voz")
    suspend fun extraerDatosDosVoz(
        @Body request: ExtraerDatosVozRequest
    ): ExtraccionVoz

    //Ingreso

    @GET("Financiero/ingresos")
    suspend fun listarIngresos(
        @Query("IdSede") idSede: Int?,
        @Query("FechaDesde") fechaDesde: String?,
        @Query("FechaHasta") fechaHasta: String?,
        @Query("IncluirCitas") incluirCitas: Boolean? = null
    ): List<IngresoResponse>

    @POST("Financiero/ingresos")
    suspend fun registrarIngreso(@Body request: IngresoRequest): IngresoResultado

    @PUT("Financiero/ingresos/{id}")
    suspend fun actualizarIngreso(@Path("id") id: Int, @Body request: IngresoRequest): IngresoResultado

    @DELETE("Financiero/ingresos/{id}")
    suspend fun eliminarIngreso(@Path("id") id: Int): IngresoResultado

    // ── Liquidación de Nómina ───────────────────────
    @GET("LiquidacionNomina/{id}")
    suspend fun obtenerLiquidacionNominaPorId(
        @Path("id") id: Int
    ): Response<LiquidacionNominaResponse>

    @GET("LiquidacionNomina/{id}/desprendible")
    @Streaming
    suspend fun descargarDesprendiblePdf(
        @Path("id") id: Int
    ): Response<ResponseBody>

    @POST("LiquidacionNomina/preliquidar")
    suspend fun preliquidarNomina(
        @Body request: PreliquidarContratoRequest
    ): Response<PreliquidacionResponse>

    @POST("LiquidacionNomina/crear-desde-preliquidacion")
    suspend fun crearLiquidacionDesdePreliquidacion(
        @Body request: CrearLiquidacionDesdePreliquidacionRequest
    ): Response<RespuestaSimpleNomina>

    @POST("LiquidacionNomina/{id}/anular")
    suspend fun anularLiquidacionNomina(
        @Path("id") id: Int,
        @Body request: AnularLiquidacionRequest
    ): Response<RespuestaSimpleNomina>

    @GET("LiquidacionNomina/periodos")
    suspend fun listarPeriodosNomina(
        @Query("soloAbiertos") soloAbiertos: Boolean = true
    ): Response<List<PeriodoNominaItem>>

    @GET("LiquidacionNomina/contratos-elegibles")
    suspend fun listarContratosElegiblesNomina(
        @Query("idPeriodoNomina") idPeriodoNomina: Int,
        @Query("idSede") idSede: Int? = null,
        @Query("busqueda") busqueda: String? = null
    ): Response<List<ContratoElegibleNomina>>

    @GET("LiquidacionNomina/preliquidaciones/vigentes")
    suspend fun listarPreliquidacionesVigentesNomina(
        @Query("idPeriodoNomina") idPeriodoNomina: Int
    ): Response<List<PreliquidacionVigenteItem>>

    @GET("LiquidacionNomina/preliquidaciones/{id}")
    suspend fun obtenerPreliquidacionPorId(
        @Path("id") id: Int
    ): Response<PreliquidacionResponse>

    @GET("LiquidacionNomina")
    suspend fun listarLiquidacionesNomina(
        @Query("idPeriodoNomina") idPeriodoNomina: Int? = null,
        @Query("idContratoLaboral") idContratoLaboral: Int? = null,
        @Query("estado") estado: Int? = null,
        @Query("pagina") pagina: Int = 1,
        @Query("tamanoPagina") tamanoPagina: Int = 20
    ): Response<PaginaLiquidaciones>

    // ── Novedades y Conceptos de Nómina ──────────────
    @GET("NovedadNomina")
    suspend fun listarNovedadesNomina(
        @Query("idContratoLaboral") idContratoLaboral: Int
    ): Response<List<NovedadNominaResponse>>

    @POST("NovedadNomina")
    suspend fun crearNovedadNomina(
        @Body request: CrearNovedadNominaRequest
    ): Response<RespuestaSimpleNomina>

    @PUT("NovedadNomina/{id}")
    suspend fun actualizarNovedadNomina(
        @Path("id") id: Int,
        @Body request: ActualizarNovedadNominaRequest
    ): Response<RespuestaSimpleNomina>

    @PATCH("NovedadNomina/{id}/estado")
    suspend fun cambiarEstadoNovedadNomina(
        @Path("id") id: Int,
        @Body nuevoEstado: Boolean
    ): Response<RespuestaSimpleNomina>

    @GET("Concepto")
    suspend fun listarConceptosNomina(): Response<List<ConceptoResponse>>

    @POST("PeriodoNomina")
    suspend fun crearPeriodoNomina(
        @Body request: CrearPeriodoNominaRequest
    ): Response<RespuestaSimpleNomina>

    // ── Catálogos Nómina ─────────────────────────────
    @GET("catalogos/bancos")
    suspend fun getBancos(): Response<List<BancoItem>>

    @GET("catalogos/tipos-documento")
    suspend fun getTiposDocumento(): Response<List<TipoDocumentoItem>>

    @GET("catalogos/tipos-cuenta")
    suspend fun getTiposCuenta(): Response<List<TipoCuentaItem>>

}