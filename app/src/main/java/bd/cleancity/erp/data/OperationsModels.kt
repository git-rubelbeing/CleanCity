package bd.cleancity.erp.data
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "operation_records", indices = [androidx.room.Index(value = ["module", "recordDate"])])
data class OperationRecord(@PrimaryKey(autoGenerate = true) val id: Long = 0,val module: String,val title: String,val details: String = "",val status: String = "PLANNED",val recordDate: String,val createdAt: Long = System.currentTimeMillis(),val updatedAt: Long = System.currentTimeMillis())
