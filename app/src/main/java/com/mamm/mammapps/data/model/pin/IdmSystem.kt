package com.mamm.mammapps.data.model.pin

/** IDM donde se ha iniciado sesión, con el valor que espera la API de usuario en "sistema". */
enum class IdmSystem(val apiValue: String) {
    MASMEDIA("masmedia"),
    ELIGETV("eligetv"),
    COLOMBIA("colombia")
}
