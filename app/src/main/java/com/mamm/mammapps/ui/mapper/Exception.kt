package com.mamm.mammapps.ui.mapper

import com.mamm.mammapps.R
import com.mamm.mammapps.domain.model.exception.GetHomeContentException
import com.mamm.mammapps.domain.model.exception.GetMemoriesException
import com.mamm.mammapps.domain.model.exception.LoginException
import com.mamm.mammapps.domain.model.exception.SetPinException

fun GetHomeContentException.toResId(): Int {
    return when (this) {
        is GetHomeContentException.ForbiddenException -> R.string.error_subscription_in_process
        is GetHomeContentException.Generic -> R.string.error_content_generic
    }
}

fun GetMemoriesException.toResId(): Int {
    return when (this) {
        is GetMemoriesException.EmptyList,
        is GetMemoriesException.ForbiddenException -> R.string.error_memories_no_content
        is GetMemoriesException.Generic -> R.string.error_content_generic
    }
}

fun LoginException.toResId(): Int {
    return when (this) {
        is LoginException.InvalidCredentials -> R.string.error_invalid_credentials
        is LoginException.Generic -> R.string.error_login_failed
    }
}

fun SetPinException.toResId(): Int {
    return when (this) {
        is SetPinException.InvalidFormat -> R.string.parental_pin_error_format
        is SetPinException.PinMismatch -> R.string.parental_pin_error_mismatch
        is SetPinException.SessionExpired -> R.string.parental_pin_error_session
        is SetPinException.TooManyAttempts -> R.string.parental_pin_error_too_many
        is SetPinException.UserDisabled -> R.string.parental_pin_error_user_disabled
        // El 400 no es culpa del usuario (el formato ya se ha comprobado)
        is SetPinException.InvalidData,
        is SetPinException.Unavailable -> R.string.parental_pin_error_unavailable
    }
}

fun Throwable.toResId(): Int {
    return when (this) {
        is GetHomeContentException -> toResId()
        is LoginException -> toResId()
        is GetMemoriesException -> toResId()
        is SetPinException -> toResId()
        else -> R.string.error_content_generic
    }
}


