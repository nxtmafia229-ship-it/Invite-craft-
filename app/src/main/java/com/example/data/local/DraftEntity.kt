package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "invitation_drafts")
data class DraftEntity(
  @PrimaryKey val id: String,
  val templateId: String,
  val occasionRouteId: String,
  val title: String,
  val languageCode: String,
  val layersJson: String,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
  val eventDateMillis: Long? = null,
  val eventHour: Int? = null,
  val eventMinute: Int? = null,
  val use24HourFormat: Boolean = false,
)
