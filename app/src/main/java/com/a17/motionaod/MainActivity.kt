package com.a17.motionaod

import android.app.Activity
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AodActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var movableContent: LinearLayout
    private lateinit var clock: TextView
    private var shiftIndex = 0

    private val pixelShift = object : Runnable {
        override fun run() {
            clock.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            val (x, y) = SHIFTS[shiftIndex]
            // One translation on the shared container moves the image and all text together.
            movableContent.translationX = dp(x)
            movableContent.translationY = dp(y)
            shiftIndex = (shiftIndex + 1) % SHIFTS.size
            handler.postDelayed(this, 3_000L)
        }
    }

    private val gestures by lazy {
        GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                finish()
                return true
            }
            override fun onDown(e: MotionEvent): Boolean = true
        })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE

        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val textColor = prefs.getInt(KEY_TEXT_COLOR, Color.WHITE)
        val fontSize = prefs.getInt(KEY_FONT_SIZE, 30).coerceIn(18, 48)
        val timeout = prefs.getInt(KEY_TIMEOUT_SECONDS, 10).coerceIn(5, 30)
        val fontPath = prefs.getString(KEY_FONT_PATH, null)

        var customTypeface: Typeface? = null
        if (!fontPath.isNullOrBlank()) {
            try { customTypeface = Typeface.createFromFile(fontPath) } catch (_: RuntimeException) { }
        }

        movableContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        prefs.getString(KEY_IMAGE_PATH, null)?.let { path ->
            val bitmap = BitmapFactory.decodeFile(path)
            if (bitmap != null) {
                movableContent.addView(ImageView(this).apply {
                    setImageBitmap(bitmap)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    contentDescription = "Custom AOD image"
                }, LinearLayout.LayoutParams(dp(200), dp(200)))
            }
        }

        clock = TextView(this).apply {
            setTextColor(textColor)
            textSize = fontSize.toFloat()
            gravity = Gravity.CENTER
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            customTypeface?.let { typeface = it }
            contentDescription = "Clock. Double tap anywhere to dismiss."
        }
        movableContent.addView(clock, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val tagline = prefs.getString(KEY_TAGLINE, "").orEmpty()
        if (tagline.isNotBlank()) {
            movableContent.addView(TextView(this).apply {
                text = tagline
                setTextColor(textColor)
                textSize = 14f
                gravity = Gravity.CENTER
                customTypeface?.let { typeface = it }
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(movableContent, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
            setOnTouchListener { _, event -> gestures.onTouchEvent(event) }
        }
        setContentView(root)

        handler.post(pixelShift)
        handler.postDelayed({ if (!isFinishing) finish() }, timeout * 1_000L)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun dp(value: Int): Float = value * resources.displayMetrics.density

    companion object {
        const val PREFS_NAME = "motion_aod_preferences"
        const val KEY_IMAGE_PATH = "image_path"
        const val KEY_FONT_PATH = "font_path"
        const val KEY_TEXT_COLOR = "text_color"
        const val KEY_FONT_SIZE = "font_size"
        const val KEY_TAGLINE = "tagline"
        const val KEY_TIMEOUT_SECONDS = "timeout_seconds"

        private val SHIFTS = listOf(0 to 0, 2 to 1, 1 to 2, -1 to 1, -2 to 0, -1 to -1, 1 to -2, 2 to -1)
    }
}
