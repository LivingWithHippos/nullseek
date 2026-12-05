package com.github.livingwithhippos.nullseek.ui.lists

import com.github.livingwithhippos.nullseek.core.domain.ItemKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Tells the lists that items were added or removed elsewhere in the app.
 * Kept as state, so a list that is not on screen reloads when it is shown again.
 */
class ListsInvalidator {
    private val _stale = MutableStateFlow<Set<ListKind>>(emptySet())
    val stale: StateFlow<Set<ListKind>> = _stale.asStateFlow()

    fun invalidate(vararg kinds: ListKind) {
        if (kinds.isEmpty()) return
        _stale.update { it + kinds }
    }

    fun consume(kind: ListKind) = _stale.update { it - kind }
}

fun ItemKind.toListKind(): ListKind =
    when (this) {
        ItemKind.TORRENT -> ListKind.TORRENTS
        ItemKind.WEB -> ListKind.WEB
        ItemKind.USENET -> ListKind.USENET
    }
