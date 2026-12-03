package com.example.medicioncloro.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicionDao {
    @Insert
    suspend fun insertar(medicion: Medicion): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarDesdeServidor(medicion: Medicion): Long

    @Update
    suspend fun actualizar(medicion: Medicion)

    @Delete
    suspend fun eliminar(medicion: Medicion)

    @Query("SELECT * FROM mediciones ORDER BY fechaHora DESC")
    fun observarTodas(): Flow<List<Medicion>>

    @Query("SELECT * FROM mediciones WHERE id = :id")
    suspend fun buscarPorId(id: Int): Medicion?

    @Query("SELECT COUNT(*) FROM mediciones")
    suspend fun contar(): Int

    @Query("SELECT * FROM mediciones WHERE sincronizado = 0 AND registradoPorUserId = :usuarioId ORDER BY id ASC")
    suspend fun obtenerPendientes(usuarioId: Long): List<Medicion>

    @Query("SELECT COUNT(*) FROM mediciones WHERE sincronizado = 0")
    suspend fun contarPendientes(): Int

    @Query("UPDATE mediciones SET sincronizado = 1, idServidor = :idServidor WHERE id = :id AND registradoPorUserId = :usuarioId")
    suspend fun marcarSincronizada(id: Int, usuarioId: Long, idServidor: Long): Int

    @Query(
        """
        UPDATE mediciones SET
            puntoId = :puntoId,
            fechaHora = :fechaHora,
            cloroLibre = :cloroLibre,
            ph = :ph,
            temperatura = :temperatura,
            turbidez = :turbidez,
            estado = :estado,
            observaciones = :observaciones,
            evidenciaUri = :evidenciaUri,
            fechaHoraEnChile = 1
        WHERE id = :id AND registradoPorUserId = :usuarioId AND sincronizado = 0
        """
    )
    suspend fun actualizarPendiente(
        id: Int,
        usuarioId: Long,
        puntoId: Long,
        fechaHora: String,
        cloroLibre: Double,
        ph: Double,
        temperatura: Double?,
        turbidez: Double?,
        estado: String,
        observaciones: String,
        evidenciaUri: String?
    ): Int

    @Query("SELECT * FROM mediciones WHERE idServidor = :idServidor LIMIT 1")
    suspend fun buscarPorIdServidor(idServidor: Long): Medicion?
}