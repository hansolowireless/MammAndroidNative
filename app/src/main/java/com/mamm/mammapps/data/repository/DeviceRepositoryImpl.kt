package com.mamm.mammapps.data.repository

import com.mamm.mammapps.data.di.IsTVQualifier
import com.mamm.mammapps.domain.interfaces.DeviceRepository
import javax.inject.Inject

class DeviceRepositoryImpl @Inject constructor(
    @IsTVQualifier private val isTelevision: Boolean
) : DeviceRepository {

    override fun isTV(): Boolean = isTelevision
}
