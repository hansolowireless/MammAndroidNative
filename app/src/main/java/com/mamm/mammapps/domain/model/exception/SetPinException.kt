package com.mamm.mammapps.domain.model.exception

sealed class SetPinException : Exception() {
    /** El PIN no son 4 cifras (se comprueba antes de llamar al servidor). */
    data object InvalidFormat : SetPinException()
    /** El PIN y su repetición no coinciden (se comprueba antes de llamar al servidor). */
    data object PinMismatch : SetPinException()
    /** 400: el servidor rechaza los datos (PIN que no son 4 cifras...). */
    data object InvalidData : SetPinException()
    /** 401: sesión no válida (token caducado, revocado...), hay que volver a iniciar sesión. */
    data object SessionExpired : SetPinException()
    /** 429: demasiados intentos (el IDM bloquea un rato). */
    data object TooManyAttempts : SetPinException()
    /** 403: el usuario está desactivado. */
    data object UserDisabled : SetPinException()
    /** 5xx, sin respuesta... */
    data class Unavailable(override val message: String) : SetPinException()
}
