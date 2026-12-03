package com.example.crocanti_chiken_s5.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.crocanti_chiken_s5.data.local.dao.OperacionDao
import com.example.crocanti_chiken_s5.data.local.dao.PedidoDao
import com.example.crocanti_chiken_s5.data.local.entities.OperacionPendiente
import com.example.crocanti_chiken_s5.data.local.entities.PedidoAsignado

@Database(
    entities = [PedidoAsignado::class, OperacionPendiente::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pedidoDao(): PedidoDao
    abstract fun operacionDao(): OperacionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDB(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "crocanti_repartidor_db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
