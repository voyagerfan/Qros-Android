package com.dev.qros.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.dev.qros.QrosViewModel
import com.dev.qros.R
import com.dev.qros.model.CameraSubGraph
import com.dev.qros.model.ContactInfo
import com.dev.qros.model.FileSubGraph
import com.dev.qros.model.Form
import com.dev.qros.model.Pages
import com.dev.qros.model.QrCodeData
import com.dev.qros.model.QrCodeSubGraph
import com.dev.qros.model.QrosBarcode
import com.dev.qros.model.QrosUiState
import com.dev.qros.model.ScanMenuAction
import com.dev.qros.model.SettingsSubGraph
import com.dev.qros.model.UrlData
import com.dev.qros.model.VCardData
import com.dev.qros.model.getUrl
import com.dev.qros.model.toVCardString
import com.dev.qros.ui.BottomSheetScanCta
import com.dev.qros.ui.components.CameraScreenFab
import com.dev.qros.ui.screens.camerascreen.CameraScreen
import com.dev.qros.ui.screens.settingsscreen.SettingsScreen
import com.dev.qros.ui.screens.summaryscreen.SummaryScreen
import com.dev.qros.ui.screens.summaryscreen.SummaryScreenTopBar
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrosMainScreen(viewModel: QrosViewModel) {

    val qrosUiState by viewModel.qrosUiState.collectAsStateWithLifecycle()
    val cameraScreenState by viewModel.cameraScreenState.collectAsStateWithLifecycle()
    val summaryScreenState by viewModel.scanSummaryState.collectAsStateWithLifecycle()

    val vCardDataState by viewModel.vCardDataState.collectAsStateWithLifecycle()
    var showAddNewQrContent by rememberSaveable { mutableStateOf(false) }

    val navController = rememberNavController()
    val startDestination = Pages.QR_CODE_GRAPH
    var selectedDestination by rememberSaveable { mutableIntStateOf(startDestination.ordinal) }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState()

    val context = LocalContext.current

    QrosMainScreen(
        qrosUiState = qrosUiState,
        bottomBar = {
            NavigationBar(windowInsets = NavigationBarDefaults.windowInsets) {
                Pages.entries.forEachIndexed { index, page ->
                    NavigationBarItem(
                        selected = selectedDestination == index,
                        onClick = {
                            navController.navigate(route = page.route){
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                            selectedDestination = index
                        },
                        icon = {
                            Icon(
                                painter = painterResource(page.icon),
                                contentDescription = page.contentDescription
                            )
                        }
                    )
                }
            }
        },
        floatingActionBtn = {
            if(!showAddNewQrContent && currentRoute == QrCodeSubGraph.HOME.name ) {
                AddQrCodeFloatingAction {
                    showAddNewQrContent = !showAddNewQrContent
                    navController.navigate(QrCodeSubGraph.PROMPT_SCREEN.name)
                }
            }
        },
        scaffoldInnerContent = { innerPadding, qrosUiState ->
            NavHost(
                modifier = Modifier.padding(innerPadding),
                navController = navController,
                startDestination = Pages.QR_CODE_GRAPH.route
            ) {
                navigation(startDestination = QrCodeSubGraph.HOME.name, route = Pages.QR_CODE_GRAPH.route) {
                    composable(QrCodeSubGraph.HOME.name) {
                        LaunchedEffect(qrosUiState) {
                            if (qrosUiState is QrosUiState.Empty) {
                                navController.navigate(QrCodeSubGraph.PROMPT_SCREEN.name)
                            }
                        }

                        InnerContentContainer(
                            padding = innerPadding,
                            qrosUiState = qrosUiState,
                            errorScreen = { throwable -> ErrorScreen(throwable) },
                            successScreen = { data -> RenderQrCodes(data) },
                            loadingScreen = { CustomLoadingIndicator() },
                        )
                    }
                    composable(QrCodeSubGraph.PROMPT_SCREEN.name) {
                        PromptScreen(
                            vCardDataState = vCardDataState,
                            onUpdateVCard = { vCard -> viewModel.updateVCardData(vCard)},
                            scaffoldPadding = innerPadding,
                            onSave = { urlData ->
                                scope.launch { viewModel.addNewUrl(urlData) }
                                navController.navigate(QrCodeSubGraph.PROMPT_SCREEN.name)
                            },
                            onCancel = {
                                navController.navigate(QrCodeSubGraph.HOME.name)
                                showAddNewQrContent = !showAddNewQrContent
                            }
                        )
                    }
                }
                navigation(CameraSubGraph.CAMERA_VIEW.name, route = Pages.CAMERA_GRAPH.route) {
                    composable(CameraSubGraph.CAMERA_VIEW.name) {
                        CameraScreen(
                            modifier = Modifier.padding(innerPadding),
                            scanState = cameraScreenState.scanState,
                            fab = {
                                CameraScreenFab(
                                    scanState = cameraScreenState.scanState
                                ) { menuAction ->
                                    // TODO: ScanMenuAction.IDLE_TO_RECENT_SCANS hook up to navController

                                    when (menuAction.action) {
                                        ScanMenuAction.SUCCESS_CONTINUE_SCANNING -> {
                                            viewModel.startScanning()
                                        }
                                        ScanMenuAction.SUCCESS_DEPLOY_SHEET -> {
                                            viewModel.stopScanning()
                                            viewModel.shouldShowBottomDialogCta(true)
                                        }
                                        ScanMenuAction.SUCCESS_CANCEL -> { viewModel.stopScanning() }
                                        ScanMenuAction.IDLE_START_SCAN -> { viewModel.startScanning() }
                                        ScanMenuAction.IDLE_TO_RECENT_SCANS -> { /*TODO navigate to a summary screen*/ }
                                        ScanMenuAction.ERROR_RETRY -> { viewModel.startScanning() }
                                        ScanMenuAction.ERROR_CANCEL -> { viewModel.stopScanning() }
                                        ScanMenuAction.SCANNING_STOP -> { viewModel.stopScanning() }
                                    }
                                }
                            },
                        ) { imageProxy ->
                            viewModel.processImage(imageProxy)
                        }
                    }
                }
                navigation(FileSubGraph.SUMMARY_VIEW.name, route = Pages.FILE_GRAPH.route) {
                    composable(FileSubGraph.SUMMARY_VIEW.name) {
                        SummaryScreen(
                            scanSummaryState = summaryScreenState,
                            retryOnError = {
                                // TODO: add a retry function to the view model
                            },
                            onItemClick = { summaryScanItem ->
                                viewModel.updateCheckedList(summaryScanItem)
                            },
                            onNewScanClicked = {
                                navController.navigate(CameraSubGraph.CAMERA_VIEW.name)
                            },
                            topBar = {
                                val summaryScreenState = summaryScreenState
                                if (summaryScreenState is QrosUiState.Success) {
                                    val currentTopBarState = summaryScreenState.data.summaryTopBarUiState
                                    SummaryScreenTopBar(
                                        topBarUiState = currentTopBarState,
                                        onTopBarAction = viewModel::onTopBarAction
                                    )
                                }
                            }
                        )
                    }
                }
                navigation(SettingsSubGraph.SETTINGS_VIEW.name, route = Pages.SETTINGS_GRAPH.route) {
                    composable(SettingsSubGraph.SETTINGS_VIEW.name) {
                        SettingsScreen()
                    }
                }
            }
        },
    )

    if (cameraScreenState.shouldShowBottomDialogCta) {
        BottomSheetScanCta(
            barcodeList = cameraScreenState.currentQrosBarcodeList,
            sheetState = sheetState,
            onActionClick = { isPositive, barcode ->
                if (isPositive) {
                    when(barcode) {
                        is QrosBarcode.Contact -> {
                            context.startActivity(
                                ContactInfo.toContactAppsIntent(barcode.contactInfo)
                            )
                        }
                        is QrosBarcode.Url -> {
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    barcode.url.toUri()
                                )
                            )
                        }
                    }
                }
                viewModel.updateActionBarcodeListItem(barcode.key)
            },
            onDismiss = {
                viewModel.shouldShowBottomDialogCta(false)
            }
        )
    }
}

