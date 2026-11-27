package com.vigilant.core.data.paging

import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState

/** One paging policy for every list in the app. */
internal val DefaultPagingConfig = PagingConfig(
    pageSize = 30,
    prefetchDistance = 15,
    initialLoadSize = 30,
    enablePlaceholders = false,
)

/**
 * Pages an in-memory list produced by a system API that has no paging of its own
 * (e.g. PackageManager). The list is loaded once per source and sliced per page.
 */
internal class ListPagingSource<T : Any>(
    private val loader: suspend () -> List<T>,
) : PagingSource<Int, T>() {
    private var cache: List<T>? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, T> {
        val all = cache ?: loader().also { cache = it }
        val start = params.key ?: 0
        val end = (start + params.loadSize).coerceAtMost(all.size)
        return LoadResult.Page(
            data = all.subList(start.coerceAtMost(end), end),
            prevKey = if (start == 0) null else (start - params.loadSize).coerceAtLeast(0),
            nextKey = if (end >= all.size) null else end,
        )
    }

    override fun getRefreshKey(state: PagingState<Int, T>): Int? =
        state.anchorPosition?.let { (it - state.config.pageSize / 2).coerceAtLeast(0) }
}
