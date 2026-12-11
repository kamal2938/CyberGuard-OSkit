package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "scan_logs")
data class ScanLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scanId: String,
    val timestamp: String,
    val statusText: String,
    val ipAddress: String,
    val ispName: String,
    val tunnelCheck: String,
    val backdoorPorts: String,
    val dnsIntegrity: String,
    val hardwareState: String,
    val filesScanned: Int,
    val malwareHits: Int,
    val threatList: String,
    val healthScore: Int = 100,
    val ramUsagePct: Int = 0,
    val storageUsagePct: Int = 0,
    val batteryTempC: String = "N/A",
    val batteryVoltageMv: Int = 0,
    val uptimeHours: String = "0h",
    val healthSummary: String = "",
    val hangDiagnosis: String = "No hang issues detected",
    val actionableFix: String = "System running optimally",
    val telegramStatus: String,
    val rawLogEntry: String,
    val createdAt: Long = System.currentTimeMillis(),
    val advisoryList: String = "NONE",
    val appsAuditedCount: Int = 0,
    val sideloadedAppsCount: Int = 0,
    val openPortsCount: Int = 0,
    val detectedAppsJson: String = "[]",
    val moduleBreakdownJson: String = "[]"
)

@Entity(tableName = "finance_transactions")
data class FinanceTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "INCOME" or "EXPENSE"
    val amount: Double,
    val category: String,
    val paymentMethod: String, // "Cash", "Bank", "bKash/Nagad"
    val dateStr: String, // "yyyy-MM-dd"
    val monthStr: String, // "yyyy-MM"
    val note: String,
    val syncStatus: String = "LOCAL", // "SYNCED", "PENDING", "LOCAL"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "finance_budgets")
data class FinanceBudgetEntity(
    @PrimaryKey val category: String,
    val monthlyLimit: Double,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "finance_custom_categories")
data class FinanceCustomCategoryEntity(
    @PrimaryKey val name: String,
    val type: String, // "INCOME" or "EXPENSE"
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface ScanLogDao {
    @Query("SELECT * FROM scan_logs ORDER BY createdAt DESC, id DESC")
    fun getAllLogs(): Flow<List<ScanLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ScanLogEntity)

    @Query("DELETE FROM scan_logs")
    suspend fun clearAllLogs()
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM finance_transactions ORDER BY dateStr DESC, createdAt DESC, id DESC")
    fun getAllTransactions(): Flow<List<FinanceTransactionEntity>>

    @Query("SELECT * FROM finance_transactions ORDER BY dateStr DESC, createdAt DESC, id DESC")
    suspend fun getAllTransactionsOnce(): List<FinanceTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(transaction: FinanceTransactionEntity): Long

    @Query("UPDATE finance_transactions SET syncStatus = :status WHERE id = :id")
    suspend fun updateTransactionSyncStatus(id: Long, status: String)

    @Query("DELETE FROM finance_transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("SELECT * FROM finance_budgets ORDER BY category ASC")
    fun getAllBudgets(): Flow<List<FinanceBudgetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudget(budget: FinanceBudgetEntity)

    @Query("DELETE FROM finance_budgets WHERE category = :category")
    suspend fun deleteBudget(category: String)

    @Query("SELECT * FROM finance_custom_categories ORDER BY createdAt ASC")
    fun getAllCustomCategories(): Flow<List<FinanceCustomCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomCategory(category: FinanceCustomCategoryEntity)
}

@Database(
    entities = [
        ScanLogEntity::class,
        FinanceTransactionEntity::class,
        FinanceBudgetEntity::class,
        FinanceCustomCategoryEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class CyberGuardDatabase : RoomDatabase() {
    abstract fun scanLogDao(): ScanLogDao
    abstract fun financeDao(): FinanceDao

    companion object {
        @Volatile
        private var INSTANCE: CyberGuardDatabase? = null

        fun getInstance(context: Context): CyberGuardDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CyberGuardDatabase::class.java,
                    "cyberguard_edr.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
