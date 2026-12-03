package com.example.crocanti_chiken_s5.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "operaciones_pendientes")
data class OperacionPendiente(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val tipo: String,
    val pedidoId: Int = 0,
    val payloadJson: String = "",
    val estado: String = "PENDIENTE",
    val creadoEn: Long = System.currentTimeMillis()
)
