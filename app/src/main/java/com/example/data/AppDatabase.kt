package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [WorkOrderEntity::class, JoineryPositionEntity::class],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workOrderDao(): WorkOrderDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE joinery_positions ADD COLUMN handlePosition TEXT NOT NULL DEFAULT 'Na sredini'"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE joinery_positions ADD COLUMN podstokHeightMm INTEGER NOT NULL DEFAULT 30")
                db.execSQL("ALTER TABLE joinery_positions ADD COLUMN extTopMm INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE joinery_positions ADD COLUMN extBottomMm INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE joinery_positions ADD COLUMN extLeftMm INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE joinery_positions ADD COLUMN extRightMm INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE joinery_positions ADD COLUMN shutterDrive TEXT NOT NULL DEFAULT 'Ručni pogon'")
                db.execSQL("ALTER TABLE joinery_positions ADD COLUMN shutterBoxHeightMm INTEGER NOT NULL DEFAULT 185")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE joinery_positions ADD COLUMN mosquitoNetType TEXT NOT NULL DEFAULT 'Rolo'")
                db.execSQL("ALTER TABLE joinery_positions ADD COLUMN mosquitoNetWings TEXT NOT NULL DEFAULT 'Jednokrilna'")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE joinery_positions ADD COLUMN grilje INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE joinery_positions ADD COLUMN griljaKind TEXT NOT NULL DEFAULT 'Prozorska'")
                db.execSQL("ALTER TABLE joinery_positions ADD COLUMN griljaWings TEXT NOT NULL DEFAULT 'Jednokrilna'")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "stolarija_nalog_db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
