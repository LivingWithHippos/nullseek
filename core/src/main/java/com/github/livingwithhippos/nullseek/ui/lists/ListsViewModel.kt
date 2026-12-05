package com.github.livingwithhippos.nullseek.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import com.github.livingwithhippos.nullseek.core.domain.DebridCapabilities
import com.github.livingwithhippos.nullseek.core.domain.DebridDownload
import com.github.livingwithhippos.nullseek.core.domain.DebridResult
import com.github.livingwithhippos.nullseek.core.domain.DebridService
import com.github.livingwithhippos.nullseek.core.domain.DebridServiceProvider
import com.github.livingwithhippos.nullseek.core.domain.DebridTorrent
import com.github.livingwithhippos.nullseek.core.domain.Page
import com.github.livingwithhippos.nullseek.data.repository.DebridPagingSource
import com.github.livingwithhippos.nullseek.data.repository.PreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

@OptIn(ExperimentalCoroutinesApi::class)
@KoinViewModel
class ListsViewModel(
    private val debridProvider: DebridServiceProvider,
    preferencesRepository: PreferencesRepository,
    private val invalidator: ListsInvalidator,
) : ViewModel() {
    // one per list: a quick repeated pull to refresh reads TorBox's cached list instead of bypassing it
    private val torrentsGate = FreshLoadGate()
    private val webGate = FreshLoadGate()
    private val usenetGate = FreshLoadGate()

    val capabilities: StateFlow<DebridCapabilities?> =
        debridProvider.active
            .map { it?.capabilities }
            .stateIn(viewModelScope, SharingStarted.Eagerly, debridProvider.active.value?.capabilities)

    // the lists are rebuilt when the page size or the active account changes
    private val pagingKeys =
        combine(
            preferencesRepository.pagingLoadSize.distinctUntilChanged(),
            debridProvider.active.map { it?.provider?.id to it?.provider?.token }.distinctUntilChanged(),
        ) { pageSize, _ -> pageSize to debridProvider.current }

    private val _events = MutableSharedFlow<ListsEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<ListsEvent> = _events.asSharedFlow()

    // items being deleted, hidden right away instead of waiting for the provider
    private val hiddenIds = MutableStateFlow<Map<ListKind, Set<String>>>(emptyMap())

    // one flow per list, so collectors keep the same instance across recompositions
    private val refreshes: Map<ListKind, Flow<Unit>> =
        ListKind.entries.associateWith { kind ->
            invalidator.stale
                .map { kind in it }
                .distinctUntilChanged()
                .filter { it }
                .map { }
        }

    /**
     * Emits when [kind]'s list changed elsewhere (an add, a delete) and should be reloaded.
     * Pending changes are replayed when collecting starts, e.g. when coming back to the lists.
     * Call [refreshHandled] before refreshing the list.
     */
    fun refreshRequests(kind: ListKind): Flow<Unit> = refreshes.getValue(kind)

    /** Makes the next load of [kind] bypass the provider's cache and marks the change as handled. */
    fun refreshHandled(kind: ListKind) {
        gate(kind).requestFresh()
        invalidator.consume(kind)
    }

    private fun gate(kind: ListKind): FreshLoadGate =
        when (kind) {
            ListKind.TORRENTS -> torrentsGate
            ListKind.WEB -> webGate
            ListKind.USENET -> usenetGate
        }

    private fun setHidden(
        kind: ListKind,
        id: String,
        hidden: Boolean,
    ) = hiddenIds.update { all ->
        val current = all[kind].orEmpty()
        all + (kind to if (hidden) current + id else current - id)
    }

    /** Hides the item at once, deletes it in the background, then reloads the list bypassing the cache. */
    private fun delete(
        kind: ListKind,
        label: String,
        id: String,
        call: suspend DebridService.(String) -> DebridResult<Unit>,
    ) {
        val service = debridProvider.current
        setHidden(kind, id, true)
        viewModelScope.launch {
            when (service.call(id)) {
                is DebridResult.Ok -> {
                    invalidator.invalidate(kind)
                    _events.emit(ListsEvent.ShowMessage("${label.replaceFirstChar { it.uppercase() }} deleted"))
                }

                is DebridResult.Err -> {
                    setHidden(kind, id, false)
                    _events.emit(ListsEvent.ShowMessage("Failed to delete $label"))
                }
            }
        }
    }

    fun deleteTorrent(id: String) = delete(ListKind.TORRENTS, "torrent", id) { deleteTorrent(it) }

    fun deleteWeb(id: String) = delete(ListKind.WEB, "web download", id) { deleteWeb(it) }

    fun deleteUsenet(id: String) = delete(ListKind.USENET, "usenet download", id) { deleteUsenet(it) }

    private fun <T : Any> pager(
        kind: ListKind,
        label: String,
        idOf: (T) -> String,
        fetch: suspend DebridService.(offset: Int, limit: Int, bypassCache: Boolean) -> DebridResult<Page<T>>,
    ): Flow<PagingData<T>> {
        val gate = gate(kind)
        return pagingKeys
            .flatMapLatest { (requestedSize, service) ->
                val pageSize = service.capabilities.maxPageSize?.let { requestedSize.coerceAtMost(it) } ?: requestedSize
                Pager(
                    config =
                        PagingConfig(
                            pageSize = pageSize,
                            enablePlaceholders = false,
                        ),
                    pagingSourceFactory = {
                        val bypassCache = gate.tryFreshLoad()
                        DebridPagingSource(pageSize, label) { offset, limit ->
                            service.fetch(offset, limit, bypassCache)
                        }
                    },
                ).flow
            }.cachedIn(viewModelScope)
            .combine(hiddenIds.map { it[kind].orEmpty() }.distinctUntilChanged()) { data, hidden ->
                if (hidden.isEmpty()) data else data.filter { idOf(it) !in hidden }
            }
    }

    val torrentsPagingFlow: Flow<PagingData<DebridTorrent>> =
        pager(ListKind.TORRENTS, "torrents", { it.id }) { offset, limit, bypass -> listTorrents(offset, limit, bypass) }

    val webPagingFlow: Flow<PagingData<DebridDownload>> =
        pager(ListKind.WEB, "web downloads", { it.id }) { offset, limit, bypass -> listWeb(offset, limit, bypass) }

    val usenetPagingFlow: Flow<PagingData<DebridDownload>> =
        pager(ListKind.USENET, "usenet downloads", { it.id }) { offset, limit, bypass -> listUsenet(offset, limit, bypass) }
}

enum class ListKind { TORRENTS, WEB, USENET }

sealed interface ListsEvent {
    data class ShowMessage(
        val message: String,
    ) : ListsEvent
}
