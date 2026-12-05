package com.github.livingwithhippos.nullseek.ui.lists.torrent

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.github.livingwithhippos.nullseek.core.R
import com.github.livingwithhippos.nullseek.core.utils.convertToSize
import com.github.livingwithhippos.nullseek.core.utils.formatSpeed
import com.github.livingwithhippos.nullseek.core.utils.mockTorrents
import com.github.livingwithhippos.nullseek.ui.lists.utils.FindBar
import com.github.livingwithhippos.nullseek.ui.lists.utils.MatchHighlight
import com.github.livingwithhippos.nullseek.ui.lists.utils.PagingRefreshState
import com.github.livingwithhippos.nullseek.ui.lists.utils.matchCardBorder
import com.github.livingwithhippos.nullseek.ui.lists.utils.matchCardColors
import com.github.livingwithhippos.nullseek.ui.lists.utils.pagingAppendState
import com.github.livingwithhippos.nullseek.ui.lists.utils.rememberFindInListState
import com.github.livingwithhippos.nullseek.ui.theme.NullSeekTheme
import com.github.livingwithhippos.nullseek.ui.utils.NullContentType
import com.github.livingwithhippos.nullseek.ui.utils.NullNavigationType
import com.github.livingwithhippos.nullseek.core.domain.DebridTorrent
import com.github.livingwithhippos.nullseek.core.domain.needsFileSelection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun TorrentsScreen(
    modifier: Modifier = Modifier,
    contentType: NullContentType,
    navigationType: NullNavigationType,
    torrent: DebridTorrent?,
    flow: Flow<PagingData<DebridTorrent>>,
    loadDetails: (torrent: DebridTorrent) -> Unit,
    closeDetails: () -> Unit,
    // deletes the item with this id in the background
    onDelete: (id: String) -> Unit = {},
    // emits when the list changed elsewhere (an add, a delete) and has to be reloaded
    refreshRequests: Flow<Unit> = emptyFlow(),
    // called right before that reload, so it bypasses the provider's cache
    onRefreshHandled: () -> Unit = {},
) {
    val context = LocalContext.current
    // collected here so the list can be refreshed while the details are shown
    val lazyPagingItems = flow.collectAsLazyPagingItems()
    LaunchedEffect(refreshRequests) {
        refreshRequests.collect {
            onRefreshHandled()
            lazyPagingItems.refresh()
        }
    }
    // kept here so the query survives opening/closing the details
    var query by rememberSaveable { mutableStateOf("") }
    // kept here too, so the scroll position survives opening/closing the details
    val listState = rememberLazyListState()

    // todo: manage showing 2 panes with the torrent details if selected

    if (torrent != null) {
        TorrentDetailScreen(
            modifier = modifier,
            contentType = contentType,
            navigationType = navigationType,
            item = torrent,
            closeDetails = closeDetails,
            onDelete = {
                onDelete(torrent.id)
                closeDetails()
            },
            onOpenTorrent = loadDetails,
        )
    } else {
        TorrentsScreen(
            modifier = modifier,
            context = context,
            lazyPagingItems = lazyPagingItems,
            listState = listState,
            query = query,
            onQueryChange = { query = it },
            loadDetails = loadDetails
        )
    }
}

