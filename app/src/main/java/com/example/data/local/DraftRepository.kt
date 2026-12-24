package com.example.data.local

import com.example.model.EditableTextLayer
import com.example.model.InvitationTemplate
import com.example.model.TemplateLanguage
import com.example.ui.studio.SavedInvitationCard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface DraftRepository {
  fun observeSavedDesigns(): Flow<List<SavedInvitationCard>>

  suspend fun saveDraft(
    draftId: String,
    template: InvitationTemplate,
    title: String,
    language: TemplateLanguage,
    layers: List<EditableTextLayer>,
    createdAtMillis: Long?,
    eventDateMillis: Long? = null,
    eventHour: Int? = null,
    eventMinute: Int? = null,
    use24HourFormat: Boolean = false,
  ): SavedInvitationCard

  suspend fun deleteDraft(draftId: String)
}

class RoomDraftRepository(
  private val draftDao: DraftDao,
) : DraftRepository {

  override fun observeSavedDesigns(): Flow<List<SavedInvitationCard>> =
    draftDao.observeAllDrafts().map { entities ->
      entities.mapNotNull { entity ->
        DraftJsonCodec.toSavedCardOrNull(entity)
      }
    }

  override suspend fun saveDraft(
    draftId: String,
    template: InvitationTemplate,
    title: String,
    language: TemplateLanguage,
    layers: List<EditableTextLayer>,
    createdAtMillis: Long?,
    eventDateMillis: Long?,
    eventHour: Int?,
    eventMinute: Int?,
    use24HourFormat: Boolean,
  ): SavedInvitationCard {
    val now = System.currentTimeMillis()
    val existingCreatedAt = createdAtMillis ?: draftDao.getDraftById(draftId)?.createdAtMillis ?: now
    val entity =
      DraftEntity(
        id = draftId,
        templateId = template.id,
        occasionRouteId = template.occasion.routeId,
        title = title,
        languageCode = language.code,
        layersJson = DraftJsonCodec.encodeLayers(layers),
        createdAtMillis = existingCreatedAt,
        updatedAtMillis = now,
        eventDateMillis = eventDateMillis,
        eventHour = eventHour,
        eventMinute = eventMinute,
        use24HourFormat = use24HourFormat,
      )
    draftDao.upsertDraft(entity)
    return DraftJsonCodec.toSavedCardOrNull(entity, now)
      ?: error("Failed to map persisted draft for template ${template.id}")
  }

  override suspend fun deleteDraft(draftId: String) {
    draftDao.deleteDraftById(draftId)
  }
}
