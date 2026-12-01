package com.mamm.mammapps.ui.component.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.mamm.mammapps.R
import com.mamm.mammapps.ui.component.LocalIsTV
import com.mamm.mammapps.ui.extension.editOnOk
import com.mamm.mammapps.ui.component.common.PrimaryButton
import com.mamm.mammapps.ui.component.common.TextInput
import com.mamm.mammapps.ui.theme.Dimensions
import com.mamm.mammapps.ui.theme.TextPrimary


@Composable
fun LoginForm(
    onLogin: (email: String, password: String) -> Unit,
    showInitialText: Boolean = true,
    errorMessage: String? = null,
    // Usuario de la sesión anterior (p. ej. tras cambiar la contraseña): solo falta la contraseña
    initialEmail: String = "",
) {
    var email by remember { mutableStateOf(initialEmail) }
    var password by remember { mutableStateOf("") }

    val isTV = LocalIsTV.current
    val isFormValid = email.isNotBlank() && password.isNotBlank()

    // 1. Crear los FocusRequesters
    val (emailFocusRequester, passwordFocusRequester) = remember { FocusRequester.createRefs() }
    val keyboardController = LocalSoftwareKeyboardController.current

    // En TV un campo con foco abre el teclado y tapa la pantalla (el código de TV): solo se edita
    // tras pulsar OK sobre él y vuelve a solo lectura al perder el foco
    var emailEditing by remember { mutableStateOf(!isTV) }
    var passwordEditing by remember { mutableStateOf(!isTV) }
    LaunchedEffect(emailEditing) { if (isTV && emailEditing) keyboardController?.show() }
    LaunchedEffect(passwordEditing) { if (isTV && passwordEditing) keyboardController?.show() }

    // Si falta un campo lleva el foco a él (listo para escribir) en vez de enviar
    val submit: () -> Unit = {
        when {
            email.isBlank() -> {
                emailEditing = true
                emailFocusRequester.requestFocus()
            }
            password.isBlank() -> {
                passwordEditing = true
                passwordFocusRequester.requestFocus()
            }
            else -> {
                keyboardController?.hide()
                onLogin(email, password)
            }
        }
    }

    // 2. Foco inicial en el email, o en la contraseña si el email ya viene relleno
    LaunchedEffect(Unit) {
        if (initialEmail.isBlank()) emailFocusRequester.requestFocus()
        else passwordFocusRequester.requestFocus()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(if (LocalIsTV.current) Dimensions.paddingLarge else Dimensions.paddingSmall),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (showInitialText) {
            Text(
                text = stringResource(R.string.type_credentials),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        }
        TextInput(
            label = stringResource(R.string.email),
            value = email,
            onValueChange = { email = it },
            keyboardType = KeyboardType.Email,
            readOnly = !emailEditing,
            modifier = Modifier
                .focusRequester(emailFocusRequester)
                .editOnOk(isTV, emailEditing, onEdit = { emailEditing = true }, onLeave = { if (isTV) emailEditing = false }),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(
                onNext = {
                    passwordEditing = true
                    passwordFocusRequester.requestFocus()
                }
            )
        )
        TextInput(
            label = stringResource(R.string.password),
            value = password,
            onValueChange = { password = it },
            keyboardType = KeyboardType.Password,
            isPassword = true,
            readOnly = !passwordEditing,
            modifier = Modifier
                .focusRequester(passwordFocusRequester)
                .editOnOk(isTV, passwordEditing, onEdit = { passwordEditing = true }, onLeave = { if (isTV) passwordEditing = false }),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = { submit() }
            )
        )
        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(R.string.login),
            height = 55.dp,
            onClick = submit,
            // En TV un botón deshabilitado recibe el foco pero apenas se ve: siempre habilitado
            enabled = isTV || isFormValid
        )
        errorMessage?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyLarge,
                // El del tema de la app (el de tv.material3 es un rojo oscuro poco legible sobre negro)
                color = androidx.compose.material3.MaterialTheme.colorScheme.error
            )
        }
    }
}

@Preview(name = "Login Form - TV")
@Composable
fun LoginFormTVPreview() {
    LoginForm(
        onLogin = { email, password ->
            // Preview action - no actual login
        }
    )
}
