package com.mamm.mammapps.ui.component.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.mamm.mammapps.R

@Composable
fun TextInput(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    isPassword: Boolean = false,
    // Botón del ojo para ver lo escrito. Solo móvil: en TV sería un foco más con el mando
    revealable: Boolean = false,
    readOnly: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    var revealed by rememberSaveable { mutableStateOf(false) }
    val hidden = isPassword && !revealed

    TextField(
        value = value,
        onValueChange = onValueChange,
        readOnly = readOnly,
        label = { Text(label) },
        visualTransformation = if (hidden) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (isPassword && revealable) {
            {
                IconButton(onClick = { revealed = !revealed }) {
                    Icon(
                        painter = painterResource(if (revealed) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                        contentDescription = stringResource(if (revealed) R.string.text_input_hide else R.string.text_input_show)
                    )
                }
            }
        } else null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType).copy(
            imeAction = keyboardOptions.imeAction
        ),
        keyboardActions = keyboardActions,
        modifier = modifier.fillMaxWidth(),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.White.copy(alpha = 0.1f),    // Fondo cuando tiene foco
            unfocusedContainerColor = Color.White.copy(alpha = 0.05f), // Fondo cuando no tiene foco
            focusedIndicatorColor = Color.Transparent,                  // Sin línea inferior
            unfocusedIndicatorColor = Color.Transparent,                // Sin línea inferior
            disabledIndicatorColor = Color.Transparent                  // Sin línea inferior cuando está deshabilitado
        ),
        singleLine = true
    )
}