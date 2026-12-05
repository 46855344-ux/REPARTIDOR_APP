package com.example.crocanti_chiken_s5.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.crocanti_chiken_s5.data.local.entities.OperacionPendiente
import kotlinx.coroutines.flow.Flow

@Dao
interface OperacionDao {
    @Insert
    suspend fun insertar(operacion: OperacionPendiente): Long

    @Query("SELECT * FROM operaciones_pendientes WHERE estado = 'PENDIENTE' ORDER BY id ASC")
    suspend fun obtenerPendientes(): List<OperacionPendiente>

    @Query("SELECT COUNT(*) FROM operaciones_pendientes WHERE estado = 'PENDIENTE'")
    fun observarPendientes(): Flow<Int>

    @Query("SELECT * FROM operaciones_pendientes WHERE pedidoId = :pedidoId AND estado = 'ERROR' ORDER BY id DESC LIMIT 1")
    suspend fun obtenerErrorPorPedido(pedidoId: Int): OperacionPendiente?

    @Query("DELETE FROM operaciones_pendientes WHERE pedidoId = :pedidoId AND estado = 'ERROR'")
    suspend fun limpiarErroresPorPedido(pedidoId: Int)

    @Query("UPDATE operaciones_pendientes SET estado = :estado WHERE id = :id")
    suspend fun actualizarEstado(id: Long, estado: String)

    @Query("DELETE FROM operaciones_pendientes WHERE estado = 'SINCRONIZADA'")
    suspend fun limpiarSincronizadas()
}
