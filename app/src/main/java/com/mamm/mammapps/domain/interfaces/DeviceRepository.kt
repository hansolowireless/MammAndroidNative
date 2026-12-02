package com.mamm.mammapps.domain.interfaces

/** Datos del dispositivo en el que corre la app que afectan a las reglas de negocio. */
interface DeviceRepository {
    fun isTV(): Boolean
}
