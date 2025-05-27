package com.aipitstop.aipitstop

import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.TextView
const val LOAD = "LOAD"
object LoadingIndicator {
    private var handler: Handler? = Handler(Looper.getMainLooper())
    private var loadingIndicator: Runnable? = null

    fun showLoadingIndicator(textView: TextView) {
        val frames = listOf("|/-\\", "/|-\\", "-/|\\", "\\-/|")
        var currentFrame = 0

        loadingIndicator = object : Runnable {
            override fun run() {
                textView.visibility = View.VISIBLE
                textView.text = frames[currentFrame]
                currentFrame = (currentFrame + 1) % frames.size
                handler?.postDelayed(this, 100)
            }
        }
        loadingIndicator?.let {
            handler?.post(it)
        }
    }

    fun hideLoadingIndicator(textView: TextView) {
        Log.d(LOAD, "Attempting to hide the discoverLoadingIndicator")
        loadingIndicator?.let {
            Log.d(LOAD, "loadingIndicator is not null.")
            handler?.removeCallbacks(it)
            Log.d(LOAD, "Trying to hide the text and set visibility to gone.")
            textView.text = ""
            textView.visibility = View.GONE
        }
    }
}