package com.example.model

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.FavoriteBorder
import com.example.R
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.LavenderTint
import com.example.ui.theme.MarigoldTint
import com.example.ui.theme.RoseBlushTint
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SageTint
import com.example.ui.theme.TerracottaTint

enum class Occasion(
  val routeId: String,
  @param:StringRes val titleRes: Int,
  @param:StringRes val subtitleRes: Int,
  val icon: ImageVector,
  val badgeBgLight: Color,
  val iconTint: Color,
) {
  WEDDING(
    routeId = "wedding",
    titleRes = R.string.occasion_wedding,
    subtitleRes = R.string.occasion_wedding_desc,
    icon = Icons.Outlined.FavoriteBorder,
    badgeBgLight = RoseBlushTint,
    iconTint = RoyalPlum,
  ),
  BIRTHDAY(
    routeId = "birthday",
    titleRes = R.string.occasion_birthday,
    subtitleRes = R.string.occasion_birthday_desc,
    icon = Icons.Outlined.Cake,
    badgeBgLight = MarigoldTint,
    iconTint = AntiqueGold,
  ),
  ANNIVERSARY(
    routeId = "anniversary",
    titleRes = R.string.occasion_anniversary,
    subtitleRes = R.string.occasion_anniversary_desc,
    icon = Icons.Outlined.Celebration,
    badgeBgLight = LavenderTint,
    iconTint = RoyalPlum,
  ),
  FESTIVAL(
    routeId = "festival",
    titleRes = R.string.occasion_festival,
    subtitleRes = R.string.occasion_festival_desc,
    icon = Icons.Outlined.AutoAwesome,
    badgeBgLight = MarigoldTint,
    iconTint = AntiqueGold,
  ),
  ENGAGEMENT(
    routeId = "engagement",
    titleRes = R.string.occasion_engagement,
    subtitleRes = R.string.occasion_engagement_desc,
    icon = Icons.Outlined.Diamond,
    badgeBgLight = LavenderTint,
    iconTint = RoyalPlum,
  ),
  BABY_SHOWER(
    routeId = "baby_shower",
    titleRes = R.string.occasion_baby_shower,
    subtitleRes = R.string.occasion_baby_shower_desc,
    icon = Icons.Outlined.ChildCare,
    badgeBgLight = SageTint,
    iconTint = RoyalPlum,
  ),
  CUSTOM_EVENT(
    routeId = "custom_event",
    titleRes = R.string.occasion_custom_event,
    subtitleRes = R.string.occasion_custom_event_desc,
    icon = Icons.Outlined.EditCalendar,
    badgeBgLight = TerracottaTint,
    iconTint = AntiqueGold,
  );

  companion object {
    fun fromRouteId(routeId: String?): Occasion =
      entries.firstOrNull { it.routeId == routeId } ?: CUSTOM_EVENT
  }
}

data class InvitationDesign(
  val id: String,
  val title: String,
  val occasion: Occasion,
  val updatedAtLabel: String,
)
