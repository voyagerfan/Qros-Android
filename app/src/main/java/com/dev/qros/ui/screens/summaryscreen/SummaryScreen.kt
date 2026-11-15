package com.dev.qros.ui.screens.summaryscreen

import android.annotation.SuppressLint
import android.util.Log
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarHorizontalFabPosition
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dev.qros.extensions.extractContact
import com.dev.qros.extensions.extractUrl
import com.dev.qros.model.QrosUiState
import com.dev.qros.model.Scan
import com.dev.qros.model.ScanType
import com.dev.qros.model.SummaryScanItem
import com.dev.qros.model.SummaryScreenState

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun SummaryScreen(
    scanSummaryState: QrosUiState<SummaryScreenState>,
    retryOnError: () -> Unit = {},
    onItemClick: (SummaryScanItem) -> Unit = {}
) {
    //TODO: Consider "my scans, recent scans, favorites, all scans"
    Scaffold(
        modifier = Modifier.fillMaxSize(),
    ) {
        when (scanSummaryState) {
            is QrosUiState.Loading -> {
                SummaryLoadingScreen()
            }
            is QrosUiState.Success -> {
                // TODO: Consider adding a favorites feature to the list item
                val scanList = scanSummaryState.data
                SummarySuccessScreen(
                    shouldShowCheckbox = scanList.isCheckListActive,
                    scanList = scanList.scanHistory,
                    onItemClick = { summaryScanItem -> onItemClick(summaryScanItem) }
                )
            }
            is QrosUiState.Empty -> {
                SummaryEmptyScreen()
            }
            is QrosUiState.Error -> {
                Log.d("Summary View Error: ", "${scanSummaryState.error}")
                SummaryScreenError(
                    onRetry = retryOnError
                )
            }
        }
    }
}
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreenTopBar() {
    val vibrantColors = FloatingToolbarDefaults.vibrantFloatingToolbarColors()
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    MaterialExpressiveTheme {
        HorizontalFloatingToolbar(
            expanded = isExpanded,
            floatingActionButtonPosition = FloatingToolbarHorizontalFabPosition.Start,
            floatingActionButton = {
                ToggleFloatingActionButton(
                    checked = isExpanded,
                    onCheckedChange = { isExpanded = it },
                ) {
                    val iconVector by remember {
                        derivedStateOf {
                            if (checkedProgress > 0.5f) Icons.Default.Close else Icons.Default.Search
                        }
                    }
                    Icon(imageVector = iconVector, contentDescription = null)
                }
            },
            colors = vibrantColors,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search...") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                )
            )
        }
    }
}

@Composable
fun SummarySuccessScreen(
    scanList: List<Scan>,
    shouldShowCheckbox: Boolean = false,
    onItemClick: (SummaryScanItem) -> Unit = {_ -> }
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize()
    ) {
        items(scanList, key = { scan -> scan.uid }) {
            ScanItem(
                scan = it,
                shouldShowCheckbox = shouldShowCheckbox
            ) { summaryScanItem -> onItemClick(summaryScanItem) }
        }
    }
}

/**
 * Creates the ScanItem Composable.
 *
 * Formats and displays a single scan item.
 *
 * @param scan The Scan object from the "scans" DB.
 * @param onItemLongPress action to take when a scan Item is long pressed - trigger delete checkboxes.
 * @param shouldShowCheckbox checkbox to mark for deletion. Show on long press
 * @param onItemChecked action to take when a checkbox is checked. Provides the uid of the item and the checked state.
 * @param onItemClicked action to take when an item is clicked.
 * @return The ScanItem Composable.
 */
@Composable
fun ScanItem(
    scan: Scan,
    shouldShowCheckbox: Boolean = false,
    onItemClicked: (SummaryScanItem) -> Unit = { _ -> }
){
    var checked by rememberSaveable { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    onItemClicked(
                        SummaryScanItem(
                            scanInfo = scan,
                            wasLongPressed = false,
                            isChecked = if (shouldShowCheckbox) !checked else false
                        )
                    )
                },
                onLongClick = {
                    // disable the long press if the checkbox is showing
                    if (!shouldShowCheckbox) {
                        onItemClicked(
                            SummaryScanItem(
                                scanInfo = scan,
                                wasLongPressed = true,
                                isChecked = true
                            )
                        )
                        checked = !checked
                    }
                }
            )
    ) {
        if (shouldShowCheckbox) {
            Checkbox(
                checked = checked,
                onCheckedChange = { checked = it },
            )
        }
        IconForScanType(scan.type)

        Spacer(modifier = Modifier.width(24.dp))

        Column(
            modifier = Modifier.wrapContentHeight()
        ) {
            Row {
                Text(text = scanPrefix(scan.type))
                Text(text = payloadParser(scan.type, scan.payload))
            }
            Text(text = scan.getFormattedTimestamp())
        }
    }
}