@Composable
internal fun QrosMainScreen(
    bottomBar: @Composable () -> Unit,
    floatingActionBtn: @Composable () -> Unit,
    qrosUiState: QrosUiState<List<QrCodeData>>,
    scaffoldInnerContent: @Composable (PaddingValues, QrosUiState<List<QrCodeData>>) -> Unit
) {
    Scaffold(
        bottomBar = bottomBar,
        floatingActionButton = floatingActionBtn,
        floatingActionButtonPosition =  FabPosition.End,
    ) { innerPadding ->
        scaffoldInnerContent(innerPadding, qrosUiState)
    }
}

@Composable
fun RenderQrCodes(
    qrCodeDataList: List<QrCodeData>,
) {
    val pagerState = rememberPagerState(pageCount = {
        qrCodeDataList.size
    })
    VerticalPager(
        state = pagerState,
        modifier = Modifier
            .fillMaxSize()
    ) { page ->

        val pageData = qrCodeDataList[page]
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(pageData.name)
            Text(
                text = pageData.getUrl()
            )
            val bitmap = pageData.qrCode?.asImageBitmap()
            if (bitmap != null) {
                Image(bitmap = bitmap, contentDescription = pageData.description)
            } else {
                Box(Modifier
                    .size(1000.dp)
                    .background(Color.LightGray))
            }
        }
    }
}

@Composable
fun CustomLoadingIndicator() {
    Column(
        modifier = Modifier
            .fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(
            modifier = Modifier
                .width(100.dp)
        )
    }
}

