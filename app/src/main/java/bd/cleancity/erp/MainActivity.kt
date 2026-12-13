package bd.cleancity.erp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import bd.cleancity.erp.data.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Teal = Color(0xFF0F766E)
private val Mint = Color(0xFFCCFBF1)
private val Page = Color(0xFFF0FDFA)
private val Ink = Color(0xFF111827)
private val Muted = Color(0xFF6B7280)
private val Line = Color(0xFFE2E8F0)
private val Red = Color(0xFFDC2626)
private val Green = Color(0xFF15803D)
private val money: NumberFormat = NumberFormat.getNumberInstance(Locale("en", "BD"))
private enum class Screen { HOME, CUSTOMERS, CUSTOMER_DETAIL, BILLING, PAYMENT, COLLECTION, COMPLAINTS, MORE, OPERATIONS }
private data class ModuleLink(val title: String, val subtitle: String, val glyph: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CleanCityApp() }
    }
}

@Composable
private fun CleanCityApp() {
    val context = LocalContext.current
    val dao = remember { CleanCityDatabase.getInstance(context).cleanCityDao() }
    val scope = rememberCoroutineScope()
    val customers by dao.observeCustomerBalances().collectAsState(initial = emptyList())
    val totalDue by dao.observeTotalDue().collectAsState(initial = 0L)
    val totalDebit by dao.observeTotalDebit().collectAsState(initial = 0L)
    val totalCredit by dao.observeTotalCredit().collectAsState(initial = 0L)
    val recentLedger by dao.observeRecentLedger().collectAsState(initial = emptyList())
    var screen by remember { mutableStateOf(Screen.HOME) }
    var selected by remember { mutableStateOf<CustomerBalance?>(null) }
    val selectedLedger by dao.observeLedger(selected?.id ?: -1L).collectAsState(initial = emptyList())
    var showEdit by remember { mutableStateOf(false) }
    var activeModule by remember { mutableStateOf("COLLECTION") }
    val operationRecords by dao.observeOperations(activeModule).collectAsState(initial = emptyList())
    var showOperationEditor by remember { mutableStateOf(false) }
    var editingOperation by remember { mutableStateOf<OperationRecord?>(null) }
    LaunchedEffect(dao) { runCatching { seedJuneToDecemberDemoData(dao); generateMonthlyBills(dao) } }
    LaunchedEffect(screen) {
        if (screen == Screen.COLLECTION) activeModule = "COLLECTION"
        if (screen == Screen.COMPLAINTS) activeModule = "COMPLAINTS"
    }
    var showAdd by remember { mutableStateOf(false) }
    var showPayment by remember { mutableStateOf(false) }
    var paymentAmount by remember { mutableStateOf("") }
    var paymentNote by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }

    MaterialTheme(colorScheme = lightColorScheme(primary = Teal, onPrimary = Color.White, background = Page, surface = Color.White, onSurface = Ink, secondary = Teal)) {
        Scaffold(
            containerColor = Page,
            bottomBar = { BottomNavigation(screen) { screen = it } }
        ) { insets ->
            when (screen) {
                Screen.HOME -> DashboardScreen(customers, totalDue, totalDebit, totalCredit, recentLedger, notice, Modifier.padding(insets),
                    onAdd = { showAdd = true },
                    onCustomer = { selected = it; screen = Screen.CUSTOMER_DETAIL },
                    onNavigate = { screen = it })
                Screen.CUSTOMERS -> CustomerListScreen(customers, Modifier.padding(insets),
                    onAdd = { showAdd = true }, onCustomer = { selected = it; screen = Screen.CUSTOMER_DETAIL })
                Screen.CUSTOMER_DETAIL -> CustomerDetailScreen(selected, selectedLedger, Modifier.padding(insets),
                    onBack = { screen = Screen.CUSTOMERS },
                    onPayment = { paymentAmount = ""; paymentNote = ""; showPayment = true }, onEdit = { showEdit = true })
                Screen.BILLING -> BillingScreen(customers, dao, Modifier.padding(insets),
                    onReceive = { selected = it; paymentAmount = ""; paymentNote = ""; showPayment = true })
                Screen.PAYMENT -> PaymentLanding(customers, Modifier.padding(insets),
                    onSelect = { selected = it; paymentAmount = ""; paymentNote = ""; showPayment = true })
                Screen.COLLECTION -> OperationsListScreen("COLLECTION", "বর্জ্য সংগ্রহ", "Waste Collection", operationRecords, Modifier.padding(insets),
                    onAdd = { editingOperation = null; showOperationEditor = true },
                    onEdit = { editingOperation = it; showOperationEditor = true },
                    onStatus = { item, status -> scope.launch { dao.updateOperation(item.copy(status = status, updatedAt = System.currentTimeMillis())) } },
                    onDelete = { item -> scope.launch { dao.deleteOperation(item.id) } })
                Screen.COMPLAINTS -> OperationsListScreen("COMPLAINTS", "অভিযোগ", "Complaints & Service Requests", operationRecords, Modifier.padding(insets),
                    onAdd = { editingOperation = null; showOperationEditor = true },
                    onEdit = { editingOperation = it; showOperationEditor = true },
                    onStatus = { item, status -> scope.launch { dao.updateOperation(item.copy(status = status, updatedAt = System.currentTimeMillis())) } },
                    onDelete = { item -> scope.launch { dao.deleteOperation(item.id) } })
                Screen.MORE -> MoreScreen(Modifier.padding(insets)) { module ->
                    activeModule = module
                    screen = Screen.OPERATIONS
                }
                Screen.OPERATIONS -> OperationsListScreen(activeModule, moduleTitle(activeModule), moduleSubtitle(activeModule), operationRecords, Modifier.padding(insets),
                    onAdd = { editingOperation = null; showOperationEditor = true },
                    onEdit = { editingOperation = it; showOperationEditor = true },
                    onStatus = { item, status -> scope.launch { dao.updateOperation(item.copy(status = status, updatedAt = System.currentTimeMillis())) } },
                    onDelete = { item -> scope.launch { dao.deleteOperation(item.id) } })
            }
        }
    }

    if (showAdd) AddCustomerDialog(onDismiss = { showAdd = false }, onSave = { name, phone, fee, opening, category ->
        scope.launch {
            val id = dao.insertCustomer(LedgerCustomer(name = name, phone = phone, monthlyChargePaisa = fee, customerType = category))
            val today = LocalDate.now().toString()
            val month = LocalDate.now().format(DateTimeFormatter.ofPattern("MM-yyyy"))
            dao.insertLedgerEntry(LedgerEntry(customerId = id, entryDate = today, entryType = "MONTHLY_BILL", description = "চলতি মাসের বিল • $month", debitPaisa = fee))
            if (opening > 0) dao.insertLedgerEntry(LedgerEntry(customerId = id, entryDate = today, entryType = "OPENING_BALANCE", description = "আগের বকেয়া / Opening Balance", debitPaisa = opening))
            notice = "গ্রাহক ও বিল লেজারে সংরক্ষিত হয়েছে"
            showAdd = false
            screen = Screen.CUSTOMERS
        }
    })

    if (showEdit && selected != null) EditCustomerDialog(selected!!, onDismiss = { showEdit = false }, onSave = { updated -> scope.launch { dao.updateCustomer(updated); selected = selected?.copy(name = updated.name, phone = updated.phone, monthlyChargePaisa = updated.monthlyChargePaisa, customerType = updated.customerType); showEdit = false; notice = "গ্রাহকের তথ্য আপডেট হয়েছে" } })

    if (showOperationEditor) OperationEditorDialog(activeModule, editingOperation,
        onDismiss = { showOperationEditor = false },
        onSave = { title, details, status, date ->
            scope.launch {
                val existing = editingOperation
                if (existing == null) dao.insertOperation(OperationRecord(module = activeModule, title = title, details = details, status = status, recordDate = date))
                else dao.updateOperation(existing.copy(title = title, details = details, status = status, recordDate = date, updatedAt = System.currentTimeMillis()))
                showOperationEditor = false
                notice = "তথ্য সংরক্ষণ হয়েছে"
            }
        })

    if (showPayment) PaymentDialog(
        customer = selected,
        amount = paymentAmount,
        note = paymentNote,
        onAmount = { paymentAmount = it },
        onNote = { paymentNote = it },
        onDismiss = { showPayment = false },
        onSave = {
            val c = selected
            val value = paymentAmount.toBigDecimalOrNull()
            if (c != null && value != null && value > java.math.BigDecimal.ZERO) {
                val paisa = value.multiply(java.math.BigDecimal(100)).longValueExact()
                if (paisa <= c.balancePaisa) scope.launch {
                    dao.insertLedgerEntry(LedgerEntry(customerId = c.id, entryDate = LocalDate.now().toString(), entryType = "PAYMENT", description = paymentNote.ifBlank { "গ্রাহকের পেমেন্ট" }, creditPaisa = paisa))
                    notice = "পেমেন্ট লেজারে সংরক্ষিত হয়েছে"
                    showPayment = false
                }
            }
        }
    )
}