@Composable
fun IconForScanType(scanType: ScanType) {
    return when (scanType) {
        ScanType.URL -> {
            Icon(
                imageVector = Icons.Outlined.Link,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        ScanType.CONTACT_INFO -> {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        ScanType.UNKNOWN -> {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

fun scanPrefix(scanType: ScanType): String {
    return when (scanType) {
        ScanType.URL -> "URL: "
        ScanType.CONTACT_INFO -> "Contact: "
        ScanType.UNKNOWN -> "Unknown"
    }
}

/**
 * Converts a known scan type, and it's associated payload, and returns a formatted string.
 *
 * @param scanType The type of scan.
 * @param payload The payload of the Scan object
 *
 * return The formatted string.
 */

fun payloadParser(scanType: ScanType, payload: String?): String {
    return when (scanType) {
        ScanType.URL -> payload?.extractUrl() ?: "Unknown URL"
        ScanType.CONTACT_INFO -> payload?.extractContact() ?: "Unknown Contact"
        else -> "TODO: To implement"
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SummaryLoadingScreen() {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        LoadingIndicator(
            modifier = Modifier.size(96.dp)
        )
    }
}

@Composable
fun SummaryEmptyScreen(
    onNewScanClicked: () -> Unit = {}
) {
    MaterialExpressiveTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(96.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CropFree,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "No scans yet",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Items added to your collection will show up right here. Get started by creating your first one.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onNewScanClicked
            ) {
                Text("Add New Scan")
            }
        }
    }
}

@Composable
fun SummaryScreenError(
    onRetry: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.size(96.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Storage,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))


        Text(
            text = "Something went wrong",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "We couldn't load your data right now.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(onClick = onRetry) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Try Again")
            }
        }
    }
}

@Preview
@Composable
fun PreviewSummaryLoadingScreen() {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SummaryLoadingScreen()
    }
}

@Preview
@Composable
fun PreviewSummaryEmptyScreen() {
    SummaryEmptyScreen()
}

@Preview
@Composable
fun PreviewSummaryScreenError() {
    SummaryScreenError()
}

@Preview
@Composable
fun PreviewSummaryScreenTopBar() {
   Column(
       verticalArrangement = Arrangement.Center,
       horizontalAlignment = Alignment.CenterHorizontally,
       modifier = Modifier.fillMaxSize()
   ) {
       SummaryScreenTopBar()
   }
}

@Preview
@Composable
fun PreviewScanItemUrl() {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        ScanItem(
            scan = Scan(
                type = ScanType.URL,
                payload = "https://google.com",
                timestamp = System.currentTimeMillis()
            ),
            onItemClicked = {_ -> },
            shouldShowCheckbox = false
        )
    }
}

@Preview
@Composable
fun PreviewSummaryScreen() {
    val mockQrosUiSummaryScreenState = QrosUiState.Success(
        data = SummaryScreenState(
            isCheckListActive = false,
            checkedItems = emptySet(),
            scanHistory = mockScanList)
    )

    SummaryScreen(scanSummaryState = mockQrosUiSummaryScreenState)
}

@Preview
@Composable
fun PreviewSummaryScreenWithCheckboxes() {
    val mockQrosUiSummaryScreenState = QrosUiState.Success(
        data = SummaryScreenState(
            isCheckListActive = true,
            checkedItems = emptySet(),
            scanHistory = mockScanList)
    )

    SummaryScreen(scanSummaryState = mockQrosUiSummaryScreenState)
}

/* -----------  Sample data to preview screens ------------------ */
private val mockVcardPayload = """
        BEGIN:VCARD
        VERSION:3.0
        N:Doe;Jane;Elizabeth;Ms.;
        FN:Jane Doe
        ORG:Acme Technologies;Mobile Team
        TITLE:Senior Android Developer
        TEL;TYPE=CELL,VOICE:(555) 123-4567
        TEL;TYPE=WORK,VOICE:(555) 987-6543
        EMAIL;TYPE=PREF,INTERNET:jane.doe@example.com
        ADR;TYPE=WORK:;;100 Tech Way;San Francisco;CA;94105;USA
        BDAY:1992-08-15
        URL:https://janedoe.dev
        NOTE:Lead architect for core mobile apps.
        END:VCARD
    """.trimIndent()
private const val mockMeCardPayload = "MECARD:N:Doe,Jane;TEL:5551234567;EMAIL:jane.doe@example.com;NOTE:Senior Developer;BDAY:19920815;ADR:,,100 Tech Way,San Francisco,CA,94105,USA;URL:https://janedoe.dev;;"
private const val mockUrlPayload = "MEBKM:TITLE:Google;URL:https://www.google.com;;"
private val mockScanList = listOf(
    Scan(uid = 0, type = ScanType.URL, payload = mockUrlPayload, timestamp = System.currentTimeMillis()),
    Scan(uid = 1, type = ScanType.CONTACT_INFO, payload = mockVcardPayload, timestamp = System.currentTimeMillis()),
    Scan(uid = 2, type = ScanType.CONTACT_INFO, payload = mockMeCardPayload, timestamp = System.currentTimeMillis())
)
