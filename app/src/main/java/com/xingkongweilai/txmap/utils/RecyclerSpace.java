package com.xingkongweilai.txmap.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.luck.picture.lib.utils.DensityUtil;


/**
 * RecyclerView分割线工具类（修复颜色解析、分割线错位、裁剪问题）
 * 支持：LinearLayoutManager（横向/纵向）、GridLayoutManager、StaggeredGridLayoutManager
 * 特性：自动解析颜色资源ID、分割线仅在item之间显示、边缘无多余分割线
 */
public class RecyclerSpace extends RecyclerView.ItemDecoration {

    private final Context mContext;
    private int mSpace; // 间距（px，内部自动将dp转为px）
    private int mColor; // 分割线颜色（已解析的颜色值，非资源ID）
    private Drawable mDivider; // 分割线Drawable（优先级高于颜色）
    private final Paint mPaint;
    private int mType = 1; // 预留类型参数（可自定义扩展）

    // ==================== 构造方法（支持多种场景）====================
    /**
     * 仅设置间距（无分割线颜色，仅空白间距）
     * @param context 上下文
     * @param spaceDp 间距（单位：dp）
     */
    public RecyclerSpace(@NonNull Context context, int spaceDp) {
        this.mContext = context;
        this.mSpace = DensityUtil.dip2px(context, spaceDp);
        this.mColor = ContextCompat.getColor(context, android.R.color.transparent); // 默认透明
        this.mPaint = createPaint(mColor);
    }

    /**
     * 设置间距 + 分割线颜色（支持颜色资源ID，自动解析）
     * @param context 上下文
     * @param spaceDp 间距（单位：dp）
     * @param colorRes 颜色资源ID（如 R.color.transparent、R.color.gray）
     */
    public RecyclerSpace(@NonNull Context context, int spaceDp, @ColorRes int colorRes) {
        this.mContext = context;
        this.mSpace = DensityUtil.dip2px(context, spaceDp);
        this.mColor = ContextCompat.getColor(context, colorRes); // 自动解析颜色资源
        this.mPaint = createPaint(mColor);
    }

    /**
     * 设置间距 + 分割线颜色 + 类型（扩展用）
     * @param context 上下文
     * @param spaceDp 间距（单位：dp）
     * @param colorRes 颜色资源ID
     * @param type 自定义类型（可在子类扩展逻辑）
     */
    public RecyclerSpace(@NonNull Context context, int spaceDp, @ColorRes int colorRes, int type) {
        this.mContext = context;
        this.mSpace = DensityUtil.dip2px(context, spaceDp);
        this.mColor = ContextCompat.getColor(context, colorRes);
        this.mPaint = createPaint(mColor);
        this.mType = type;
    }

    /**
     * 设置间距 + 分割线Drawable（优先级高于颜色）
     * @param context 上下文
     * @param spaceDp 间距（单位：dp）
     * @param divider 分割线Drawable（如 shape 绘制的线条）
     */
    public RecyclerSpace(@NonNull Context context, int spaceDp, @NonNull Drawable divider) {
        this.mContext = context;
        this.mSpace = DensityUtil.dip2px(context, spaceDp);
        this.mDivider = divider;
        this.mColor = ContextCompat.getColor(context, android.R.color.transparent);
        this.mPaint = createPaint(mColor);
    }

    // ==================== 公共方法 ====================
    /**
     * 获取当前分割线颜色（已解析的颜色值）
     */
    public int getColor() {
        return mColor;
    }

    /**
     * 设置分割线颜色（支持颜色资源ID）
     * @param colorRes 颜色资源ID
     */
    public void setColor(@ColorRes int colorRes) {
        this.mColor = ContextCompat.getColor(mContext, colorRes);
        mPaint.setColor(mColor);
    }

    /**
     * 设置分割线Drawable（优先级高于颜色）
     */
    public void setDivider(Drawable divider) {
        this.mDivider = divider;
    }

    // ==================== 核心方法（Item间距）====================
    @Override
    public void getItemOffsets(@NonNull Rect outRect, @NonNull View view,
                               @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        super.getItemOffsets(outRect, view, parent, state);
        RecyclerView.LayoutManager layoutManager = parent.getLayoutManager();
        int itemPosition = parent.getChildAdapterPosition(view);
        int itemCount = state.getItemCount();

        if (layoutManager == null || itemCount == 0) {
            return;
        }

        // 1. LinearLayoutManager（横向/纵向）
        if (layoutManager instanceof LinearLayoutManager && !(layoutManager instanceof GridLayoutManager)) {
            LinearLayoutManager linearManager = (LinearLayoutManager) layoutManager;
            if (linearManager.getOrientation() == LinearLayoutManager.VERTICAL) {
                // 纵向：仅给底部留间距（最后一个item无底部间距）
                int bottomSpace = (itemPosition == itemCount - 1) ? 0 : mSpace;
                outRect.set(0, 0, 0, bottomSpace);
            } else {
                // 横向：仅给右侧留间距（最后一个item无右侧间距）
                int rightSpace = (itemPosition == itemCount - 1) ? 0 : mSpace;
                outRect.set(0, 0, rightSpace, 0);
            }
        }
        // 2. GridLayoutManager / StaggeredGridLayoutManager
        else {
            int spanCount = getSpanCount(layoutManager);
            // 最后一行：无底部间距
            boolean isLastRow = isLastRow(layoutManager, itemPosition, spanCount, itemCount);
            // 最后一列：无右侧间距
            boolean isLastColumn = isLastColumn(layoutManager, itemPosition, spanCount, itemCount);

            int bottomSpace = isLastRow ? 0 : mSpace;
            int rightSpace = isLastColumn ? 0 : mSpace;

            // 上下左右间距（最后一行/列无对应间距）
            outRect.set(0, 0, rightSpace, bottomSpace);
        }
    }

