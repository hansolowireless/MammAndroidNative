package com.mamm.mammapps.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.DefaultLoadControl
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.PlaybackException
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.drm.DefaultDrmSessionManager
import com.google.android.exoplayer2.drm.DefaultDrmSessionManagerProvider
import com.google.android.exoplayer2.drm.DrmSessionManagerProvider
import com.google.android.exoplayer2.source.MediaSource
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector
import com.google.android.exoplayer2.ui.AdViewProvider
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource
import com.mamm.mammapps.data.logger.Logger
import com.mamm.mammapps.data.model.player.customdatasourcefactory.DynamicHttpMediaDrmCallback
import com.mamm.mammapps.data.model.player.customdatasourcefactory.TokenParamDataSourceFactory
import com.mamm.mammapps.data.model.player.customdatasourcefactory.TokenRejectedException
import com.mamm.mammapps.domain.model.exception.SessionException
import com.mamm.mammapps.domain.model.player.Ticker
import com.mamm.mammapps.domain.usecases.FindLiveEventOnChannelUseCase
import com.mamm.mammapps.domain.usecases.player.GetDRMUrlUseCase
import com.mamm.mammapps.domain.usecases.player.GetJwTokenUseCase
import com.mamm.mammapps.domain.usecases.player.GetPlayableUrlUseCase
import com.mamm.mammapps.domain.usecases.player.GetTSTVUrlUseCase
import com.mamm.mammapps.domain.usecases.player.ObserveChannelTickerUseCase
import com.mamm.mammapps.domain.usecases.player.GetVastAdUrlUseCase
import com.mamm.mammapps.domain.usecases.player.playprogresscache.GetPlayProgressUseCaseSync
import com.mamm.mammapps.domain.usecases.player.playprogresscache.SavePlayProgressUseCase
import com.mamm.mammapps.ui.component.player.custompreviewbar.CustomPreviewBar
import com.mamm.mammapps.ui.constant.PlayerConstant
import com.mamm.mammapps.ui.mapper.PlayerErrorMapper
import com.mamm.mammapps.ui.model.player.PlayerErrorType
import com.mamm.mammapps.ui.extension.toDate
import com.mamm.mammapps.ui.extension.inferMimeType
import com.mamm.mammapps.ui.mapper.toLiveEventInfoUI
import com.mamm.mammapps.ui.model.ContentEntityUI
import com.mamm.mammapps.ui.model.ContentIdentifier
import com.mamm.mammapps.ui.model.player.ContentToPlayUI
import com.mamm.mammapps.ui.model.player.LiveEventInfoUI
import com.mamm.mammapps.ui.model.player.helper.AdsManager
import com.mamm.mammapps.ui.model.player.helper.BookmarkTracker
import com.mamm.mammapps.ui.model.player.helper.HeartbeatTracker
import com.mamm.mammapps.ui.model.player.helper.QosReporter
import com.mamm.mammapps.ui.model.player.helper.ZappingController
import com.mamm.mammapps.ui.model.uistate.PlayerUIState
import com.mamm.mammapps.util.getCurrentDate
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import java.time.Duration
import javax.inject.Inject
import androidx.core.net.toUri

