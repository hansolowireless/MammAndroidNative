package com.mamm.mammapps.domain.usecases.pin

import com.mamm.mammapps.domain.interfaces.MammRepository
import com.mamm.mammapps.domain.model.exception.SetPinException
import javax.inject.Inject

class ChangeParentalPinUseCase @Inject constructor(
    private val repository: MammRepository
) {
    companion object {
        private val PIN_FORMAT = Regex("\\d{4}")
    }

    /**
     * Cambia el PIN parental. No pide el anterior: sirve también si el cliente lo ha olvidado.
     * Falla con [SetPinException.InvalidFormat] o [SetPinException.PinMismatch] sin llamar al servidor.
     */
    suspend operator fun invoke(pin: String, repeatedPin: String): Result<Unit> = when {
        !isValid(pin) -> Result.failure(SetPinException.InvalidFormat)
        pin != repeatedPin -> Result.failure(SetPinException.PinMismatch)
        else -> repository.changeParentalPin(pin)
    }

    /** El PIN son 4 cifras ("0123" es válido y conserva el 0). */
    fun isValid(pin: String): Boolean = PIN_FORMAT.matches(pin)
}
