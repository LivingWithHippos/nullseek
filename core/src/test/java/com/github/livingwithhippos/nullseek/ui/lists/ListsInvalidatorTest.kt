package com.github.livingwithhippos.nullseek.ui.lists

import com.github.livingwithhippos.nullseek.core.domain.ItemKind
import org.junit.Assert.assertEquals
import org.junit.Test

class ListsInvalidatorTest {
    private val invalidator = ListsInvalidator()

    @Test
    fun `nothing is stale at first`() {
        assertEquals(emptySet<ListKind>(), invalidator.stale.value)
    }

    @Test
    fun `invalidating marks the lists as stale`() {
        invalidator.invalidate(ListKind.TORRENTS, ListKind.USENET)
        assertEquals(setOf(ListKind.TORRENTS, ListKind.USENET), invalidator.stale.value)
    }

    @Test
    fun `invalidating twice keeps a single entry`() {
        invalidator.invalidate(ListKind.WEB)
        invalidator.invalidate(ListKind.WEB)
        assertEquals(setOf(ListKind.WEB), invalidator.stale.value)
    }

    @Test
    fun `consuming clears only that list`() {
        invalidator.invalidate(ListKind.TORRENTS, ListKind.WEB)
        invalidator.consume(ListKind.TORRENTS)
        assertEquals(setOf(ListKind.WEB), invalidator.stale.value)
    }

    @Test
    fun `item kinds map to their lists`() {
        assertEquals(ListKind.TORRENTS, ItemKind.TORRENT.toListKind())
        assertEquals(ListKind.WEB, ItemKind.WEB.toListKind())
        assertEquals(ListKind.USENET, ItemKind.USENET.toListKind())
    }
}
