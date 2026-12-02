package com.mamm.mammapps.data.di

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.provider.Settings
import androidx.core.content.ContextCompat
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton

// DeviceQualifiers.kt
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IsTVQualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DeviceTypeQualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ChromecastDeviceTypeQualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DeviceSerialQualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DeviceModelQualifier

@Module
@InstallIn(SingletonComponent::class)
object DeviceModule {

    // Único sitio que decide si es TV: el tipo de dispositivo no cambia durante la ejecución
    @Provides
    @Singleton
    @IsTVQualifier
    fun provideIsTV(@ApplicationContext context: Context): Boolean {
        val uiModeManager = ContextCompat.getSystemService(context, UiModeManager::class.java)
        return uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    }

    @Provides
    @DeviceTypeQualifier
    fun provideDeviceType(@IsTVQualifier isTV: Boolean): String {
        return if (isTV) "504" else "154"
    }

    @Provides
    @ChromecastDeviceTypeQualifier
    fun provideChromecastDeviceType(): String {
        return "550"
    }

    @Provides
    @DeviceSerialQualifier
    fun provideDeviceSerial(@ApplicationContext context: Context): String {
        return Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: "unknown_device"
    }

    @Provides
    @DeviceModelQualifier
    fun provideDeviceModel(): String {
        return android.os.Build.MODEL
    }

}
