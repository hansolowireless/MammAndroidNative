package com.mamm.mammapps.data.model.pin

import com.google.gson.annotations.SerializedName

data class SetPinRequest(
    // Texto de 4 cifras: "0123" conserva el 0
    @SerializedName("pinparental") val pinParental: String
)
