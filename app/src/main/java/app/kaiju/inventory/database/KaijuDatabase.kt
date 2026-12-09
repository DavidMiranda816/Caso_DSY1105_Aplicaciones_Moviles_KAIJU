package app.kaiju.inventory.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.kaiju.inventory.model.Movimiento
import app.kaiju.inventory.model.Producto

@Database(entities = [Producto::class, Movimiento::class], version = 3, exportSchema = false)
abstract class KaijuDatabase : RoomDatabase() {
    abstract fun productoDao(): ProductoDao
    abstract fun movimientoDao(): MovimientoDao

    companion object {
        @Volatile private var instancia: KaijuDatabase? = null

        val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE movimientos ADD COLUMN stockResultante INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun obtenerInstancia(contexto: Context): KaijuDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    contexto.applicationContext, KaijuDatabase::class.java, "kaiju.db"
                )
                    .addMigrations(MIGRACION_2_3)
                    .build()
                    .also { instancia = it }
            }
    }
}