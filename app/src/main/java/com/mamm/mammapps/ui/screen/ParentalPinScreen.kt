package com.mamm.mammapps.ui.screen

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mamm.mammapps.R
import com.mamm.mammapps.domain.model.exception.SetPinException
import com.mamm.mammapps.ui.component.common.PrimaryButton
import com.mamm.mammapps.ui.component.common.TextInput
import com.mamm.mammapps.ui.mapper.toResId
import com.mamm.mammapps.ui.model.uistate.UIState
import com.mamm.mammapps.ui.theme.Dimensions
import com.mamm.mammapps.ui.theme.TextPrimary
import com.mamm.mammapps.ui.viewmodel.ParentalPinViewModel

private const val PIN_LENGTH = 4

/** Cambio del PIN parental (solo móvil): PIN nuevo y repetirlo; no pide el anterior. */
@Composable
fun ParentalPinScreen(
    onSessionExpired: () -> Unit,
    viewModel: ParentalPinViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    var pin by rememberSaveable { mutableStateOf("") }
    var repeatedPin by rememberSaveable { mutableStateOf("") }

    val isLoading = uiState == UIState.Loading
    // Solo cifras y como mucho 4; al escribir se quita el error anterior, que ya no aplica
    val onPinInput: (String, (String) -> Unit) -> Unit = { new, update ->
        if (new.length <= PIN_LENGTH && new.all(Char::isDigit)) {
            update(new)
            if (uiState is UIState.Error) viewModel.resetState()
        }
    }
    val submit = {
        focusManager.clearFocus()
        viewModel.changePin(pin, repeatedPin)
    }

    LaunchedEffect(uiState) {
        val state = uiState
        when {
            state is UIState.Success -> {
                Toast.makeText(context, R.string.parental_pin_success, Toast.LENGTH_LONG).show()
                pin = ""
                repeatedPin = ""
                viewModel.resetState()
            }
            state is UIState.Error && state.throwable is SetPinException.SessionExpired -> {
                Toast.makeText(context, state.throwable.toResId(), Toast.LENGTH_LONG).show()
                viewModel.resetState()
                onSessionExpired()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimensions.paddingLarge),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.widthIn(max = 480.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.parental_pin_title),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = stringResource(R.string.parental_pin_description),
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )
            TextInput(
                label = stringResource(R.string.parental_pin_new),
                value = pin,
                onValueChange = { new -> onPinInput(new) { pin = it } },
                keyboardType = KeyboardType.NumberPassword,
                isPassword = true,
                revealable = true,
                readOnly = isLoading,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )
            TextInput(
                label = stringResource(R.string.parental_pin_repeat),
                value = repeatedPin,
                onValueChange = { new -> onPinInput(new) { repeatedPin = it } },
                keyboardType = KeyboardType.NumberPassword,
                isPassword = true,
                revealable = true,
                readOnly = isLoading,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() })
            )
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                PrimaryButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(R.string.parental_pin_save),
                    onClick = submit,
                    enabled = viewModel.isValidPin(pin) && repeatedPin.length == PIN_LENGTH
                )
            }
            (uiState as? UIState.Error)?.throwable?.let { error ->
                Text(
                    text = stringResource(error.toResId()),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
