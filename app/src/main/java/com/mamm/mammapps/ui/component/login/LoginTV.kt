package com.mamm.mammapps.ui.component.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mamm.mammapps.R
import com.mamm.mammapps.domain.model.loginwithcode.LoginCodeGenerate
import com.mamm.mammapps.ui.component.common.PrimaryButton
import com.mamm.mammapps.ui.theme.TextPrimary
import kotlinx.coroutines.delay

/**
 * Login de TV: logo arriba y debajo las dos alternativas separadas por una "o", usuario/contraseña
 * (más ancha) y código de TV. El código se pide al mostrarse la pantalla (el ViewModel lo renueva
 * al caducar) y se deja de consultar al salir.
 */
@Composable
fun LoginTV(
    modifier: Modifier = Modifier,
    tvCodeData: LoginCodeGenerate? = null,
    tvCodeExpired: Boolean = false,
    errorMessage: String? = null,
    accountUrl: String,
    initialEmail: String = "",
    onLogin: (String, String) -> Unit,
    onRequestTvCode: () -> Unit,
    onCancelCodePoll: () -> Unit
) {
    DisposableEffect(Unit) {
        onRequestTvCode()
        onDispose { onCancelCodePoll() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            // Anclado arriba y no centrado: centrado se veía bajo y saltaba al aparecer el error
            .padding(start = ScreenEdgeMargin, end = ScreenEdgeMargin, top = 48.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_branding),
            contentDescription = null,
            modifier = Modifier
                .height(72.dp)
                .padding(bottom = 8.dp),
            contentScale = ContentScale.Fit
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(top = 32.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1.2f)) {
                LoginOptionTitle(stringResource(id = R.string.login_with_account))
                LoginForm(
                    onLogin = onLogin,
                    showInitialText = false,
                    errorMessage = errorMessage,
                    initialEmail = initialEmail
                )
                ForgotPasswordLink(url = accountUrl, modifier = Modifier.padding(top = 16.dp))
            }

            OrDivider(modifier = Modifier.padding(horizontal = ColumnSpacing))

            TvCodeLogin(
                modifier = Modifier.weight(1f),
                tvCodeData = tvCodeData,
                tvCodeExpired = tvCodeExpired,
                onRequestTvCode = onRequestTvCode
            )
        }
    }
}

private val ColumnSpacing = 40.dp
private val ScreenEdgeMargin = 64.dp

@Composable
private fun LoginOptionTitle(text: String, textAlign: TextAlign? = null) {
    Text(
        text = text,
        textAlign = textAlign,
        style = MaterialTheme.typography.headlineMedium,
        color = TextPrimary,
        modifier = Modifier.padding(bottom = 24.dp)
    )
}

/** Línea vertical cortada por una "o" en un círculo: deja claro que son alternativas. */
@Composable
private fun OrDivider(modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier = modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        VerticalDivider(modifier = Modifier.weight(1f).width(1.dp), color = lineColor)
        Box(
            modifier = Modifier
                .size(44.dp)
                .border(1.dp, lineColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(id = R.string.login_or),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1
            )
        }
        VerticalDivider(modifier = Modifier.weight(1f).width(1.dp), color = lineColor)
    }
}

@Composable
private fun TvCodeLogin(
    modifier: Modifier = Modifier,
    tvCodeData: LoginCodeGenerate?,
    tvCodeExpired: Boolean,
    onRequestTvCode: () -> Unit
) {
    var timeLeft by remember(tvCodeData) { mutableIntStateOf(tvCodeData?.expiresIn ?: 0) }

    LaunchedEffect(tvCodeData) {
        while (timeLeft > 0) {
            delay(1000L)
            timeLeft--
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        LoginOptionTitle(stringResource(id = R.string.login_with_mobile), TextAlign.Center)
        Text(
            text = stringResource(id = R.string.tv_code_instructions),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 32.dp)
        )
        // displayMedium: con displayLarge el código no cabe en una línea en la columna.
        // Caducado se ve apagado y tachado para que nadie intente usarlo
        Text(
            text = tvCodeData?.code.orEmpty(),
            style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 4.sp),
            fontWeight = FontWeight.Bold,
            color = if (tvCodeExpired) TextPrimary.copy(alpha = 0.3f) else Color.Unspecified,
            textDecoration = if (tvCodeExpired) TextDecoration.LineThrough else null,
            maxLines = 1,
            softWrap = false
        )
        if (tvCodeExpired) {
            // Agotadas las renovaciones automáticas o error al generarlo: lo pide el usuario
            Text(
                text = stringResource(id = R.string.tv_code_expired),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 32.dp, bottom = 16.dp)
            )
            PrimaryButton(
                text = stringResource(id = R.string.request_new_code),
                onClick = onRequestTvCode
            )
        } else if (tvCodeData != null && timeLeft > 0) {
            Text(
                text = stringResource(id = R.string.tv_code_expiration, timeLeft),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 32.dp)
            )
        }
    }
}
