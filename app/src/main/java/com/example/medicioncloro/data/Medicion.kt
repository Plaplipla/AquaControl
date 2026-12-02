package com.example.medicioncloro.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import java.util.UUID

enum class EstadoMedicion { NORMAL, ADVERTENCIA, CRITICO }

@Entity(
    tableName = "mediciones",
    indices = [
        Index(value = ["clientRequestId"], unique = true),
        Index(value = ["idServidor"], unique = true)
    ]
)
data class Medicion(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val puntoId: Long,
    val cloroLibre: Double,
    val ph: Double,
    val temperatura: Double,
    val turbidez: Double = 0.0,
    val fechaHora: String,
    val estado: EstadoMedicion,
    val observaciones: String = "",
    val registradoPor: String = "",
    val evidenciaUri: String? = null,
    val fechaHoraEnChile: Boolean = true,
    val sincronizado: Boolean = false,
    @ColumnInfo(defaultValue = "''")
    val clientRequestId: String = UUID.randomUUID().toString(),
    val registradoPorUserId: Long? = null,
    val idServidor: Long? = null
)