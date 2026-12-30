package com.dev.qros

import android.graphics.Bitmap
import android.util.Log
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dev.qros.extensions.toContactInfo
import com.dev.qros.extensions.toScan
import com.dev.qros.model.CameraScreenState
import com.dev.qros.model.QrCodeData
import com.dev.qros.model.QrosBarcode
import com.dev.qros.model.QrosUiState
import com.dev.qros.model.Scan
import com.dev.qros.model.ScanState
import com.dev.qros.model.SortOrder
import com.dev.qros.model.SummaryScanItem
import com.dev.qros.model.SummaryScreenState
import com.dev.qros.model.SummaryTopBarAction
import com.dev.qros.model.SummaryTopBarUiState
import com.dev.qros.model.UrlData
import com.dev.qros.model.VCardData
import com.dev.qros.model.mapToQrCodeData
import com.dev.qros.roomdb.ScanHistoryDao
import com.dev.qros.roomdb.UrlDataDao
import com.dev.qros.ui.screens.summaryscreen.ToolBarTool
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.Writer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class QrosViewModel @Inject constructor(
    val urlDataDao: UrlDataDao,
    val scanHistoryDao: ScanHistoryDao,
    val qrCodeWriter: Writer,
    val barcodeScanner: BarcodeScanner,
) : ViewModel() {


    init {
        viewModelScope.launch {
            // Just for testing the pager!
            val testSites =
                listOf("https://google.com", "https://github.com", "https://linkedin.com")
            testSites.forEach { site ->
                urlDataDao.saveUrlData(
                    UrlData(
                        name = "Test $site",
                        url = site,
                        description = "Demo"
                    )
                )
            }
        }
    }

    /* ----------------- State Flow Variables ------------------ */
    val qrosUiState: StateFlow<QrosUiState<List<QrCodeData>>> = urlDataDao
        .getAllUrlData()
        .map { list ->
            if (list.isEmpty()) QrosUiState.Empty
            else {
                val qrDataList = list.map {
                    it.mapToQrCodeData().copy(qrCode = createQrCode(qrCodeWriter, it.url))
                }
                QrosUiState.Success(data = qrDataList)
            }
        }
        .flowOn(Dispatchers.Default)
        .catch { e -> emit(QrosUiState.Error(e)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = QrosUiState.Loading
        )

    private val _vCardDataState = MutableStateFlow(VCardData(fullName = ""))
    val vCardDataState = _vCardDataState.asStateFlow()

    private val _cameraScreenState = MutableStateFlow(
        CameraScreenState(
            isScanningEnabled = true,
            shouldShowBottomDialogCta = false,
            currentQrosBarcodeList = emptyList(),
            scanState = ScanState.Scanning,
        )
    )
    val cameraScreenState: StateFlow<CameraScreenState> = _cameraScreenState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CameraScreenState(
                isScanningEnabled = true,
                shouldShowBottomDialogCta = false,
                currentQrosBarcodeList = emptyList(),
                scanState = ScanState.Scanning,
                fabMenuExpanded = false
            )
        )

    // Summary Screen variables
    private val _isCheckListActive = MutableStateFlow(false)
    private val _checkedItems = MutableStateFlow<Set<Int>>(emptySet())
    private val _scanHistory = MutableStateFlow<List<Scan>>(emptyList())
    private val _topbarUiState = MutableStateFlow(SummaryTopBarUiState())
    val scanSummaryState: StateFlow<QrosUiState<SummaryScreenState>> = combine(
        _isCheckListActive,
        _checkedItems,
        _scanHistory,
        _topbarUiState
    ) { isListActive, selectedSummaryItems, scanList, topbarUiState ->
        val summaryScreenState = SummaryScreenState(
            isCheckListActive = isListActive,
            checkedItems = selectedSummaryItems,
            summaryTopBarUiState = topbarUiState
        )

        if (scanList.isEmpty()) {
            QrosUiState.Empty
        } else {
            val finalScanList = filterAndSortScanList(scanList, topbarUiState)
            QrosUiState.Success(data = summaryScreenState.copy(scanHistory = finalScanList)) as QrosUiState<SummaryScreenState>
        }
    }
    .flowOn(Dispatchers.Default)
    .catch { e -> emit(QrosUiState.Error(e)) }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = QrosUiState.Loading
    )

    /* ----------------- ViewModel Functions -------------------- */

    fun updateVCardData(vCardData: VCardData) {
        _vCardDataState.value = vCardData
    }

    private fun createQrCode(qrCodeWriter: Writer, url: String): Bitmap {
        val size = 1000
        val bitMatrix = qrCodeWriter.encode(
            url,
            BarcodeFormat.QR_CODE,
            size,
            size
        )

        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val offset = y * size
            for (x in 0 until size) {
                pixels[offset + x] = if (bitMatrix.get(x, y)) -0x1000000 else -0x1
            }
        }
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
        return bitmap
    }

    suspend fun addNewUrl(urlData: UrlData) {
        urlDataDao.saveUrlData(urlData)
    }

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    fun processImage(imageProxy: ImageProxy) {

        if (_cameraScreenState.value.scanState !is ScanState.Scanning) {
            imageProxy.close()
            return
        }
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            val qrosBarcodeList = mutableListOf<QrosBarcode>()

            barcodeScanner.process(image)
                .addOnSuccessListener { barcodes ->
                    barcodes.forEachIndexed { index, code ->
                        // convert barcode to scan object and insert into database
                        viewModelScope.launch { scanHistoryDao.insertScan(code.toScan()) }

                        // parse barcode into custom objects, add to captured barcodeList
                        when (code.valueType) {
                            Barcode.TYPE_CONTACT_INFO -> {
                                qrosBarcodeList.add(
                                    QrosBarcode.Contact(
                                        contactInfo = code.toContactInfo(),
                                        key = index
                                    )
                                )
                            }

                            Barcode.TYPE_URL -> {
                                qrosBarcodeList.add(
                                    QrosBarcode.Url(
                                        url = code?.url?.url ?: "",
                                        key = index
                                    )
                                )
                            }
                            // add more types as needed
                        }
                    }
                    if(qrosBarcodeList.isNotEmpty()) {
                        _cameraScreenState.value = _cameraScreenState.value.copy(
                            isScanningEnabled = false,
                            scanState = ScanState.Success(data = qrosBarcodeList),
                            currentQrosBarcodeList = qrosBarcodeList
                        )
                        imageProxy.close()
                    }

                }
                .addOnFailureListener { e ->
                    updateScanStateToError(e)
                    Log.e("CameraViewModel", "Barcode scanning failed", e)
                }
                .addOnCompleteListener {
                    imageProxy.close()
                    // TODO: keep listener for now
                }
        } else {
            // If mediaImage was null, close it immediately
            imageProxy.close()
        }
    }

    private fun updateCurrentQrosBarcodeList(qrosBarcodeList: List<QrosBarcode>) {
        _cameraScreenState.value = _cameraScreenState.value.copy(
            currentQrosBarcodeList = qrosBarcodeList
        )
    }

    fun updateActionBarcodeListItem(itemKey: Int) {
        val updatedBarcodeList = cameraScreenState.value.currentQrosBarcodeList
            .map { barcode ->
                if (barcode.key == itemKey) {
                    val barcodeUpdate = when (barcode) {
                        is QrosBarcode.Contact -> barcode.copy(isActioned = true)
                        is QrosBarcode.Url -> barcode.copy(isActioned = true)
                    }
                    barcodeUpdate
                } else {
                    barcode
                }
            }
        updateCurrentQrosBarcodeList(updatedBarcodeList)
    }

    fun shouldShowBottomDialogCta(shouldShow: Boolean) {
        _cameraScreenState.value = _cameraScreenState.value.copy(
            shouldShowBottomDialogCta = shouldShow
        )
    }

    fun stopScanning() {
        _cameraScreenState.value = _cameraScreenState.value.copy(
            isScanningEnabled = false,
            scanState = ScanState.Ready
        )
    }

    fun startScanning() {
        _cameraScreenState.value = _cameraScreenState.value.copy(
            isScanningEnabled = true,
            scanState = ScanState.Scanning
        )
    }

    fun updateScanStateToError(e: Throwable) {
        _cameraScreenState.value = _cameraScreenState.value.copy(
            isScanningEnabled = true,
            scanState = ScanState.Error(error = e)
        )
    }

    fun updateCheckedList(summaryScanItem: SummaryScanItem) {
        _checkedItems.update { currentSet ->
            if (summaryScanItem.isChecked) {
                currentSet + summaryScanItem.scanInfo.uid
            } else {
                currentSet - summaryScanItem.scanInfo.uid
            }
        }
    }

    private fun filterAndSortScanList(scanList: List<Scan>, topBarUiState: SummaryTopBarUiState): List<Scan> {
        return scanList
            .filter { scan ->
                if (topBarUiState.isFavorite) {
                    scan.isFavorite
                } else {
                    true
                }
            }
            .filter { scan ->
                if (topBarUiState.searchQuery.isNotBlank()) {
                    scan.payload?.contains(topBarUiState.searchQuery, ignoreCase = true) ?: false
                } else {
                    true
                }
            }
            .also {
                // TODO: will need to find a better way than sorting the raw payload (maybe use string extension to pull the contact)
                when (topBarUiState.selectedSort) {
                    SortOrder.ALPHABETICAL -> it.sortedBy { scan -> scan.payload }
                    SortOrder.REVERSED_ALPHABETICAL -> it.sortedByDescending { scan -> scan.payload }
                    SortOrder.CHRONOLOGICAL -> it.sortedBy { scan -> scan.timestamp }
                    SortOrder.REVERSED_CHRONOLOGICAL -> it.sortedByDescending { scan -> scan.timestamp }
                    SortOrder.NONE -> {}
                }
            }
    }

    // Summary Screen functions
    fun onTopBarAction(userAction: SummaryTopBarAction) {
        when (userAction) {
            is SummaryTopBarAction.FavoriteClicked -> {
                val iconSelected = if (_topbarUiState.value.lastIconSelected == ToolBarTool.FAVORITE) null else ToolBarTool.FAVORITE
                _topbarUiState.update {
                    it.copy(
                        isFavorite = !it.isFavorite,
                        lastIconSelected = iconSelected
                    )
                }
            }
            is SummaryTopBarAction.SortIconClicked -> {
                _topbarUiState.update {
                    it.copy(
                        isSortMenuOpen = !it.isSortMenuOpen,
                        lastIconSelected = ToolBarTool.SORT
                    )
                }
            }
            is SummaryTopBarAction.SortSelected -> {
                _topbarUiState.update { it.copy(selectedSort = userAction.sortOrder) }
            }
            is SummaryTopBarAction.SearchIconClicked -> {
                _topbarUiState.update {
                    it.copy(
                        isSearchExpanded = !it.isSearchExpanded,
                        lastIconSelected = ToolBarTool.SEARCH
                    )
                }
            }
            is SummaryTopBarAction.ShareClicked -> {
                _topbarUiState.update {
                    it.copy(lastIconSelected = ToolBarTool.SHARE)
                }
            }
            is SummaryTopBarAction.SearchQueryChanged -> {
                _topbarUiState.update { it.copy(searchQuery = userAction.query) }
            }
            is SummaryTopBarAction.ClearFilters -> {
                _topbarUiState.update {
                    it.copy(
                        isFavorite = false,
                        selectedSort = SortOrder.NONE,
                        isSearchExpanded = false,
                        isSortMenuOpen = false,
                        lastIconSelected = null,
                        searchQuery = "",
                    )
                }
            }
        }
    }
}
