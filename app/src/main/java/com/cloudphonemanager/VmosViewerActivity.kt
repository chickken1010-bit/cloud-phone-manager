package com.cloudphonemanager

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.view.Gravity

class VmosViewerActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var status: TextView
    private lateinit var toolbar: LinearLayout
    private lateinit var showToolbar: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val providerLabel = intent.getStringExtra("provider_label") ?: "Cloud phone"
        val token = intent.getStringExtra("sdk_token").orEmpty()
        val padCode = intent.getStringExtra("pad_code").orEmpty()
        val padCodes = intent.getStringArrayListExtra("pad_codes") ?: arrayListOf(padCode)
        if (token.isBlank() || padCode.isBlank() || padCodes.isEmpty()) {
            Toast.makeText(this, "Thiếu SDK token hoặc padCode", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        val root = FrameLayout(this)
        web = WebView(this).apply {
            setBackgroundColor(Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.setSupportZoom(true)
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = WebViewClient()
            webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                    runOnUiThread { status.text = message.message().take(180) }
                    return true
                }
            }
        }
        root.addView(web, FrameLayout.LayoutParams(-1, -1))
        toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(0xCC101820.toInt())
            val close = Button(this@VmosViewerActivity).apply {
                text = "Đóng"
                setOnClickListener { finish() }
            }
            status = TextView(this@VmosViewerActivity).apply {
                text = "Đang khởi tạo $providerLabel H5 SDK…"
                setTextColor(Color.WHITE)
                setPadding(12, 0, 12, 0)
            }
            addView(close)
            addView(status, LinearLayout.LayoutParams(0, -2, 1f))
            addView(Button(this@VmosViewerActivity).apply {
                text = "Ẩn"
                setOnClickListener { toolbar.visibility = View.GONE; showToolbar.visibility = View.VISIBLE }
            })
        }
        root.addView(toolbar, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))
        showToolbar = Button(this).apply {
            text = "Hiện thanh"
            visibility = View.GONE
            setOnClickListener { toolbar.visibility = View.VISIBLE; visibility = View.GONE }
        }
        root.addView(showToolbar, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END))
        setContentView(root)
        val safeToken = JSONObjectQuote.quote(token)
        val safePad = JSONObjectQuote.quote(padCode)
        val safePads = org.json.JSONArray(padCodes).toString()
        val html = """
            <!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
            <style>html,body,#phoneBox{margin:0;width:100%;height:100%;overflow:hidden;background:#080b10}#phoneBox{position:absolute;inset:0}#state{position:absolute;bottom:12px;left:12px;color:white;background:#99202020;padding:8px;border-radius:8px;font:14px sans-serif;z-index:5}</style>
            </head><body><div id="phoneBox"></div><div id="state">Đang tải SDK…</div>
            <script type="module">
            const state=document.getElementById('state');
            try {
              const mod=await import('https://esm.sh/armcloud-rtc@1.7.3');
              const ArmcloudEngine=mod.ArmcloudEngine;
              const pads=$safePads;
              const groupControl=pads.length>1;
              const engine=new ArmcloudEngine({
                baseUrl:'https://openapi-hk.armcloud.net',
                token:$safeToken,
                deviceInfo:{padCode:$safePad,userId:'cloud-phone-manager-android',mediaType:2,rotateType:1,keyboard:'pad',videoStream:{resolution:12,frameRate:2,bitrate:3}},
                viewId:'phoneBox',
                callbacks:{
                  onInit:async ({code,msg})=>{state.textContent='SDK: '+code+' '+(msg||'');if(code===0){const ok=await ArmcloudEngine.isSupported();if(ok){state.textContent='Đang mở luồng hình ảnh…';await engine.start(groupControl,pads)}else{state.textContent='WebView này không hỗ trợ WebRTC'}}},
                  onConnectSuccess:()=>{state.textContent='Đã kết nối • chạm để điều khiển'},
                  onConnectFail:({code,msg})=>{state.textContent='Lỗi kết nối '+code+': '+msg},
                  onErrorMessage:e=>{state.textContent='Lỗi: '+JSON.stringify(e).slice(0,160)}
                }
              });
              window.addEventListener('pagehide',()=>{try{engine.stop()}catch(e){}});
            } catch(e) { state.textContent='Không tải được $providerLabel SDK: '+e.message; }
            </script></body></html>
        """.trimIndent()
        web.loadDataWithBaseURL("https://cloud.vmoscloud.com/", html, "text/html", "UTF-8", null)
        hideUi()
    }

    private fun hideUi() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
    }

    override fun onDestroy() {
        if (::web.isInitialized) {
            web.stopLoading()
            web.destroy()
        }
        super.onDestroy()
    }
}

private object JSONObjectQuote {
    fun quote(value: String): String = org.json.JSONObject.quote(value)
}
