package com.mamm.mammapps.domain.usecases.login

import com.mamm.mammapps.domain.interfaces.LoginRepository
import javax.inject.Inject

/** Web donde el cliente recupera o cambia la contraseña ("¿Olvidaste tu contraseña?"). */
class GetAccountUrlUseCase @Inject constructor(
    private val repository: LoginRepository
) {
    operator fun invoke(): String = repository.getAccountUrl()
}
