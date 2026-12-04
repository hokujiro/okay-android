package com.distractionapps.checkin.ui.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.distractionapps.checkin.data.db.entity.SocialContactEntity
import com.distractionapps.checkin.data.db.entity.SocialLogEntity
import com.distractionapps.checkin.data.repository.SocialRepository
import com.distractionapps.checkin.domain.time.dateKey
import com.distractionapps.checkin.domain.time.monthKeyOf
import com.distractionapps.checkin.domain.time.nextMonthKey
import com.distractionapps.checkin.domain.time.previousMonthKey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SocialListViewModel @Inject constructor(private val repository: SocialRepository) : ViewModel() {
    val contacts: StateFlow<List<SocialContactEntity>> = repository.observeContacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Veces que has quedado con cada uno: ordena a la gente dentro de cada carpeta. */
    val meetCounts: StateFlow<Map<String, Int>> = repository.observeMeetCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _monthKey = MutableStateFlow(monthKeyOf())
    val monthKey: StateFlow<String> = _monthKey.asStateFlow()

    /** Quedadas del mes que enseña el calendario. */
    val monthLogs: StateFlow<List<SocialLogEntity>> = _monthKey
        .flatMapLatest { month -> repository.observeAllLogsInRange("$month-01", "$month-31") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val metToday: StateFlow<Set<String>> = repository.observeAllLogsInRange(dateKey(), dateKey())
        .map { logs -> logs.map { it.contactId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun previousMonth() { _monthKey.value = previousMonthKey(_monthKey.value) }

    fun nextMonth() { _monthKey.value = nextMonthKey(_monthKey.value) }

    fun createContact(name: String, symbol: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val id = repository.createContact(name, symbol = symbol)
            onDone(id)
        }
    }

    fun setFolder(contact: SocialContactEntity, folder: String?) {
        viewModelScope.launch { repository.setContactFolder(contact, folder) }
    }

    /** Guardar el formulario de carpeta: los marcados quedan en `name`; los que salen de `editing`, sin carpeta. */
    fun saveFolder(editing: String?, name: String, members: Set<String>) {
        viewModelScope.launch {
            contacts.value.forEach { c ->
                val current = c.folder?.trim()?.ifEmpty { null }
                val next = when {
                    c.id in members -> name
                    editing != null && current == editing -> null
                    else -> current
                }
                if (next != current) repository.setContactFolder(c, next)
            }
        }
    }

    /** Deshacer una carpeta: nadie se borra, todos pasan a Sin carpeta. */
    fun removeFolder(folder: String) {
        viewModelScope.launch {
            contacts.value.filter { it.folder?.trim() == folder }.forEach { repository.setContactFolder(it, null) }
        }
    }

    fun toggleTodayMet(contactId: String) {
        viewModelScope.launch { repository.toggleTodayMet(contactId) }
    }
}
