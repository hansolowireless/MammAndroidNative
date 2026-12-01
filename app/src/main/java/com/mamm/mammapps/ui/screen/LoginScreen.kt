package com.mamm.mammapps.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mamm.mammapps.R
import com.mamm.mammapps.domain.model.exception.LoginException
import com.mamm.mammapps.ui.component.LocalIsTV
import com.mamm.mammapps.ui.component.common.LoadingSpinner
import com.mamm.mammapps.ui.component.login.LoginMobile
import com.mamm.mammapps.ui.component.login.LoginTV
import com.mamm.mammapps.ui.mapper.toResId
import com.mamm.mammapps.ui.model.uistate.UIState
import com.mamm.mammapps.ui.viewmodel.LoginViewModel

@Composable
fun LoginScreen(
    onNavigateToHome: () -> Unit,
    enableAutologin: Boolean = true,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val loginState by viewModel.loginState.collectAsStateWithLifecycle()
    val loginCode by viewModel.tvCode.collectAsStateWithLifecycle()
    val tvCodeExpired by viewModel.tvCodeExpired.collectAsStateWithLifecycle()
    val savedUsername by viewModel.savedUsername.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        if (enableAutologin) {
            viewModel.trytoAutoLogin()
        } else {
            viewModel.setIdleState()
        }
    }

    LaunchedEffect(loginState) {
        if (loginState is UIState.Success<*>) {
            onNavigateToHome()
        }
    }

    // Se muestra el formulario cuando el autologin no ha entrado; desde entonces se mantiene
    // aunque se esté validando, para no perder lo escrito ni el código de TV
    var formShown by remember { mutableStateOf(false) }
    if (!formShown && (loginState is UIState.Idle || loginState is UIState.Error)) formShown = true
    val isLoading = loginState is UIState.Loading || loginState is UIState.Success<*>

    // Errores de red/SSL no son LoginException: mensaje de login fallido,
    // no el genérico de "no hay contenido"
    val errorMessage = (loginState as? UIState.Error)?.throwable?.let {
        stringResource((it as? LoginException)?.toResId() ?: R.string.error_login_failed)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Mientras valida, el mando no actúa sobre el formulario (salvo Atrás)
            .onPreviewKeyEvent { isLoading && it.key != Key.Back }
    ) {
        if (!formShown) {
            LoadingSpinner(modifier = Modifier.align(Alignment.Center))
        } else {
            if (LocalIsTV.current) {
                LoginTV(
                    tvCodeData = loginCode,
                    tvCodeExpired = tvCodeExpired,
                    errorMessage = errorMessage,
                    accountUrl = viewModel.accountUrl,
                    initialEmail = savedUsername.orEmpty(),
                    onLogin = { email, password -> viewModel.login(email, password) },
                    onRequestTvCode = {
                        viewModel.startTvCodeLogin()
                    },
                    onCancelCodePoll = {
                        viewModel.cancelTvCodePolling()
                    }
                )
            } else {
                LoginMobile(
                    errorMessage = errorMessage,
                    accountUrl = viewModel.accountUrl,
                    initialEmail = savedUsername.orEmpty(),
                    onLogin = { email, password -> viewModel.login(email, password) }
                )
            }
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f))
                ) {
                    LoadingSpinner(modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }
}