    // ==================== 核心方法（绘制分割线）====================
    @Override
    public void onDraw(@NonNull Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        super.onDraw(c, parent, state);
        RecyclerView.LayoutManager layoutManager = parent.getLayoutManager();
        int itemCount = state.getItemCount();

        if (layoutManager == null || itemCount == 0 || (mDivider == null && mPaint.getColor() == ContextCompat.getColor(mContext, android.R.color.transparent))) {
            return; // 无分割线（Drawable和颜色都为透明）
        }

        // 1. LinearLayoutManager（横向/纵向）
        if (layoutManager instanceof LinearLayoutManager && !(layoutManager instanceof GridLayoutManager)) {
            LinearLayoutManager linearManager = (LinearLayoutManager) layoutManager;
            if (linearManager.getOrientation() == LinearLayoutManager.VERTICAL) {
                drawVerticalLinearLayout(c, parent); // 纵向：绘制底部分割线
            } else {
                drawHorizontalLinearLayout(c, parent); // 横向：绘制右侧分割线
            }
        }
        // 2. GridLayoutManager
        else if (layoutManager instanceof GridLayoutManager) {
            drawGridLayout(c, parent);
        }
        // 3. StaggeredGridLayoutManager
        else if (layoutManager instanceof StaggeredGridLayoutManager) {
            drawStaggeredGridLayout(c, parent);
        }
    }

    // ==================== 绘制 LinearLayout（纵向）====================
    /**
     * 纵向LinearLayout：在item底部绘制分割线（最后一个item不画）
     */
    private void drawVerticalLinearLayout(Canvas canvas, RecyclerView parent) {
        int left = parent.getPaddingLeft();
        int right = parent.getMeasuredWidth() - parent.getPaddingRight();
        int childCount = parent.getChildCount();

        for (int i = 0; i < childCount - 1; i++) { // 最后一个item不画
            View child = parent.getChildAt(i);
            RecyclerView.LayoutParams lp = (RecyclerView.LayoutParams) child.getLayoutParams();

            // 分割线位置：item底部 + item底部margin
            int top = child.getBottom() + lp.bottomMargin;
            int bottom = top + mSpace;

            // 绘制分割线（Drawable优先级高于颜色）
            if (mDivider != null) {
                mDivider.setBounds(left, top, right, bottom);
                mDivider.draw(canvas);
            } else if (mPaint != null) {
                canvas.drawRect(left, top, right, bottom, mPaint);
            }
        }
    }

    // ==================== 绘制 LinearLayout（横向）====================
    /**
     * 横向LinearLayout：在item右侧绘制分割线（最后一个item不画）
     */
    private void drawHorizontalLinearLayout(Canvas canvas, RecyclerView parent) {
        int top = parent.getPaddingTop();
        int bottom = parent.getMeasuredHeight() - parent.getPaddingBottom();
        int childCount = parent.getChildCount();

        for (int i = 0; i < childCount - 1; i++) { // 最后一个item不画
            View child = parent.getChildAt(i);
            RecyclerView.LayoutParams lp = (RecyclerView.LayoutParams) child.getLayoutParams();

            // 分割线位置：item右侧 + item右侧margin
            int left = child.getRight() + lp.rightMargin;
            int right = left + mSpace;

            if (mDivider != null) {
                mDivider.setBounds(left, top, right, bottom);
                mDivider.draw(canvas);
            } else if (mPaint != null) {
                canvas.drawRect(left, top, right, bottom, mPaint);
            }
        }
    }

