package com.example.crocanti_chiken_s5.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.crocanti_chiken_s5.data.local.entities.PedidoAsignado
import kotlinx.coroutines.flow.Flow

@Dao
interface PedidoDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodos(pedidos: List<PedidoAsignado>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(pedido: PedidoAsignado)

    @Query("SELECT * FROM pedidos_asignados ORDER BY idRemoto DESC")
    fun observarTodos(): Flow<List<PedidoAsignado>>

    @Query("SELECT * FROM pedidos_asignados WHERE idRemoto = :id LIMIT 1")
    suspend fun obtenerPorId(id: Int): PedidoAsignado?

    @Query("UPDATE pedidos_asignados SET estado = :estado, pagoEstado = COALESCE(:pagoEstado, pagoEstado) WHERE idRemoto = :id")
    suspend fun actualizarEstado(id: Int, estado: String, pagoEstado: String? = null)

    @Query("DELETE FROM pedidos_asignados WHERE idRemoto NOT IN (:ids)")
    suspend fun eliminarLosQueNoEstan(ids: List<Int>)

    @Query("DELETE FROM pedidos_asignados")
    suspend fun eliminarTodos()
}
