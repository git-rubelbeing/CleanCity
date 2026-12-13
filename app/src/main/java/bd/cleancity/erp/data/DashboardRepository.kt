package bd.cleancity.erp.data
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.math.BigDecimal
class DashboardRepository(private val dao: CleanCityDao) {
 private val fmt = DateTimeFormatter.ISO_LOCAL_DATE
 fun transactionsFor(start: LocalDate, end: LocalDate): Flow<List<DashboardTransaction>> = dao.observeTransactions(start.format(fmt), end.format(fmt))
 fun collectionTotalFor(start: LocalDate, end: LocalDate): Flow<Long> = dao.observeCollectionTotal(start.format(fmt), end.format(fmt))
 fun observeSettings(): Flow<DashboardSettings?> = dao.observeSettings()
 suspend fun saveCollection(date: LocalDate, description: String, amountTaka: String) {
  require(description.isNotBlank()) { "বিবরণ লিখুন" }
  val amount = amountTaka.toBigDecimalOrNull() ?: error("সঠিক টাকার পরিমাণ লিখুন")
  require(amount > BigDecimal.ZERO) { "টাকার পরিমাণ শূন্যের বেশি হতে হবে" }
  dao.insertTransaction(DashboardTransaction(transactionDate=date.format(fmt), description=description.trim(), amountPaisa=amount.multiply(BigDecimal(100)).longValueExact()))
 }
 suspend fun updateSettings(title: String, targetTaka: String, notifications: Boolean) {
  require(title.isNotBlank()) { "ড্যাশবোর্ডের নাম লিখুন" }
  val target = targetTaka.toBigDecimalOrNull() ?: error("সঠিক টার্গেট লিখুন")
  require(target > BigDecimal.ZERO) { "টার্গেট শূন্যের বেশি হতে হবে" }
  dao.upsertSettings(DashboardSettings(dashboardTitle=title.trim(), monthlyTargetPaisa=target.multiply(BigDecimal(100)).longValueExact(), notificationsEnabled=notifications))
 }
 suspend fun deleteTransaction(id: Long) = dao.deleteTransaction(id)
 suspend fun exportCsv(): String = buildString {
  append("date,description,amount_taka,type\n")
  dao.getAllTransactions().forEach { row ->
   val amount=BigDecimal(row.amountPaisa).divide(BigDecimal(100)).toPlainString()
   append("\"").append(row.transactionDate).append("\",\"").append(row.description.replace("\"", "\"\"")).append("\",").append(amount).append(",").append(row.transactionType).append("\n")
  }
 }
 suspend fun importCsv(csv: String): Int {
  val lines=csv.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
  val data=lines.dropWhile { it.startsWith("date,",true) || it.startsWith("তারিখ,") }
  val rows=data.map { line ->
   val c=parseCsv(line); require(c.size>=3) { "প্রতি লাইনে তারিখ, বিবরণ ও পরিমাণ দিন" }
   val date=LocalDate.parse(c[0],fmt); val amount=c[2].toBigDecimalOrNull() ?: error("CSV-তে ভুল টাকার পরিমাণ")
   require(c[1].isNotBlank() && amount>BigDecimal.ZERO) { "CSV-তে খালি বিবরণ বা অবৈধ পরিমাণ" }
   DashboardTransaction(transactionDate=date.format(fmt),description=c[1],amountPaisa=amount.multiply(BigDecimal(100)).longValueExact())
  }
  rows.forEach { dao.insertTransaction(it) }; return rows.size
 }
 private fun parseCsv(line:String):List<String> {
  val out=mutableListOf<String>(); val cell=StringBuilder(); var quoted=false; var i=0
  while(i<line.length) { val ch=line[i]; if(ch=='"') { if(quoted && i+1<line.length && line[i+1]=='"') { cell.append('"'); i++ } else quoted=!quoted }
   else if(ch==',' && !quoted) { out.add(cell.toString()); cell.clear() } else cell.append(ch); i++ }
  require(!quoted) { "CSV quotation অসম্পূর্ণ" }; out.add(cell.toString()); return out
 }
}
