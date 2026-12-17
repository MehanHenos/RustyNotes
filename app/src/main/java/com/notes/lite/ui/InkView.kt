package com.notes.lite.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import com.notes.lite.model.PageStyle
import com.notes.lite.model.Point
import com.notes.lite.model.Stroke
import com.notes.lite.pen.ButtonAction
import com.notes.lite.pen.ButtonMapper
import com.notes.lite.tools.strokeHit

/**
 * Pen canvas. Committed strokes and the page lines live in an offscreen bitmap; the view redraws
 * only when pen or finger input arrives, and invalidates just the rectangle that changed.
 */
class InkView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var onStrokeFinished: ((Stroke) -> Unit)? = null
    var onStrokeErased: ((Int, Stroke) -> Unit)? = null
    var buttonMapper: ButtonMapper? = null
    var onButtonAction: ((ButtonAction) -> Unit)? = null
    val filter = InputFilter()
    private val fingerLatch = FingerLatch(filter)
    var eraseMode: Boolean = false
    var eraserRadiusPx: Float = 14f

    var theme: AppTheme = AppTheme.PAPER
        set(value) {
            if (field == value) return
            field = value
            renderAll()
            invalidate()
        }

    var pageStyle: PageStyle = PageStyle.BLANK
        set(value) {
            if (field == value) return
            field = value
            renderAll()
            invalidate()
        }

    private var strokeList = ArrayList<Stroke>()
    var strokes: List<Stroke>
        get() = strokeList
        set(value) {
            strokeList = ArrayList(value)
            renderAll()
            invalidate()
        }

    private var brushColor = Color.BLACK
    private var brushWidth = 4f

    private var bitmap: Bitmap? = null
    private var bitmapCanvas: Canvas? = null
    private val viewMatrix = Matrix()   // page -> screen
    private val inverse = Matrix()      // screen -> page
    private val gesture = Matrix()      // temporary screen -> screen change while fingers move
    private val matrixValues = FloatArray(9)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val linePaint = Paint().apply { style = Paint.Style.STROKE }
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val visibleRect = RectF()

    private var current: ArrayList<Point>? = null
    private var penPointerId = -1
    private var eraserPointerId = -1
    private var penDown = false
    private var strokeErasing = false   // draw or erase, fixed when the pen goes down
    private var hoverPen = false
    private var lastPenSeen = 0L
    private var lastButtons = 0

    private var lastX = 0f
    private var lastY = 0f
    private var prevFocusX = 0f
    private var prevFocusY = 0f
    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(d: ScaleGestureDetector): Boolean {
                prevFocusX = d.focusX
                prevFocusY = d.focusY
                return true
            }

            override fun onScale(d: ScaleGestureDetector): Boolean {
                val total = scaleOf(viewMatrix) * scaleOf(gesture)
                val factor = (total * d.scaleFactor).coerceIn(MIN_ZOOM, MAX_ZOOM) / total
                gesture.postScale(factor, factor, d.focusX, d.focusY)
                gesture.postTranslate(d.focusX - prevFocusX, d.focusY - prevFocusY)
                prevFocusX = d.focusX
                prevFocusY = d.focusY
                invalidate()
                return true
            }
        }
    )

    fun setBrush(colorArgb: Int, width: Float) {
        brushColor = colorArgb
        brushWidth = width
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w <= 0 || h <= 0) return
        bitmap?.recycle()
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bitmap = b
        bitmapCanvas = Canvas(b)
        renderAll()
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(colorsFor(theme).background)
        val b = bitmap ?: return
        canvas.save()
        canvas.concat(gesture)
        canvas.drawBitmap(b, 0f, 0f, bitmapPaint)
        canvas.restore()
    }

    override fun onHoverEvent(event: MotionEvent): Boolean {
        val tool = event.getToolType(0)
        if (isPenTool(tool)) {
            hoverPen = event.actionMasked != MotionEvent.ACTION_HOVER_EXIT
            lastPenSeen = SystemClock.uptimeMillis()
            trackButtons(event)
        }
        return true
    }

    private fun trackButtons(ev: MotionEvent) {
        val before = lastButtons
        lastButtons = ev.buttonState
        val mapper = buttonMapper ?: return
        for (action in mapper.onButtonsChanged(before, lastButtons)) onButtonAction?.invoke(action)
    }

    private fun penNear(): Boolean =
        penDown || hoverPen || SystemClock.uptimeMillis() - lastPenSeen < PEN_GRACE_MS

    private fun isPenTool(tool: Int) =
        tool == MotionEvent.TOOL_TYPE_STYLUS || tool == MotionEvent.TOOL_TYPE_ERASER

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_CANCEL) {
            cancelStroke()
            commitGesture()
            fingerLatch.reset()
            penDown = false
            return true
        }
        val lifting = if (ev.actionMasked == MotionEvent.ACTION_POINTER_UP) ev.actionIndex else -1
        // The pen counts as down while any pen pointer is still on the glass after this event,
        // so lifting the pen while a palm rests there cannot leave it stuck "down".
        penDown = ev.actionMasked != MotionEvent.ACTION_UP && hasPenPointer(ev, lifting)

        var penIndex = -1
        for (i in 0 until ev.pointerCount) {
            if (isPenTool(ev.getToolType(i))) {
                penIndex = i
                break
            }
        }
        val actionTool = ev.getToolType(ev.actionIndex)
        val isPenEvent = penIndex >= 0 &&
            (ev.actionMasked == MotionEvent.ACTION_MOVE || isPenTool(actionTool))
        val source = when {
            isPenEvent && ev.getToolType(penIndex) == MotionEvent.TOOL_TYPE_ERASER -> Source.ERASER_END
            isPenEvent -> Source.PEN
            else -> Source.FINGER
        }

        if (source == Source.FINGER) {
            val navigate = fingerLatch.navigates(
                isDown = ev.actionMasked == MotionEvent.ACTION_DOWN,
                isUp = ev.actionMasked == MotionEvent.ACTION_UP,
                penNear = penNear()
            )
            if (navigate) {
                handleNavigate(ev)
            } else if (ev.actionMasked == MotionEvent.ACTION_UP) {
                commitGesture()   // a pan or zoom the pen interrupted must still be applied
            }
            return true
        }

        lastPenSeen = SystemClock.uptimeMillis()
        trackButtons(ev)
        if (filter.accept(source, penNear()) != Action.DRAW) return true
        if (ev.actionMasked == MotionEvent.ACTION_DOWN || ev.actionMasked == MotionEvent.ACTION_POINTER_DOWN) {
            commitGesture()   // ink must land where the pen is, not under a half-finished pan
            strokeErasing = eraseMode || source == Source.ERASER_END
        }
        if (strokeErasing) handleErase(ev, penIndex) else handleDraw(ev, penIndex)
        return true
    }

    private fun hasPenPointer(ev: MotionEvent, skipIndex: Int): Boolean {
        for (i in 0 until ev.pointerCount) {
            if (i != skipIndex && isPenTool(ev.getToolType(i))) return true
        }
        return false
    }

    private fun handleDraw(ev: MotionEvent, penIndex: Int) {
        if (penIndex < 0) return
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                penPointerId = ev.getPointerId(penIndex)
                current = arrayListOf(toPage(ev.getX(penIndex), ev.getY(penIndex), ev.getPressure(penIndex)))
            }
            MotionEvent.ACTION_MOVE -> {
                val cur = current ?: return
                val idx = ev.findPointerIndex(penPointerId)
                if (idx < 0) return
                for (h in 0 until ev.historySize) {
                    addPoint(cur, toPage(ev.getHistoricalX(idx, h), ev.getHistoricalY(idx, h), ev.getHistoricalPressure(idx, h)))
                }
                addPoint(cur, toPage(ev.getX(idx), ev.getY(idx), ev.getPressure(idx)))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val cur = current ?: return
                val idx = ev.findPointerIndex(penPointerId)
                if (idx >= 0) addPoint(cur, toPage(ev.getX(idx), ev.getY(idx), ev.getPressure(idx)))
                if (cur.size == 1) drawSegment(cur[0], cur[0], brushWidth)
                val stroke = Stroke(brushColor, brushWidth, cur.toList())
                current = null
                strokeList.add(stroke)
                onStrokeFinished?.invoke(stroke)
            }
        }
    }

    private fun handleErase(ev: MotionEvent, penIndex: Int) {
        if (penIndex < 0) return
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                eraserPointerId = ev.getPointerId(penIndex)
                eraseAt(toPage(ev.getX(penIndex), ev.getY(penIndex), 1f))
            }
            MotionEvent.ACTION_MOVE -> {
                val idx = ev.findPointerIndex(eraserPointerId)
                if (idx < 0) return
                for (h in 0 until ev.historySize) {
                    eraseAt(toPage(ev.getHistoricalX(idx, h), ev.getHistoricalY(idx, h), 1f))
                }
                eraseAt(toPage(ev.getX(idx), ev.getY(idx), 1f))
            }
        }
    }

    private fun eraseAt(p: Point) {
        val radius = eraserRadiusPx / scaleOf(viewMatrix)
        var erased = false
        for (i in strokeList.indices.reversed()) {
            val s = strokeList[i]
            if (strokeHit(s, p.x, p.y, radius)) {
                strokeList.removeAt(i)
                onStrokeErased?.invoke(i, s)
                erased = true
            }
        }
        if (erased) {
            renderAll()
            invalidate()
        }
    }

    private fun addPoint(list: ArrayList<Point>, p: Point) {
        val prev = list.last()
        list.add(p)
        drawSegment(prev, p, brushWidth)
    }

    private fun cancelStroke() {
        if (current != null) {
            current = null
            renderAll()
            invalidate()
        }
    }

    private fun toPage(x: Float, y: Float, pressure: Float): Point {
        val pts = floatArrayOf(x, y)
        inverse.mapPoints(pts)
        return Point(pts[0], pts[1], pressure)
    }

    private fun widthFor(base: Float, a: Point, b: Point): Float {
        val p = ((a.pressure + b.pressure) / 2f).coerceIn(0f, 1f)
        return base * (0.4f + 0.8f * p)
    }

    /** Draws one segment into the bitmap and invalidates only its screen rectangle. */
    private fun drawSegment(a: Point, b: Point, baseWidth: Float) {
        val c = bitmapCanvas ?: return
        strokePaint.color = displayColor(theme, brushColor)
        strokePaint.strokeWidth = widthFor(baseWidth, a, b)
        c.save()
        c.concat(viewMatrix)
        c.drawLine(a.x, a.y, b.x, b.y, strokePaint)
        c.restore()
        val pts = floatArrayOf(a.x, a.y, b.x, b.y)
        viewMatrix.mapPoints(pts)
        val pad = (strokePaint.strokeWidth * scaleOf(viewMatrix)).toInt() + 2
        invalidate(
            minOf(pts[0], pts[2]).toInt() - pad,
            minOf(pts[1], pts[3]).toInt() - pad,
            maxOf(pts[0], pts[2]).toInt() + pad,
            maxOf(pts[1], pts[3]).toInt() + pad
        )
    }

    private fun scaleOf(m: Matrix): Float {
        m.getValues(matrixValues)
        return matrixValues[Matrix.MSCALE_X]
    }

    private fun renderAll() {
        viewMatrix.invert(inverse)
        val c = bitmapCanvas ?: return
        val colors = colorsFor(theme)
        c.drawColor(colors.background)
        visibleRect.set(0f, 0f, width.toFloat(), height.toFloat())
        inverse.mapRect(visibleRect)
        c.save()
        c.concat(viewMatrix)
        drawPageLines(c, colors.line)
        for (s in strokeList) {
            if (s.intersects(visibleRect.left, visibleRect.top, visibleRect.right, visibleRect.bottom)) {
                drawStrokeInto(c, s)
            }
        }
        c.restore()
    }

    /** Draws the visible part of the lined or grid page, in page coordinates ([visibleRect] must be current). */
    private fun drawPageLines(c: Canvas, lineColor: Int) {
        if (pageStyle == PageStyle.BLANK) return
        linePaint.color = lineColor
        linePaint.strokeWidth = LINE_PX / scaleOf(viewMatrix)
        for (y in horizontalLines(pageStyle, visibleRect.top, visibleRect.bottom, PAGE_SPACING)) {
            c.drawLine(visibleRect.left, y, visibleRect.right, y, linePaint)
        }
        for (x in verticalLines(pageStyle, visibleRect.left, visibleRect.right, PAGE_SPACING)) {
            c.drawLine(x, visibleRect.top, x, visibleRect.bottom, linePaint)
        }
    }

    private fun drawStrokeInto(c: Canvas, s: Stroke) {
        strokePaint.color = displayColor(theme, s.colorArgb)
        val pts = s.points
        if (pts.size == 1) {
            strokePaint.strokeWidth = s.width
            c.drawPoint(pts[0].x, pts[0].y, strokePaint)
            return
        }
        for (i in 1 until pts.size) {
            strokePaint.strokeWidth = widthFor(s.width, pts[i - 1], pts[i])
            c.drawLine(pts[i - 1].x, pts[i - 1].y, pts[i].x, pts[i].y, strokePaint)
        }
    }

    private fun handleNavigate(ev: MotionEvent) {
        scaleDetector.onTouchEvent(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = ev.x
                lastY = ev.y
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_POINTER_UP -> {
                val skip = if (ev.actionMasked == MotionEvent.ACTION_POINTER_UP) ev.actionIndex else -1
                val keep = if (skip == 0) 1 else 0
                lastX = ev.getX(keep)
                lastY = ev.getY(keep)
            }
            MotionEvent.ACTION_MOVE -> if (ev.pointerCount == 1 && !scaleDetector.isInProgress) {
                gesture.postTranslate(ev.x - lastX, ev.y - lastY)
                lastX = ev.x
                lastY = ev.y
                invalidate()
            }
            MotionEvent.ACTION_UP -> commitGesture()
        }
    }

    private fun commitGesture() {
        if (gesture.isIdentity) return
        viewMatrix.postConcat(gesture)
        gesture.reset()
        renderAll()
        invalidate()
    }

    private companion object {
        const val PEN_GRACE_MS = 600L
        const val PAGE_SPACING = 48f
        const val LINE_PX = 1.5f
        const val MIN_ZOOM = 0.25f
        const val MAX_ZOOM = 5f
    }
}
