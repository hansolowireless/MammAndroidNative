package com.mamm.mammapps.data.mapper

import com.mamm.mammapps.domain.model.exception.GetHomeContentException
import com.mamm.mammapps.domain.model.exception.GetMemoriesException
import com.mamm.mammapps.domain.model.exception.LoginException
import com.mamm.mammapps.domain.model.exception.SessionException
import java.net.HttpURLConnection

fun Int.toGetHomeContentException(): GetHomeContentException {
    return when (this) {
        HttpURLConnection.HTTP_FORBIDDEN -> GetHomeContentException.ForbiddenException
        else -> GetHomeContentException.Generic("Error with response code: $this")
    }
}

fun Int.toGetMemoriesException() : GetMemoriesException {
    return when (this) {
        HttpURLConnection.HTTP_FORBIDDEN -> GetMemoriesException.ForbiddenException
        HttpURLConnection.HTTP_NOT_FOUND -> GetMemoriesException.EmptyList
        else -> GetMemoriesException.Generic("Error with response code: $this")
    }
}

fun Int.toLoginException(): LoginException {
    return when (this) {
        // El IDM responde 400 a usuario/contraseña incorrectos ("Contraseña no coincide")
        HttpURLConnection.HTTP_BAD_REQUEST -> LoginException.InvalidCredentials
        // El resto (404, 5xx con el IDM caído...) no son credenciales incorrectas
        else -> LoginException.Generic("Error with response code: $this")
    }
}

fun Int.toSessionException(): SessionException {
    return when (this) {
        HttpURLConnection.HTTP_UNAUTHORIZED -> SessionException.Unauthorized
        HttpURLConnection.HTTP_FORBIDDEN -> SessionException.Unauthorized
        else -> SessionException.Generic("Error with response code: $this")
    }
}
