package com.example.medicioncloro.model

/** Condiciones actuales obtenidas de la API externa Open-Meteo. */
data class Clima(
    val temperatura: Double,
    val humedad: Int,
    val descripcion: String
)

/** Traduce los códigos WMO de Open-Meteo a texto en español. */
fun descripcionClima(codigo: Int): String = when (codigo) {
    0 -> "Despejado"
    1 -> "Mayormente despejado"
    2 -> "Parcialmente nublado"
    3 -> "Nublado"
    45, 48 -> "Niebla"
    in 51..57 -> "Llovizna"
    in 61..67 -> "Lluvia"
    in 71..77 -> "Nieve"
    in 80..82 -> "Chubascos"
    in 85..86 -> "Nevadas"
    95 -> "Tormenta eléctrica"
    in 96..99 -> "Granizo"
    else -> "Sin datos"
}
