package com.distractionapps.checkin.ui.rules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.distractionapps.checkin.data.db.entity.RuleItemEntity
import com.distractionapps.checkin.data.db.entity.RuleSheetEntity
import com.distractionapps.checkin.data.repository.RuleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Spec UI §4: reglas no tiene lista propia — un único grafo pager(hojas). */
@HiltViewModel
class ReglasViewModel @Inject constructor(private val repository: RuleRepository) : ViewModel() {
    val sheets: StateFlow<List<RuleSheetEntity>> = repository.observeSheets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun observeItems(sheetId: String): Flow<List<RuleItemEntity>> = repository.observeItems(sheetId)

    fun createSheet(name: String, onCreated: (String) -> Unit) {
        viewModelScope.launch { onCreated(repository.createSheet(name)) }
    }

    fun renameSheet(sheet: RuleSheetEntity, name: String) {
        viewModelScope.launch { repository.renameSheet(sheet, name) }
    }

    fun removeSheet(sheet: RuleSheetEntity) {
        viewModelScope.launch { repository.removeSheet(sheet) }
    }

    fun setPinned(sheet: RuleSheetEntity, pinned: Boolean) {
        viewModelScope.launch { repository.setPinned(sheet, pinned) }
    }

    fun addItem(sheetId: String, text: String, sortOrder: Int) {
        viewModelScope.launch { repository.addItem(sheetId, text, sortOrder) }
    }

    fun updateItem(item: RuleItemEntity, text: String) {
        viewModelScope.launch { repository.updateItem(item, text) }
    }

    fun removeItem(item: RuleItemEntity) {
        viewModelScope.launch { repository.removeItem(item) }
    }
}
