package com.xingkongweilai.txmap.view

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.xingkongweilai.txmap.R

class RatingStarView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val starCount = 5
    var rating: Float = 0f
        set(value) {
            field = value.coerceIn(0f, starCount.toFloat())
            invalidate()
            onRatingChangedListener?.invoke(field)
        }

    var isIndicator = false

    private var starSize: Float = dp2px(30f)
    private var starPadding: Float = dp2px(8f)

    // 更柔和的金黄色
    private var starFillColor = Color.parseColor("#FFB800")
    private var starEmptyColor = Color.parseColor("#E0E0E0")

    // 描边
    private var starStrokeColor = Color.WHITE
    private var starStrokeWidth = dp2px(1.2f)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isDither = true
        isFilterBitmap = true
    }

    private val starPath = Path()
    var onRatingChangedListener: ((Float) -> Unit)? = null

    init {
        val typedArray = context.obtainStyledAttributes(attrs, R.styleable.RatingStarView)
        starFillColor = typedArray.getColor(R.styleable.RatingStarView_starFillColor, starFillColor)
        starEmptyColor = typedArray.getColor(R.styleable.RatingStarView_starEmptyColor, starEmptyColor)
        starSize = typedArray.getDimension(R.styleable.RatingStarView_starSize, starSize)
        starPadding = typedArray.getDimension(R.styleable.RatingStarView_starPadding, starPadding)
        isIndicator = typedArray.getBoolean(R.styleable.RatingStarView_isIndicator, isIndicator)
        rating = typedArray.getFloat(R.styleable.RatingStarView_rating, rating)
        typedArray.recycle()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = (starCount * starSize + (starCount - 1) * starPadding).toInt()
        val height = starSize.toInt()
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        for (i in 0 until starCount) {
            val x = i * (starSize + starPadding)

            // 先画空心星星
            drawStar(canvas, x, 0f, starEmptyColor, 1f)

            // 再画实心覆盖
            val fillLevel = when {
                rating >= i + 1 -> 1f
                rating >= i + 0.5f -> 0.5f
                else -> 0f
            }
            if (fillLevel > 0) {
                drawStar(canvas, x, 0f, starFillColor, fillLevel)
            }
        }
    }

    // 绘制带描边、更圆润的五角星
    private fun drawStar(canvas: Canvas, left: Float, top: Float, color: Int, fillLevel: Float) {
        val radius = starSize / 2f
        val centerX = left + radius
        val centerY = top + radius

        // 内半径小一点，星星更饱满
        val outerRadius = radius
        val innerRadius = radius * 0.4f

        starPath.reset()

        for (i in 0 until 5) {
            val angle = Math.toRadians(i * 72.0 - 90.0)

            // 外顶点
            val x1 = (centerX + outerRadius * Math.cos(angle)).toFloat()
            val y1 = (centerY + outerRadius * Math.sin(angle)).toFloat()

            // 内顶点
            val nextAngle = Math.toRadians((i + 1) * 72.0 - 90.0)
            val x2 = (centerX + innerRadius * Math.cos((angle + nextAngle) / 2)).toFloat()
            val y2 = (centerY + innerRadius * Math.sin((angle + nextAngle) / 2)).toFloat()

            if (i == 0) starPath.moveTo(x1, y1)
            else starPath.lineTo(x1, y1)

            starPath.lineTo(x2, y2)
        }
        starPath.close()

        // 半星裁剪
        val needClip = fillLevel < 1f
        if (needClip) {
            canvas.save()
            val clipRect = RectF(left, top, left + starSize * fillLevel, top + starSize)
            canvas.clipRect(clipRect)
        }

        // 描边
        paint.color = starStrokeColor
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = starStrokeWidth
        canvas.drawPath(starPath, paint)

        // 填充
        paint.color = color
        paint.style = Paint.Style.FILL
        canvas.drawPath(starPath, paint)

        if (needClip) {
            canvas.restore()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isIndicator) return false
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val x = event.x
                val starIndex = x / (starSize + starPadding)
                rating = starIndex.coerceIn(0f, starCount.toFloat())
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun dp2px(dp: Float): Float {
        val scale = resources.displayMetrics.density
        return dp * scale + 0.5f
    }
}