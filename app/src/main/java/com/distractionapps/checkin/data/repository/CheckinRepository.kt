package com.distractionapps.checkin.data.repository

import com.distractionapps.checkin.data.db.dao.CheckinsDao
import com.distractionapps.checkin.data.db.dao.NotesDao
import com.distractionapps.checkin.data.db.entity.CheckinAnswerEntity
import com.distractionapps.checkin.data.db.entity.CheckinCategoryEntity
import com.distractionapps.checkin.data.db.entity.CheckinPresetEntity
import com.distractionapps.checkin.data.db.entity.CheckinQuestionEntity
import com.distractionapps.checkin.data.db.entity.CheckinSessionEntity
import com.distractionapps.checkin.data.db.entity.DayCaptionEntity
import com.distractionapps.checkin.data.db.entity.DayCommentEntity
import com.distractionapps.checkin.data.db.entity.NoteTagEntity
import com.distractionapps.checkin.data.db.entity.NoteFolderEntity
import com.distractionapps.checkin.data.db.entity.NoteFolderItemEntity
import com.distractionapps.checkin.domain.checkins.tagsInText
import com.distractionapps.checkin.domain.time.newId
import com.distractionapps.checkin.domain.time.nowIso
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import com.distractionapps.checkin.domain.checkins.NumericKind
import com.distractionapps.checkin.domain.checkins.dedupePresetsByValue
import javax.inject.Inject
import javax.inject.Singleton

const val DAY_CAPTION_MAX_LENGTH = 120

data class PresetDraft(val value: String, val label: String, val color: String?)

sealed interface QuestionPayload {
    data class Scale(val steps: Int, val minLabel: String, val maxLabel: String, val stepLabels: List<String?> = emptyList()) :
        QuestionPayload
    data class Labels(val options: List<PresetDraft>) : QuestionPayload
    data class Numeric(val kind: NumericKind = NumericKind.NUMBER) : QuestionPayload
}

data class DraftAnswer(
    val questionKey: String,
    val value: String,
    val isPreset: Boolean = true,
    val customText: String? = null,
    val photoUri: String? = null,
)

data class CheckinSessionWithAnswers(val session: CheckinSessionEntity, val answers: List<CheckinAnswerEntity>)

private data class ScaleFields(val type: String, val steps: Int?, val minLabel: String?, val maxLabel: String?)

