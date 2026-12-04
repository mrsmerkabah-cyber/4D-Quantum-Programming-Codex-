package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.CodexWatchSection
import com.example.ui.components.CreditsAndLicenseSection
import com.example.ui.components.DualLayerPayloadTable
import com.example.ui.components.EncoderBar
import com.example.ui.components.FormalMappingSection
import com.example.ui.components.HeroBanner
import com.example.ui.components.HowItWorksSection
import com.example.ui.components.LayersAndStreamsSection
import com.example.ui.components.SpatialMatrixPanel
import com.example.ui.components.SuperpositionVectorSection
import com.example.ui.components.TelemetryStatsSection
import com.example.ui.components.TesseractSection
import com.example.ui.components.TrajectorySection
import com.example.ui.components.TranslatorPanel
import com.example.ui.theme.AbyssalCanvasTop
import com.example.ui.theme.AbyssalDeep
import com.example.ui.theme.AbyssalVoid
import com.example.ui.theme.CodexDim
import com.example.ui.theme.CyanTintStrong
import com.example.ui.theme.MetatronHypercubeTheme
import com.example.ui.theme.QuantumCyan
import com.example.viewmodel.MetatronTab
import com.example.viewmodel.MetatronUiState
import com.example.viewmodel.MetatronViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AbyssalVoid.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(AbyssalDeep.toArgb()),
        )
        setContent {
            MetatronHypercubeTheme {
                MetatronAppRoot()
            }
        }
    }
}

private data class NavDestination(
    val tab: MetatronTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(
        tab = MetatronTab.CODEX_4D,
        labelRes = R.string.nav_codex_4d,
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        tag = "nav_codex_4d",
    ),
    NavDestination(
        tab = MetatronTab.STREAMS_STATS,
        labelRes = R.string.nav_streams_stats,
        selectedIcon = Icons.Filled.Analytics,
        unselectedIcon = Icons.Outlined.Analytics,
        tag = "nav_streams_stats",
    ),
    NavDestination(
        tab = MetatronTab.TRANSLATOR,
        labelRes = R.string.nav_translator,
        selectedIcon = Icons.Filled.Translate,
        unselectedIcon = Icons.Outlined.Translate,
        tag = "nav_translator",
    ),
    NavDestination(
        tab = MetatronTab.WATCH_SPEC,
        labelRes = R.string.nav_watch_spec,
        selectedIcon = Icons.Filled.Radar,
        unselectedIcon = Icons.Outlined.Radar,
        tag = "nav_watch_spec",
    ),
)

@Composable
fun MetatronAppRoot(
    viewModel: MetatronViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    if (state.currentTab != MetatronTab.CODEX_4D) {
        BackHandler {
            viewModel.selectTab(MetatronTab.CODEX_4D)
        }
    }

    val onShare = {
        val shareText = viewModel.buildSharePayloadText()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Metatron Hypercube Payload")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.action_share)))
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(AbyssalCanvasTop, AbyssalVoid, AbyssalVoid)
                )
            ),
    ) {
        val useRail = maxWidth >= 760.dp

        if (useRail) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavigationRail(
                        containerColor = AbyssalDeep,
                        contentColor = QuantumCyan,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(Modifier.height(12.dp))
                        for (dest in NAV_DESTINATIONS) {
                            val selected = state.currentTab == dest.tab
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = {
                                    Text(label, style = MaterialTheme.typography.labelSmall)
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = QuantumCyan,
                                    selectedTextColor = QuantumCyan,
                                    indicatorColor = CyanTintStrong,
                                    unselectedIconColor = CodexDim,
                                    unselectedTextColor = CodexDim,
                                ),
                                modifier = Modifier.testTag(dest.tag),
                            )
                        }
                    }

                    MainWorkspaceContent(
                        state = state,
                        wideLayout = true,
                        viewModel = viewModel,
                        onShare = onShare,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = AbyssalDeep,
                        contentColor = QuantumCyan,
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        for (dest in NAV_DESTINATIONS) {
                            val selected = state.currentTab == dest.tab
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = {
                                    Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = QuantumCyan,
                                    selectedTextColor = QuantumCyan,
                                    indicatorColor = CyanTintStrong,
                                    unselectedIconColor = CodexDim,
                                    unselectedTextColor = CodexDim,
                                ),
                                modifier = Modifier.testTag(dest.tag),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                MainWorkspaceContent(
                    state = state,
                    wideLayout = false,
                    viewModel = viewModel,
                    onShare = onShare,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            }
        }
    }
}

