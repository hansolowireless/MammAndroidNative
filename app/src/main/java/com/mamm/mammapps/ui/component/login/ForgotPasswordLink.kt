package com.mamm.mammapps.ui.component.login

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.mamm.mammapps.R
import com.mamm.mammapps.ui.component.LocalIsTV
import com.mamm.mammapps.ui.component.common.PrimaryButton
import com.mamm.mammapps.ui.extension.openInBrowser
import com.mamm.mammapps.ui.theme.TextPrimary

/**
 * "¿Olvidaste tu contraseña?": el cambio de contraseña se hace siempre en la web de cuenta del
 * operador ([url], distinta por flavor), sin llamar a ninguna API.
 * - Móvil: se abre en el navegador (si no hubiera ninguno, se muestra la dirección).
 * - TV: se muestra un QR para abrirla en el móvil.
 */
@Composable
fun ForgotPasswordLink(
    url: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isTV = LocalIsTV.current
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val text = stringResource(R.string.forgot_password)

    if (isTV) {
        Surface(
            onClick = { showDialog = true },
            modifier = modifier,
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(8.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = TextPrimary,
                focusedContainerColor = TextPrimary,
                focusedContentColor = Color.Black
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
        ) {
            androidx.tv.material3.Text(
                text = text,
                style = androidx.tv.material3.MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    } else {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary,
            textDecoration = TextDecoration.Underline,
            modifier = modifier
                .clickable { if (!context.openInBrowser(url)) showDialog = true }
                .padding(horizontal = 12.dp, vertical = 12.dp)
        )
    }

    if (showDialog) {
        AccountUrlDialog(url = url, showQr = isTV, onDismiss = { showDialog = false })
    }
}

/** En TV, el QR de la web de cuenta; en móvil sin navegador, la dirección en texto. */
@Composable
private fun AccountUrlDialog(url: String, showQr: Boolean, onDismiss: () -> Unit) {
    val okFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { okFocus.requestFocus() } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.forgot_password)) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (showQr) {
                    Text(
                        text = stringResource(R.string.forgot_password_scan_qr),
                        textAlign = TextAlign.Center
                    )
                    remember(url) { qrBitmap(url) }?.let {
                        Image(
                            bitmap = it,
                            contentDescription = url,
                            filterQuality = FilterQuality.None,
                            modifier = Modifier
                                .size(220.dp)
                                .background(Color.White, RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.forgot_password_open_web),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = url,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            // El diálogo alinea los botones a la derecha: el Box a todo el ancho lo centra
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PrimaryButton(
                    // Ancho fijo: PrimaryButton se estira a todo el diálogo si no se limita
                    modifier = Modifier.focusRequester(okFocus).width(160.dp),
                    text = stringResource(R.string.ok),
                    onClick = onDismiss
                )
            }
        }
    )
}

/** QR en blanco y negro, un píxel por módulo (se escala sin suavizado). Null si falla. */
private fun qrBitmap(content: String): ImageBitmap? = runCatching {
    val matrix = QRCodeWriter().encode(
        content, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 1)
    )
    val pixels = IntArray(matrix.width * matrix.height) { i ->
        if (matrix.get(i % matrix.width, i / matrix.width)) android.graphics.Color.BLACK
        else android.graphics.Color.WHITE
    }
    Bitmap.createBitmap(pixels, matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
        .asImageBitmap()
}.getOrNull()