@Composable
fun <T> InnerContentContainer(
    qrosUiState: QrosUiState<T>,
    errorScreen: @Composable (Throwable) -> Unit,
    successScreen: @Composable (T) -> Unit,
    loadingScreen: @Composable () -> Unit,
    padding: PaddingValues

){
    Box(modifier = Modifier
        .padding(padding)
    ) {
        when(qrosUiState) {
            is QrosUiState.Error -> {
                errorScreen(qrosUiState.error)
            }
            is QrosUiState.Loading -> {
                loadingScreen()
            }
            is QrosUiState.Success -> {
                successScreen(qrosUiState.data)
            }
            is QrosUiState.Empty -> {
                Box(modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
fun PromptScreen(
    vCardDataState: VCardData,
    onUpdateVCard: (VCardData) -> Unit,
    scaffoldPadding: PaddingValues,
    onSave: (UrlData) -> Unit,
    onCancel: (Boolean) -> Unit
) {
    var formType by rememberSaveable { mutableStateOf(Form.NO_FORM) }
    var name by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }

    val scaleFactor = 1.5f

    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(scaffoldPadding)
            .verticalScroll(rememberScrollState()),
    ) {

        when(formType) {
            Form.NO_FORM -> {
                Column (
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.wrapContentSize()
                ) {
                    ElevatedButton(
                        onClick = { formType = Form.V_CARD_FORM },
                        modifier = Modifier
                            .graphicsLayer(
                                scaleX = scaleFactor,
                                scaleY = scaleFactor,
                                transformOrigin = TransformOrigin.Center
                            )
                    ) {
                        Text("QR Code for V-Card")
                    }
                    Spacer(modifier = Modifier.height(60.dp))
                    ElevatedButton(
                        onClick = { formType = Form.URL_LINK_FORM},
                        modifier = Modifier
                            .graphicsLayer(
                                scaleX = scaleFactor,
                                scaleY = scaleFactor,
                                transformOrigin = TransformOrigin.Center
                            )
                    ) {
                        Text ("QR Code for WebLink")
                    }
                    Spacer(modifier = Modifier.height(60.dp))
                    ElevatedButton(
                        onClick = { onCancel(false) },
                        modifier = Modifier
                            .graphicsLayer(
                                scaleX = scaleFactor,
                                scaleY = scaleFactor,
                                transformOrigin = TransformOrigin.Center
                            )
                    ) {
                        Text("Cancel")
                    }
                }
            }
            Form.V_CARD_FORM -> {
                OutlinedTextField(
                    value = vCardDataState.fullName,
                    onValueChange = { onUpdateVCard(vCardDataState.copy(fullName = it)) },
                    label = { Text("Full Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp)
                )

                OutlinedTextField(
                    value = vCardDataState.phone ?: "",
                    onValueChange = { onUpdateVCard(vCardDataState.copy(phone = it)) },
                    label = { Text("Phone") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp)
                )

                OutlinedTextField(
                    value = vCardDataState.email ?: "",
                    onValueChange = { onUpdateVCard(vCardDataState.copy(email = it)) },
                    label = { Text("Email") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp)
                )

                OutlinedTextField(
                    value = vCardDataState.company ?: "",
                    onValueChange = { onUpdateVCard(vCardDataState.copy(company = it)) },
                    label = { Text("Company") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp)
                )

                OutlinedTextField(
                    value = vCardDataState.jobTitle ?: "",
                    onValueChange = { onUpdateVCard(vCardDataState.copy(jobTitle = it)) },
                    label = { Text("Job Title") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp)
                )

                OutlinedTextField(
                    value = vCardDataState.url ?: "",
                    onValueChange = { onUpdateVCard(vCardDataState.copy(url = it)) },
                    label = { Text("Website/URL") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp)
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Notes/Description") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp)
                )

                Button(
                    onClick = {
                        onSave(
                            UrlData(
                                name = vCardDataState.fullName,
                                url = vCardDataState.toVCardString(),
                                description = description
                            )
                        )
                    }
                ) {
                    Text("Save")
                }

                Button(
                    onClick = { onCancel(false) }
                ) {
                    Text("Cancel")
                }

            }
            Form.URL_LINK_FORM -> {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Link Name (e.g. My Portfolio)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp)
                )

                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier
                        .wrapContentSize()
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp)

                ) {
                    Button(
                        onClick = {
                            onSave(
                                UrlData(
                                    name = name,
                                    url = url,
                                    description = description
                                )
                            )
                        }
                    ) {
                        Text("Save")
                    }

                    Button(
                        onClick = { onCancel(false) }
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@Composable
fun ErrorScreen(
    error: Throwable
) {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
    ) {
        Card {
            Text("Error: ${error.message}")
        }
    }
}

@Composable
fun AddQrCodeFloatingAction(
    onClick: () -> Unit
) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        icon = {
            Icon(
                painterResource(R.drawable.outline_add_24),
                contentDescription = null
            )
        },
        text = { Text("Add QR Code") }
    )
}