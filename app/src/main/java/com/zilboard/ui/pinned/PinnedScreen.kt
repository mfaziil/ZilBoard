package com.zilboard.ui.pinned

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zilboard.ui.components.ClipboardCard
import com.zilboard.ui.components.EditClipboardDialog
import com.zilboard.ui.components.EmptyStateView
import com.zilboard.ui.home.ZilBoardViewModel
import com.zilboard.ui.theme.PinAmber
import com.zilboard.util.ShareUtils

@Composable
fun PinnedScreen(
    viewModel: ZilBoardViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val pinnedItems by viewModel.pinnedItems.collectAsStateWithLifecycle()
    val editingItem by viewModel.editingItem.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = null,
                tint = PinAmber,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Pinned",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${pinnedItems.size} teks penting disematkan",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (pinnedItems.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.PushPin,
                title = "Belum Ada Teks Disematkan",
                subtitle = "Sematkan (Pin) catatan penting agar selalu berada di bagian atas dan terlindung dari auto-delete."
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
                    items = pinnedItems,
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

    editingItem?.let { currentItem ->
        EditClipboardDialog(
            initialText = currentItem.content,
            onDismiss = { viewModel.dismissEditing() },
            onConfirm = { updatedText -> viewModel.saveEditedText(updatedText) }
        )
    }
}