@Composable
private fun DashboardScreen(
    customers: List<CustomerBalance>, totalDue: Long, totalDebit: Long, totalCredit: Long, recentLedger: List<LedgerEntry>, notice: String, modifier: Modifier = Modifier,
    onAdd: () -> Unit, onCustomer: (CustomerBalance) -> Unit, onNavigate: (Screen) -> Unit
) {
    val due = customers.filter { it.balancePaisa > 0 }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("CleanCity", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("স্মার্ট বর্জ্য ব্যবস্থাপনা", color = Muted, fontSize = 12.sp)
            }
            Box(Modifier.size(40.dp).background(Mint, CircleShape), contentAlignment = Alignment.Center) {
                Text("CC", color = Teal, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("আজকের সারসংক্ষেপ", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("bn"))), color = Teal, fontSize = 11.sp,
                modifier = Modifier.background(Mint, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 6.dp))
        }
        Spacer(Modifier.height(12.dp))
        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Teal), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("মোট বকেয়া", color = Color(0xFFD1FAF2), fontSize = 12.sp)
                Text("৳ ${money.format(totalDue.coerceAtLeast(0L) / 100.0)}", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                Text("বকেয়া গ্রাহক: ${due.size} জন", color = Color(0xFFD1FAF2), fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("মোট গ্রাহক", money.format(customers.size), "♙", Modifier.weight(1f))
            MetricCard("আজ সংগ্রহ", "—", "♻", Modifier.weight(1f))
            MetricCard("অভিযোগ", "—", "!", Modifier.weight(1f))
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("বকেয়া গ্রাহক", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("সব দেখুন →", color = Teal, fontSize = 11.sp, modifier = Modifier.clickable { onNavigate(Screen.CUSTOMERS) })
        }
        Spacer(Modifier.height(8.dp))
        if (due.isEmpty()) EmptyCard("এখনো কোনো বকেয়া গ্রাহক নেই।")
        due.take(5).forEach { CustomerDueCard(it) { onCustomer(it) } }
        if (notice.isNotBlank()) Text(notice, color = Green, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun MetricCard(label: String, value: String, glyph: String, modifier: Modifier = Modifier) {
    Card(modifier.height(94.dp), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
        Column(Modifier.fillMaxSize().padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(label, color = Muted, fontSize = 10.sp)
            Text(value, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(glyph, color = Teal, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CustomerDueCard(customer: CustomerBalance, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable(onClick = onClick), shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(Mint, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Text("♙", color = Teal, fontSize = 18.sp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(customer.name, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(customer.phone, color = Muted, fontSize = 10.sp)
            }
            Text("৳ ${money.format(customer.balancePaisa / 100.0)}", color = Red, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CustomerListScreen(customers: List<CustomerBalance>, modifier: Modifier, onAdd: () -> Unit, onCustomer: (CustomerBalance) -> Unit) {
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("সব") }
    val categories = listOf("সব", "পরিবার", "অ্যাপার্টমেন্ট", "ব্যবসা", "বাজার", "প্রতিষ্ঠান", "রিসাইক্লিং", "হসপিটালিটি")
    val categoryMap = mapOf("পরিবার" to "HOUSEHOLD", "অ্যাপার্টমেন্ট" to "APARTMENT", "ব্যবসা" to "COMMERCIAL", "বাজার" to "MARKET", "প্রতিষ্ঠান" to "INSTITUTION", "রিসাইক্লিং" to "RECYCLING", "হসপিটালিটি" to "HOSPITALITY")
    val filtered = customers.filter { customer ->
        val matchesSearch = search.isBlank() || customer.name.contains(search, true) || customer.phone.contains(search, true)
        val matchesCategory = category == "সব" || customer.customerType == categoryMap[category]
        matchesSearch && matchesCategory
    }
    Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(12.dp))
        ScreenHeading("গ্রাহক তালিকা", "গ্রাহক, ফ্ল্যাট এবং প্রতিষ্ঠান")
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("নাম, ফোন বা গ্রাহক কোড দিয়ে খুঁজুন", color = Muted, fontSize = 12.sp) },
            singleLine = true, shape = RoundedCornerShape(15.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color(0xFF1565C0), unfocusedTextColor = Color(0xFF1565C0), cursorColor = Teal,
                focusedBorderColor = Teal, unfocusedBorderColor = Line,
                focusedContainerColor = Color.White, unfocusedContainerColor = Color.White
            )
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            categories.forEach { item ->
                val selected = category == item
                Surface(
                    onClick = { category = item },
                    color = if (selected) Mint else Color.White,
                    shape = RoundedCornerShape(18.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) Mint else Line)
                ) {
                    Text(item, modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp), color = if (selected) Teal else Muted, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
        Spacer(Modifier.height(15.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("সাম্প্রতিক গ্রাহক", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("মোট ${filtered.size} জন", color = Muted, fontSize = 11.sp)
            }
            TextButton(onClick = onAdd) { Text("+ যোগ", color = Teal, fontWeight = FontWeight.SemiBold) }
        }
        Spacer(Modifier.height(5.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { customer -> CustomerDueCard(customer) { onCustomer(customer) } }
            if (filtered.isEmpty()) item { EmptyCard("কোনো গ্রাহক পাওয়া যায়নি। সার্চ বা ক্যাটাগরি পরিবর্তন করুন।") }
        }
    }
}

@Composable
private fun CustomerDetailScreen(customer: CustomerBalance?, ledger: List<LedgerEntry>, modifier: Modifier, onBack: () -> Unit, onPayment: () -> Unit, onEdit: () -> Unit) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
        TextButton(onClick = onBack) { Text("← গ্রাহক তালিকা", color = Teal) }
        ScreenHeading("গ্রাহকের বিবরণ", "Customer Details")
        Spacer(Modifier.height(12.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(customer?.name ?: "গ্রাহক নির্বাচন করুন", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(customer?.phone.orEmpty(), color = Muted)
                Text("শ্রেণি: ${customer?.customerType ?: "—"}", color = Muted, fontSize = 12.sp)
                TextButton(onClick = onEdit) { Text("✎ গ্রাহক সম্পাদনা", color = Teal) }
                Divider(color = Line)
                DetailRow("মাসিক চার্জ", "৳ ${money.format((customer?.monthlyChargePaisa ?: 0L) / 100.0)}")
                DetailRow("বর্তমান বকেয়া", "৳ ${money.format((customer?.balancePaisa ?: 0L) / 100.0)}")
                Text(if ((customer?.balancePaisa ?: 0L) > 0) "বকেয়া আছে" else "পরিশোধিত", color = if ((customer?.balancePaisa ?: 0L) > 0) Red else Green, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(14.dp))
        Button(onClick = onPayment, enabled = customer != null && (customer.balancePaisa > 0), modifier = Modifier.fillMaxWidth()) { Text("পেমেন্ট গ্রহণ") }
        Spacer(Modifier.height(12.dp))
        Text("লেনদেনের ইতিহাস", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        if (ledger.isEmpty()) EmptyCard("এই গ্রাহকের কোনো লেনদেন নেই।")
        ledger.forEach { entry ->
            Card(Modifier.fillMaxWidth().padding(top = 7.dp), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DetailRow(entry.description, entry.entryDate)
                    if (entry.debitPaisa > 0) DetailRow("ডেবিট / বিল", "৳ ${money.format(entry.debitPaisa / 100.0)}")
                    if (entry.creditPaisa > 0) DetailRow("ক্রেডিট / জমা", "৳ ${money.format(entry.creditPaisa / 100.0)}")
                }
            }
        }
    }
}

@Composable
private fun BillingScreen(customers: List<CustomerBalance>, dao: CleanCityDao, modifier: Modifier, onReceive: (CustomerBalance) -> Unit) {
    var yearText by remember { mutableStateOf(LocalDate.now().year.toString()) }
    var monthText by remember { mutableStateOf(LocalDate.now().monthValue.toString().padStart(2, '0')) }
    var editing by remember { mutableStateOf<LedgerEntry?>(null) }
    val scope = rememberCoroutineScope()
    val year = yearText.toIntOrNull()
    val month = monthText.toIntOrNull()
    val validPeriod = year != null && year in 2000..2100 && month != null && month in 1..12
    val startDate = if (validPeriod) "%04d-%02d-01".format(year, month) else "0000-00-00"
    val endDate = if (validPeriod) java.time.YearMonth.of(year!!, month!!).atEndOfMonth().toString() else "0000-00-00"
    val entries by dao.observeLedgerEntriesBetween(startDate, endDate).collectAsState(initial = emptyList())
    val customerNames = remember(customers) { customers.associate { it.id to it.name } }
    Column(modifier.fillMaxSize().padding(18.dp)) {
        ScreenHeading("বিলিং", "Invoices & Outstanding")
        Spacer(Modifier.height(10.dp))
        SummaryStrip("মোট বকেয়া গ্রাহক", customers.count { it.balancePaisa > 0 }.toString())
        Spacer(Modifier.height(12.dp))
        Text("বছর ও মাস অনুযায়ী লেজার খুঁজুন", color = Ink, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { CleanInput(yearText, { yearText = it.filter(Char::isDigit).take(4) }, "বছর (YYYY)") }
            Box(Modifier.weight(1f)) { CleanInput(monthText, { monthText = it.filter(Char::isDigit).take(2) }, "মাস (01-12)") }
        }
        if (!validPeriod) Text("সঠিক বছর (২০০০–২১০০) ও মাস (০১–১২) দিন", color = Red, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Text(if (validPeriod) "নির্বাচিত সময়: $startDate — $endDate" else "তারিখের পরিসর নির্বাচন করুন", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Text("মাসের লেনদেন: ${entries.size} • মোট বিল: ৳ ${money.format(entries.sumOf { it.debitPaisa } / 100.0)} • মোট জমা: ৳ ${money.format(entries.sumOf { it.creditPaisa } / 100.0)}", color = Teal, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(entries, key = { it.id }) { entry ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        DetailRow(customerNames[entry.customerId] ?: "গ্রাহক #${entry.customerId}", entry.entryDate)
                        Text(entry.description, color = Ink, fontSize = 13.sp)
                        Text("ধরন: ${entry.entryType} • ডেবিট: ৳ ${money.format(entry.debitPaisa / 100.0)} • ক্রেডিট: ৳ ${money.format(entry.creditPaisa / 100.0)}", color = Muted, fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { editing = entry }) { Text("সম্পাদনা", color = Teal) }
                            customers.firstOrNull { it.id == entry.customerId }?.let { customer ->
                                if (customer.balancePaisa > 0) TextButton(onClick = { onReceive(customer) }) { Text("পেমেন্ট নিন", color = Teal) }
                            }
                        }
                    }
                }
            }
            if (entries.isEmpty() && validPeriod) item { Text("এই মাসে কোনো লেজার এন্ট্রি পাওয়া যায়নি", color = Muted) }
        }
    }
    editing?.let { entry ->
        LedgerEntryEditDialog(entry, onDismiss = { editing = null }, onSave = { updated ->
            scope.launch { dao.updateLedgerEntry(updated); editing = null }
        })
    }
}

@Composable
private fun LedgerEntryEditDialog(entry: LedgerEntry, onDismiss: () -> Unit, onSave: (LedgerEntry) -> Unit) {
    var date by remember(entry.id) { mutableStateOf(entry.entryDate) }
    var description by remember(entry.id) { mutableStateOf(entry.description) }
    var debit by remember(entry.id) { mutableStateOf((entry.debitPaisa / 100.0).toString()) }
    var credit by remember(entry.id) { mutableStateOf((entry.creditPaisa / 100.0).toString()) }
    var error by remember(entry.id) { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("লেনদেন সম্পাদনা", color = Teal, fontWeight = FontWeight.Bold) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ধরন: ${entry.entryType}", color = Muted, fontSize = 12.sp)
            CleanInput(date, { date = it }, "তারিখ (YYYY-MM-DD)")
            CleanInput(description, { description = it }, "বিবরণ")
            CleanInput(debit, { debit = it }, "ডেবিট / বিল (৳)")
            CleanInput(credit, { credit = it }, "ক্রেডিট / জমা (৳)")
            if (error.isNotBlank()) Text(error, color = Red, fontSize = 12.sp)
        }
    }, confirmButton = { TextButton(onClick = {
        val d = debit.toBigDecimalOrNull()
        val cr = credit.toBigDecimalOrNull()
        val parsedDate = runCatching { LocalDate.parse(date) }.getOrNull()
        if (parsedDate == null || description.isBlank() || d == null || cr == null || d < java.math.BigDecimal.ZERO || cr < java.math.BigDecimal.ZERO || (d > java.math.BigDecimal.ZERO && cr > java.math.BigDecimal.ZERO)) {
            error = "সঠিক তারিখ, বিবরণ এবং ডেবিট অথবা ক্রেডিটের পরিমাণ দিন"
        } else onSave(entry.copy(entryDate = parsedDate.toString(), description = description.trim(), debitPaisa = d.multiply(java.math.BigDecimal(100)).longValueExact(), creditPaisa = cr.multiply(java.math.BigDecimal(100)).longValueExact()))
    }) { Text("সংরক্ষণ", color = Teal) } }, dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = Muted) } })
}
@Composable
private fun PaymentLanding(customers: List<CustomerBalance>, modifier: Modifier, onSelect: (CustomerBalance) -> Unit) {
    Column(modifier.fillMaxSize().padding(18.dp)) {
        ScreenHeading("পেমেন্ট গ্রহণ", "Receive Payment")
        Spacer(Modifier.height(12.dp))
        Text("যে গ্রাহকের পেমেন্ট নেবেন তাকে নির্বাচন করুন", color = Muted, fontSize = 13.sp)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(customers.filter { it.balancePaisa > 0 }, key = { it.id }) { c -> CustomerDueCard(c) { onSelect(c) } }
        }
    }
}

@Composable
private fun moduleTitle(module: String): String = when(module) {
    "HR" -> "কর্মী ও উপস্থিতি"; "FLEET" -> "যানবাহন"; "INVENTORY" -> "ইনভেন্টরি"; "FINANCE" -> "ফাইন্যান্স"; "REPORTS" -> "রিপোর্ট"; "ADMIN" -> "অ্যাডমিন সেটিংস"; "SYNC" -> "সিঙ্ক অবস্থা"; "COMPLAINTS" -> "অভিযোগ"; else -> "বর্জ্য সংগ্রহ"
}
private fun moduleSubtitle(module: String): String = when(module) {
    "HR" -> "Staff, Attendance & Leave"; "FLEET" -> "Vehicles, Trips & Maintenance"; "INVENTORY" -> "Stock & Supplies"; "FINANCE" -> "Expenses & Cashbook"; "REPORTS" -> "Reports & Analytics"; "ADMIN" -> "Users, Roles & Settings"; "SYNC" -> "Offline Queue & Sync"; "COMPLAINTS" -> "Complaints & Service Requests"; else -> "Waste Collection Tasks & Routes"
}
@Composable
private fun OperationsListScreen(module: String, title: String, subtitle: String, records: List<OperationRecord>, modifier: Modifier,
    onAdd: () -> Unit, onEdit: (OperationRecord) -> Unit, onStatus: (OperationRecord, String) -> Unit, onDelete: (OperationRecord) -> Unit) {
    var search by remember(module) { mutableStateOf("") }
    val complaints = module == "COMPLAINTS"
    val visible = records.filter { search.isBlank() || it.title.contains(search, true) || it.details.contains(search, true) }
    val completed = records.count { it.status in listOf("COMPLETED", "RESOLVED", "CLOSED") }
    val active = records.count { it.status in listOf("ASSIGNED", "IN_PROGRESS", "VERIFIED") }
    val pending = records.size - completed - active
    Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(12.dp))
        ScreenHeading(title, subtitle)
        Spacer(Modifier.height(13.dp))
        if (complaints) {
            OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("অভিযোগ আইডি বা নাম দিয়ে খুঁজুন", color = Muted, fontSize = 12.sp) }, singleLine = true,
                shape = RoundedCornerShape(14.dp), colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF1565C0), unfocusedTextColor = Color(0xFF1565C0), cursorColor = Teal, focusedBorderColor = Teal, unfocusedBorderColor = Line,
                    focusedContainerColor = Color.White, unfocusedContainerColor = Color.White))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCard("নতুন", pending.toString().padStart(2, '0'), "!", Modifier.weight(1f))
                MetricCard("চলমান", active.toString().padStart(2, '0'), "◷", Modifier.weight(1f))
                MetricCard("সমাধান", completed.toString().padStart(2, '0'), "✓", Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("সাম্প্রতিক অভিযোগ", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("সব দেখুন", color = Teal, fontSize = 11.sp)
            }
        } else {
            Card(colors = CardDefaults.cardColors(containerColor = Teal), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("আজকের সংগ্রহ অগ্রগতি", color = Color(0xFFD1FAF2), fontSize = 12.sp)
                    Text("${completed} / ${records.size.coerceAtLeast(completed)}", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text(if (records.isEmpty()) "এখনো কোনো সংগ্রহ কাজ যোগ করা হয়নি" else "${if (records.isEmpty()) 0 else completed * 100 / records.size}% সম্পন্ন", color = Color(0xFFD1FAF2), fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { if (records.isEmpty()) 0f else completed.toFloat() / records.size }, modifier = Modifier.fillMaxWidth(), color = Mint, trackColor = Color.White.copy(alpha = 0.25f))
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("নির্ধারিত সংগ্রহ", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${records.size} কাজ", color = Teal, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp)) { Text(if (complaints) "+ নতুন অভিযোগ" else "+ সংগ্রহের কাজ যোগ করুন") }
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(visible, key = { it.id }) { item ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                    Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DetailRow(item.title, item.recordDate)
                        Text(item.details, color = Muted, fontSize = 12.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            var expanded by remember(item.id) { mutableStateOf(false) }
                            Box(Modifier.weight(1f)) {
                                OutlinedButton(onClick = { expanded = true }) { Text(item.status) }
                                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                    (if (complaints) listOf("NEW","VERIFIED","IN_PROGRESS","RESOLVED","CLOSED") else listOf("PLANNED","ASSIGNED","IN_PROGRESS","COMPLETED","MISSED","CANCELLED")).forEach { status ->
                                        DropdownMenuItem(text = { Text(status) }, onClick = { onStatus(item, status); expanded = false })
                                    }
                                }
                            }
                            TextButton(onClick = { onEdit(item) }) { Text("সম্পাদনা", color = Teal) }
                            TextButton(onClick = { onDelete(item) }) { Text("মুছুন", color = Red) }
                        }
                    }
                }
            }
            if (visible.isEmpty()) item { EmptyCard(if (search.isBlank()) "এখনো কোনো তথ্য যোগ করা হয়নি।" else "কোনো মিল পাওয়া যায়নি।") }
        }
    }
}
@Composable
private fun OperationEditorDialog(module: String, record: OperationRecord?, onDismiss: () -> Unit, onSave: (String,String,String,String) -> Unit) {
    var title by remember(record?.id) { mutableStateOf(record?.title.orEmpty()) }
    var details by remember(record?.id) { mutableStateOf(record?.details.orEmpty()) }
    var status by remember(record?.id) { mutableStateOf(record?.status ?: if (module == "COMPLAINTS") "NEW" else "PLANNED") }
    var date by remember(record?.id) { mutableStateOf(record?.recordDate ?: LocalDate.now().toString()) }
    var expanded by remember { mutableStateOf(false) }
    val statuses = if (module == "COMPLAINTS") listOf("NEW","VERIFIED","IN_PROGRESS","RESOLVED","CLOSED") else listOf("PLANNED","ASSIGNED","IN_PROGRESS","COMPLETED","MISSED","CANCELLED")
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        titleContentColor = Ink,
        textContentColor = Ink,
        tonalElevation = 6.dp,
        title = {
            Column {
                Text(if (record == null) "নতুন তথ্য" else "তথ্য সম্পাদনা", color = Ink, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                Spacer(Modifier.height(12.dp))
            }
        },
        text = {
        Column(modifier = Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            CleanInput(title, { title = it }, "শিরোনাম / নাম", placeholderText = "নাম লিখুন")
            CleanInput(details, { details = it }, "বিস্তারিত / নোট", placeholderText = "বিস্তারিত লিখুন", multiline = true)
            CleanInput(date, { date = it }, "তারিখ (YYYY-MM-DD)", placeholderText = "উদাহরণ: 2026-12-13")
            Box {
                OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text("অবস্থা: $status") }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    statuses.forEach { s -> DropdownMenuItem(text = { Text(s) }, onClick = { status = s; expanded = false }) }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = { if (title.isNotBlank() && runCatching { LocalDate.parse(date) }.isSuccess) onSave(title.trim(), details.trim(), status, date) }) { Text("সংরক্ষণ", color = Teal) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = Teal) } })
}

