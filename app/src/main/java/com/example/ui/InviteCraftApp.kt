package com.example.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.TemplateRepository
import com.example.export.AndroidInvitationMediaExporter
import com.example.model.Occasion
import com.example.ui.components.InviteCraftBottomBar
import com.example.ui.components.InviteCraftNavigationRail
import com.example.ui.components.InviteCraftTab
import com.example.ui.gallery.TemplateGalleryViewModel
import com.example.ui.home.HomeViewModel
import com.example.ui.screens.EventDetailsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InvitationEditorScreen
import com.example.ui.screens.MyDesignsPlaceholderScreen
import com.example.ui.screens.SettingsPlaceholderScreen
import com.example.ui.screens.TemplateGalleryScreen
import com.example.ui.screens.TemplatePreviewScreen
import com.example.ui.studio.StudioSessionViewModel

private const val ROUTE_OCCASION_PREFIX = "occasion"
private const val ARG_OCCASION_ID = "occasionId"
private const val ROUTE_OCCASION_PATTERN = "$ROUTE_OCCASION_PREFIX/{$ARG_OCCASION_ID}"

private const val ROUTE_PREVIEW_PREFIX = "template_preview"
private const val ROUTE_DETAILS_PREFIX = "event_details"
private const val ROUTE_EDITOR_PREFIX = "editor"
private const val ARG_TEMPLATE_ID = "templateId"

private const val ROUTE_PREVIEW_PATTERN = "$ROUTE_PREVIEW_PREFIX/{$ARG_TEMPLATE_ID}"
private const val ROUTE_DETAILS_PATTERN = "$ROUTE_DETAILS_PREFIX/{$ARG_TEMPLATE_ID}"
private const val ROUTE_EDITOR_PATTERN = "$ROUTE_EDITOR_PREFIX/{$ARG_TEMPLATE_ID}"

