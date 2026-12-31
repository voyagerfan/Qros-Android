package com.dev.qros.ui.screens.settingsscreen

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

//TODO: add the list items for the settings screen (db for personal qr codes and scanned items
//TODO: add a title and navigation back button
//TODO: hookup navigation to settings subgraph in nav graph, then lead to db screens for crud ops. consider json views of data for db

@Composable
fun SettingsScreen() {
    //val settingsList = listOf()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {
        //items()

    }
}

@Composable
fun SettingsItem(
    onClick: () -> Unit = {},
    headline: String,
    supportingText: String
) {
    val shape = RoundedCornerShape(16.dp)
    ListItem(
        modifier = Modifier
            .clickable(onClick = onClick)
            .clip(shape = shape)
            .border(width = 2.dp, color = Color.Black, shape = shape),
        colors = ListItemDefaults.colors(
            headlineColor = Color.Black,
            supportingColor = Color.DarkGray
        ),
        supportingContent = { Text(supportingText) }

    ) { Text(headline) }
}

data class SettingsListItemData(
    val headline: String,
    val supportingText: String,
    val onClick: SettingsListItemAction? = null
)

sealed class SettingsListItemAction {
    data class NavigateTo(val route: String) : SettingsListItemAction()
}

@Preview
@Composable
fun PreviewSettingsItem() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SettingsItem(
            headline = "Headline",
            supportingText = "Supporting text"
        )
    }
}