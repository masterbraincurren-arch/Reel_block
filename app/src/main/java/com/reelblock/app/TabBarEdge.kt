package com.reelblock.app

/**
 * Where Instagram's bottom bar starts, read from its tree whenever it is
 * walked. The block screen stops here so the tabs stay tappable.
 */
object TabBarEdge {
    @Volatile var top = 0
        private set
    @Volatile var bottom = 0
        private set

    fun note(top: Int, bottom: Int) {
        this.top = top
        this.bottom = bottom
    }

    /**
     * The block screen's height in pixels: the last bar edge that looks
     * right, else the saved one, else a guess (a 56 dp bar above the
     * system navigation bar).
     */
    fun coverHeight(screenHeight: Int, navBarHeight: Int, density: Float, saved: Int): Int {
        fun plausible(px: Int) = px > screenHeight * 0.5f && px < screenHeight
        val seenBar = bottom - top
        return when {
            plausible(top) && seenBar in (40 * density).toInt()..(160 * density).toInt() -> top
            plausible(saved) -> saved
            else -> screenHeight - navBarHeight - (56 * density).toInt()
        }
    }
}
