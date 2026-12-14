package com.zilboard.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zilboard.domain.model.DateFilterOption
import com.zilboard.ui.components.ClipboardCard
import com.zilboard.ui.components.EditClipboardDialog
import com.zilboard.ui.components.EmptyStateView
import com.zilboard.ui.home.ZilBoardViewModel
import com.zilboard.util.DateTimeUtils
import com.zilboard.util.ShareUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: ZilBoardViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val searchFilter by viewModel.searchFilter.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val editingItem by viewModel.editingItem.collectAsStateWithLifecycle()

    var showDatePicker by remember { mutableStateOf(false) }

    val hasActiveFilter = searchFilter.query.isNotBlank() ||
            searchFilter.onlyFavorites ||
            searchFilter.onlyPinned ||
            searchFilter.dateFilter != DateFilterOption.ALL

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Search History",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Ditemukan ${results.size} hasil pencarian",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (hasActiveFilter) {
                    TextButton(onClick = { viewModel.resetSearchFilter() }) {
                        Icon(
                            imageVector = Icons.Rounded.FilterAltOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Kolom Input Pencarian Kata / Kalimat
            OutlinedTextField(
                value = searchFilter.query,
                onValueChange = { viewModel.updateSearchQuery(it) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari kata, kalimat, atau isi teks...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                },
                trailingIcon = {
                    if (searchFilter.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Hapus kata kunci"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.secondary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Baris Filter Status (Favorit & Pin)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = searchFilter.onlyFavorites,
                    onClick = { viewModel.toggleSearchFavoriteFilter() },
                    label = { Text("Favorit") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )

                FilterChip(
                    selected = searchFilter.onlyPinned,
                    onClick = { viewModel.toggleSearchPinnedFilter() },
                    label = { Text("Pinned") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Baris Filter Waktu & Tanggal
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateFilterOption.entries.forEach { option ->
                    val labelText = if (
                        option == DateFilterOption.CUSTOM_DATE &&
                        searchFilter.customDateMillis != null
                    ) {
                        DateTimeUtils.formatDateOnly(searchFilter.customDateMillis!!)
                    } else {
                        option.label
                    }

                    FilterChip(
                        selected = searchFilter.dateFilter == option,
                        onClick = {
                            if (option == DateFilterOption.CUSTOM_DATE) {
                                showDatePicker = true
                            } else {
                                viewModel.setSearchDateFilter(option)
                            }
                        },
                        label = { Text(labelText) },
                        leadingIcon = if (option == DateFilterOption.CUSTOM_DATE) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            null
                        }
                    )
                }
            }
        }

        // Daftar Hasil Pencarian
        if (results.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.SearchOff,
                title = "Tidak Ada Hasil yang Cocok",
                subtitle = "Ubah kata kunci pencarian atau sesuaikan filter tanggal, favorit, dan pin di atas."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = results,
                    key = { it.id }
                ) { item ->
                    ClipboardCard(
                        item = item,
                        isSelectionMode = false,
                        isSelected = false,
                        onToggleSelect = {},
                        onLongPress = { viewModel.copyItemToClipboard(item) },
                        onCopy = { viewModel.copyItemToClipboard(item) },
                        onEdit = { viewModel.startEditing(item) },
                        onTogglePin = { viewModel.togglePin(item) },
                        onToggleFavorite = { viewModel.toggleFavorite(item) },
                        onShare = { ShareUtils.shareText(context, item.content) },
                        onDelete = { viewModel.deleteSingleItem(item) }
                    )
                }
            }
        }
    }

    // Dialog Pemilih Tanggal Kalender
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = searchFilter.customDateMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = datePickerState.selectedDateMillis
                        if (picked != null) {
                            viewModel.setSearchDateFilter(
                                option = DateFilterOption.CUSTOM_DATE,
                                customDateMillis = picked
                            )
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Dialog Edit Teks
    editingItem?.let { currentItem ->
        EditClipboardDialog(
            initialText = currentItem.content,
            onDismiss = { viewModel.dismissEditing() },
            onConfirm = { updatedText -> viewModel.saveEditedText(updatedText) }
        )
    }
}