@Composable
private fun TorrentsScreen(
    modifier: Modifier = Modifier,
    context: Context = LocalContext.current,
    lazyPagingItems: LazyPagingItems<DebridTorrent>,
    listState: LazyListState,
    query: String,
    onQueryChange: (String) -> Unit,
    loadDetails: (torrent: DebridTorrent) -> Unit
) {
    val find = rememberFindInListState(lazyPagingItems, query, listState) { it.name }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FindBar(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(top = 8.dp),
            query = query,
            onQueryChange = onQueryChange,
            matchCount = find.matches.size,
            position = find.position,
            onPrevious = { find.onMove(-1) },
            onNext = { find.onMove(1) },
        )
    PullToRefreshBox(
        isRefreshing = lazyPagingItems.loadState.refresh is LoadState.Loading,
        onRefresh = { lazyPagingItems.refresh() },
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp)
        ) {
            items(
                lazyPagingItems.itemCount, key = lazyPagingItems.itemKey { it.id }) { index ->
                val torrent = lazyPagingItems[index]
                if (torrent != null) {
                    TorrentRow(
                        torrent,
                        loadDetails = loadDetails,
                        highlight = find.highlightFor(index)
                    )
                } else {
                    TorrentRowPlaceholder()
                }
            }
            pagingAppendState(lazyPagingItems.loadState.append, lazyPagingItems::retry)
        }
        PagingRefreshState(lazyPagingItems.loadState.refresh, lazyPagingItems::retry)
    }
    }
}

@Composable
private fun TorrentRow(
    item: DebridTorrent,
    modifier: Modifier = Modifier,
    loadDetails: (torrent: DebridTorrent) -> Unit,
    highlight: MatchHighlight = MatchHighlight.NONE,
) {
    OutlinedCard(
        onClick = { loadDetails(item) },
        modifier = modifier.fillMaxWidth(),
        colors = matchCardColors(highlight),
        border = matchCardBorder(highlight),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header: Name and Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Spacer(modifier = Modifier.width(8.dp))

                val isDone = item.downloadFinished || item.progress >= 1.0
                val needsFiles = item.needsFileSelection
                val badgeContainerColor =
                    when {
                        needsFiles -> MaterialTheme.colorScheme.tertiaryContainer
                        isDone -> MaterialTheme.colorScheme.primaryContainer
                        item.cached -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                val badgeContentColor =
                    when {
                        needsFiles -> MaterialTheme.colorScheme.onTertiaryContainer
                        isDone -> MaterialTheme.colorScheme.onPrimaryContainer
                        item.cached -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                val badgeText =
                    when {
                        needsFiles -> stringResource(R.string.file_selection_action_needed)
                        isDone -> stringResource(R.string.status_ready)
                        item.cached -> stringResource(R.string.cached)
                        item.downloadState.isNotBlank() -> item.downloadState.replaceFirstChar { it.uppercase() }
                        else -> "${(item.progress * 100).toInt()}%"
                    }

                Surface(
                    shape = RoundedCornerShape(0.dp),
                    color = badgeContainerColor,
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeContentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Slim progress bar for in-progress downloads
            val isDownloading = !item.downloadFinished && item.progress < 1.0 && !item.needsFileSelection
            if (isDownloading) {
                LinearProgressIndicator(
                    progress = { item.progress.toFloat().coerceIn(0f, 1f) },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                )
            }

            // Bottom Metadata Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = convertToSize(item.size),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if ((item.seeds ?: 0) > 0) {
                        Text(
                            text = " • " + stringResource(R.string.seeds_count, item.seeds ?: 0),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (isDownloading && item.downloadSpeed > 0) {
                    Text(
                        text = formatSpeed(item.downloadSpeed),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else if (!isDownloading) {
                    Text(
                        text = if (item.active) stringResource(R.string.active) else stringResource(R.string.inactive),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun TorrentRowPlaceholder() {
    OutlinedCard(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(96.dp),
    ) {}
}


@Preview
@Composable
fun TorrentScreenPreview() {
    NullSeekTheme {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FindBar(
                    modifier = Modifier.fillMaxWidth(),
                    query = "ubuntu",
                    onQueryChange = {},
                    matchCount = 2,
                    position = 0,
                    onPrevious = {},
                    onNext = {},
                )
                mockTorrents.forEachIndexed { i, it ->
                    TorrentRow(
                        it,
                        loadDetails = { },
                        highlight = when (i) {
                            0 -> MatchHighlight.CURRENT
                            1 -> MatchHighlight.MATCH
                            else -> MatchHighlight.NONE
                        }
                    )
                }
            }
        }
    }
}
