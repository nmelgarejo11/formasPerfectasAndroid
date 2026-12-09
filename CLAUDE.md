# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

> Las reglas generales del proyecto (principios, MVVM, Hilt, seguridad, deuda técnica) viven en `AGENTS.md` y tienen prioridad. Este archivo solo agrega comandos y la arquitectura que no se deduce de un único archivo.

## Comandos (Windows / PowerShell, desde la raíz)

> **Nota:** `gradlew` / `gradlew.bat` no están en el repo (sí `gradle/wrapper/*.jar|.properties`). Regenerarlos con `gradle wrapper` o usar Android Studio / la tarea Gradle del IDE (`app:assembleDebug`, `app:compileDebugKotlin`).

```powershell
.\gradlew assembleDebug                      # build debug
.\gradlew assembleRelease                    # build release (BASE_URL de producción)
.\gradlew testDebugUnitTest                  # todos los unit tests (JVM)
.\gradlew testDebugUnitTest --tests "com.spa.appointments.ui.nomina.NominaViewModelTest"          # una clase
.\gradlew testDebugUnitTest --tests "com.spa.appointments.ui.nomina.NominaViewModelTest.nombreTest" # un método
.\gradlew connectedDebugAndroidTest          # instrumentados (requiere dispositivo/emulador)
.\gradlew lintDebug
```

- Stack: AGP 9.5.3 / Gradle 9.6.0, Kotlin 2.2.10 + kapt (Hilt 2.61, Room 2.8.5), Compose BOM 2024.06 (plugin `org.jetbrains.kotlin.plugin.compose`), JDK 17, compile/target SDK 34, minSdk 24 con core library desugaring (`java.time`).
- Unit tests: JUnit4 + `kotlinx-coroutines-test` únicamente (sin MockK/Mockito); los tests usan fakes escritos a mano.
- `BASE_URL` (BuildConfig): debug lee `api.base.url` de `local.properties` (default `http://10.0.2.2:5005/api/`, se le añade `/` final); release está fijo en `app/build.gradle.kts`.
- Requiere `app/google-services.json` (Firebase Messaging).

## Arquitectura (visión transversal)

**Red y auth** (`di/AppModule.kt`)
- Dos `OkHttpClient`: `@Named("noAuth")` (login/refresh y API pública) y el autenticado con `AuthInterceptor` (añade `X-Platform: 3` + Bearer) y `TokenAuthenticator` (refresh en 401 usando `AuthApiService` sobre el cliente noAuth para evitar recursión).
- Tres servicios Retrofit: `AuthApiService`, `ApiService` (protegido) y `@Named("publicApi") ApiService` (mismo contrato, sin token).
- Moshi se construye con `KotlinJsonAdapterFactory` (reflection), aunque los modelos llevan `@JsonClass(generateAdapter = true)`.

**DI dispersa en tres módulos** — revisar todos antes de registrar un repositorio:
- `di/AppModule.kt`: `@Provides` para Gasto, Financiero, Tema, MetodoPago y (anidado) `AdministracionModule`.
- `core/di/RepositoryModule.kt`: `@Binds` Interface→Impl (Perfil, Auth, Ingreso, Nomina, Catalogos).
- `core/di/AdminModule.kt`: `@Provides` para CatalogosAdmin, ProfesionalesAdmin y Horarios.
- Otros repositorios son clases concretas con `@Inject constructor` (sin interfaz). Las interfaces suelen estar en `domain/repository`, impls en `data/repository` (hay excepciones, p.ej. `AdministracionRepositoryImpl` en `domain/repository`).

**Errores**
- `core/utils/runCatchingSuspend` — `Result` que relanza `CancellationException`; usar en repositorios en vez de `runCatching`.
- `core/utils/ApiErrorMapper` (`parsearMensajeError`, `esForbidden`) para mapear errores HTTP a mensajes/estado en ViewModels.
- `data/remote/NominaErrorMapper` parsea el cuerpo de error del backend a excepciones tipadas (`NominaApiException`); usado por Nómina y Catálogos.

**Tema multiempresa**
- `core/theme/TemaStore` (object en memoria, `StateFlow`) guarda `TemaEmpresa` y `ThemeMode`. `MainActivity` restaura el modo desde `TokenStorage` y envuelve todo en `AppDynamicTheme` (`ui/theme/AppTheme.kt`), que construye el color scheme desde `TemaStore`. `TemaStore.limpiar()` en logout.
- Pantallas nunca deben usar colores fijos: leer de `MaterialTheme`/tema dinámico (ver skill `ui-designer`).

