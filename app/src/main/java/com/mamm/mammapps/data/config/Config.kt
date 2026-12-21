package com.mamm.mammapps.data.config

import com.mamm.mammapps.BuildConfig
import com.mamm.mammapps.data.logger.SimpleLogger
import com.mamm.mammapps.data.model.login.LocatorResponse

object Config {

    const val TAG = "Config"
    private val logger = SimpleLogger()

    // variables que se pueden actualizar en caliente (solo se usan si DYNAMIC_URLS = true)
    private var dynamicBaseUrl: String? = null
    private var dynamicIdmUrl: String? = null
    private var dynamicSearchUrl: String? = null
    private var dynamicPasswordRecUrl: String? = null
    private var dynamicTickerUrl: String? = null
    private var dynamicTickerCdnUrl: String? = null

    // valores fijos desde BuildConfig
    val locatorUrl: String get() = BuildConfig.LOCATOR_URL
    val metricsUrl: String get() = BuildConfig.METRICS_URL
    val staticServiceUrl: String get() = BuildConfig.STATIC_SERVICE_URL

    // Web de cuenta del cliente (recuperar/cambiar contraseña). No es la API de PASSWORD_REC_URL
    val accountUrl: String get() = BuildConfig.ACCOUNT_URL

    val shouldUseDynamicUrls: Boolean get() = BuildConfig.DYNAMIC_URLS

    val baseUrl: String
        get() = if (dynamicBaseUrl != null) {
            dynamicBaseUrl!!
        } else {
            BuildConfig.BASE_URL
        }

    val idmUrl: String
        get() = if (dynamicIdmUrl != null) {
            dynamicIdmUrl!!
        } else {
            BuildConfig.IDM_URL
        }

    val searchUrl: String
        get() = if (dynamicSearchUrl != null) {
            dynamicSearchUrl!!
        } else {
            BuildConfig.SEARCH_URL
        }

    val passwordRecoveryUrl: String
        get() = if (dynamicPasswordRecUrl != null) {
            dynamicPasswordRecUrl!!
        } else {
            BuildConfig.PASSWORD_REC_URL
        }

    // Base para el preroll VAST y el ticker por canal (endpoint dinámico del "ticker app")
    val tickerUrl: String?
        get() = dynamicTickerUrl

    // Base para el JSON estático de tickers/destacados de operador/banners (CDN)
    val tickerCdnUrl: String?
        get() = dynamicTickerCdnUrl

    val operatorNameDRM: String
        get() = BuildConfig.OPERATORNAME_DRM

    val qosUrl: String
        get() = BuildConfig.METRICS_URL

    /*En principio parece que la base url de bookmarks es la misma que search*/
    val customContentUrl: String
        get() = if (dynamicSearchUrl != null) {
            dynamicSearchUrl!!
        } else {
            BuildConfig.SEARCH_URL
        }

    /**
     * Método para actualizar las URLs dinámicas en caliente.
     * Solo tiene efecto si el flavor tiene `DYNAMIC_URLS = true`.
     */
    fun updateDynamicUrls(
        locatorResponse: LocatorResponse
    ) {
        logger.debug(TAG, "updateDynamicUrls Updated dynamic URLs")
        dynamicBaseUrl = locatorResponse.data.endpointStatic ?: dynamicBaseUrl
        dynamicIdmUrl = locatorResponse.data.endpointIdm ?: dynamicIdmUrl
        dynamicSearchUrl = locatorResponse.data.endpointSearch ?: dynamicSearchUrl
        dynamicPasswordRecUrl = locatorResponse.data.endpointManager ?: dynamicPasswordRecUrl
        dynamicTickerUrl = locatorResponse.data.tickerUrl ?: dynamicTickerUrl
        dynamicTickerCdnUrl = locatorResponse.data.tickerUrlCdn ?: dynamicTickerCdnUrl
    }

    fun resetDynamicUrls () {
        logger.debug(TAG, "resetDynamicUrls Setting dynamic URLs to null")
        dynamicBaseUrl = null
        dynamicIdmUrl = null
        dynamicSearchUrl = null
        dynamicPasswordRecUrl = null
        dynamicTickerUrl = null
        dynamicTickerCdnUrl = null
    }
}
