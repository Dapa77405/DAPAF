package com.horizon.workdeck.window

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import com.google.android.material.slider.Slider
import com.horizon.workdeck.R
import java.util.UUID
import kotlin.math.abs

abstract class BaseFloatingWindow(
    protected val context: Context,
    protected val windowManager: WindowManager,
    private val title: String,
    @DrawableRes private val bubbleIconRes: Int,
    private val startAsBubble: Boolean = false,
    private val onWindowClosed: (String) -> Unit
) {
    val windowId: String = UUID.randomUUID().toString()

    protected val windowView: View =
        LayoutInflater.from(context).inflate(R.layout.layout_floating_base, null)
    protected val bubbleView: View =
        LayoutInflater.from(context).inflate(R.layout.layout_floating_bubble, null)

    private val windowParams: WindowManager.LayoutParams
    private val bubbleParams: WindowManager.LayoutParams

    private val screenWidth: Int
    private val screenHeight: Int
    private val touchSlop: Int = ViewConfiguration.get(context).scaledTouchSlop

    private var isMinimized: Boolean = false
    private var isLocked: Boolean = false
    private var isGloballyHidden: Boolean = false

    private var lastWindowWidth: Int
    private var lastWindowHeight: Int
    private var lastWindowX: Int
    private var lastWindowY: Int

    init {
        val metrics: DisplayMetrics = context.resources.displayMetrics
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels

        val density = metrics.density
        lastWindowWidth = (310 * density).toInt()
        lastWindowHeight = (400 * density).toInt()
        lastWindowX = (24 * density).toInt()
        lastWindowY = (110 * density).toInt()

        val baseFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_SECURE

        windowParams = WindowManager.LayoutParams(
            lastWindowWidth,
            lastWindowHeight,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            baseFlags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = lastWindowX
            y = lastWindowY
        }

        val bubbleSize = (56 * density).toInt()
        bubbleParams = WindowManager.LayoutParams(
            bubbleSize,
            bubbleSize,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            baseFlags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = screenWidth - bubbleSize
            y = (160 * density).toInt()
        }

        setupBaseControls()
        setupBubbleControls()
    }

    abstract fun onCreateContentView(container: FrameLayout): View
    open fun onWindowDestroyed() {}

    fun show() {
        val contentContainer = windowView.findViewById<FrameLayout>(R.id.windowContentContainer)
        if (contentContainer.childCount == 0) {
            val childView = onCreateContentView(contentContainer)
            contentContainer.addView(childView)
        }

        if (startAsBubble) {
            isMinimized = true
            windowManager.addView(bubbleView, bubbleParams)
        } else {
            isMinimized = false
            windowManager.addView(windowView, windowParams)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupBaseControls() {
        val headerBar = windowView.findViewById<LinearLayout>(R.id.windowHeaderBar)
        val tvTitle = windowView.findViewById<TextView>(R.id.tvWindowTitle)
        val btnOpacity = windowView.findViewById<ImageButton>(R.id.btnOpacity)
        val btnLock = windowView.findViewById<ImageButton>(R.id.btnLock)
        val btnMinimize = windowView.findViewById<ImageButton>(R.id.btnMinimize)
        val btnClose = windowView.findViewById<ImageButton>(R.id.btnClose)
        val opacityBar = windowView.findViewById<LinearLayout>(R.id.opacityControlBar)
        val sliderOpacity = windowView.findViewById<Slider>(R.id.sliderOpacity)
        val resizeHandle = windowView.findViewById<ImageView>(R.id.btnResizeHandle)
        val contentContainer = windowView.findViewById<FrameLayout>(R.id.windowContentContainer)

        tvTitle.text = title

        btnOpacity.setOnClickListener {
            opacityBar.visibility =
                if (opacityBar.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        sliderOpacity.addOnChangeListener { _, value, _ ->
            windowView.alpha = value
        }

        btnLock.setOnClickListener {
            isLocked = !isLocked
            btnLock.setImageResource(if (isLocked) R.drawable.ic_lock else R.drawable.ic_unlock)
            resizeHandle.visibility = if (isLocked) View.INVISIBLE else View.VISIBLE
        }

        btnMinimize.setOnClickListener {
            minimizeToBubble()
        }

        btnClose.setOnClickListener {
            close()
        }

        headerBar.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                if (isLocked) return false

                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        setFocusable(false)
                        initialX = windowParams.x
                        initialY = windowParams.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        return true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - initialTouchX).toInt()
                        val dy = (event.rawY - initialTouchY).toInt()
                        windowParams.x = (initialX + dx).coerceIn(0, screenWidth - 100)
                        windowParams.y = (initialY + dy).coerceIn(0, screenHeight - 100)
                        lastWindowX = windowParams.x
                        lastWindowY = windowParams.y
                        safeUpdateLayout(windowView, windowParams)
                        return true
                    }
                }
                return false
            }
        })

        val minWidth = (220 * context.resources.displayMetrics.density).toInt()
        val minHeight = (200 * context.resources.displayMetrics.density).toInt()

        resizeHandle.setOnTouchListener(object : View.OnTouchListener {
            private var initialWidth = 0
            private var initialHeight = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                if (isLocked) return false

                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialWidth = windowParams.width
                        initialHeight = windowParams.height
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        return true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - initialTouchX).toInt()
                        val dy = (event.rawY - initialTouchY).toInt()
                        windowParams.width = (initialWidth + dx).coerceIn(minWidth, screenWidth)
                        windowParams.height = (initialHeight + dy).coerceIn(minHeight, screenHeight)
                        lastWindowWidth = windowParams.width
                        lastWindowHeight = windowParams.height
                        safeUpdateLayout(windowView, windowParams)
                        return true
                    }
                }
                return false
            }
        })

        contentContainer.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                setFocusable(true)
            }
            false
        }

        windowView.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_OUTSIDE) {
                setFocusable(false)
            }
            false
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupBubbleControls() {
        val ivBubbleIcon = bubbleView.findViewById<ImageView>(R.id.ivBubbleIcon)
        ivBubbleIcon.setImageResource(bubbleIconRes)

        bubbleView.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f
            private var isDragging = false

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = bubbleParams.x
                        initialY = bubbleParams.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        isDragging = false
                        return true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - initialTouchX
                        val dy = event.rawY - initialTouchY
                        if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                            isDragging = true
                        }
                        if (isDragging) {
                            bubbleParams.x = (initialX + dx.toInt())
                                .coerceIn(0, screenWidth - bubbleParams.width)
                            bubbleParams.y = (initialY + dy.toInt())
                                .coerceIn(0, screenHeight - bubbleParams.height)
                            safeUpdateLayout(bubbleView, bubbleParams)
                        }
                        return true
                    }

                    MotionEvent.ACTION_UP -> {
                        if (!isDragging) {
                            restoreFromBubble()
                        } else {
                            snapBubbleToEdge()
                        }
                        return true
                    }
                }
                return false
            }
        })
    }

    private fun snapBubbleToEdge() {
        val currentX = bubbleParams.x
        val middle = (screenWidth - bubbleParams.width) / 2
        val targetX = if (currentX < middle) 0 else (screenWidth - bubbleParams.width)

        ValueAnimator.ofInt(currentX, targetX).apply {
            duration = 220L
            interpolator = DecelerateInterpolator()
            addUpdateListener { animator ->
                bubbleParams.x = animator.animatedValue as Int
                safeUpdateLayout(bubbleView, bubbleParams)
            }
            start()
        }
    }

    fun minimizeToBubble() {
        if (isMinimized) return
        setFocusable(false)
        lastWindowX = windowParams.x
        lastWindowY = windowParams.y
        lastWindowWidth = windowParams.width
        lastWindowHeight = windowParams.height

        bubbleParams.x = lastWindowX.coerceIn(0, screenWidth - bubbleParams.width)
        bubbleParams.y = lastWindowY.coerceIn(0, screenHeight - bubbleParams.height)

        safeRemoveView(windowView)
        if (!isGloballyHidden) {
            windowManager.addView(bubbleView, bubbleParams)
            snapBubbleToEdge()
        }
        isMinimized = true
    }

    fun restoreFromBubble() {
        if (!isMinimized) return
        safeRemoveView(bubbleView)
        windowParams.x = lastWindowX
        windowParams.y = lastWindowY
        windowParams.width = lastWindowWidth
        windowParams.height = lastWindowHeight
        if (!isGloballyHidden) {
            windowManager.addView(windowView, windowParams)
        }
        isMinimized = false
    }

    fun setGlobalVisibility(hidden: Boolean) {
        isGloballyHidden = hidden
        val targetView = if (isMinimized) bubbleView else windowView
        targetView.visibility = if (hidden) View.GONE else View.VISIBLE
    }

    protected fun setFocusable(focusable: Boolean) {
        val currentFlags = windowParams.flags
        val newFlags = if (focusable) {
            currentFlags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        } else {
            currentFlags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        if (currentFlags != newFlags) {
            windowParams.flags = newFlags
            safeUpdateLayout(windowView, windowParams)
        }
    }

    private fun safeUpdateLayout(view: View, params: WindowManager.LayoutParams) {
        if (view.isAttachedToWindow) {
            try {
                windowManager.updateViewLayout(view, params)
            } catch (_: Exception) {
            }
        }
    }

    private fun safeRemoveView(view: View) {
        if (view.isAttachedToWindow) {
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            }
        }
    }

    fun close() {
        onWindowDestroyed()
        safeRemoveView(windowView)
        safeRemoveView(bubbleView)
        onWindowClosed(windowId)
    }
}
