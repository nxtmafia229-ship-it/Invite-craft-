package com.example.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R

enum class InviteCraftTab(
  val route: String,
  @param:StringRes val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  HOME(
    route = "home",
    labelRes = R.string.nav_home,
    selectedIcon = Icons.Filled.Home,
    unselectedIcon = Icons.Outlined.Home,
    testTag = "nav_home",
  ),
  MY_DESIGNS(
    route = "my_designs",
    labelRes = R.string.nav_my_designs,
    selectedIcon = Icons.Filled.Style,
    unselectedIcon = Icons.Outlined.Style,
    testTag = "nav_my_designs",
  ),
  SETTINGS(
    route = "settings",
    labelRes = R.string.nav_settings,
    selectedIcon = Icons.Filled.Settings,
    unselectedIcon = Icons.Outlined.Settings,
    testTag = "nav_settings",
  ),
}

@Composable
fun InviteCraftBottomBar(
  currentRoute: String?,
  onSelectTab: (InviteCraftTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  androidx.compose.foundation.layout.Column(modifier = modifier) {
    HorizontalDivider(
      thickness = 1.dp,
      color = MaterialTheme.colorScheme.outlineVariant,
    )
    NavigationBar(
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface,
      windowInsets = WindowInsets.navigationBars,
      tonalElevation = 0.dp,
    ) {
      InviteCraftTab.entries.forEach { tab ->
        val selected = currentRoute == tab.route
        val label = stringResource(tab.labelRes)
        NavigationBarItem(
          selected = selected,
          onClick = { onSelectTab(tab) },
          modifier = Modifier.testTag(tab.testTag),
          icon = {
            Icon(
              imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
              contentDescription = label,
            )
          },
          label = {
            Text(
              text = label,
              style = MaterialTheme.typography.labelMedium,
            )
          },
          colors =
            NavigationBarItemDefaults.colors(
              selectedIconColor = MaterialTheme.colorScheme.primary,
              selectedTextColor = MaterialTheme.colorScheme.primary,
              indicatorColor = MaterialTheme.colorScheme.primaryContainer,
              unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
              unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
      }
    }
  }
}

@Composable
fun InviteCraftNavigationRail(
  currentRoute: String?,
  onSelectTab: (InviteCraftTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  NavigationRail(
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
    modifier = modifier,
  ) {
    InviteCraftTab.entries.forEach { tab ->
      val selected = currentRoute == tab.route
      val label = stringResource(tab.labelRes)
      NavigationRailItem(
        selected = selected,
        onClick = { onSelectTab(tab) },
        modifier = Modifier.testTag(tab.testTag),
        icon = {
          Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = label,
          )
        },
        label = {
          Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
          )
        },
        colors =
          NavigationRailItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
          ),
      )
    }
  }
}
