package com.distractionapps.checkin.ui.profile

import androidx.lifecycle.ViewModel
import com.distractionapps.checkin.data.sync.SyncEngine
import com.distractionapps.checkin.data.sync.SyncStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class SyncStatusViewModel @Inject constructor(syncEngine: SyncEngine) : ViewModel() {
    val status: StateFlow<SyncStatus> = syncEngine.status
}
