package bd.cleancity.erp.data
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
@Database(entities=[DashboardTransaction::class,DashboardSettings::class,LedgerCustomer::class,LedgerEntry::class],version=2,exportSchema=true)
abstract class CleanCityDatabase:RoomDatabase(){
 abstract fun cleanCityDao():CleanCityDao
 companion object {
  private val MIGRATION_1_2=object:Migration(1,2){override fun migrate(db:SupportSQLiteDatabase){
   db.execSQL("CREATE TABLE IF NOT EXISTS ledger_customers (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,name TEXT NOT NULL,phone TEXT NOT NULL,monthlyChargePaisa INTEGER NOT NULL,createdAt INTEGER NOT NULL)")
   db.execSQL("CREATE TABLE IF NOT EXISTS ledger_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,customerId INTEGER NOT NULL,entryDate TEXT NOT NULL,entryType TEXT NOT NULL,description TEXT NOT NULL,debitPaisa INTEGER NOT NULL,creditPaisa INTEGER NOT NULL,createdAt INTEGER NOT NULL)")
   db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_entries_customerId ON ledger_entries(customerId)")
  }}
  @Volatile private var INSTANCE:CleanCityDatabase?=null
  fun getInstance(context:Context):CleanCityDatabase=INSTANCE?: synchronized(this){INSTANCE?:Room.databaseBuilder(context.applicationContext,CleanCityDatabase::class.java,"cleancity_offline.db").addMigrations(MIGRATION_1_2).build().also{INSTANCE=it}}
 }
}
