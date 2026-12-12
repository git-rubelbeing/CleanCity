package bd.cleancity.erp.data
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
@Dao
interface CleanCityDao {
 @Query("SELECT * FROM dashboard_transactions WHERE transactionDate BETWEEN :startDate AND :endDate ORDER BY transactionDate DESC, id DESC") fun observeTransactions(startDate:String,endDate:String):Flow<List<DashboardTransaction>>
 @Query("SELECT COALESCE(SUM(amountPaisa),0) FROM dashboard_transactions WHERE transactionDate BETWEEN :startDate AND :endDate AND transactionType='COLLECTION'") fun observeCollectionTotal(startDate:String,endDate:String):Flow<Long>
 @Query("SELECT * FROM dashboard_settings WHERE id=1") fun observeSettings():Flow<DashboardSettings?>
 @Insert suspend fun insertTransaction(transaction:DashboardTransaction):Long
 @Upsert suspend fun upsertSettings(settings:DashboardSettings)
 @Query("DELETE FROM dashboard_transactions WHERE id=:id") suspend fun deleteTransaction(id:Long)
 @Query("SELECT * FROM dashboard_transactions ORDER BY transactionDate DESC,id DESC") suspend fun getAllTransactions():List<DashboardTransaction>
 @Query("SELECT c.id AS id,c.name AS name,c.phone AS phone,c.monthlyChargePaisa AS monthlyChargePaisa,COALESCE(SUM(e.debitPaisa-e.creditPaisa),0) AS balancePaisa FROM ledger_customers c LEFT JOIN ledger_entries e ON e.customerId=c.id GROUP BY c.id ORDER BY balancePaisa DESC,c.name") fun observeCustomerBalances():Flow<List<CustomerBalance>>
 @Query("SELECT COALESCE(SUM(debitPaisa-creditPaisa),0) FROM ledger_entries") fun observeTotalDue():Flow<Long>
 @Insert suspend fun insertCustomer(customer:LedgerCustomer):Long
 @Insert suspend fun insertLedgerEntry(entry:LedgerEntry):Long
 @Query("SELECT * FROM ledger_entries WHERE customerId=:customerId ORDER BY entryDate DESC,id DESC") fun observeLedger(customerId:Long):Flow<List<LedgerEntry>>
}
