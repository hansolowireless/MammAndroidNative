package com.mamm.mammapps.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mamm.mammapps.data.logger.Logger
import com.mamm.mammapps.domain.usecases.login.AutoLoginUseCase
import com.mamm.mammapps.domain.usecases.login.GetAccountUrlUseCase
import com.mamm.mammapps.domain.usecases.login.GetSavedUsernameUseCase
import com.mamm.mammapps.domain.usecases.login.GenerateLoginCodeUseCase
import com.mamm.mammapps.domain.usecases.login.LoginUseCase
import com.mamm.mammapps.domain.usecases.login.PollLoginCodeStatusUseCase
import com.mamm.mammapps.domain.model.loginwithcode.LoginCodeGenerate
import com.mamm.mammapps.domain.usecases.logout.LogoutUseCase
import com.mamm.mammapps.ui.model.uistate.UIState
import com.mamm.mammapps.util.secondsToMiilliseconds
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val autologinUseCase: AutoLoginUseCase,
    private val generateLoginCodeUseCase: GenerateLoginCodeUseCase,
    private val pollLoginCodeStatusUseCase: PollLoginCodeStatusUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val logger: Logger,
    private val getSavedUsernameUseCase: GetSavedUsernameUseCase,
    getAccountUrlUseCase: GetAccountUrlUseCase
) : ViewModel() {

    companion object {
        const val TAG = "LoginViewModel"
        // Renovaciones automáticas del código de TV antes de pedir al usuario que lo solicite:
        // evita generar códigos sin fin con el deco olvidado en la pantalla de login
        private const val MAX_TV_CODE_RENEWALS = 3
    }

    private val _loginState = MutableStateFlow<UIState<Unit>>(UIState.Loading)
    val loginState: StateFlow<UIState<Unit>> = _loginState.asStateFlow()

    private val _tvCode = MutableStateFlow<LoginCodeGenerate?>(null)
    val tvCode: StateFlow<LoginCodeGenerate?> = _tvCode.asStateFlow()

    // true si hay que mostrar "Pedir nuevo código": agotadas las renovaciones o error al generarlo
    private val _tvCodeExpired = MutableStateFlow(false)
    val tvCodeExpired: StateFlow<Boolean> = _tvCodeExpired.asStateFlow()

    private var tvCodeJob: Job? = null

    // Web donde el cliente recupera la contraseña ("¿Olvidaste tu contraseña?")
    val accountUrl: String = getAccountUrlUseCase()

    // Usuario con el que rellenar el formulario cuando no se ha podido entrar solo
    private val _savedUsername = MutableStateFlow<String?>(null)
    val savedUsername: StateFlow<String?> = _savedUsername.asStateFlow()

    // "Cambiar usuario": formulario vacío, se va a entrar con otro usuario (no se rellena el guardado)
    fun setIdleState() {
        _loginState.update { UIState.Idle }
    }

    /**
     * Genera un código de TV y espera a que se autentique desde la app móvil. Al caducar se
     * renueva solo hasta [MAX_TV_CODE_RENEWALS] veces; después, o si falla al generarlo, se
     * marca [tvCodeExpired] para que el usuario pida uno nuevo (que vuelve a llamar aquí).
     */
    fun startTvCodeLogin() {
        tvCodeJob?.cancel()
        tvCodeJob = viewModelScope.launch {
            _tvCodeExpired.value = false
            repeat(MAX_TV_CODE_RENEWALS + 1) {
                val data = generateLoginCodeUseCase().getOrElse { error ->
                    logger.error(TAG, "Error generating TV code: $error")
                    _tvCodeExpired.value = true
                    return@launch
                }
                _tvCode.value = data
                val loggedIn = withTimeoutOrNull(data.expiresIn.secondsToMiilliseconds()) {
                    pollTvCodeUntilDone(data)
                } ?: false
                if (loggedIn) return@launch
                logger.debug(TAG, "TV code expired")
            }
            _tvCodeExpired.value = true
        }
    }

    /** Devuelve true si se ha autenticado con el código y false si el servidor lo da por caducado. */
    private suspend fun pollTvCodeUntilDone(data: LoginCodeGenerate): Boolean {
        while (true) {
            delay(data.pollingInterval.secondsToMiilliseconds())
            val status = pollLoginCodeStatusUseCase(data.code)
                .onFailure { error -> logger.error(TAG, "Error polling TV code status: $error") }
                .getOrNull() ?: continue
            if (status.data != null) {
                logger.debug(TAG, "TV code login successful")
                _loginState.update { UIState.Success(Unit) }
                return true
            }
            if (status.result == "EXPIRED") {
                logger.debug(TAG, "TV code expired from server")
                return false
            }
        }
    }

    fun cancelTvCodePolling() {
        logger.debug(TAG, "Cancelling TV code polling")
        tvCodeJob?.cancel()
    }

    fun trytoAutoLogin() {
        logger.debug(TAG, "trytoAutoLogin")
        viewModelScope.launch {
            _loginState.update { UIState.Loading }
            val result = autologinUseCase()

            result.fold(
                onSuccess = { data ->
                    logger.debug(TAG, "Autologin successful")
                    _loginState.update { UIState.Success(data) }
                },
                onFailure = {
                    // Antes de mostrar el formulario, para que salga ya con el usuario escrito
                    _savedUsername.update { getSavedUsernameUseCase() }
                    _loginState.update { UIState.Idle }
                }
            )
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            _loginState.update { UIState.Loading }
            val result = loginUseCase(username, password)

            result.fold(
                onSuccess = { data ->
                    logger.debug(TAG, "Login successful")

                    _loginState.update { UIState.Success(data) }
                },
                onFailure = { error ->
                    logger.error(TAG, "Login failed $error")
                    _loginState.update { UIState.Error(throwable = error) }
                }
            )
        }
    }
}