package com.cloudphonemanager

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class CloudPortalActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var toolbar: LinearLayout
    private lateinit var showButton: Button
    private lateinit var chromeClient: WebChromeClient
    private var customView: View? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val url = intent.getStringExtra("portal_url").orEmpty()
        if (!url.startsWith("https://")) {
            Toast.makeText(this, "Chỉ hỗ trợ website HTTPS", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        val frame = FrameLayout(this)
        web = WebView(this).apply {
            setBackgroundColor(Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.loadsImagesAutomatically = true
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.setSupportZoom(true)
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val next = request?.url ?: return true
                    return next.scheme != "https"
                }
            }
            chromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view == null) return
                    customView = view
                    frame.addView(view, FrameLayout.LayoutParams(-1, -1))
                    toolbar.visibility = View.GONE
                    showButton.visibility = View.GONE
                    hideSystemUi()
                }

                override fun onHideCustomView() {
                    customView?.let { frame.removeView(it) }
                    customView = null
                    toolbar.visibility = View.VISIBLE
                    showButton.visibility = View.VISIBLE
                }
            }
            webChromeClient = chromeClient
        }
        frame.addView(web, FrameLayout.LayoutParams(-1, -1))

        toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(0xDD101820.toInt())
            val close = Button(this@CloudPortalActivity).apply {
                text = "Đóng"
                setOnClickListener { finish() }
            }
            val title = TextView(this@CloudPortalActivity).apply {
                text = "Cloud phone • chạm để thao tác, pinch để zoom"
                setTextColor(Color.WHITE)
                textSize = 14f
                setPadding(16, 0, 16, 0)
            }
            val hide = Button(this@CloudPortalActivity).apply {
                text = "Ẩn thanh"
                setOnClickListener {
                    toolbar.visibility = View.GONE
                    showButton.visibility = View.VISIBLE
                }
            }
            addView(close)
            addView(title, LinearLayout.LayoutParams(0, -2, 1f))
            addView(hide)
        }
        frame.addView(toolbar, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))

        showButton = Button(this).apply {
            text = "Hiện thanh"
            visibility = View.GONE
            setOnClickListener {
                toolbar.visibility = View.VISIBLE
                visibility = View.GONE
            }
        }
        frame.addView(showButton, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END))
        setContentView(frame)
        hideSystemUi()
        web.loadUrl(url)
    }

    private fun hideSystemUi() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )
    }

    override fun onBackPressed() {
        if (customView != null) {
            chromeClient.onHideCustomView()
        } else if (web.canGoBack()) {
            web.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        if (::web.isInitialized) {
            web.stopLoading()
            web.destroy()
        }
        super.onDestroy()
    }
}
