package com.distractionapps.checkin.ui.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.distractionapps.checkin.data.db.entity.SocialContactEntity
import com.distractionapps.checkin.data.db.entity.SocialLogEntity
import com.distractionapps.checkin.data.repository.SocialRepository
import com.distractionapps.checkin.domain.time.monthKeyOf
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SocialContactUiState(
    val contact: SocialContactEntity? = null,
    val monthKey: String = monthKeyOf(),
    val logs: List<SocialLogEntity> = emptyList(),
    val selectedDay: Int? = null,
)

@HiltViewModel
class SocialContactViewModel @Inject constructor(private val repository: SocialRepository) : ViewModel() {
    private val contactId = MutableStateFlow<String?>(null)
    private val monthKey = MutableStateFlow(monthKeyOf())
    private val selectedDay = MutableStateFlow<Int?>(null)

    private val contactFlow = contactId.flatMapLatest { id -> if (id == null) kotlinx.coroutines.flow.flowOf(null) else repository.observeContact(id) }
    private val logsFlow = combine(contactId, monthKey) { id, month -> id to month }
        .flatMapLatest { (id, month) ->
            if (id == null) kotlinx.coroutines.flow.flowOf(emptyList())
            else repository.observeLogsInRange(id, "$month-01", "$month-31")
        }

    val uiState: StateFlow<SocialContactUiState> = combine(contactFlow, monthKey, logsFlow, selectedDay) { contact, month, logs, day ->
        SocialContactUiState(contact = contact, monthKey = month, logs = logs, selectedDay = day)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SocialContactUiState())

    fun select(id: String) {
        contactId.value = id
    }

    fun selectDay(day: Int?) {
        selectedDay.value = day
    }

    fun toggleDay(day: Int) {
        viewModelScope.launch {
            val id = contactId.value ?: return@launch
            val date = "${monthKey.value}-${day.toString().padStart(2, '0')}"
            repository.toggleMetOn(id, date)
        }
    }

    fun setNote(day: Int, note: String) {
        viewModelScope.launch {
            val id = contactId.value ?: return@launch
            val date = "${monthKey.value}-${day.toString().padStart(2, '0')}"
            repository.setNoteOn(id, date, note)
        }
    }

    fun setSymbol(contact: SocialContactEntity, symbol: String) {
        viewModelScope.launch { repository.renameContact(contact, contact.name, symbol) }
    }

    fun rename(contact: SocialContactEntity, name: String) {
        viewModelScope.launch { repository.renameContact(contact, name, contact.symbol) }
    }

    fun archive(contact: SocialContactEntity, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.archiveContact(contact)
            onDone()
        }
    }
}
