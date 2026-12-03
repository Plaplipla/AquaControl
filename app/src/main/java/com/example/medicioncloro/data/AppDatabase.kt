package com.example.medicioncloro.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Medicion::class, Alerta::class, Desviacion::class],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun medicionDao(): MedicionDao
    abstract fun alertaDao(): AlertaDao
    abstract fun desviacionDao(): DesviacionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mediciones_db"
                ).addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5
                ).build()
                INSTANCE = instance
                instance
            }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE mediciones ADD COLUMN registradoPorUserId INTEGER")
                database.execSQL("ALTER TABLE mediciones ADD COLUMN clientRequestId TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE mediciones ADD COLUMN idServidor INTEGER")
                database.execSQL(
                    "UPDATE mediciones SET clientRequestId = lower(hex(randomblob(16))) " +
                        "WHERE clientRequestId = ''"
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX index_mediciones_clientRequestId " +
                        "ON mediciones(clientRequestId)"
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX index_mediciones_idServidor ON mediciones(idServidor)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("DELETE FROM alertas")
                database.execSQL("DELETE FROM desviaciones")
                database.execSQL("DELETE FROM mediciones")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE mediciones ADD COLUMN fechaHoraEnChile INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE mediciones_nueva (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        puntoId INTEGER NOT NULL,
                        cloroLibre REAL NOT NULL,
                        ph REAL NOT NULL,
                        temperatura REAL,
                        turbidez REAL,
                        fechaHora TEXT NOT NULL,
                        estado TEXT NOT NULL,
                        observaciones TEXT NOT NULL,
                        registradoPor TEXT NOT NULL,
                        evidenciaUri TEXT,
                        fechaHoraEnChile INTEGER NOT NULL,
                        sincronizado INTEGER NOT NULL,
                        clientRequestId TEXT NOT NULL DEFAULT '',
                        registradoPorUserId INTEGER,
                        idServidor INTEGER
                    )
                    """.trimIndent()
                )
                database.execSQL(
                    """
                    INSERT INTO mediciones_nueva (
                        id, puntoId, cloroLibre, ph, temperatura, turbidez, fechaHora,
                        estado, observaciones, registradoPor, evidenciaUri, fechaHoraEnChile,
                        sincronizado, clientRequestId, registradoPorUserId, idServidor
                    )
                    SELECT
                        id, puntoId, cloroLibre, ph, temperatura, turbidez, fechaHora,
                        estado, observaciones, registradoPor, evidenciaUri, fechaHoraEnChile,
                        sincronizado, clientRequestId, registradoPorUserId, idServidor
                    FROM mediciones
                    """.trimIndent()
                )
                database.execSQL("DROP TABLE mediciones")
                database.execSQL("ALTER TABLE mediciones_nueva RENAME TO mediciones")
                database.execSQL(
                    "CREATE UNIQUE INDEX index_mediciones_clientRequestId ON mediciones(clientRequestId)"
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX index_mediciones_idServidor ON mediciones(idServidor)"
                )
            }
        }
    }
}