@Composable
private fun MoreScreen(modifier: Modifier, navigate: (String) -> Unit) {
    val modules = listOf(
        Triple("কর্মী ও উপস্থিতি","HR • Staff & Attendance","HR"),
        Triple("যানবাহন","Fleet • Trips & Maintenance","FLEET"),
        Triple("ইনভেন্টরি","Inventory & Supplies","INVENTORY"),
        Triple("ফাইন্যান্স","Finance & Expenses","FINANCE"),
        Triple("রিপোর্ট","Reports & Analytics","REPORTS"),
        Triple("অ্যাডমিন সেটিংস","Admin & Security","ADMIN"),
        Triple("সিঙ্ক অবস্থা","Offline Sync • Connected devices","SYNC")
    )
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
        ScreenHeading("আরও", "Operations & Administration")
        Spacer(Modifier.height(12.dp))
        modules.forEach { (title, subtitle, key) ->
            Card(Modifier.fillMaxWidth().padding(bottom = 9.dp).clickable { navigate(key) }, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).background(Mint, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Text("›", color = Teal, fontSize = 18.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp); Text(subtitle, color = Muted, fontSize = 11.sp) }
                    Text("›", color = Teal, fontSize = 23.sp)
                }
            }
        }
        Text("CleanCity • Offline-first", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun BottomNavigation(current: Screen, onSelect: (Screen) -> Unit) {
    val tabs = listOf(Triple(Screen.HOME, "⌂", "হোম"), Triple(Screen.CUSTOMERS, "♙", "গ্রাহক"), Triple(Screen.BILLING, "৳", "বিল"), Triple(Screen.MORE, "☰", "আরও"))
    Surface(color = Color.White, shadowElevation = 8.dp) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(68.dp).padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
            tabs.forEach { (screen, glyph, label) ->
                val active = current == screen
                Column(Modifier.weight(1f).fillMaxHeight().background(if (active) Mint else Color.Transparent, RoundedCornerShape(15.dp)).clickable { onSelect(screen) }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(glyph, color = if (active) Teal else Muted, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(label, color = if (active) Teal else Muted, fontSize = 10.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
private fun ScreenHeading(title: String, subtitle: String) {
    Text(title, color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
    Text(subtitle, color = Muted, fontSize = 12.sp)
}

@Composable
private fun SummaryStrip(label: String, value: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Mint), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Teal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(value, color = Teal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ModuleTile(item: ModuleLink) {
    Card(Modifier.fillMaxWidth().padding(bottom = 9.dp), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(Mint, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Text(item.glyph, color = Teal, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text(item.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp); Text(item.subtitle, color = Muted, fontSize = 11.sp) }
            Text("›", color = Teal, fontSize = 23.sp)
        }
    }
}

@Composable
private fun QuickAction(title: String, glyph: String, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier.clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(15.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(glyph, color = Teal, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(title, color = Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EmptyCard(message: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
        Text(message, color = Muted, modifier = Modifier.padding(16.dp), fontSize = 12.sp)
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Muted, fontSize = 12.sp)
        Text(value, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AddCustomerDialog(onDismiss: () -> Unit, onSave: (String, String, Long, Long, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var monthly by remember { mutableStateOf("") }
    var opening by remember { mutableStateOf("0") }
    var error by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("HOUSEHOLD") }
    var categoryExpanded by remember { mutableStateOf(false) }
    val categories = listOf("HOUSEHOLD", "APARTMENT", "COMMERCIAL", "MARKET", "INSTITUTION", "RECYCLING", "HOSPITALITY")
    AlertDialog(onDismissRequest = onDismiss, title = { Text("নতুন গ্রাহক যোগ করুন", color = Teal, fontWeight = FontWeight.Bold) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CleanInput(name, { name = it }, "গ্রাহকের নাম")
            CleanInput(phone, { phone = it }, "মোবাইল নম্বর")
            CleanInput(monthly, { monthly = it }, "মাসিক চার্জ (৳)")
            CleanInput(opening, { opening = it }, "আগের বকেয়া (৳)")
            Box {
                OutlinedButton(onClick = { categoryExpanded = true }, modifier = Modifier.fillMaxWidth()) { Text("গ্রাহকের ধরন: $category") }
                DropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                    categories.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { category = option; categoryExpanded = false }) }
                }
            }
            Text("চলতি মাসের বিল আলাদা এন্ট্রি হিসেবে তৈরি হবে।", color = Muted, fontSize = 11.sp)
            if (error.isNotBlank()) Text(error, color = Red, fontSize = 12.sp)
        }
    }, confirmButton = { TextButton(onClick = {
        val fee = monthly.toBigDecimalOrNull()
        val old = opening.toBigDecimalOrNull()
        if (name.isBlank() || fee == null || fee <= java.math.BigDecimal.ZERO || old == null || old < java.math.BigDecimal.ZERO) error = "নাম, চার্জ ও বকেয়ার সঠিক পরিমাণ দিন"
        else onSave(name.trim(), phone.trim(), fee.multiply(java.math.BigDecimal(100)).longValueExact(), old.multiply(java.math.BigDecimal(100)).longValueExact(), category)
    }) { Text("সংরক্ষণ", color = Teal) } }, dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } })
}

@Composable
private fun PaymentDialog(customer: CustomerBalance?, amount: String, note: String, onAmount: (String) -> Unit, onNote: (String) -> Unit, onDismiss: () -> Unit, onSave: () -> Unit) {
    var error by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("পেমেন্ট গ্রহণ", color = Teal, fontWeight = FontWeight.Bold) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(customer?.name.orEmpty(), color = Ink, fontWeight = FontWeight.SemiBold)
            Text("বর্তমান বকেয়া: ৳ ${money.format((customer?.balancePaisa ?: 0L) / 100.0)}", color = Muted, fontSize = 12.sp)
            CleanInput(amount, onAmount, "পরিমাণ (৳)")
            CleanInput(note, onNote, "বিবরণ / কারণ")
            if (error.isNotBlank()) Text(error, color = Red, fontSize = 12.sp)
        }
    }, confirmButton = { TextButton(onClick = {
        val v = amount.toBigDecimalOrNull()
        if (v == null || v <= java.math.BigDecimal.ZERO) error = "সঠিক টাকার পরিমাণ লিখুন"
        else if (v.multiply(java.math.BigDecimal(100)) > java.math.BigDecimal(customer?.balancePaisa ?: 0L)) error = "পেমেন্ট বকেয়ার চেয়ে বেশি হতে পারবে না"
        else onSave()
    }) { Text("সংরক্ষণ", color = Teal) } }, dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } })
}

@Composable
private fun CleanInput(
    value: String,
    onValue: (String) -> Unit,
    label: String,
    placeholderText: String? = null,
    multiline: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
        label = {
            Text(
                label,
                modifier = Modifier.background(Color.White).padding(horizontal = 4.dp),
                color = Teal
            )
        },
        placeholder = placeholderText?.let { hint -> { Text(hint, color = Muted) } },
        singleLine = !multiline,
        minLines = if (multiline) 2 else 1,
        maxLines = if (multiline) 3 else 1,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color(0xFF1565C0)),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color(0xFF1565C0),
            unfocusedTextColor = Color(0xFF1565C0),
            disabledTextColor = Color(0xFF1565C0),
            focusedPlaceholderColor = Color(0xFF6B7280),
            unfocusedPlaceholderColor = Color(0xFF6B7280),
            disabledPlaceholderColor = Color(0xFF6B7280),
            focusedBorderColor = Teal,
            unfocusedBorderColor = Line,
            focusedLabelColor = Teal,
            unfocusedLabelColor = Color(0xFF4B5563),
            cursorColor = Teal,
            selectionColors = TextSelectionColors(
                handleColor = Color(0xFF0F766E),
                backgroundColor = Color(0xFF374151).copy(alpha = 0.16f)
            ),
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            disabledContainerColor = Color.White
        ),
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
private fun EditCustomerDialog(customer: CustomerBalance, onDismiss: () -> Unit, onSave: (LedgerCustomer) -> Unit) {
    var name by remember(customer.id) { mutableStateOf(customer.name) }
    var phone by remember(customer.id) { mutableStateOf(customer.phone) }
    var monthly by remember(customer.id) { mutableStateOf((customer.monthlyChargePaisa / 100.0).toString()) }
    var category by remember(customer.id) { mutableStateOf(customer.customerType) }
    var categoryExpanded by remember(customer.id) { mutableStateOf(false) }
    val categories = listOf("HOUSEHOLD", "APARTMENT", "COMMERCIAL", "MARKET", "INSTITUTION", "RECYCLING", "HOSPITALITY")
    AlertDialog(onDismissRequest = onDismiss, title = { Text("গ্রাহক সম্পাদনা") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CleanInput(name, { name = it }, "নাম")
            CleanInput(phone, { phone = it }, "মোবাইল")
            CleanInput(monthly, { monthly = it }, "মাসিক চার্জ")
            Box {
                OutlinedButton(onClick = { categoryExpanded = true }, modifier = Modifier.fillMaxWidth()) { Text("গ্রাহকের ধরন: $category") }
                DropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                    categories.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { category = option; categoryExpanded = false }) }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = {
        val fee = monthly.toBigDecimalOrNull()
        if (name.isNotBlank() && fee != null && fee > java.math.BigDecimal.ZERO) onSave(LedgerCustomer(id = customer.id, name = name.trim(), phone = phone.trim(), monthlyChargePaisa = fee.multiply(java.math.BigDecimal(100)).longValueExact(), createdAt = customer.createdAt, customerType = category, isActive = customer.isActive))
    }) { Text("আপডেট") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } })
}