@Singleton
class CheckinRepository @Inject constructor(
    private val dao: CheckinsDao,
    private val notesDao: NotesDao,
    private val photoStorage: PhotoStorage,
) {
    // --- categorías ---

    fun observeCategories(): Flow<List<CheckinCategoryEntity>> = dao.observeCategories()

    suspend fun createCategory(name: String, icon: String = "", sortOrder: Int = 0): String {
        val id = newId()
        dao.upsertCategory(CheckinCategoryEntity(id = id, name = name, icon = icon, sortOrder = sortOrder, updatedAt = nowIso()))
        return id
    }

    suspend fun renameCategory(category: CheckinCategoryEntity, name: String, icon: String = category.icon) {
        dao.upsertCategory(category.copy(name = name, icon = icon, updatedAt = nowIso()))
    }

    /** Deja las preguntas huérfanas con categoryId=null ("Otras"), no las borra. */
    suspend fun removeCategory(category: CheckinCategoryEntity) {
        val now = nowIso()
        dao.orphanQuestionsForCategory(category.id, now)
        dao.softDeleteCategory(category.id, now)
    }

    // --- preguntas ---

    fun observeQuestions(): Flow<List<CheckinQuestionEntity>> = dao.observeQuestions()

    /** Las opciones vigentes, sin las borradas y sin las copias que deja un sync (spec checkins/presets.ts). */
    fun observePresets(questionKey: String): Flow<List<CheckinPresetEntity>> =
        dao.observeLivePresets(questionKey).map { rows -> dedupePresetsByValue(rows, { it.value }, { it.color }) }

    suspend fun createQuestion(
        label: String,
        payload: QuestionPayload,
        sortOrder: Int,
        categoryId: String? = null,
        shortLabel: String? = null,
        logFormat: String = "label_value",
    ): String {
        val questionKey = newId()
        upsertQuestionRow(id = newId(), questionKey = questionKey, label = label, shortLabel = shortLabel, logFormat = logFormat, categoryId = categoryId, sortOrder = sortOrder, payload = payload)
        reconcilePresets(questionKey, desiredPresetsFor(payload))
        return questionKey
    }

    suspend fun updateQuestion(question: CheckinQuestionEntity, label: String, payload: QuestionPayload, shortLabel: String? = question.shortLabel) {
        upsertQuestionRow(id = question.id, questionKey = question.questionKey, label = label, shortLabel = shortLabel, logFormat = question.logFormat, categoryId = question.categoryId, sortOrder = question.sortOrder, payload = payload)
        reconcilePresets(question.questionKey, desiredPresetsFor(payload))
    }

    suspend fun setQuestionCategory(question: CheckinQuestionEntity, categoryId: String?) {
        dao.upsertQuestion(question.copy(categoryId = categoryId, updatedAt = nowIso()))
    }

    /** Soft delete; las respuestas pasadas sobreviven. */
    suspend fun removeQuestion(question: CheckinQuestionEntity) {
        dao.softDeleteQuestion(question.id, nowIso())
    }

    private suspend fun upsertQuestionRow(
        id: String,
        questionKey: String,
        label: String,
        shortLabel: String?,
        logFormat: String,
        categoryId: String?,
        sortOrder: Int,
        payload: QuestionPayload,
    ) {
        val fields = when (payload) {
            is QuestionPayload.Scale -> ScaleFields("scale", payload.steps, payload.minLabel, payload.maxLabel)
            is QuestionPayload.Labels -> ScaleFields("labels", null, null, null)
            is QuestionPayload.Numeric -> ScaleFields("numeric", null, payload.kind.stored, null)
        }
        dao.upsertQuestion(
            CheckinQuestionEntity(
                id = id,
                questionKey = questionKey,
                label = label,
                shortLabel = shortLabel,
                logFormat = logFormat,
                scaleType = fields.type,
                scaleSteps = fields.steps,
                scaleMinLabel = fields.minLabel,
                scaleMaxLabel = fields.maxLabel,
                sortOrder = sortOrder,
                categoryId = categoryId,
                updatedAt = nowIso(),
            ),
        )
    }

    private fun desiredPresetsFor(payload: QuestionPayload): List<PresetDraft> = when (payload) {
        is QuestionPayload.Scale -> payload.stepLabels.mapIndexedNotNull { index, stepLabel ->
            val trimmed = stepLabel?.trim()
            if (trimmed.isNullOrEmpty()) null else PresetDraft(value = (index + 1).toString(), label = trimmed, color = null)
        }
        is QuestionPayload.Labels -> payload.options
        is QuestionPayload.Numeric -> emptyList()
    }

    /**
     * Reconciliación por `value` (spec §4): filas que ya no están en lo
     * deseado se marcan deleted; las sobrevivientes conservan su id.
     */
    private suspend fun reconcilePresets(questionKey: String, desired: List<PresetDraft>) {
        val now = nowIso()
        val existing = dao.getLivePresets(questionKey)
        val existingByValue = existing.associateBy { it.value }
        val desiredValues = desired.map { it.value }.toSet()
        for (preset in existing) {
            if (preset.value !in desiredValues) {
                dao.softDeletePreset(preset.id, now)
            }
        }
        desired.forEachIndexed { index, draft ->
            val current = existingByValue[draft.value]
            dao.upsertPreset(
                CheckinPresetEntity(
                    id = current?.id ?: newId(),
                    questionKey = questionKey,
                    label = draft.label,
                    value = draft.value,
                    color = draft.color,
                    sortOrder = index,
                    updatedAt = now,
                ),
            )
        }
    }

    // --- sesiones / respuestas ---

    fun observeSessionsInRange(fromIso: String, toIso: String): Flow<List<CheckinSessionEntity>> =
        dao.observeSessionsInRange(fromIso, toIso)

    suspend fun getAnswersForQuestionInRange(questionKey: String, fromIso: String, toIso: String): List<CheckinAnswerEntity> =
        dao.getAnswersForQuestionInRange(questionKey, fromIso, toIso)

    /** Nunca crea una sesión vacía. */
    suspend fun saveCheckinSession(answers: List<DraftAnswer>, answeredAt: String? = null) {
        if (answers.isEmpty()) return
        val sessionId = newId()
        val now = nowIso()
        dao.upsertSession(CheckinSessionEntity(id = sessionId, answeredAt = answeredAt ?: now, createdAt = now, updatedAt = now))
        for (answer in answers) {
            dao.upsertAnswer(
                CheckinAnswerEntity(
                    id = newId(),
                    sessionId = sessionId,
                    questionKey = answer.questionKey,
                    value = answer.value,
                    isPreset = answer.isPreset,
                    customText = answer.customText,
                    photoUri = answer.photoUri,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        }
    }

    /** Spec §4: filtra sesiones sin respuestas vivas (todas borradas no se muestran). */
    suspend fun getSessionsWithAnswersInRange(fromIso: String, toIso: String): List<CheckinSessionWithAnswers> {
        val sessions = dao.getSessionsInRange(fromIso, toIso)
        return sessions.mapNotNull { session ->
            val answers = dao.getLiveAnswersForSession(session.id)
            if (answers.isEmpty()) null else CheckinSessionWithAnswers(session, answers)
        }
    }

    /** Por questionKey, la última respuesta viva (cualquier fecha) — para "Usar último: {valor}" en numeric. */
    suspend fun getLastAnswers(questionKeys: List<String>): Map<String, CheckinAnswerEntity> {
        val result = mutableMapOf<String, CheckinAnswerEntity>()
        for (key in questionKeys) {
            dao.getLastAnswerForQuestion(key)?.let { result[key] = it }
        }
        return result
    }

    suspend fun getSessionsWithAnswersForDate(date: String): List<CheckinSessionWithAnswers> =
        getSessionsWithAnswersInRange("${date}T00:00:00.000", "${date}T23:59:59.999")

    suspend fun removeAnswer(id: String) {
        val answer = dao.getAnswer(id) ?: return
        photoStorage.delete(answer.photoUri)
        dao.softDeleteAnswer(id, nowIso())
    }

    // --- notas del día ---

    fun observeDayComments(fromDate: String, toDate: String) = notesDao.observeCommentsInRange(fromDate, toDate)

    suspend fun saveDayNote(id: String?, date: String, title: String?, comment: String, photoUris: List<String>? = null): String {
        val now = nowIso()
        val existing = id?.let { existingId -> notesDao.getLiveCommentsForDate(date).find { it.id == existingId } }
        val resolvedId = id ?: newId()
        val sortOrder = existing?.sortOrder ?: ((notesDao.maxSortOrderForDate(date) ?: -1) + 1)
        notesDao.upsertComment(
            DayCommentEntity(
                id = resolvedId,
                date = date,
                title = title,
                comment = comment,
                sortOrder = sortOrder,
                photoUris = photoUris?.let { JSONArray(it).toString() },
                updatedAt = now,
            ),
        )
        rememberNoteTags(comment)
        return resolvedId
    }

    suspend fun removeDayNote(comment: DayCommentEntity) {
        notesDao.softDeleteComment(comment.id, nowIso())
    }

    /** Atajo "la nota del día": escribe/actualiza la PRIMERA nota de esa fecha. */
    suspend fun upsertDayComment(date: String, comment: String, photoUris: List<String>? = null) {
        val first = notesDao.getLiveCommentsForDate(date).firstOrNull()
        saveDayNote(id = first?.id, date = date, title = first?.title, comment = comment, photoUris = photoUris)
    }

    suspend fun rememberNoteTags(text: String) {
        val tags = tagsInText(text)
        if (tags.isEmpty()) return
        val existingLower = notesDao.getLiveTags().map { it.name.lowercase() }.toMutableSet()
        var nextSort = (notesDao.maxTagSortOrder() ?: -1) + 1
        val now = nowIso()
        for (tag in tags) {
            if (!existingLower.add(tag.lowercase())) continue
            notesDao.upsertTag(NoteTagEntity(id = newId(), name = tag, sortOrder = nextSort, updatedAt = now))
            nextSort += 1
        }
    }

    fun observeNoteTags(): Flow<List<NoteTagEntity>> = notesDao.observeTags()

    fun observeDayNotes(date: String) = notesDao.observeCommentsInRange(date, date)

    /** Creada a mano (TagDrawer "+ Nueva etiqueta"), no detectada en el texto. */
    suspend fun createNoteTag(name: String): String {
        val id = newId()
        val sortOrder = (notesDao.maxTagSortOrder() ?: -1) + 1
        notesDao.upsertTag(NoteTagEntity(id = id, name = name, sortOrder = sortOrder, updatedAt = nowIso()))
        return id
    }

    suspend fun removeNoteTag(id: String) {
        notesDao.softDeleteTag(id, nowIso())
    }

    // --- carpetas de notas (spec: webRepo.ts) ---

    fun observeNoteFolders() = notesDao.observeFolders()

    fun observeNoteFolderItems() = notesDao.observeFolderItems()

    fun observeFiledNotes() = notesDao.observeFiledNotes()

    suspend fun createNoteFolder(name: String, parentId: String?): String {
        val id = newId()
        val sortOrder = (notesDao.maxFolderSortOrder() ?: -1) + 1
        notesDao.upsertFolder(NoteFolderEntity(id = id, name = name, sortOrder = sortOrder, parentId = parentId, updatedAt = nowIso()))
        return id
    }

    suspend fun renameNoteFolder(id: String, name: String) {
        notesDao.renameFolder(id, name, nowIso())
    }

    /** La carpeta, las de debajo y sus enlaces: las notas se quedan en su día. */
    suspend fun removeNoteFolder(id: String) {
        val folders = notesDao.getLiveFolders()
        val ids = mutableListOf(id)
        var i = 0
        while (i < ids.size) {
            folders.filter { it.parentId == ids[i] && it.id !in ids }.forEach { ids += it.id }
            i++
        }
        val now = nowIso()
        notesDao.softDeleteFolders(ids, now)
        notesDao.softDeleteItemsInFolders(ids, now)
    }

    /** Borrado lógico y revivir, como el resto de filas sincronizadas; toca todas las filas del par. */
    suspend fun setNoteInFolder(noteId: String, folderId: String, inFolder: Boolean) {
        val now = nowIso()
        val rows = notesDao.getFolderItems(noteId, folderId)
        if (rows.isNotEmpty()) {
            rows.forEach { notesDao.upsertFolderItem(it.copy(deleted = !inFolder, updatedAt = now)) }
        } else if (inFolder) {
            notesDao.upsertFolderItem(NoteFolderItemEntity(id = newId(), noteId = noteId, folderId = folderId, updatedAt = now))
        }
    }

    // --- caption del día ---

    suspend fun getCaption(date: String): DayCaptionEntity? = notesDao.getCaptionForDate(date)

    fun observeCaptionsInRange(fromDate: String, toDate: String) = notesDao.observeCaptionsInRange(fromDate, toDate)

    suspend fun setCaption(date: String, caption: String) {
        val trimmed = caption.take(DAY_CAPTION_MAX_LENGTH)
        val existing = notesDao.getCaptionForDate(date)
        notesDao.upsertCaption(
            DayCaptionEntity(id = existing?.id ?: newId(), date = date, caption = trimmed, updatedAt = nowIso()),
        )
    }
}
