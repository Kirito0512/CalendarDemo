package com.example.calendardemo.view

import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * GridLayoutManager 的等距装饰：间距只落在格子之间，
 * 首行顶部、末行底部、首列左侧、末列右侧都不额外留白。
 *
 * 每行 / 每列分摊的间距总量一致，因此同一行里各格子的内容宽度完全相同，
 * 不会出现“首列比中间列宽”的问题。
 *
 * 只有当前 LayoutManager 是列数匹配的 GridLayoutManager 时才生效，
 * 共用的 RecyclerView 切到其它维度时自动失效。
 */
class GridSpacingItemDecoration(
    private val spanCount: Int,
    private val horizontalGapPx: Int,
    private val verticalGapPx: Int
) : RecyclerView.ItemDecoration() {

    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        val layoutManager = parent.layoutManager as? GridLayoutManager
        val position = parent.getChildAdapterPosition(view)
        val itemCount = state.itemCount

        if (layoutManager == null ||
            layoutManager.spanCount != spanCount ||
            position == RecyclerView.NO_POSITION ||
            itemCount <= 0 ||
            spanCount <= 0
        ) {
            outRect.set(0, 0, 0, 0)
            return
        }

        val column = position % spanCount
        val row = position / spanCount
        val rowCount = (itemCount + spanCount - 1) / spanCount

        // 横向：每列分摊 (spanCount - 1) / spanCount 的总间距，
        // 第 column 列左侧偏移 column * gap / spanCount，剩余放在右侧。
        val horizontalTotal =
            horizontalGapPx * (spanCount - 1) / spanCount
        val left = horizontalGapPx * column / spanCount
        val right = horizontalTotal - left

        // 纵向：同理，按总行数分摊
        val verticalTotal =
            if (rowCount > 1) {
                verticalGapPx * (rowCount - 1) / rowCount
            } else {
                0
            }
        val top =
            if (rowCount > 1) {
                verticalGapPx * row / rowCount
            } else {
                0
            }
        val bottom = verticalTotal - top

        outRect.set(left, top, right, bottom)
    }
}
