package com.example.medicioncloro.model

data class Usuario(
    val id: Long,
    val nombre: String,
    val correo: String,
    val rol: Rol,
    val granjasAsignadas: List<Long> = emptyList(),
    val puntosAsignados: List<Long> = emptyList()
)