    // ==================== 绘制 GridLayout ====================
    /**
     * GridLayout：在item右侧和底部绘制分割线（最后一列/行不画）
     */
    private void drawGridLayout(Canvas canvas, RecyclerView parent) {
        GridLayoutManager layoutManager = (GridLayoutManager) parent.getLayoutManager();
        int spanCount = layoutManager.getSpanCount();
        int childCount = parent.getChildCount();
        int itemCount = parent.getAdapter().getItemCount();

        for (int i = 0; i < childCount; i++) {
            View child = parent.getChildAt(i);
            RecyclerView.LayoutParams lp = (RecyclerView.LayoutParams) child.getLayoutParams();
            int itemPosition = parent.getChildAdapterPosition(child);

            // 1. 绘制右侧分割线（最后一列不画）
            if (!isLastColumn(layoutManager, itemPosition, spanCount, itemCount)) {
                int left = child.getRight() + lp.rightMargin;
                int right = left + mSpace;
                int top = child.getTop() - lp.topMargin;
                int bottom = child.getBottom() + lp.bottomMargin;

                if (mDivider != null) {
                    mDivider.setBounds(left, top, right, bottom);
                    mDivider.draw(canvas);
                } else if (mPaint != null) {
                    canvas.drawRect(left, top, right, bottom, mPaint);
                }
            }

            // 2. 绘制底部分割线（最后一行不画）
            if (!isLastRow(layoutManager, itemPosition, spanCount, itemCount)) {
                int left = child.getLeft() - lp.leftMargin;
                int right = child.getRight() + lp.rightMargin;
                int top = child.getBottom() + lp.bottomMargin;
                int bottom = top + mSpace;

                if (mDivider != null) {
                    mDivider.setBounds(left, top, right, bottom);
                    mDivider.draw(canvas);
                } else if (mPaint != null) {
                    canvas.drawRect(left, top, right, bottom, mPaint);
                }
            }
        }
    }

    // ==================== 绘制 StaggeredGridLayout ====================
    /**
     * StaggeredGridLayout：与GridLayout逻辑一致，仅适配布局管理器
     */
    private void drawStaggeredGridLayout(Canvas canvas, RecyclerView parent) {
        StaggeredGridLayoutManager layoutManager = (StaggeredGridLayoutManager) parent.getLayoutManager();
        int spanCount = layoutManager.getSpanCount();
        int childCount = parent.getChildCount();
        int itemCount = parent.getAdapter().getItemCount();

        for (int i = 0; i < childCount; i++) {
            View child = parent.getChildAt(i);
            RecyclerView.LayoutParams lp = (RecyclerView.LayoutParams) child.getLayoutParams();
            int itemPosition = parent.getChildAdapterPosition(child);

            // 1. 绘制右侧分割线（最后一列不画）
            if (!isLastColumn(layoutManager, itemPosition, spanCount, itemCount)) {
                int left = child.getRight() + lp.rightMargin;
                int right = left + mSpace;
                int top = child.getTop() - lp.topMargin;
                int bottom = child.getBottom() + lp.bottomMargin;

                if (mDivider != null) {
                    mDivider.setBounds(left, top, right, bottom);
                    mDivider.draw(canvas);
                } else if (mPaint != null) {
                    canvas.drawRect(left, top, right, bottom, mPaint);
                }
            }

            // 2. 绘制底部分割线（最后一行不画）
            if (!isLastRow(layoutManager, itemPosition, spanCount, itemCount)) {
                int left = child.getLeft() - lp.leftMargin;
                int right = child.getRight() + lp.rightMargin;
                int top = child.getBottom() + lp.bottomMargin;
                int bottom = top + mSpace;

                if (mDivider != null) {
                    mDivider.setBounds(left, top, right, bottom);
                    mDivider.draw(canvas);
                } else if (mPaint != null) {
                    canvas.drawRect(left, top, right, bottom, mPaint);
                }
            }
        }
    }

    // ==================== 工具方法（判断行列位置）====================
    /**
     * 获取布局的列数（Grid/StaggeredGrid）
     */
    private int getSpanCount(RecyclerView.LayoutManager layoutManager) {
        if (layoutManager instanceof GridLayoutManager) {
            return ((GridLayoutManager) layoutManager).getSpanCount();
        } else if (layoutManager instanceof StaggeredGridLayoutManager) {
            return ((StaggeredGridLayoutManager) layoutManager).getSpanCount();
        }
        return 1;
    }

    /**
     * 判断当前item是否为最后一列
     */
    private boolean isLastColumn(RecyclerView.LayoutManager layoutManager, int itemPosition, int spanCount, int itemCount) {
        if (layoutManager instanceof GridLayoutManager) {
            // GridLayout：最后一列 = (itemPosition + 1) % spanCount == 0
            return (itemPosition + 1) % spanCount == 0;
        } else if (layoutManager instanceof StaggeredGridLayoutManager) {
            // StaggeredGrid：最后一列 = itemPosition % spanCount == spanCount - 1
            return itemPosition % spanCount == spanCount - 1;
        }
        return false;
    }

    /**
     * 判断当前item是否为最后一行
     */
    private boolean isLastRow(RecyclerView.LayoutManager layoutManager, int itemPosition, int spanCount, int itemCount) {
        int lastRowFirstPosition = itemCount - (itemCount % spanCount == 0 ? spanCount : itemCount % spanCount);
        // 最后一行 = itemPosition >= lastRowFirstPosition
        return itemPosition >= lastRowFirstPosition;
    }

    /**
     * 创建画笔（抗锯齿、填充模式）
     */
    private Paint createPaint(int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
        return paint;
    }
}