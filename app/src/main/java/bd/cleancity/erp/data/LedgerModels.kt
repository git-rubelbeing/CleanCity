package bd.cleancity.erp.data
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName="ledger_customers")
data class LedgerCustomer(@PrimaryKey(autoGenerate=true) val id:Long=0,val name:String,val phone:String,val monthlyChargePaisa:Long,val createdAt:Long=System.currentTimeMillis(),val customerType:String="HOUSEHOLD",val isActive:Boolean=true,val createdAt:Long=0)
@Entity(tableName="ledger_entries", indices=[androidx.room.Index("customerId")])
data class LedgerEntry(@PrimaryKey(autoGenerate=true) val id:Long=0,val customerId:Long,val entryDate:String,val entryType:String,val description:String,val debitPaisa:Long=0,val creditPaisa:Long=0,val createdAt:Long=System.currentTimeMillis())
data class CustomerBalance(val id:Long,val name:String,val phone:String,val monthlyChargePaisa:Long,val balancePaisa:Long,val customerType:String="HOUSEHOLD",val isActive:Boolean=true)
