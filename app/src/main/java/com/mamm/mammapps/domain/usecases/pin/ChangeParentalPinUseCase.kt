package com.mamm.mammapps.domain.usecases.pin

import com.mamm.mammapps.domain.interfaces.MammRepository
import javax.inject.Inject

class ChangeParentalPinUseCase @Inject constructor(
    private val repository: MammRepository
) {
    companion object {
        private val PIN_FORMAT = Regex("\\d{4}")
    }

    /** Regla de negocio: el PIN son 4 cifras ("0123" es válido y conserva el 0). */
    fun isValidFormat(pin: String): Boolean = PIN_FORMAT.matches(pin)

    /**
     * Cambia el PIN parental en el IDM. No pide el anterior: sirve también si el cliente lo ha
     * olvidado. El formulario ya viene validado.
     */
    suspend operator fun invoke(pin: String): Result<Unit> = repository.changeParentalPin(pin)
}
