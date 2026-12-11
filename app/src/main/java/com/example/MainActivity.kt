package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Grid4x4
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Grid4x4
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.ComplexCalcScreen
import com.example.ui.screens.LogicBaseScreen
import com.example.ui.screens.MatrixScreen
import com.example.ui.screens.PlotScreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.VectorCalcTheme
import com.example.viewmodel.VectorCalcViewModel
import com.example.viewmodel.WorkspaceTab

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: VectorCalcViewModel = viewModel()
            val darkTheme by vm.darkTheme.collectAsStateWithLifecycle()

            SideEffect {
                val style = if (darkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            VectorCalcTheme(darkTheme = darkTheme) {
                VectorCalcApp(viewModel = vm, darkTheme = darkTheme)
            }
        }
    }
}

private data class NavItemSpec(
    val tab: WorkspaceTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val subtitle: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VectorCalcApp(
    viewModel: VectorCalcViewModel,
    darkTheme: Boolean
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val calcState by viewModel.calcState.collectAsStateWithLifecycle()
    val matrixState by viewModel.matrixState.collectAsStateWithLifecycle()
    val logicState by viewModel.logicState.collectAsStateWithLifecycle()
    val plotState by viewModel.plotState.collectAsStateWithLifecycle()

    // Back gesture returns from secondary workspaces to the main calculator
    BackHandler(enabled = selectedTab != WorkspaceTab.CALC) {
        viewModel.selectTab(WorkspaceTab.CALC)
    }

    val navItems = listOf(
        NavItemSpec(WorkspaceTab.CALC, R.string.tab_calc, Icons.Filled.Calculate, Icons.Outlined.Calculate, "COMPLEX & SCI"),
        NavItemSpec(WorkspaceTab.MATRIX, R.string.tab_matrix, Icons.Filled.Grid4x4, Icons.Outlined.Grid4x4, "LINEAR & e^(At)"),
        NavItemSpec(WorkspaceTab.LOGIC, R.string.tab_logic, Icons.Filled.Memory, Icons.Outlined.Memory, "BASE & K-MAP"),
        NavItemSpec(WorkspaceTab.PLOT, R.string.tab_plot, Icons.Filled.ShowChart, Icons.Outlined.ShowChart, "2D / 3D / f(z)")
    )
    val currentSpec = navItems.first { it.tab == selectedTab }
    val cs = MaterialTheme.colorScheme

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = cs.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = cs.background,
                        titleContentColor = cs.onBackground
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Surface(
                                color = cs.primaryContainer,
                                shape = MaterialTheme.shapes.extraSmall
                            ) {
                                Text(
                                    text = currentSpec.subtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        color = cs.onPrimaryContainer
                                    ),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = viewModel::toggleTheme,
                            modifier = Modifier.testTag("theme_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = stringResource(R.string.toggle_theme),
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = cs.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { item ->
                            val isSelected = selectedTab == item.tab
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = cs.primary,
                                    selectedTextColor = cs.primary,
                                    indicatorColor = cs.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = cs.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { item ->
                            val isSelected = selectedTab == item.tab
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag("rail_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        when (selectedTab) {
                            WorkspaceTab.CALC -> ComplexCalcScreen(
                                state = calcState,
                                onAppendToken = viewModel::appendCalcToken,
                                onBackspace = viewModel::backspaceCalc,
                                onClear = viewModel::clearCalc,
                                onEvaluate = viewModel::evaluateCalcCommit,
                                onToggleAngleMode = viewModel::toggleAngleMode,
                                onTogglePolarPrimary = viewModel::togglePolarPrimary,
                                onToggleSecond = viewModel::toggleSecondFunctions,
                                onShowHistory = viewModel::setHistorySheetVisible,
                                onRecallHistory = viewModel::recallHistoryEntry
                            )
                            WorkspaceTab.MATRIX -> MatrixScreen(
                                state = matrixState,
                                onSelectEditor = viewModel::selectMatrixEditor,
                                onResize = viewModel::resizeMatrix,
                                onCellChange = viewModel::updateMatrixCell,
                                onUpdateTText = viewModel::updateMatrixTText,
                                onUpdateTSlider = viewModel::updateMatrixTSlider,
                                onUpdatePowerN = viewModel::updateMatrixPowerN,
                                onRunOp = viewModel::runMatrixOperation,
                                onLoadPreset = viewModel::loadMatrixPreset,
                                onUseResultAsA = viewModel::useResultAsMatrixA,
                                onPlotTrajectory = viewModel::plotMatrixExponentialTrajectory
                            )
                            WorkspaceTab.LOGIC -> LogicBaseScreen(
                                state = logicState,
                                onSelectSubTab = viewModel::selectLogicSubTab,
                                onSelectBase = viewModel::selectBase,
                                onSelectBitWidth = viewModel::selectBitWidth,
                                onToggleSigned = viewModel::toggleSigned,
                                onAppendDigit = viewModel::appendBaseDigit,
                                onBackspace = viewModel::backspaceBase,
                                onClearBase = viewModel::clearBase,
                                onToggleBit = viewModel::toggleBit,
                                onBitwiseOp = viewModel::triggerBitwiseOp,
                                onCommitBitwise = viewModel::commitBitwiseOp,
                                onSetBoolVars = viewModel::setBoolVarCount,
                                onToggleKMapCell = viewModel::toggleKMapCell,
                                onClearKMap = viewModel::clearKMap,
                                onUpdateBoolExpr = viewModel::updateBoolExpressionText,
                                onApplyBoolExpr = viewModel::applyBoolExpression,
                                onLoadBoolPreset = viewModel::loadBoolPreset
                            )
                            WorkspaceTab.PLOT -> PlotScreen(
                                state = plotState,
                                onSelectMode = viewModel::selectPlotMode,
                                onUpdateCurve2D = viewModel::updateCurve2D,
                                onToggleCurve2D = viewModel::toggleCurve2D,
                                onAddCurve2D = viewModel::addCurve2D,
                                onRemoveCurve2D = viewModel::removeCurve2D,
                                onPanZoom2D = viewModel::panAndZoom2D,
                                onResetView = viewModel::resetPlotView,
                                onTraceX = viewModel::setTraceX,
                                onUpdateSurfaceExpr = viewModel::updateSurfaceExpr,
                                onToggleWireframe = viewModel::toggleSurfaceWireframe,
                                onOrbit3D = viewModel::orbit3D,
                                onUpdateParametric = viewModel::updateParametricExprs,
                                onUpdateComplexExpr = viewModel::updateComplexPlotExpr
                            )
                        }
                    }
                }
            }
        }
    }
}
