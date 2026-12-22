package com.ishaan.clipq.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.content.ContextCompat
import com.ishaan.clipq.R
import com.ishaan.clipq.data.models.QueueStatus
import kotlin.math.hypot

/**
 * Optional minimal circular floating play/pause overlay rendered over other apps via WindowManager.
 *
 * - Opt-in only (requires Settings.canDrawOverlays permission).
 * - Never steals keyboard focus (FLAG_NOT_FOCUSABLE).
 * - Draggable across the screen; tapping toggles play/pause; tapping the mini close handle hides it.
 * - Does not use AccessibilityService or simulate input on other apps.
 */
class OverlayController(
    private val context: Context,
    private val onTogglePlayPause: () -> Unit,
    private val onHiddenByUser: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var rootContainer: FrameLayout? = null
    private var mainButtonView: FrameLayout? = null
    private var closeBadgeView: ImageView? = null
    private var playPauseIcon: ImageView? = null
    private var circleBackground: GradientDrawable? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var savedX: Int = dpToPx(16)
    private var savedY: Int = dpToPx(180)
    private var currentStatus: QueueStatus = QueueStatus.IDLE

    val isShowing: Boolean
        get() = rootContainer != null

    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(context)

    @SuppressLint("ClickableViewAccessibility")
    fun show(status: QueueStatus) {
        currentStatus = status
        if (!canDrawOverlays()) return
        if (rootContainer != null) {
            updateStatus(status)
            return
        }

        val buttonSizePx = dpToPx(52)
        val closeSizePx = dpToPx(20)
        val wrapperSizePx = dpToPx(60)
        val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

        val container = FrameLayout(context).apply {
            clipChildren = false
            clipToPadding = false
        }

        val bgDrawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(ACTIVE_ACCENT_COLOR)
            setStroke(dpToPx(1), STROKE_COLOR)
        }
        circleBackground = bgDrawable

        val mainButton = FrameLayout(context).apply {
            background = bgDrawable
            elevation = dpToPx(4).toFloat()
            contentDescription = context.getString(R.string.cd_overlay_toggle)
        }

        val iconView = ImageView(context).apply {
            setImageResource(iconForStatus(status))
            setColorFilter(ON_ACCENT_COLOR)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            val pad = dpToPx(13)
            setPadding(pad, pad, pad, pad)
        }
        playPauseIcon = iconView

        mainButton.addView(
            iconView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val mainParams = FrameLayout.LayoutParams(buttonSizePx, buttonSizePx).apply {
            gravity = Gravity.BOTTOM or Gravity.START
        }
        container.addView(mainButton, mainParams)

        // Subtle dismiss badge to hide the overlay cleanly
        val closeDrawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(DISMISS_BG_COLOR)
            setStroke(dpToPx(1), STROKE_COLOR)
        }
        val closeBadge = ImageView(context).apply {
            background = closeDrawable
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setColorFilter(ON_ACCENT_COLOR)
            val pad = dpToPx(3)
            setPadding(pad, pad, pad, pad)
            contentDescription = context.getString(R.string.cd_overlay_hide)
            setOnClickListener {
                hide()
                onHiddenByUser()
            }
        }
        val closeParams = FrameLayout.LayoutParams(closeSizePx, closeSizePx).apply {
            gravity = Gravity.TOP or Gravity.END
        }
        container.addView(closeBadge, closeParams)

        val params = WindowManager.LayoutParams(
            wrapperSizePx,
            wrapperSizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = savedX
            y = savedY
        }

        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var isDragging = false

        mainButton.setOnTouchListener { _: View, event: MotionEvent ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!isDragging && hypot(dx.toDouble(), dy.toDouble()) > touchSlop) {
                        isDragging = true
                    }
                    if (isDragging) {
                        params.x = (startX + dx.toInt()).coerceAtLeast(0)
                        params.y = (startY + dy.toInt()).coerceAtLeast(0)
                        savedX = params.x
                        savedY = params.y
                        runCatching { windowManager.updateViewLayout(container, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDragging) {
                        onTogglePlayPause()
                    }
                    true
                }
                else -> false
            }
        }

        val added = runCatching {
            windowManager.addView(container, params)
            true
        }.getOrDefault(false)

        if (added) {
            rootContainer = container
            mainButtonView = mainButton
            closeBadgeView = closeBadge
            layoutParams = params
            updateStatus(status)
        } else {
            mainButton.setOnTouchListener(null)
            closeBadge.setOnClickListener(null)
            playPauseIcon = null
            circleBackground = null
        }
    }

    fun updateStatus(status: QueueStatus) {
        currentStatus = status
        playPauseIcon?.setImageResource(iconForStatus(status))
        circleBackground?.setColor(
            when (status) {
                QueueStatus.RUNNING -> ACTIVE_ACCENT_COLOR
                QueueStatus.PAUSED -> PAUSED_SURFACE_COLOR
                else -> PAUSED_SURFACE_COLOR
            }
        )
    }

    fun hide() {
        val view = rootContainer ?: return
        mainButtonView?.setOnTouchListener(null)
        closeBadgeView?.setOnClickListener(null)
        runCatching { windowManager.removeView(view) }
        rootContainer = null
        mainButtonView = null
        closeBadgeView = null
        playPauseIcon = null
        circleBackground = null
        layoutParams = null
    }

    private fun iconForStatus(status: QueueStatus): Int {
        return if (status == QueueStatus.RUNNING) {
            R.drawable.ic_notif_pause
        } else {
            R.drawable.ic_notif_play
        }
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            context.resources.displayMetrics
        ).toInt()
    }

    companion object {
        private val ACTIVE_ACCENT_COLOR = Color.parseColor("#2F5D46")
        private val PAUSED_SURFACE_COLOR = Color.parseColor("#47544C")
        private val DISMISS_BG_COLOR = Color.parseColor("#2A2F2C")
        private val ON_ACCENT_COLOR = Color.parseColor("#F6F5F0")
        private val STROKE_COLOR = Color.parseColor("#40FFFFFF")
    }
}
