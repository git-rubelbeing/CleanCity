package bd.cleancity.erp.data
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "dashboard_transactions")
data class DashboardTransaction(
 @PrimaryKey(autoGenerate = true) val id: Long = 0,
 val transactionDate: String,
 val description: String,
 val amountPaisa: Long,
 val transactionType: String = "COLLECTION",
 val createdAt: Long = System.currentTimeMillis()
)
@Entity(tableName = "dashboard_settings")
data class DashboardSettings(
 @PrimaryKey val id: Int = 1,
 val dashboardTitle: String = "CleanCity Dashboard",
 val monthlyTargetPaisa: Long = 15000000L,
 val notificationsEnabled: Boolean = true
)