@HiltViewModel
class VideoPlayerViewModel @Inject constructor(
    private val tokenParamDataSourceFactory: TokenParamDataSourceFactory,
    private val getPlayableUrlUseCase: GetPlayableUrlUseCase,
    private val getDRMUrlUseCase: GetDRMUrlUseCase,
    private val getTSTVUrlUseCase: GetTSTVUrlUseCase,
    private val getJwTokenUseCase: GetJwTokenUseCase,
    private val getVastAdUrlUseCase: GetVastAdUrlUseCase,
    private val getLiveEventInfoUseCase: FindLiveEventOnChannelUseCase,
    private val observeChannelTickerUseCase: ObserveChannelTickerUseCase,
    private val savePlayProgressUseCase: SavePlayProgressUseCase,
    private val getPlayProgressUseCase: GetPlayProgressUseCaseSync,
    private val adsManager: AdsManager,
    private val heartbeatTracker: HeartbeatTracker,
    private val qosReporter: QosReporter,
    private val bookmarkTracker: BookmarkTracker,
    private val zappingController: ZappingController,
    private val playerErrorMapper: PlayerErrorMapper,
    @ApplicationContext private val context: Context,
    val logger: Logger
) : ViewModel() {

    companion object {
        private const val TAG = "PlayerViewModel"
    }

    private val _playerState = MutableStateFlow<PlayerUIState>(PlayerUIState.Idle)
    val playerState = _playerState.asStateFlow()

    private val _player = MutableStateFlow<ExoPlayer?>(null)
    val player = _player.asStateFlow()

    private val _content = MutableStateFlow<ContentToPlayUI>(getInitialContent())
    val content = _content.asStateFlow()

    //Mostrar el layer de zapping
    val showZappingLayer = zappingController.showZappingLayer

    // Permite ofrecer el acceso al zapping fuera de los gestos del player (p. ej. al fallar)
    val isZappingAvailable = _content
        .map(zappingController::isZappingAvailable)
        .stateIn(viewModelScope, SharingStarted.Eagerly, zappingController.isZappingAvailable(_content.value))

    //Lista de canales para zapping
    val zappingInfo = zappingController.zappingInfo

    //Información del evento en directo cuando se está reproduciendo un canal
    private val _liveEventInfo = MutableStateFlow<LiveEventInfoUI?>(null)
    val liveEventInfo = _liveEventInfo.asStateFlow()

    //Tickers: cada emisión es una orden del servicio ("muestra este ticker" / null = "nada")
    private val _tickerEvents = MutableSharedFlow<Ticker?>()
    val tickerEvents = _tickerEvents.asSharedFlow()

    //Display del número del canal para hacer zapping
    val zappingNumberDisplay = zappingController.zappingNumberDisplay

    // ExoPlayer y componentes
    private var trackSelector: DefaultTrackSelector? = null

    // AdViewProvider temporal para los anuncios
    private var currentAdViewProvider: AdViewProvider? = null

    //Either the channel URL or the VOD/Catchup Event URL
    private var playableUrl: String = ""
    private var playableLicenseUrl: String = ""

    //TSTV initial play position
    private var tstvInitialPlayPositionMs = 0L
    private val _isTstvMode = MutableStateFlow<Boolean>(false)
    val isTstvMode = _isTstvMode.asStateFlow()

    private var shouldRequestPreroll = true

    // Reintentos ante errores transitorios (backoff exponencial)
    private var retryCount = 0
    private var retryJob: Job? = null


    /**
     * Establece el AdViewProvider para renderizar los anuncios
     */
    fun setAdViewProvider(adViewProvider: AdViewProvider?) {
        currentAdViewProvider = adViewProvider
    }

    /**
     * Inicializar el player con contenido específico
     */
    fun initializeWithContent(content: ContentToPlayUI) {
        _content.update { content }
        // Contenido nuevo: reiniciar la estrategia de reintentos
        retryJob?.cancel()
        retryCount = 0
        shouldRequestPreroll = true
        _isTstvMode.update { false }
        _playerState.update { PlayerUIState.Loading }
        viewModelScope.launch {
            createPlayer()

            runCatching {
                // Ejecutar ambas operaciones en paralelo
                val playableUrlDeferred = async {
                    getPlayableUrlUseCase(content)
                }
                val drmInfoDeferred = async {
                    getDRMUrlUseCase(content = content)
                }

                // Esperar ambos resultados
                val playableUrlResult = playableUrlDeferred.await()
                val drmInfoResult = drmInfoDeferred.await()

                // Verificar que ambos sean exitosos
                if (playableUrlResult.isSuccess && drmInfoResult.isSuccess) {
                    logger.debug(TAG, "initializeWithContent getPlayableUrlUseCase success")
                    playableUrl = playableUrlResult.getOrElse { "" }
                    playableLicenseUrl = drmInfoResult.map {it.drmUrl}.getOrElse { "" }

                    setPlayerUrls(
                        videoUrl = playableUrl,
                        drmUrl = playableLicenseUrl,
                        adViewProvider = currentAdViewProvider
                    )

                } else {
                    val error =
                        playableUrlResult.exceptionOrNull() ?: drmInfoResult.exceptionOrNull()
                    logger.error(TAG, "initializeWithContent getPlayableUrlUseCase error = ${error?.message}")
                    handleLoadError(error)
                }
            }.onFailure {
                handleLoadError(it)
            }
        }
    }

    private fun createPlayer() {

        val builder = DefaultTrackSelector(context)
        trackSelector = builder

        _player.update { oldPlayer ->
            oldPlayer?.stop()
            oldPlayer?.release()

            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    DefaultLoadControl.DEFAULT_MIN_BUFFER_MS,
                    DefaultLoadControl.DEFAULT_MAX_BUFFER_MS,
                    DefaultLoadControl.DEFAULT_BUFFER_FOR_PLAYBACK_MS,
                    DefaultLoadControl.DEFAULT_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS
                )
                .build()

            val newPlayer = ExoPlayer.Builder(context)
                .setLoadControl(loadControl)
                .setTrackSelector(trackSelector!!)
                .build()

            adsManager.setupAdsLoader(newPlayer)

            newPlayer
        }

        _player.value?.let { qosReporter.registerPlayer(it) }
        _player.value?.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                handlePlayerError(error)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    // La reproducción se ha recuperado: limpiar la estrategia de reintentos
                    retryJob?.cancel()
                    retryCount = 0
                    startPeriodicFunctions()
                    _playerState.update { PlayerUIState.Playing }
                } else {
                    stopPeriodicFunctions()
                    // Un player antiguo al liberarse puede emitir isPlaying=false: no debe
                    // pisar la carga o el error de carga en curso del contenido nuevo
                    _playerState.update { current ->
                        if (current is PlayerUIState.Loading || current is PlayerUIState.LoadError) current
                        else PlayerUIState.Paused
                    }
                }
            }

            override fun onPlayerStateChanged(playWhenReady: Boolean, playbackState: Int) {

            }
        })

    }

    suspend fun setPlayerUrls(
        videoUrl: String,
        drmUrl: String = "",
        adViewProvider: AdViewProvider? = null
    ) {
        withContext(Dispatchers.Main) {
            val player = _player.value ?: return@withContext
            val content = _content.value

            val adTagUrl = if (shouldRequestPreroll) getVastAdUrlUseCase(content) else ""
            val mediaItem = buildMediaItem(videoUrl, drmUrl, adTagUrl)
            val drmProvider = buildDrmSessionManagerProvider(drmUrl)
            val dataSourceFactory = tokenParamDataSourceFactory.also { it.resetTokenMode() }

            val mediaSource = adsManager.createMediaSourceWithAds(
                mediaItem = mediaItem,
                drmProvider = drmProvider,
                dataSourceFactory = dataSourceFactory,
                adTagUrl = adTagUrl,
                adViewProvider = adViewProvider
            )

            player.setMediaSource(mediaSource)
            seekToCorrectPosition(player, content)
            player.prepare()
            player.playWhenReady = true
        }
    }

    private fun buildMediaItem(videoUrl: String, drmUrl: String, adTagUrl: String): MediaItem {
        val builder = MediaItem.Builder()
            .setUri(videoUrl)
            .setMimeType(videoUrl.inferMimeType())

        if (adTagUrl.isNotEmpty()) {
            builder.setAdsConfiguration(
                MediaItem.AdsConfiguration.Builder(adTagUrl.toUri()).build()
            )
        }

        if (drmUrl.isNotEmpty()) {
            builder.setDrmConfiguration(
                MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID)
                    .setLicenseUri(drmUrl)
                    .setMultiSession(true)
                    .build()
            )
        }
        return builder.build()
    }

    private fun buildDrmSessionManagerProvider(drmUrl: String): DrmSessionManagerProvider {
        if (drmUrl.isEmpty()) return DefaultDrmSessionManagerProvider()

        val drmCallback = DynamicHttpMediaDrmCallback(
            defaultLicenseUrl = drmUrl,
            dataSourceFactory = DefaultHttpDataSource.Factory(),
            tokenProvider = {
                runBlocking(Dispatchers.IO) {
                    getJwTokenUseCase(_content.value).getOrNull()
                }
            },
            logger = logger
        )

        val drmSessionManager = DefaultDrmSessionManager.Builder()
            .setMultiSession(true)
            .setPlayClearSamplesWithoutKeys(true)
            .setUseDrmSessionsForClearContent(C.TRACK_TYPE_VIDEO, C.TRACK_TYPE_AUDIO)
            .build(drmCallback)

        return DrmSessionManagerProvider { drmSessionManager }
    }

    private fun seekToCorrectPosition(player: ExoPlayer, content: ContentToPlayUI) {
        if (content.initialPlayPositionMs > 0) {
            player.seekTo(content.initialPlayPositionMs)
        } else if (tstvInitialPlayPositionMs > 0) {
            player.seekTo(tstvInitialPlayPositionMs)
            tstvInitialPlayPositionMs = 0
        } else {
            player.seekTo(getPlayProgress())
        }
    }

    fun pausePlayer() {
        logger.debug(TAG, "pausePlayer")
        _player.value?.pause()
    }

    fun playPlayer() {
        logger.debug(TAG, "playPlayer")
        _player.value?.play()
    }

    private var liveEventsJob: Job? = null

    fun observeLiveEvents() {
        liveEventsJob?.cancel()
        _liveEventInfo.value = null
        if (_content.value.isLive)
            liveEventsJob = getLiveEventInfoUseCase.observeLiveEvents((_content.value.identifier).getIdValue())
                .onEach { event ->
                    // Nuevo evento iniciado o terminado
                    logger.debug(TAG, "startObservingLiveEvents Event changed: ${event?.title}")
                    _liveEventInfo.value = event?.toLiveEventInfoUI()
                }
                .launchIn(viewModelScope)
        else logger.info(TAG, "startObservingLiveEvents Content is not channel")
    }

    private var tickerJob: Job? = null

    fun observeTickers() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            _content.flatMapLatest { content ->
                if (content.isLive) {
                    observeChannelTickerUseCase(
                        channelId = content.identifier.id,
                        type = content.identifier.getQoSString()
                    ).onStart { emit(null) } // al conmutar de canal, limpiar el ticker anterior de inmediato
                } else {
                    flowOf(null)
                }
            }.collect { ticker ->
                _tickerEvents.emit(ticker) // sin dedupe: el mismo ticker en polls sucesivos se re-emite
            }
        }
    }

    private fun startPeriodicFunctions() {
        heartbeatTracker.startHeartbeat(viewModelScope) { handleSessionExpired(it) }
        qosReporter.startReporting(viewModelScope, { _player.value }, { _content.value })
        bookmarkTracker.startTracking(viewModelScope, { _player.value }, { _content.value })
    }

    /**
     * Error al obtener las URLs de reproducción (CLM/DRM). Los 401/403 siguen el flujo de
     * sesión expirada; el resto (incluidos 5xx del servidor) muestran el overlay de error de carga.
     */
    private suspend fun handleLoadError(exception: Throwable?) {
        if (exception is SessionException.Unauthorized) {
            handleSessionExpired(exception)
        } else {
            logger.error(TAG, "handleLoadError - ${exception?.message}")
            withContext(Dispatchers.Main) {
                _playerState.update { PlayerUIState.LoadError }
            }
        }
    }

    /**
     * Reintenta la carga del contenido actual tras un error de carga (overlay de error).
     */
    fun retryLoad() {
        logger.debug(TAG, "retryLoad")
        initializeWithContent(_content.value)
    }

    /**
     * Reintento manual tras agotar los automáticos: re-prepara el player sin recrearlo
     * (conserva posición, modo TSTV y no vuelve a pedir preroll) y reinicia el contador
     * para que, si vuelve a fallar, se repita el ciclo de reintentos automáticos.
     */
    fun retryPlaybackManually() {
        logger.debug(TAG, "retryPlaybackManually")
        retryJob?.cancel()
        retryCount = 0
        _playerState.update { PlayerUIState.Loading }
        retryJob = viewModelScope.launch { preparePlayerForRetry() }
    }

    /**
     * Solo un 401/403 (que AuthInterceptor no ha podido resolver renovando el token) da la sesión
     * por expirada; cualquier otro error, p. ej. un 5xx con el IDM caído, se ignora.
     * Aun así no se borran credenciales ni refresh token: tras el diálogo se va al login, cuyo
     * autologin recupera la sesión si era un falso positivo (p. ej. el refresh falló porque el IDM
     * estaba caído). Si no lo consigue, el usuario entra a mano y login() ya limpia la sesión.
     */
    private suspend fun handleSessionExpired(exception: Throwable) {
        withContext(Dispatchers.Main) {
            if (exception is SessionException.Unauthorized) {
                _playerState.update { PlayerUIState.Session }
                releaseVariables()
            }
            else {
                logger.warn(TAG, "handleSessionExpired - Error in pushSession or CLM request, but was not unauthorized, keeping session: ${exception.message}")
            }
        }
    }

    fun callQoSTicker() {
        qosReporter.callQoSTicker(viewModelScope, _content.value.identifier)
    }



    private fun handlePlayerError(exception: PlaybackException) {
        if (exception.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
            logger.error(TAG, "handlePlayerError - ERROR_CODE_BEHIND_LIVE_WINDOW")
            _player.value?.seekToDefaultPosition()
            _player.value?.prepare()
            return
        }

        if (exception.cause is TokenRejectedException && retryCount == 0) {
            // Lo más probable es que backend haya rotado la clave de firma del stoken: se renueva
            // al momento, sin mostrar el error; si vuelve a fallar sigue la estrategia normal
            logger.warn(TAG, "handlePlayerError - token rechazado por la CDN, renovando la clave")
            retryJob?.cancel()
            retryCount++
            _playerState.update { PlayerUIState.Loading }
            retryJob = viewModelScope.launch { preparePlayerForRetry() }
            return
        }

        val type = playerErrorMapper.map(exception)
        if (playerErrorMapper.isTransient(exception) && retryCount < PlayerConstant.PLAYER_MAX_RETRIES) {
            scheduleRetry(type, exception)
        } else {
            retryJob?.cancel()
            logger.error(TAG, "handlePlayerError - error no recuperable (o reintentos agotados): code=${exception.errorCode}, type=$type")
            _playerState.update { PlayerUIState.Error(type = type, errorCode = exception.errorCode) }
        }
    }

    /**
     * Programa un reintento con backoff exponencial a partir de
     * PLAYER_RETRY_BASE_DELAY_SECONDS (5s, 10s, 20s…) y va emitiendo el contador para que
     * la UI lo muestre en el snackbar. Al agotar el tiempo, pasa a Loading (oculta el
     * snackbar y muestra la carga) y re-prepara el player para volver a cargar la fuente.
     */
    private fun scheduleRetry(type: PlayerErrorType, exception: PlaybackException) {
        retryJob?.cancel()
        retryCount++
        val waitSeconds = PlayerConstant.PLAYER_RETRY_BASE_DELAY_SECONDS shl (retryCount - 1)
        logger.warn(TAG, "handlePlayerError - error transitorio (code=${exception.errorCode}), reintento $retryCount/${PlayerConstant.PLAYER_MAX_RETRIES} en ${waitSeconds}s")

        retryJob = viewModelScope.launch {
            for (remaining in waitSeconds downTo 1) {
                _playerState.update { PlayerUIState.Error(type = type, retrySecondsRemaining = remaining) }
                delay(1000)
            }
            _playerState.update { PlayerUIState.Loading }
            preparePlayerForRetry()
        }
    }

    /**
     * Re-prepara el player tras un error. Si fue un token rechazado, antes vuelve a pedir la URL
     * al CLM para renovar la clave con la que se firma el stoken (si no, se reintentaría con la
     * clave antigua y fallaría siempre). Se re-prepara la misma fuente: el stoken se genera en
     * cada petición, así que basta con la clave nueva y se conservan posición y modo TSTV.
     */
    private suspend fun preparePlayerForRetry() {
        // El player conserva el último error hasta el siguiente prepare()
        val tokenRejected = _player.value?.playerError?.cause is TokenRejectedException
        if (tokenRejected) {
            val result = if (_isTstvMode.value) {
                getTSTVUrlUseCase(liveEventInfo = _liveEventInfo.value)
            } else {
                getPlayableUrlUseCase(_content.value)
            }
            result
                .onSuccess { logger.debug(TAG, "preparePlayerForRetry clave del stoken renovada") }
                .onFailure { logger.error(TAG, "preparePlayerForRetry no se pudo renovar la clave: ${it.message}") }
        }
        withContext(Dispatchers.Main) {
            _player.value?.prepare()
        }
    }

    private fun getInitialContent(): ContentToPlayUI {
        return ContentToPlayUI(
            identifier = ContentIdentifier.VoD(-1),
            imageUrl = "",
            title = "",
            subtitle = "",
            description = "",
            deliveryURL = ""
        )
    }



    fun triggerTSTVMode(previewBar: CustomPreviewBar?, forcePosition: Long? = null) {
        if (_content.value.isLive && _content.value.isTimeshift) {
            shouldRequestPreroll = false
            val progress = forcePosition ?: previewBar?.progress?.toLong() ?: 0
            val timeToJump =
                _liveEventInfo.value?.eventStart?.plusSeconds(progress / 1000)
            val startTSTV = Duration.between(timeToJump, getCurrentDate())
                .toMillis() > PlayerConstant.MILLISECONDS_TO_BE_LIVE && (timeToJump?.isBefore(
                getCurrentDate()
            ) ?: false)

            if (startTSTV) {
                viewModelScope.launch(Dispatchers.IO) {
                    getTSTVUrlUseCase.invoke(liveEventInfo = _liveEventInfo.value)
                        .onSuccess { url ->
                            logger.debug(TAG, "handleScrubStop Success getting TSTV Url, setting it now...")

                            previewBar?.isTstvMode = true
                            previewBar?.setTstvPoint(_liveEventInfo.value?.eventStart?.toDate())
                            tstvInitialPlayPositionMs = progress
                            _isTstvMode.update { true }

                            setPlayerUrls(
                                videoUrl = url,
                                adViewProvider = currentAdViewProvider
                            )

                        }.onFailure {
                            logger.error(TAG, "handleScrubStop Failed to get VAST url, defaulting to Live Url")

                            previewBar?.isTstvMode = false
                            _isTstvMode.update { false }

                            setPlayerUrls(
                                videoUrl = playableUrl,
                                drmUrl = playableLicenseUrl,
                                adViewProvider = currentAdViewProvider
                            )

                        }
                }
            } else {
                logger.debug(TAG, "handleScrubStop Difference is not sufficient to get into TSTV Mode! Still in live...")
                previewBar?.isTstvMode = false
                _isTstvMode.update { false }
                viewModelScope.launch {
                    setPlayerUrls(
                        videoUrl = playableUrl,
                        drmUrl = playableLicenseUrl,
                        adViewProvider = currentAdViewProvider
                    )
                }
            }
        } else {
            logger.debug(TAG, "handleScrubStop No action needed after scrub stop")
        }
    }

    fun setLivePosition (previewBar: CustomPreviewBar?) {
        logger.debug(TAG, "setLivePosition")
        val currentLivePosition = Duration.between(_liveEventInfo.value?.eventStart, getCurrentDate())
            .toMillis()
        triggerTSTVMode(previewBar, forcePosition = currentLivePosition)
    }

    fun showZappingLayer() {
        logger.debug(TAG, "showZappingLayer")
        // La lista guarda una foto de lo que se emitía al construirla. Se rehace al abrirla
        // para que no muestre programas que ya han acabado si se lleva rato en el mismo canal.
        zappingController.updateChannelList(_content.value, viewModelScope)
        zappingController.showZappingLayer(_content.value)
    }

    fun hideZappingLayer() {
        logger.debug(TAG, "hideZappingLayer")
        zappingController.hideZappingLayer()
    }

    fun showZappingNumberDisplay(newDigit: String) {
        zappingController.showZappingNumberDisplay(newDigit)
    }

    fun updateChannelList() {
        logger.debug(TAG, "updateChannelList")
        zappingController.updateChannelList(_content.value, viewModelScope)
    }

    fun findAndPlayChannel(content: ContentEntityUI) {
        zappingController.findAndPlayChannel(content, viewModelScope) {
            initializeWithContent(it)
        }
    }

    fun navigateToChannel(number: String) {
        zappingController.navigateToChannel(number, viewModelScope) {
            initializeWithContent(it)
        }
    }

    fun navigateToNextChannel() {
        zappingController.navigateToNextChannel(_content.value, viewModelScope) {
            initializeWithContent(it)
        }
    }

    fun navigateToPreviousChannel() {
        zappingController.navigateToPreviousChannel(_content.value, viewModelScope) {
            initializeWithContent(it)
        }
    }

    private fun stopPeriodicFunctions() {
        logger.debug(TAG, "stopPeriodicFunctions")
        qosReporter.stopReporting()
        bookmarkTracker.stopTracking()
        heartbeatTracker.stopHeartbeat()
    }

    private fun releasePlayer() {
        logger.debug(TAG, "releasePlayer")
        adsManager.detachPlayer()
        _player.value?.let { qosReporter.unregisterPlayer(it) }
        _player.value?.release()
        _player.value = null
    }

    private fun savePlayProgress() {
        if (_content.value.identifier !is ContentIdentifier.Channel) {
            logger.debug(TAG, "savePlayProgress")
            savePlayProgressUseCase.invoke(
                _content.value.identifier.id.toString(),
                _player.value?.currentPosition ?: 0)
        }
    }

    private fun getPlayProgress() : Long {
        return getPlayProgressUseCase.invoke(
            _content.value.identifier.id
        ).let { progress ->
            logger.debug(TAG, "getPlayProgress, $progress")
            progress
        }
    }

    fun releaseVariables() {
        savePlayProgress()
        retryJob?.cancel()
        stopPeriodicFunctions()
        releasePlayer()
        adsManager.release()
        currentAdViewProvider = null
    }

}
