package com.mamm.mammapps.domain.model.exception

sealed class SetPinException : Exception() {
    /** El PIN no son 4 cifras (se comprueba antes de llamar al servidor). */
    data object InvalidFormat : SetPinException()
    /** El PIN y su repetición no coinciden (se comprueba antes de llamar al servidor). */
    data object PinMismatch : SetPinException()
    /** 400: el servidor rechaza los datos ("sistema" no válido...). */
    data object InvalidData : SetPinException()
    /** 401: sesión no válida o caducada, hay que volver a iniciar sesión. */
    data object SessionExpired : SetPinException()
    /** 429: demasiados intentos (máximo 10 por hora y usuario). */
    data object TooManyAttempts : SetPinException()
    /** 403 (origen no permitido), 5xx, sin respuesta... */
    data class Unavailable(override val message: String) : SetPinException()
}
