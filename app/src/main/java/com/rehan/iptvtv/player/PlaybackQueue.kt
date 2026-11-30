package com.rehan.iptvtv.player

import com.rehan.iptvtv.data.EpgEntry
import com.rehan.iptvtv.data.PlayItem

/**
 * Hands the list being played (channels of a category, or episodes of a season)
 * to PlayerActivity, so channel up/down and "next episode" work.
 */
object PlaybackQueue {
    var items: List<PlayItem> = emptyList()
        private set
    var index: Int = 0
    var epgLoader: (suspend (String) -> List<EpgEntry>)? = null
        private set

    fun set(
        items: List<PlayItem>,
        index: Int,
        epgLoader: (suspend (String) -> List<EpgEntry>)? = null,
    ) {
        this.items = items
        this.index = index
        this.epgLoader = epgLoader
    }
}
