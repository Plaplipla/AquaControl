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
    version = 2,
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
                ).addMigrations(MIGRATION_1_2).build()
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
    }
}