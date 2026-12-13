package bd.cleancity.erp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import bd.cleancity.erp.data.DashboardRepository
import bd.cleancity.erp.data.DashboardSettings
import bd.cleancity.erp.data.DashboardTransaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class DashboardViewModel(private val repository: DashboardRepository) : ViewModel() {
    private val _range = MutableStateFlow(LocalDate.now().withDayOfMonth(1) to LocalDate.now())

    val range: StateFlow<Pair<LocalDate, LocalDate>> = _range

    val transactions: StateFlow<List<DashboardTransaction>> =
        _range.flatMapLatest { repository.transactionsFor(it.first, it.second) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val collectionTotal: StateFlow<Long> =
        _range.flatMapLatest { repository.collectionTotalFor(it.first, it.second) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val settings: StateFlow<DashboardSettings?> =
        repository.observeSettings()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun selectRange(start: LocalDate, end: LocalDate) {
        if (!end.isBefore(start)) _range.value = start to end
    }

    fun add(date: LocalDate, description: String, amount: String, result: (String) -> Unit) =
        viewModelScope.launch {
            runCatching { repository.saveCollection(date, description, amount) }
                .onSuccess { result("কালেকশন Room Database-এ সংরক্ষিত হয়েছে") }
                .onFailure { result(it.message ?: "সংরক্ষণ ব্যর্থ") }
        }

    fun save(title: String, target: String, notify: Boolean, result: (String) -> Unit) =
        viewModelScope.launch {
            runCatching { repository.updateSettings(title, target, notify) }
                .onSuccess { result("সেটিংস সংরক্ষিত") }
                .onFailure { result(it.message ?: "সেটিংস ব্যর্থ") }
        }

    fun delete(id: Long, result: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.deleteTransaction(id) }
            .onSuccess { result("রেকর্ড মুছে ফেলা হয়েছে") }
            .onFailure { result("মোছা যায়নি") }
    }

    fun export(result: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.exportCsv() }
            .onSuccess(result)
            .onFailure { result("Export ব্যর্থ") }
    }

    fun import(csv: String, result: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.importCsv(csv) }
            .onSuccess { result("$it টি রেকর্ড Import হয়েছে") }
            .onFailure { result("Import ব্যর্থ: " + (it.message ?: "ভুল ডেটা")) }
    }

    class Factory(private val repo: DashboardRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            DashboardViewModel(repo) as T
    }
}
