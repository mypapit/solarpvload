package net.mypapit.solarpvload.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import net.mypapit.solarpvload.data.preferences.ThemePreference
import net.mypapit.solarpvload.ui.components.SaveProfileDialog
import net.mypapit.solarpvload.ui.screens.CalculatorScreen
import net.mypapit.solarpvload.ui.screens.CreditsScreen
import net.mypapit.solarpvload.ui.screens.ProfilesScreen
import net.mypapit.solarpvload.ui.screens.VisualizationScreen
import net.mypapit.solarpvload.ui.theme.SolarPVLoadTheme

enum class SolarTab(
    val label: String,
    val icon: ImageVector,
) {
    CALCULATOR("Calculator", Icons.Rounded.Calculate),
    VISUALIZATIONS("Graphs", Icons.Rounded.AutoGraph),
    SAVED("Saved", Icons.Rounded.Bookmarks),
    CREDITS("Credits", Icons.Rounded.Info),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SolarApp(
    viewModel: SolarViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(SolarTab.CALCULATOR) }
    var profilesSection by rememberSaveable { mutableIntStateOf(0) }
    var showSaveDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    SolarPVLoadTheme(themePreference = uiState.themePreference) {
        if (showSaveDialog) {
            SaveProfileDialog(
                defaultName = "${uiState.inputs.volt}V ${uiState.inputs.arrayW.toInt()}W Solar",
                onDismiss = { showSaveDialog = false },
                onConfirm = { name, notes ->
                    viewModel.saveCurrentProfile(name, notes)
                    showSaveDialog = false
                },
            )
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Solar PV and Load Calculator",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    actions = {
                        val themeIcon = when (uiState.themePreference) {
                            ThemePreference.SYSTEM -> Icons.Rounded.SettingsBrightness
                            ThemePreference.LIGHT -> Icons.Rounded.LightMode
                            ThemePreference.DARK -> Icons.Rounded.DarkMode
                        }
                        IconButton(onClick = viewModel::cycleThemePreference) {
                            Icon(
                                imageVector = themeIcon,
                                contentDescription = "Theme: ${uiState.themePreference.label}",
                            )
                        }
                    },
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    SolarTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
            val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        val slideIn = slideInHorizontally(animationSpec = spatialSpec) { fullWidth ->
                            if (forward) fullWidth / 5 else -fullWidth / 5
                        } + fadeIn(animationSpec = effectsSpec)
                        val slideOut = slideOutHorizontally(animationSpec = spatialSpec) { fullWidth ->
                            if (forward) -fullWidth / 5 else fullWidth / 5
                        } + fadeOut(animationSpec = effectsSpec)
                        slideIn togetherWith slideOut
                    },
                    label = "tabTransition",
                ) { tab ->
                    when (tab) {
                        SolarTab.CALCULATOR -> CalculatorScreen(
                            uiState = uiState,
                            onNumericFieldChange = viewModel::updateNumericField,
                            onSliderOrPresetChange = viewModel::setFieldFromSliderOrPreset,
                            onBatteryTypeChange = viewModel::setBatteryType,
                            onVoltageChange = viewModel::setSystemVoltage,
                            onResetDefaults = viewModel::resetToDefaults,
                            onOpenSaveDialog = { showSaveDialog = true },
                            onNavigateToGraphs = { activeTab = SolarTab.VISUALIZATIONS },
                            onNavigateToLoadBuilder = {
                                profilesSection = 1
                                activeTab = SolarTab.SAVED
                            },
                        )

                        SolarTab.VISUALIZATIONS -> VisualizationScreen(
                            uiState = uiState,
                        )

                        SolarTab.SAVED -> ProfilesScreen(
                            uiState = uiState,
                            initialSection = profilesSection,
                            onOpenSaveDialog = { showSaveDialog = true },
                            onLoadProfile = { profile ->
                                viewModel.loadProfile(profile)
                                activeTab = SolarTab.CALCULATOR
                            },
                            onDeleteProfile = viewModel::deleteProfile,
                            onAddAppliance = viewModel::addAppliance,
                            onToggleAppliance = viewModel::toggleAppliance,
                            onDeleteAppliance = viewModel::deleteAppliance,
                            onApplyApplianceLoad = {
                                viewModel.applyApplianceWorksheetToLoad()
                                activeTab = SolarTab.CALCULATOR
                            },
                        )

                        SolarTab.CREDITS -> CreditsScreen()
                    }
                }
            }
        }
    }
}
