package com.vigilant.core.data

import androidx.paging.PagingSource
import com.google.common.truth.Truth.assertThat
import com.vigilant.core.data.paging.ListPagingSource
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ListPagingSourceTest {
    @Test fun slicesPagesAndLoadsOnce() = runTest {
        var loads = 0
        val source = ListPagingSource { loads++; (1..45).toList() }
        val first = source.load(PagingSource.LoadParams.Refresh(null, 20, false)) as PagingSource.LoadResult.Page
        assertThat(first.data).hasSize(20)
        assertThat(first.nextKey).isEqualTo(20)
        val last = source.load(PagingSource.LoadParams.Append(40, 20, false)) as PagingSource.LoadResult.Page
        assertThat(last.data).containsExactly(41, 42, 43, 44, 45).inOrder()
        assertThat(last.nextKey).isNull()
        assertThat(loads).isEqualTo(1)
    }
}