private suspend fun seedJuneToDecemberDemoData(dao: CleanCityDao) {
    // Explicit test fixtures for June-December 2026. Phone numbers are reserved demo values.
    val examples = listOf(
        Triple("DEMO • রহিম পরিবার", "01790000001", "HOUSEHOLD"),
        Triple("DEMO • করিম পরিবার", "01790000002", "HOUSEHOLD"),
        Triple("DEMO • গ্রিন ভিউ অ্যাপার্টমেন্ট", "01790000003", "APARTMENT"),
        Triple("DEMO • সিটি টাওয়ার", "01790000004", "APARTMENT"),
        Triple("DEMO • মা স্টোর", "01790000005", "COMMERCIAL"),
        Triple("DEMO • নিউ মার্কেট", "01790000006", "MARKET"),
        Triple("DEMO • আদর্শ স্কুল", "01790000007", "INSTITUTION"),
        Triple("DEMO • সিটি ক্লিনিক", "01790000008", "INSTITUTION"),
        Triple("DEMO • রিসাইকেল পয়েন্ট", "01790000009", "RECYCLING"),
        Triple("DEMO • সবুজ কেন্দ্র", "01790000010", "RECYCLING"),
        Triple("DEMO • সিটি হোটেল", "01790000011", "HOSPITALITY"),
        Triple("DEMO • ক্যাফে কর্নার", "01790000012", "HOSPITALITY")
    )
    val firstMonth = LocalDate.of(2026, 6, 1)
    examples.forEachIndexed { index, example ->
        val monthlyFee = (500L + index * 150L) * 100L
        val existing = dao.findCustomerByPhone(example.second)
        val customerId = existing?.id ?: dao.insertCustomer(
            LedgerCustomer(
                name = example.first,
                phone = example.second,
                monthlyChargePaisa = monthlyFee,
                createdAt = firstMonth.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
                customerType = example.third
            )
        )
        for (monthOffset in 0..6) {
            val month = firstMonth.plusMonths(monthOffset.toLong())
            val key = month.format(DateTimeFormatter.ofPattern("MM-yyyy"))
            val billDescription = "ডেমো মাসিক বিল • $key"
            if (dao.countMonthlyBill(customerId, "%$key%") == 0) {
                dao.insertLedgerEntry(
                    LedgerEntry(
                        customerId = customerId,
                        entryDate = month.toString(),
                        entryType = "MONTHLY_BILL",
                        description = billDescription,
                        debitPaisa = existing?.monthlyChargePaisa ?: monthlyFee
                    )
                )
            }
            val paymentFraction = when (index % 4) {
                0 -> 100
                1 -> if (monthOffset % 2 == 0) 50 else 0
                2 -> 0
                else -> if (monthOffset in listOf(0, 1, 3, 5)) 100 else 0
            }
            if (paymentFraction > 0) {
                val paymentDescription = "ডেমো পেমেন্ট • $key"
                if (dao.countLedgerEntry(customerId, "PAYMENT", paymentDescription) == 0) {
                    val paidAmount = ((existing?.monthlyChargePaisa ?: monthlyFee) * paymentFraction) / 100
                    dao.insertLedgerEntry(
                        LedgerEntry(
                            customerId = customerId,
                            entryDate = month.withDayOfMonth(20).toString(),
                            entryType = "PAYMENT",
                            description = paymentDescription,
                            creditPaisa = paidAmount
                        )
                    )
                }
            }
        }
    }
}

private suspend fun generateMonthlyBills(dao: CleanCityDao) {
    val today = LocalDate.now()
    dao.getActiveCustomers().forEach { customer ->
        var month = java.time.Instant.ofEpochMilli(customer.createdAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate().withDayOfMonth(1)
        while (!month.isAfter(today.withDayOfMonth(1))) {
            val key = month.format(DateTimeFormatter.ofPattern("MM-yyyy"))
            if (dao.countMonthlyBill(customer.id, "%$key%") == 0) dao.insertLedgerEntry(LedgerEntry(customerId = customer.id, entryDate = month.toString(), entryType = "MONTHLY_BILL", description = "মাসিক বিল • $key", debitPaisa = customer.monthlyChargePaisa))
            month = month.plusMonths(1)
        }
    }
}