package com.example.medicioncloro.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.medicioncloro.data.AuthRepository
import com.example.medicioncloro.data.ClimaRepository
import com.example.medicioncloro.data.MedicionRepository
import com.example.medicioncloro.data.PreferenciasRepository

class ViewModelFactory(
    private val medicionRepository: MedicionRepository,
    private val preferenciasRepository: PreferenciasRepository,
    private val authRepository: AuthRepository,
    private val climaRepository: ClimaRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(SessionViewModel::class.java) ->
                SessionViewModel(preferenciasRepository, authRepository) as T
            modelClass.isAssignableFrom(MedicionViewModel::class.java) ->
                MedicionViewModel(medicionRepository, climaRepository) as T
            modelClass.isAssignableFrom(RegistroMedicionViewModel::class.java) ->
                RegistroMedicionViewModel(medicionRepository) as T
            modelClass.isAssignableFrom(UsuariosAdminViewModel::class.java) ->
                UsuariosAdminViewModel(authRepository, medicionRepository) as T
            else -> throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
        }
    }
}