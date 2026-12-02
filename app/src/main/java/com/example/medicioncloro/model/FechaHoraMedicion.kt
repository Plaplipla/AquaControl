package com.example.medicioncloro.model

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale

private val zonaChile = ZoneId.of("America/Santiago")
private val formatoChile = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm", Locale("es", "CL"))
    .withResolverStyle(ResolverStyle.STRICT)
private val formatoAlmacenamiento =
    DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm", Locale.ROOT)
private val formatoAlmacenamientoConSegundos = DateTimeFormatterBuilder()
    .appendPattern("uuuu-MM-dd HH:mm")
    .optionalStart()
    .appendPattern(":ss")
    .optionalEnd()
    .toFormatter(Locale.ROOT)
    .withResolverStyle(ResolverStyle.STRICT)

fun parsearFechaHoraMedicion(texto: String): LocalDateTime? {
    val textoNormalizado = texto.trim().replace('T', ' ')
    return try {
        LocalDateTime.parse(texto.trim(), formatoChile)
    } catch (_: DateTimeParseException) {
        try {
            LocalDateTime.parse(textoNormalizado, formatoAlmacenamientoConSegundos)
        } catch (_: DateTimeParseException) {
            null
        }
    }
}

fun formatearFechaHoraMedicion(texto: String): String =
    parsearFechaHoraMedicion(texto)?.format(formatoChile) ?: texto

fun formatearFechaHoraChile(fechaHora: LocalDateTime): String =
    fechaHora.format(formatoChile)

fun fechaHoraPendienteEnChile(
    texto: String,
    yaEstaEnChile: Boolean,
    zonaDispositivo: ZoneId = ZoneId.systemDefault()
): LocalDateTime? {
    val fechaGuardada = parsearFechaHoraMedicion(texto) ?: return null
    if (yaEstaEnChile) return fechaGuardada

    return fechaGuardada.atZone(zonaDispositivo)
        .withZoneSameInstant(zonaChile)
        .toLocalDateTime()
}

fun formatearFechaPendienteChile(texto: String, yaEstaEnChile: Boolean): String =
    fechaHoraPendienteEnChile(texto, yaEstaEnChile)?.let(::formatearFechaHoraChile)
        ?: formatearFechaHoraMedicion(texto)

fun ahoraEnChile(): LocalDateTime = LocalDateTime.now(zonaChile)

fun fechaHoraChileParaGuardar(fechaHora: LocalDateTime): String =
    fechaHora.format(formatoAlmacenamiento)

fun fechaHoraActualChileParaGuardar(): String =
    fechaHoraChileParaGuardar(LocalDateTime.now(zonaChile))