**Navegación y menú dinámico** (`navigation/AppNav.kt`)
- El menú del Home viene del backend (`Menu.kt`: módulos → submódulos con `ruta` e `icono`). La `ruta` del backend debe coincidir con una constante de `Constants.Routes` **y** estar en el set `rutasConocidas` de `AppNav`; si no, el click se ignora silenciosamente. `"logout"` es una ruta especial. Íconos string → `ImageVector` vía `core/utils/IconMapper`.
- Notificaciones FCM (`core/notifications/FcmService`) abren `MainActivity` con extra `destino`; se guarda en `pendingDestination` y el Home navega a ella.
- Flujo de reserva (Servicios → Seleccionar cliente / Responsable grupal → Profesionales → Disponibilidad) comparte `ReservaSharedViewModel` con scope al back-stack entry de `Routes.SERVICIOS` (`nav.getBackStackEntry(Routes.SERVICIOS)`). Modos: múltiple, grupal, individual.
- Arranque: Splash → (Login | Home | DemoExpirado por licencia) → SplashEmpresa (carga tema) → Home.

**Agregar una pantalla de menú** implica: ruta en `Constants.Routes`, `composable` en `AppNav`, añadirla a `rutasConocidas`, ícono en `IconMapper` si es nuevo, y que el backend devuelva esa `ruta`.

## Backend y base de datos (repos hermanos)

- **API**: `D:\Personal\Git-Proyectos\gestionServiciosAPI` (registrada en `additionalDirectories`). ASP.NET Core 8, ADO.NET puro (`Microsoft.Data.SqlClient`, sin EF/Dapper): `Controllers/*Controller.cs` → `Data/*Data.cs` → stored procedures `[ESQUEMA].[pa_*]` con `CommandType.StoredProcedure`. Algunos SP devuelven JSON por `ExecuteScalar` (p.ej. menú). Permisos por submódulo con `[AutorizarSubModulo]` + `SEG.pa_ValidarPermisoSubModulo` (la `ruta` es la misma que usa Android).
  - Build: `dotnet build FormasPerfectasAPI.sln` · Tests: `dotnet test` (xUnit, `FormasPerfectasAPI.Tests`).
  - Secretos en User Secrets / variables de entorno (`docs/configuracion-secretos.md`); no leer `appsettings*.json` (bloqueado).
- **BD**: SQL Server 2022 local, instancia `NMELGAREJO`, base `GESTION_SERVICIOS`, auth Windows. Esquemas: `SEG`, `GEN`, `CLI`, `PER`, `CAT`, `AGE`, `FIN`, `NFT`, `NOM`.
  - Consulta: `sqlcmd -S NMELGAREJO -d GESTION_SERVICIOS -E -W -Q "..."`. Usar `sqlcmd` solo para lectura (`SELECT`, `sys.objects`, `sp_helptext`).
  - Cambios de esquema/SP: escribir script en `gestionServiciosAPI/db-scripts/pendientes/NN_ESQ_descripcion.sql` (numeración correlativa) y **pedir confirmación antes de ejecutarlo**; tras aplicarlo se mueve a `aplicados/`. La carpeta `pendientes/` puede contener scripts ya aplicados: verificar contra `sys.objects.modify_date` antes de asumir.
- **Web (Angular)**: `D:\Personal\Git-Proyectos\formasPerfectas` (no registrada; consume la misma API).
- Un cambio de contrato toca: SP → `Models/*.cs` + `Data/*Data.cs` + Controller (API) → `domain/model` + `ApiService` + Repository (Android). Ver skill `api-contract-maintenance`.

## Grafo de código (graphify)

`graphify-out/graph.json` = grafo **unido** Android + API (AST, `--code-only`, sin LLM). Consultar antes de grep masivo: `graphify query "<pregunta>"`. Los dos repos quedan como islas: el AST no enlaza endpoints Retrofit con Controllers; ese cruce se hace por nombre de ruta.

Refrescar (NO usar `graphify update .` aquí: reemplazaría el grafo unido por uno solo-Android):
```powershell
cd D:\Personal\Git-Proyectos\gestionServiciosAPI; graphify extract . --code-only
cd D:\Personal\Git-Proyectos\formasPerfectasAndroid; graphify extract . --code-only
Copy-Item graphify-out\graph.json graphify-out\android-graph.json -Force
graphify merge-graphs graphify-out\android-graph.json ..\gestionServiciosAPI\graphify-out\graph.json --out graphify-out\graph.json
graphify cluster-only .
```
Exclusiones en `.graphifyignore` de cada repo (secretos y artefactos de build).

## Skills del proyecto

Fuente en `.agents/skills/` (la usa Android Studio); `.claude/skills` es una junction a esa carpeta para que Claude Code las descubra (ignorada en git; recrear con `cmd /c mklink /J .claude\skills .agents\skills`). Skills: `ui-designer` (rediseño visual respetando tema multiempresa), `debug-and-recovery`, `api-contract-maintenance`. Leer el `SKILL.md` correspondiente antes de tareas de ese tipo.
