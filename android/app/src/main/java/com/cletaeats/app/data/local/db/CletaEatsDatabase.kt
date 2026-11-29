package com.cletaeats.app.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.cletaeats.app.data.local.dao.CartDao
import com.cletaeats.app.data.local.entities.CartItemEntity

/**
 * Base de datos local (Room). Guarda el carrito para que sobreviva a rotaciones y cierres de la app.
 * El catálogo y los pedidos siempre se leen del servidor: precios, disponibilidad y estados cambian.
 *
 * Versión 2: la versión 1 era de la app anterior (combos y pedidos sin conexión). Al actualizar se
 * recrea la base; solo se pierde el carrito que hubiera quedado guardado.
 */
@Database(entities = [CartItemEntity::class], version = 2, exportSchema = false)
abstract class CletaEatsDatabase : RoomDatabase() {
    abstract fun cartDao(): CartDao

    companion object {
        @Volatile private var INSTANCE: CletaEatsDatabase? = null

        fun getDatabase(context: Context): CletaEatsDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(context.applicationContext, CletaEatsDatabase::class.java, "cletaeats_db")
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
