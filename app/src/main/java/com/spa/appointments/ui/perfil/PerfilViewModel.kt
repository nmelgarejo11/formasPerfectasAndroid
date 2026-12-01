package com.spa.appointments.ui.perfil

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spa.appointments.core.security.TokenStorage
import com.spa.appointments.core.theme.TemaStore
import com.spa.appointments.core.theme.ThemeMode
import com.spa.appointments.core.utils.ApiErrorMapper
import com.spa.appointments.domain.model.ActualizarPerfilRequest
import com.spa.appointments.domain.model.Perfil
import com.spa.appointments.domain.repository.PerfilRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class PerfilUiState {
    object Loading : PerfilUiState()
    data class Success(val perfil: Perfil) : PerfilUiState()
    data class Error(val mensaje: String) : PerfilUiState()
}

sealed class PerfilActionState {
    object Idle : PerfilActionState()
    object Loading : PerfilActionState()
    object Success : PerfilActionState()
    data class Error(val mensaje: String) : PerfilActionState()
}

@HiltViewModel
class PerfilViewModel @Inject constructor(
    private val repository: PerfilRepository,
    private val tokenStorage: TokenStorage
) : ViewModel() {

    val modoTema: StateFlow<ThemeMode> = TemaStore.modoTema

    fun cambiarModoTema(modo: ThemeMode) {
        tokenStorage.saveThemeMode(modo.name)
        TemaStore.setModoTema(modo)
    }

    private val _uiState = MutableStateFlow<PerfilUiState>(PerfilUiState.Loading)
    val uiState: StateFlow<PerfilUiState> = _uiState

    private val _actionState = MutableStateFlow<PerfilActionState>(PerfilActionState.Idle)
    val actionState: StateFlow<PerfilActionState> = _actionState

    init { cargarPerfil() }

    fun cargarPerfil(mostrarLoadingUI: Boolean = true) {
        viewModelScope.launch {
            if (mostrarLoadingUI) {
                _uiState.value = PerfilUiState.Loading
            }
            repository.obtenerPerfil()
                .onSuccess { _uiState.value = PerfilUiState.Success(it) }
                .onFailure { _uiState.value = PerfilUiState.Error(ApiErrorMapper.parsearMensajeError(it)) }
        }
    }

    fun actualizarPerfil(request: ActualizarPerfilRequest) {
        viewModelScope.launch {
            _actionState.value = PerfilActionState.Loading

            // Sanitizar colorProfesional a formato 7 caracteres (#RRGGBB) para SQL Server VARCHAR(7)
            val colorLimpio = request.colorProfesional?.let { hex ->
                val clean = hex.trim().trimStart('#')
                if (clean.length >= 6) "#" + clean.takeLast(6) else "#" + clean.padStart(6, '0')
            }
            val requestLimpio = request.copy(colorProfesional = colorLimpio)

            repository.actualizarPerfil(requestLimpio)
                .onSuccess {
                    _actionState.value = PerfilActionState.Success
                    cargarPerfil(mostrarLoadingUI = false)
                }
                .onFailure { e ->
                    val msgParsed = ApiErrorMapper.parsearMensajeError(e)
                    val msgFinal = if (msgParsed.isNotBlank() && !msgParsed.startsWith("Ocurrió un error")) {
                        msgParsed
                    } else {
                        e.message ?: e.javaClass.simpleName
                    }
                    _actionState.value = PerfilActionState.Error(msgFinal)
                }
        }
    }

    fun subirFoto(uri: Uri, context: Context) {
        viewModelScope.launch {
            _actionState.value = PerfilActionState.Loading
            repository.subirFoto(uri, context)
                .onSuccess {
                    _actionState.value = PerfilActionState.Success
                    cargarPerfil(mostrarLoadingUI = false)
                }
                .onFailure {
                    _actionState.value = PerfilActionState.Error(ApiErrorMapper.parsearMensajeError(it))
                }
        }
    }

    fun resetActionState() {
        _actionState.value = PerfilActionState.Idle
    }
}