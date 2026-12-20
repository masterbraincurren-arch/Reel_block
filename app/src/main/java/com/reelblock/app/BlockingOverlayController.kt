package com.reelblock.app

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.TextView

/**
 * The block screen: one emoji and sentence on the saved look, drawn
 * above Instagram as a TYPE_ACCESSIBILITY_OVERLAY window (no "Display
 * over other apps" permission). It is as tall as the space above
 * Instagram's bottom bar, so the tabs stay tappable. It never takes
 * focus, a tap on it dismisses it, and it goes away on its own after
 * [TIMEOUT_MS]. The service also takes it down on a tab tap or when
 * Instagram leaves the front.
 *
 * All window work runs on [OverlayThread], so the screen draws within a
 * frame even while the main thread is reading Instagram's tree.
 */
class BlockingOverlayController(private val service: AccessibilityService) {

    private val handler = OverlayThread.handler

    // Overlay thread only.
    private var view: View? = null
    private var inflated: View? = null

    /** True while the screen is on display. Written on the overlay thread. */
    @Volatile
    var isShowing = false
        private set

    /** Inflate ahead of time so the first block draws at once. */
    fun warmUp() {
        handler.post { coverView() }
    }

    /** The look changed in settings; restyle now, off the main thread. */
    fun reloadStyle() {
        handler.post { inflated?.let { applyStyle(it) } }
    }

    private fun applyStyle(v: View) {
        val settings = SettingsStore(service)
        val style = settings.coverStyle
        val photo = if (style == CoverStyle.PHOTO) CoverLook.loadPhoto(service) else null
        CoverLook.apply(
            service, v,
            v.findViewById(R.id.blocking_photo),
            v.findViewById(R.id.blocking_main),
            style, settings.coverColor, photo,
        )
    }

    /** Show [message] from [topPx] down, [heightPx] tall (below the status
     *  bar, above Instagram's tabs). A screen already up just takes the
     *  new message and a fresh timer. */
    fun showBlocked(message: BlockMessage, topPx: Int, heightPx: Int) {
        handler.post { showNow(message, topPx, heightPx) }
    }

    /** Kept for callers: the screen now ends on a tap, tab tap, timeout or leaving Instagram. */
    fun hideSoon() = Unit

    fun hide() {
        handler.post { hideNow() }
    }

    private fun showNow(message: BlockMessage, topPx: Int, heightPx: Int) {
        val v = coverView()
        v.findViewById<TextView>(R.id.blocking_emoji).text = message.emoji
        v.findViewById<TextView>(R.id.blocking_main).text = message.text
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, TIMEOUT_MS)
        val wm = service.getSystemService(WindowManager::class.java) ?: return
        view?.let {
            try {
                val lp = it.layoutParams as WindowManager.LayoutParams
                if (lp.height != heightPx || lp.y != topPx) {
                    lp.height = heightPx
                    lp.y = topPx
                    wm.updateViewLayout(it, lp)
                }
            } catch (t: Throwable) {
                Log.w(TAG, "block screen resize failed", t)
            }
            return
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            heightPx,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            FLAGS,
            PixelFormat.OPAQUE,
        ).apply {
            gravity = Gravity.TOP
            y = topPx
            title = "BetterFeedBlock"
        }
        try {
            wm.addView(v, params)
            view = v
            isShowing = true
        } catch (t: Throwable) {
            Log.w(TAG, "block screen addView failed", t)
        }
    }

    private val timeout = Runnable { hideNow() }

    /** One view, re-added on each block (removed views can be re-added). */
    private fun coverView(): View =
        inflated ?: LayoutInflater.from(service).inflate(R.layout.blocking_overlay, null).also {
            // The text group is never wider than 80% of the screen.
            it.findViewById<TextView>(R.id.blocking_main).maxWidth =
                (service.resources.displayMetrics.widthPixels * 0.8f).toInt()
            it.isClickable = true
            it.setOnClickListener { hideNow() }
            applyStyle(it)
            inflated = it
        }

    private fun hideNow() {
        val v = view ?: return
        handler.removeCallbacks(timeout)
        view = null
        isShowing = false
        try {
            service.getSystemService(WindowManager::class.java)?.removeViewImmediate(v)
        } catch (t: Throwable) {
            Log.w(TAG, "block screen removeView failed", t)
        }
    }

    private companion object {
        const val TAG = "BetterFeed/Cover"
        const val TIMEOUT_MS = 10_000L
        const val FLAGS = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
    }
}
