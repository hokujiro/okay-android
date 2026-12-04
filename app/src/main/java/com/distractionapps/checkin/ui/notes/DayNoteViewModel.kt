package com.distractionapps.checkin.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.net.Uri
import com.distractionapps.checkin.data.db.entity.DayCommentEntity
import com.distractionapps.checkin.data.db.entity.NoteTagEntity
import com.distractionapps.checkin.data.repository.CheckinRepository
import com.distractionapps.checkin.data.repository.NoteFontId
import com.distractionapps.checkin.data.repository.NoteFontPreference
import com.distractionapps.checkin.data.repository.PhotoStorage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.json.JSONArray
import javax.inject.Inject

fun parseNotePhotos(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { arr.getString(it) }
    } catch (e: Exception) {
        emptyList()
    }
}

@HiltViewModel
class DayNoteViewModel @Inject constructor(
    private val repository: CheckinRepository,
    private val photoStorage: PhotoStorage,
    private val fontPreference: NoteFontPreference,
) : ViewModel() {

    fun observeDayNotes(date: String): Flow<List<DayCommentEntity>> = repository.observeDayNotes(date)

    fun observeMonthNotes(fromDate: String, toDate: String): Flow<List<DayCommentEntity>> =
        repository.observeDayComments(fromDate, toDate)

    fun observeTags(): Flow<List<NoteTagEntity>> = repository.observeNoteTags()

    fun getFont(): NoteFontId = fontPreference.get()

    fun setFont(id: NoteFontId) = fontPreference.set(id)

    fun saveDayNote(id: String?, date: String, title: String?, comment: String, photoUris: List<String>?, onSaved: (String) -> Unit = {}) {
        viewModelScope.launch { onSaved(repository.saveDayNote(id, date, title, comment, photoUris)) }
    }

    fun removeDayNote(note: DayCommentEntity) {
        viewModelScope.launch { repository.removeDayNote(note) }
    }

    fun createNoteTag(name: String, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch { onCreated(repository.createNoteTag(name)) }
    }

    fun removeNoteTag(id: String) {
        viewModelScope.launch { repository.removeNoteTag(id) }
    }

    fun observeFolders() = repository.observeNoteFolders()

    fun observeFolderItems() = repository.observeNoteFolderItems()

    fun observeFiledNotes() = repository.observeFiledNotes()

    fun createFolder(name: String, parentId: String?) {
        viewModelScope.launch { repository.createNoteFolder(name, parentId) }
    }

    fun renameFolder(id: String, name: String) {
        viewModelScope.launch { repository.renameNoteFolder(id, name) }
    }

    fun removeFolder(id: String) {
        viewModelScope.launch { repository.removeNoteFolder(id) }
    }

    fun setNoteInFolder(noteId: String, folderId: String, inFolder: Boolean) {
        viewModelScope.launch { repository.setNoteInFolder(noteId, folderId, inFolder) }
    }

    fun persistPhoto(uri: Uri): String = photoStorage.persist(uri)

    fun prepareCameraCapture(): Pair<Uri, String> = photoStorage.prepareCameraCapture()

    fun deletePhoto(uri: String) = photoStorage.delete(uri)
}