@Composable
private fun MainWorkspaceContent(
    state: MetatronUiState,
    wideLayout: Boolean,
    viewModel: MetatronViewModel,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = if (wideLayout) 1140.dp else 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.currentTab == MetatronTab.CODEX_4D) {
                item(key = "hero") {
                    HeroBanner(verify = state.analysis.verify)
                }
            }

            if (state.currentTab != MetatronTab.WATCH_SPEC) {
                item(key = "encoder_bar") {
                    EncoderBar(
                        payloadInput = state.payloadInput,
                        statusMessage = state.statusMessage,
                        statusIsPositive = state.statusIsPositive,
                        onInputChange = viewModel::updatePayloadInput,
                        onEncode = { viewModel.encodePayload() },
                        onMeasure = viewModel::measureWavefunction,
                        onRandom = viewModel::pickRandomPreset,
                        onShare = onShare,
                    )
                }
            }

            when (state.currentTab) {
                MetatronTab.CODEX_4D -> {
                    if (wideLayout) {
                        item(key = "wide_codex_pair") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                TesseractSection(
                                    analysis = state.analysis,
                                    selectedIndex = state.selectedIndex,
                                    autoRotate = state.autoRotate,
                                    resetViewNonce = state.resetViewNonce,
                                    onPickNode = viewModel::selectNode,
                                    onToggleAutoRotate = viewModel::toggleAutoRotate,
                                    onResetView = viewModel::resetTesseractView,
                                    modifier = Modifier.weight(1.15f),
                                )
                                SpatialMatrixPanel(
                                    payload = state.analysis.payload,
                                    selectedIndex = state.selectedIndex,
                                    onSelectK = viewModel::selectMatrixCell,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    } else {
                        item(key = "tesseract") {
                            TesseractSection(
                                analysis = state.analysis,
                                selectedIndex = state.selectedIndex,
                                autoRotate = state.autoRotate,
                                resetViewNonce = state.resetViewNonce,
                                onPickNode = viewModel::selectNode,
                                onToggleAutoRotate = viewModel::toggleAutoRotate,
                                onResetView = viewModel::resetTesseractView,
                            )
                        }
                        item(key = "matrix") {
                            SpatialMatrixPanel(
                                payload = state.analysis.payload,
                                selectedIndex = state.selectedIndex,
                                onSelectK = viewModel::selectMatrixCell,
                            )
                        }
                    }
                }

                MetatronTab.STREAMS_STATS -> {
                    item(key = "payload_table") {
                        DualLayerPayloadTable(
                            analysis = state.analysis,
                            selectedIndex = state.selectedIndex,
                            onSelectNode = viewModel::selectNode,
                        )
                    }
                    item(key = "trajectory") {
                        TrajectorySection(
                            analysis = state.analysis,
                            selectedIndex = state.selectedIndex,
                            onSelectNode = viewModel::selectNode,
                        )
                    }
                    item(key = "streams") {
                        LayersAndStreamsSection(analysis = state.analysis)
                    }
                    item(key = "stats") {
                        TelemetryStatsSection(analysis = state.analysis)
                    }
                    item(key = "state_vector") {
                        SuperpositionVectorSection(analysis = state.analysis)
                    }
                }

                MetatronTab.TRANSLATOR -> {
                    item(key = "translator") {
                        TranslatorPanel(
                            translatorInput = state.translatorInput,
                            selectedFormat = state.translatorFormat,
                            decodeResult = state.decodeResult,
                            analysis = state.analysis,
                            wireVerification = state.wireVerification,
                            onInputChange = viewModel::updateTranslatorInput,
                            onSelectFormat = viewModel::setTranslatorFormat,
                            onDecode = { viewModel.decodeTranslator() },
                            onDecodeAndLoad = viewModel::decodeAndLoadIntoCodex,
                            onExample = viewModel::loadTranslatorExample,
                        )
                    }
                }

                MetatronTab.WATCH_SPEC -> {
                    item(key = "codex_watch") {
                        CodexWatchSection(
                            watchScan = state.watchScan,
                            scanning = state.watchScanning,
                            progressSource = state.watchProgressSource,
                            onScan = { viewModel.scanWatch(force = true) },
                        )
                    }
                    item(key = "formal_mapping") {
                        FormalMappingSection()
                    }
                    item(key = "how_it_works") {
                        HowItWorksSection(referenceVerification = state.referenceVerification)
                    }
                    item(key = "credits_license") {
                        CreditsAndLicenseSection(verify = state.analysis.verify)
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
