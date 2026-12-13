package bd.cleancity.erp.data
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import androidx.room.Update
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
 @Query("SELECT c.id AS id,c.name AS name,c.phone AS phone,c.monthlyChargePaisa AS monthlyChargePaisa,COALESCE(SUM(e.debitPaisa-e.creditPaisa),0) AS balancePaisa,c.customerType AS customerType,c.isActive AS isActive,c.createdAt AS createdAt FROM ledger_customers c LEFT JOIN ledger_entries e ON e.customerId=c.id GROUP BY c.id ORDER BY balancePaisa DESC,c.name") fun observeCustomerBalances():Flow<List<CustomerBalance>>
 @Query("SELECT COALESCE(SUM(debitPaisa-creditPaisa),0) FROM ledger_entries") fun observeTotalDue():Flow<Long>
 @Query("SELECT COALESCE(SUM(debitPaisa),0) FROM ledger_entries") fun observeTotalDebit():Flow<Long>
 @Query("SELECT COALESCE(SUM(creditPaisa),0) FROM ledger_entries") fun observeTotalCredit():Flow<Long>
 @Query("SELECT * FROM ledger_entries ORDER BY entryDate DESC,id DESC LIMIT 12") fun observeRecentLedger():Flow<List<LedgerEntry>>
 @Query("SELECT * FROM ledger_entries WHERE entryDate BETWEEN :startDate AND :endDate ORDER BY entryDate DESC,id DESC") fun observeLedgerEntriesBetween(startDate:String,endDate:String):Flow<List<LedgerEntry>>
 @Update suspend fun updateLedgerEntry(entry:LedgerEntry)
 @Insert suspend fun insertCustomer(customer:LedgerCustomer):Long
 @Update suspend fun updateCustomer(customer:LedgerCustomer)
 @Insert suspend fun insertLedgerEntry(entry:LedgerEntry):Long
 @Query("SELECT * FROM ledger_entries WHERE customerId=:customerId ORDER BY entryDate DESC,id DESC") fun observeLedger(customerId:Long):Flow<List<LedgerEntry>>
 @Query("SELECT COUNT(*) FROM ledger_entries WHERE customerId=:customerId AND entryType='MONTHLY_BILL' AND description LIKE :monthKey") suspend fun countMonthlyBill(customerId:Long,monthKey:String):Int
 @Query("SELECT * FROM ledger_customers WHERE isActive=1 ORDER BY id") suspend fun getActiveCustomers():List<LedgerCustomer>
 @Query("SELECT COUNT(*) FROM ledger_customers") suspend fun countCustomers():Int
 @Query("DELETE FROM ledger_entries WHERE customerId IN (SELECT id FROM ledger_customers WHERE name LIKE 'DEMO • %')") suspend fun deleteDemoLedgerEntries()
 @Query("DELETE FROM ledger_customers WHERE name LIKE 'DEMO • %'") suspend fun deleteDemoCustomers()
 @androidx.room.Transaction suspend fun deleteDemoSeedData() { deleteDemoLedgerEntries(); deleteDemoCustomers() }
 @Query("SELECT * FROM ledger_customers WHERE phone=:phone LIMIT 1") suspend fun findCustomerByPhone(phone:String):LedgerCustomer?
 @Query("SELECT COUNT(*) FROM ledger_entries WHERE customerId=:customerId AND entryType=:entryType AND description=:description") suspend fun countLedgerEntry(customerId:Long,entryType:String,description:String):Int
 @Query("SELECT * FROM operation_records WHERE module=:module ORDER BY recordDate DESC,id DESC") fun observeOperations(module:String):Flow<List<OperationRecord>>
 @Insert suspend fun insertOperation(record:OperationRecord):Long
 @Update suspend fun updateOperation(record:OperationRecord)
 @Query("DELETE FROM operation_records WHERE id=:id") suspend fun deleteOperation(id:Long)
}
