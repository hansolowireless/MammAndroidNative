package com.mamm.mammapps.domain.usecases.login

import com.mamm.mammapps.domain.interfaces.LoginRepository
import javax.inject.Inject

/**
 * Usuario con el que se entró la última vez, para rellenar el login cuando la sesión no se puede
 * recuperar (p. ej. tras cambiar la contraseña en la web). Null si se cerró sesión desde la app.
 */
class GetSavedUsernameUseCase @Inject constructor(
    private val repository: LoginRepository
) {
    operator fun invoke(): String? = repository.getSavedUsername()
}