@Composable
fun InviteCraftApp(
  homeViewModel: HomeViewModel = viewModel(),
  galleryViewModel: TemplateGalleryViewModel = viewModel(),
  studioViewModel: StudioSessionViewModel =
    viewModel(factory = StudioSessionViewModel.factory(LocalContext.current)),
) {
  val context = LocalContext.current
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route
  val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()
  val galleryUiState by galleryViewModel.uiState.collectAsStateWithLifecycle()
  val studioUiState by studioViewModel.uiState.collectAsStateWithLifecycle()

  val shareLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
      studioViewModel.consumeShareEvent()
    }

  val pendingShare = studioUiState.pendingShareEvent
  val shareOccasionLabel =
    studioUiState.selectedTemplate?.occasion?.let { stringResource(it.titleRes) }.orEmpty()
  val shareFailedFallback = stringResource(R.string.editor_share_failed)

  LaunchedEffect(pendingShare) {
    if (pendingShare != null) {
      val chooserIntent =
        AndroidInvitationMediaExporter.buildShareChooserIntent(
          context = context,
          result = pendingShare,
          occasionName = shareOccasionLabel.ifBlank { "InviteCraft" },
        )
      studioViewModel.consumeShareEvent()
      runCatching { shareLauncher.launch(chooserIntent) }
        .onFailure { error ->
          studioViewModel.onShareLaunchFailed(error.message ?: shareFailedFallback)
        }
    }
  }

  val storagePermissionDeniedMessage =
    stringResource(R.string.editor_export_storage_permission_denied)

  val legacyStoragePermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
      if (isGranted) {
        studioViewModel.exportToGallery()
      } else {
        studioViewModel.onStoragePermissionDenied(storagePermissionDeniedMessage)
      }
    }

  val onRequestGalleryExport: () -> Unit = {
    if (AndroidInvitationMediaExporter.hasLegacyGalleryWritePermission(context)) {
      studioViewModel.exportToGallery()
    } else {
      legacyStoragePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }
  }

  val isTopLevelTab = InviteCraftTab.entries.any { it.route == currentRoute }

  val onSelectTab: (InviteCraftTab) -> Unit = { tab ->
    navController.navigate(tab.route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  val onNavigateToOccasion: (Occasion) -> Unit = { occasion ->
    navController.navigate("$ROUTE_OCCASION_PREFIX/${occasion.routeId}") {
      launchSingleTop = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (useNavigationRail && isTopLevelTab) {
        InviteCraftNavigationRail(
          currentRoute = currentRoute,
          onSelectTab = onSelectTab,
        )
      }

      Scaffold(
        modifier = Modifier.weight(1f).fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
          if (!useNavigationRail && isTopLevelTab) {
            InviteCraftBottomBar(
              currentRoute = currentRoute,
              onSelectTab = onSelectTab,
            )
          }
        },
      ) { innerPadding ->
        NavHost(
          navController = navController,
          startDestination = InviteCraftTab.HOME.route,
          modifier =
            Modifier.fillMaxSize()
              .padding(innerPadding)
              .consumeWindowInsets(innerPadding),
        ) {
          composable(route = InviteCraftTab.HOME.route) {
            HomeScreen(
              uiState = homeUiState,
              onOccasionClick = onNavigateToOccasion,
              onSettingsClick = { onSelectTab(InviteCraftTab.SETTINGS) },
              savedDesigns = studioUiState.savedDesigns,
              onSavedDesignClick = { saved ->
                studioViewModel.openSavedDesign(saved)
                navController.navigate("$ROUTE_EDITOR_PREFIX/${saved.template.id}") {
                  launchSingleTop = true
                }
              },
            )
          }

          composable(route = InviteCraftTab.MY_DESIGNS.route) {
            MyDesignsPlaceholderScreen(
              onNavigateBack = { navController.popBackStack() },
              onOccasionSelected = onNavigateToOccasion,
              savedDesigns = studioUiState.savedDesigns,
              onSavedDesignClick = { saved ->
                studioViewModel.openSavedDesign(saved)
                navController.navigate("$ROUTE_EDITOR_PREFIX/${saved.template.id}") {
                  launchSingleTop = true
                }
              },
            )
          }

          composable(route = InviteCraftTab.SETTINGS.route) {
            SettingsPlaceholderScreen(
              onNavigateBack = { navController.popBackStack() },
            )
          }

          composable(
            route = ROUTE_OCCASION_PATTERN,
            arguments =
              listOf(
                navArgument(ARG_OCCASION_ID) {
                  type = NavType.StringType
                },
              ),
          ) { backStackEntry ->
            val occasionId = backStackEntry.arguments?.getString(ARG_OCCASION_ID)
            val occasion = Occasion.fromRouteId(occasionId)

            LaunchedEffect(occasion) {
              galleryViewModel.loadOccasion(occasion)
            }

            TemplateGalleryScreen(
              uiState = galleryUiState,
              onSearchQueryChange = galleryViewModel::onSearchQueryChange,
              onStyleSelected = galleryViewModel::onStyleSelected,
              onLanguageToggle = galleryViewModel::onLanguageToggle,
              onResetFilters = galleryViewModel::resetFilters,
              onTemplateClick = { template ->
                studioViewModel.selectTemplate(template, galleryUiState.previewLanguage)
                navController.navigate("$ROUTE_PREVIEW_PREFIX/${template.id}") {
                  launchSingleTop = true
                }
              },
              onNavigateBack = { navController.popBackStack() },
            )
          }

          composable(
            route = ROUTE_PREVIEW_PATTERN,
            arguments =
              listOf(
                navArgument(ARG_TEMPLATE_ID) {
                  type = NavType.StringType
                },
              ),
          ) { backStackEntry ->
            val templateId = backStackEntry.arguments?.getString(ARG_TEMPLATE_ID)
            LaunchedEffect(templateId) {
              studioViewModel.ensureTemplateLoaded(templateId)
            }
            val template =
              studioUiState.selectedTemplate ?: TemplateRepository.findById(templateId)
            if (template != null) {
              TemplatePreviewScreen(
                template = template,
                language = studioUiState.language,
                onLanguageChange = studioViewModel::setLanguage,
                onUseTemplate = {
                  navController.navigate("$ROUTE_DETAILS_PREFIX/${template.id}") {
                    launchSingleTop = true
                  }
                },
                onNavigateBack = { navController.popBackStack() },
              )
            }
          }

          composable(
            route = ROUTE_DETAILS_PATTERN,
            arguments =
              listOf(
                navArgument(ARG_TEMPLATE_ID) {
                  type = NavType.StringType
                },
              ),
          ) { backStackEntry ->
            val templateId = backStackEntry.arguments?.getString(ARG_TEMPLATE_ID)
            LaunchedEffect(templateId) {
              studioViewModel.ensureTemplateLoaded(templateId)
            }
            val template =
              studioUiState.selectedTemplate ?: TemplateRepository.findById(templateId)
            val draft = studioUiState.eventDraft
            if (template != null && draft != null) {
              EventDetailsScreen(
                template = template,
                draft = draft,
                language = studioUiState.language,
                onLanguageChange = studioViewModel::setLanguage,
                onUpdateField = studioViewModel::updateDraftField,
                onUpdateEventDateTime = studioViewModel::updateEventDateTime,
                onContinueToEditor = {
                  studioViewModel.applyDraftToEditor()
                  navController.navigate("$ROUTE_EDITOR_PREFIX/${template.id}") {
                    launchSingleTop = true
                  }
                },
                onNavigateBack = { navController.popBackStack() },
              )
            }
          }

          composable(
            route = ROUTE_EDITOR_PATTERN,
            arguments =
              listOf(
                navArgument(ARG_TEMPLATE_ID) {
                  type = NavType.StringType
                },
              ),
          ) { backStackEntry ->
            val templateId = backStackEntry.arguments?.getString(ARG_TEMPLATE_ID)
            LaunchedEffect(templateId) {
              studioViewModel.ensureTemplateLoaded(templateId)
            }
            val template =
              studioUiState.selectedTemplate ?: TemplateRepository.findById(templateId)
            if (template != null) {
              val currentDraft = studioUiState.eventDraft
              InvitationEditorScreen(
                template = template,
                layers = studioUiState.editorLayers.ifEmpty { template.textLayers },
                activeLayerId = studioUiState.activeLayerId,
                language = studioUiState.language,
                recentColors = studioUiState.recentColors,
                canUndo = studioUiState.canUndo,
                canRedo = studioUiState.canRedo,
                exportFormat = studioUiState.exportFormat,
                isExporting = studioUiState.isExporting,
                isSharing = studioUiState.isSharing,
                statusFeedback = studioUiState.statusFeedback,
                eventDateMillis = currentDraft?.eventDateMillis,
                eventHour = currentDraft?.eventHour,
                eventMinute = currentDraft?.eventMinute,
                use24HourFormat = currentDraft?.use24HourFormat ?: false,
                onLanguageChange = studioViewModel::setLanguage,
                onSelectLayer = studioViewModel::selectActiveLayer,
                onBeginDragLayer = studioViewModel::beginDragLayer,
                onDragLayerToFraction = studioViewModel::dragLayerToFraction,
                onBeginPinchResize = studioViewModel::beginPinchResize,
                onPinchResizeFactor = studioViewModel::pinchResizeActiveLayer,
                onUpdateLayerText = studioViewModel::updateLayerText,
                onUpdateEventDateTime = studioViewModel::updateEventDateTime,
                onStepFontSize = studioViewModel::stepActiveLayerFontSize,
                onUpdateColor = studioViewModel::updateActiveLayerColor,
                onUpdateFontStyle = studioViewModel::updateActiveLayerFontStyle,
                onToggleBold = studioViewModel::toggleActiveLayerBold,
                onToggleItalic = studioViewModel::toggleActiveLayerItalic,
                onUpdateAlign = studioViewModel::updateActiveLayerAlign,
                onBringForward = studioViewModel::bringActiveLayerForward,
                onSendBackward = studioViewModel::sendActiveLayerBackward,
                onResetLayerPosition = studioViewModel::resetActiveLayerPosition,
                onUndo = studioViewModel::undo,
                onRedo = studioViewModel::redo,
                onSelectExportFormat = studioViewModel::setExportFormat,
                onSaveDesign = { studioViewModel.saveCurrentDesign() },
                onExportImage = onRequestGalleryExport,
                onShareInvitation = { studioViewModel.prepareShare() },
                onFeedbackConsumed = studioViewModel::clearStatusFeedback,
                onNavigateBack = { navController.popBackStack() },
              )
            }
          }
        }
      }
    }
  }
}
