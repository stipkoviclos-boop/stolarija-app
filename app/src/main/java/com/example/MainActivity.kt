package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Window
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.OrderArchiveSheet
import com.example.ui.screens.OrderHeaderScreen
import com.example.ui.screens.OrderPdfPreviewScreen
import com.example.ui.screens.PositionEditorScreen
import com.example.ui.screens.PositionsListScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.WorkOrderViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: WorkOrderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureFullScreen()
        setContent {
            MyApplicationTheme {
                StolarijaApp(viewModel = viewModel)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureFullScreen()
        }
    }

    private fun configureFullScreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StolarijaApp(viewModel: WorkOrderViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isEditorOpen by viewModel.isEditorOpen.collectAsStateWithLifecycle()
    val editingPosition by viewModel.editingPosition.collectAsStateWithLifecycle()
    val isArchiveOpen by viewModel.isArchiveOpen.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AppTab.HEADER) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    // Return to Header tab on back press from secondary tabs
    BackHandler(enabled = !isEditorOpen && !isArchiveOpen && currentTab != AppTab.HEADER) {
        currentTab = AppTab.HEADER
    }

    if (isEditorOpen && editingPosition != null) {
        PositionEditorScreen(
            initialPosition = editingPosition!!,
            onSave = { updated, oldPhoto ->
                viewModel.savePosition(updated, oldPhoto)
                currentTab = AppTab.POSITIONS
            },
            onCancel = { viewModel.closeEditor() },
            onCopyPickedPhoto = { uri -> viewModel.savePickedPhoto(uri) },
            onCreateCameraTempFile = { viewModel.createCameraTempFile() },
            onDeleteUnusedPhoto = { path -> viewModel.deleteUnusedPhotoFile(path) },
            onShowMessage = { msg -> viewModel.showMessage(msg) }
        )
        return
    }

    val activeOrder = uiState.activeOrder
    val positionCount = activeOrder?.positions?.size ?: 0

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                title = {
                    Column {
                        Text(
                            text = when (currentTab) {
                                AppTab.HEADER -> "Stolarija • Nalog"
                                AppTab.POSITIONS -> "Pozicije naloga"
                                AppTab.PDF_PREVIEW -> "A4 PDF pregled"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        activeOrder?.let {
                            Text(
                                text = "${it.order.orderNumber} • ${it.order.customerName.ifBlank { "Novi klijent" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.createNewOrder() },
                        modifier = Modifier.testTag("topbar_new_order_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NoteAdd,
                            contentDescription = "Novi radni nalog"
                        )
                    }
                    IconButton(
                        onClick = { viewModel.openArchive(true) },
                        modifier = Modifier.testTag("topbar_archive_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = "Arhiva naloga"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (activeOrder != null && currentTab == AppTab.POSITIONS) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.openNewPositionEditor() },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Dodaj poziciju", fontWeight = FontWeight.Bold) },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.testTag("fab_add_position")
                )
            }
        },
        bottomBar = {
            NavigationBar(
                windowInsets = WindowInsets.navigationBars
            ) {
                AppTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = tab },
                        icon = { TabIcon(tab, selected, positionCount) },
                        label = { Text(tabLabel(tab)) },
                        modifier = Modifier.testTag("nav_${tab.route}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (activeOrder == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "tab_content"
                ) { tab ->
                    when (tab) {
                        AppTab.HEADER -> OrderHeaderScreen(
                            orderData = activeOrder,
                            onUpdateOrder = { transform -> viewModel.updateActiveOrder(transform) },
                            onAddPosition = { viewModel.openNewPositionEditor() },
                            onOpenPositions = { currentTab = AppTab.POSITIONS },
                            onOpenPdf = { currentTab = AppTab.PDF_PREVIEW },
                            onOpenArchive = { viewModel.openArchive(true) }
                        )

                        AppTab.POSITIONS -> PositionsListScreen(
                            orderData = activeOrder,
                            materialFilter = uiState.materialFilter,
                            onFilterChange = { viewModel.setMaterialFilter(it) },
                            onAddPosition = { viewModel.openNewPositionEditor() },
                            onEditPosition = { pos -> viewModel.openEditPositionEditor(pos) },
                            onDeletePosition = { pos -> viewModel.deletePosition(pos) }
                        )

                        AppTab.PDF_PREVIEW -> OrderPdfPreviewScreen(
                            orderData = activeOrder,
                            onShowMessage = { msg -> viewModel.showMessage(msg) }
                        )
                    }
                }
            }
        }
    }

    if (isArchiveOpen) {
        OrderArchiveSheet(
            orders = uiState.allOrders,
            activeOrderId = uiState.activeOrderId,
            onSelectOrder = { id ->
                viewModel.selectOrder(id)
                currentTab = AppTab.HEADER
            },
            onCreateNewOrder = {
                viewModel.createNewOrder()
                currentTab = AppTab.HEADER
            },
            onDeleteOrder = { id -> viewModel.deleteOrder(id) },
            onDismiss = { viewModel.openArchive(false) }
        )
    }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean, positionCount: Int) {
    when (tab) {
        AppTab.HEADER -> Icon(
            imageVector = if (selected) Icons.Rounded.Description else Icons.Outlined.Description,
            contentDescription = "Nalog"
        )
        AppTab.POSITIONS -> BadgedBox(
            badge = {
                if (positionCount > 0) {
                    Badge { Text("$positionCount") }
                }
            }
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.Window else Icons.Outlined.Window,
                contentDescription = "Pozicije"
            )
        }
        AppTab.PDF_PREVIEW -> Icon(
            imageVector = if (selected) Icons.Rounded.PictureAsPdf else Icons.Outlined.PictureAsPdf,
            contentDescription = "PDF ispis"
        )
    }
}

private fun tabLabel(tab: AppTab): String = when (tab) {
    AppTab.HEADER -> "Nalog"
    AppTab.POSITIONS -> "Pozicije"
    AppTab.PDF_PREVIEW -> "A4 / PDF"
}
