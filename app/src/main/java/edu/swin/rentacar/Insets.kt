package edu.swin.rentacar

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/**
 * Pads this view by the system bars and display cutout, on top of its own XML padding.
 * Needed because the activities draw edge-to-edge (the default when targeting API 35+).
 */
fun View.applySystemBarPadding() {
    val start = paddingLeft
    val top = paddingTop
    val end = paddingRight
    val bottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        v.updatePadding(
            left = start + bars.left,
            top = top + bars.top,
            right = end + bars.right,            bottom = bottom + bars.bottom
        )
        insets
    }
}
