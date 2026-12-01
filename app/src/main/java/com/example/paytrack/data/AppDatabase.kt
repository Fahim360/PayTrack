package com.example.paytrack.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PayrollConfigEntity::class,
        PayslipEntity::class,
        AttendanceDayEntity::class,
        TransactionEntity::class,
        SalaryRevisionEntity::class,
        SyncMetadataEntity::class,
        PendingDeletedPayslipEntity::class,
        PendingDeletedRevisionEntity::class,
        MonthlyAdjustmentEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun payslipDao(): PayslipDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS salary_revisions (
                        effectiveMonthOrder INTEGER NOT NULL PRIMARY KEY,
                        effectiveLabel TEXT NOT NULL,
                        basicSalary REAL NOT NULL,
                        houseRent REAL NOT NULL,
                        medicalAllowance REAL NOT NULL,
                        otherFixedAllowance REAL NOT NULL,
                        otDivisor REAL NOT NULL,
                        customOtRate REAL NOT NULL,
                        transportRate REAL NOT NULL,
                        foodRate REAL NOT NULL,
                        note TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_metadata (
                        id INTEGER NOT NULL PRIMARY KEY,
                        hasPendingChanges INTEGER NOT NULL,
                        lastSyncedAtMillis INTEGER NOT NULL,
                        lastSyncedUserId TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pending_deleted_payslips (
                        monthOrder INTEGER NOT NULL PRIMARY KEY
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pending_deleted_revisions (
                        effectiveMonthOrder INTEGER NOT NULL PRIMARY KEY
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS monthly_adjustments (
                        monthOrder INTEGER NOT NULL PRIMARY KEY,
                        bonusAmount REAL NOT NULL,
                        bonusLabel TEXT NOT NULL,
                        advanceAmount REAL NOT NULL,
                        advanceLabel TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("ALTER TABLE payslips ADD COLUMN oneTimeBonus REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE payslips ADD COLUMN oneTimeBonusLabel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE payslips ADD COLUMN advanceDeduction REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE payslips ADD COLUMN advanceLabel TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE payroll_config ADD COLUMN companyId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE payroll_config ADD COLUMN section TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE payroll_config ADD COLUMN payGroup TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "paytrack_consumer_v4.db"
                )
                    .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
