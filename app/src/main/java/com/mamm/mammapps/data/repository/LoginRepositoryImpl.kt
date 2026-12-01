package com.mamm.mammapps.data.repository

import com.mamm.mammapps.data.datasource.local.LocalDataSource
import com.mamm.mammapps.data.datasource.remote.RemoteDatasource
import com.mamm.mammapps.data.logger.Logger
import com.mamm.mammapps.data.mapper.toDomain
import com.mamm.mammapps.data.config.Config
import com.mamm.mammapps.data.model.login.LoginResponse
import com.mamm.mammapps.data.model.session.RefreshTokenRequest
import com.mamm.mammapps.data.datasource.session.SessionDatasource
import com.mamm.mammapps.domain.interfaces.LoginRepository
import com.mamm.mammapps.domain.model.exception.LoginException
import com.mamm.mammapps.domain.model.loginwithcode.LocatorOrigin
import com.mamm.mammapps.domain.model.loginwithcode.LoginCodeGenerate
import com.mamm.mammapps.domain.model.loginwithcode.LoginCodeStatus
import javax.inject.Inject

class LoginRepositoryImpl @Inject constructor(
    private val remoteDataSource: RemoteDatasource,
    private val localDataSource: LocalDataSource,
    private val sessionDataSource: SessionDatasource,
    private val logger: Logger
) : LoginRepository {

    companion object {
        private const val TAG = "LoginRepositoryImpl"
    }

    override suspend fun generateLoginCode(): Result<LoginCodeGenerate> {
        return runCatching {
            remoteDataSource.generateLoginCode().toDomain()
        }
    }

    override suspend fun checkLoginCodeStatus(code: String): Result<LoginCodeStatus> {
        return runCatching {
            remoteDataSource.checkTvCodeStatus(code).let { status ->
                val loginData = status.data
                if (loginData != null && loginData.loginUser != null) {
                    logger.debug(TAG, "checkLoginCodeStatus - guardamos credenciales tras PIN correcto")
                    clearCaches()
                    sessionDataSource.saveUserCredentials(
                        username = loginData.loginUser,
                        loginData = loginData
                    )
                    updateLocatorConfiguration(loginData.loginUser)
                } else {
                    logger.debug(TAG, "checkLoginCodeStatus - No se guardaron credenciales porque username o loginData son null")
                }
                status.toDomain()
            }
        }
    }

    override suspend fun authLoginCode(code: String): Result<Unit> {
        return runCatching {
            remoteDataSource.authLoginCode(code)
        }
    }

    override suspend fun login(username: String, password: String): Result<Unit> {
        return runCatching {
            updateLocatorConfiguration(username)
            val response = remoteDataSource.login(username, password)
            response.data?.let {
                clearCaches()
                sessionDataSource.saveUserCredentials(
                    username = username,
                    password = password,
                    loginData = it
                )
            } ?: throw IllegalStateException("login - response data is null")
        }
    }

    override suspend fun autoLogin(): Result<Unit> {
        return runCatching {
            val username = sessionDataSource.getUserCredentials().first
            
            updateLocatorConfiguration(username)

            val refreshToken = sessionDataSource.refreshToken
            if (!refreshToken.isNullOrEmpty()) {
                try {
                    val response = remoteDataSource.refreshToken(RefreshTokenRequest(refreshToken))
                    response.data?.let { newLoginData ->
                        sessionDataSource.updateLoginData(newLoginData)
                        return@runCatching
                    }
                } catch (e: Exception) {
                    logger.debug(TAG, "Refresh token failed, falling back to credentials: ${e.message}")
                }
            }
            
            val password = sessionDataSource.getUserCredentials().second
            if (username.isNullOrEmpty() || password.isNullOrEmpty()) {
                throw IllegalStateException("No valid refresh token or stored credentials")
            }
            
            val response = try {
                remoteDataSource.login(username, password)
            } catch (e: LoginException.InvalidCredentials) {
                // La contraseña guardada ya no vale (p. ej. la ha cambiado en la web): se borra
                // para no reintentar con ella en cada arranque. El usuario se conserva para el login
                logger.debug(TAG, "autoLogin - contraseña guardada rechazada, se borra")
                sessionDataSource.clearPassword()
                throw e
            }
            response.data?.let {
                clearCaches()
                sessionDataSource.saveUserCredentials(
                    username = username,
                    password = password,
                    loginData = it
                )
            } ?: throw IllegalStateException("login response data is null")
        }
    }

    private suspend fun updateLocatorConfiguration(username: String?) {
        if (!username.isNullOrEmpty() && Config.shouldUseDynamicUrls) {
            try {
                val locatorResponse = remoteDataSource.checkLocator(username)
                logger.debug(TAG, "updateLocatorConfiguration Received locator response: $locatorResponse")
                Config.updateDynamicUrls(locatorResponse)
                setShowBrandedContentMenus(LocatorOrigin.from(locatorResponse.data.origin) != LocatorOrigin.COLOMBIA)
            } catch (e: Exception) {
                logger.error(TAG, "updateLocatorConfiguration Locator request failed: ${e.message}")
                Config.resetDynamicUrls()
                setShowBrandedContentMenus(true)
            }
        } else {
            setShowBrandedContentMenus(true)
        }
    }

    override fun setShowBrandedContentMenus(show: Boolean) {
        logger.debug(TAG, "Setting show branded content menus to $show")
        localDataSource.setShowBrandedContentMenus(show)
    }

    override fun getShowBrandedContentMenus(): Result<Boolean> {
        return runCatching {
            localDataSource.getShowBrandedContentMenus() ?: throw IllegalStateException("Show branded content menus is null")
        }
    }

    override fun getUserIsHoreca(): Result<Boolean> {
        return runCatching {
            sessionDataSource.isHoreca()
        }
    }

    override fun getOperatorLogoUrl() : Result<String> {
        return runCatching {
            remoteDataSource.getOperatorLogoUrl() ?: throw IllegalStateException("Operator logo URL is null")
        }
    }

    // Web de cuenta del cliente (recuperar/cambiar contraseña), fija por flavor
    override fun getAccountUrl(): String = Config.accountUrl

    // Último usuario con el que se entró (se borra al cerrar sesión desde la app)
    override fun getSavedUsername(): String? =
        sessionDataSource.getUserCredentials().first?.takeIf { it.isNotBlank() }

    override fun clearCaches() : Result<Unit> {
        return runCatching {
            sessionDataSource.clear()
            localDataSource.clearCache()
        }
    }
}