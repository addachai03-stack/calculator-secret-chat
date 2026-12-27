package com.calculatorsecretchat

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private lateinit var webView: WebView
    private lateinit var assetLoader: WebViewAssetLoader
    private val io = Executors.newFixedThreadPool(3)
    private var pendingPermission: PermissionRequest? = null
    private var pendingResources: Array<String> = emptyArray()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val request = pendingPermission
        val granted = pendingResources.filter { resource ->
            when (resource) {
                PermissionRequest.RESOURCE_AUDIO_CAPTURE ->
                    result[Manifest.permission.RECORD_AUDIO] == true ||
                        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                PermissionRequest.RESOURCE_VIDEO_CAPTURE ->
                    result[Manifest.permission.CAMERA] == true ||
                        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                else -> false
            }
        }.toTypedArray()
        if (request != null && granted.isNotEmpty()) request.grant(granted) else request?.deny()
        pendingPermission = null
        pendingResources = emptyArray()
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        window.decorView.systemUiVisibility = 0
        assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            addJavascriptInterface(AndroidNet(), "AndroidNet")
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) =
                    assetLoader.shouldInterceptRequest(request.url)
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    return request.url.host != "appassets.androidplatform.net"
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onPermissionRequest(request: PermissionRequest) {
                    runOnUiThread {
                        val wanted = request.resources.filter {
                            it == PermissionRequest.RESOURCE_AUDIO_CAPTURE ||
                                it == PermissionRequest.RESOURCE_VIDEO_CAPTURE
                        }
                        if (wanted.isEmpty()) { request.deny(); return@runOnUiThread }
                        val missing = mutableListOf<String>()
                        if (PermissionRequest.RESOURCE_AUDIO_CAPTURE in wanted &&
                            ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
                        ) missing += Manifest.permission.RECORD_AUDIO
                        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE in wanted &&
                            ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
                        ) missing += Manifest.permission.CAMERA
                        if (missing.isEmpty()) request.grant(wanted.toTypedArray())
                        else {
                            pendingPermission?.deny()
                            pendingPermission = request
                            pendingResources = wanted.toTypedArray()
                            permissionLauncher.launch(missing.toTypedArray())
                        }
                    }
                }
                override fun onPermissionRequestCanceled(request: PermissionRequest) {
                    if (pendingPermission == request) {
                        pendingPermission = null
                        pendingResources = emptyArray()
                    }
                }
            }
        }
        setContentView(webView)
        webView.loadUrl("https://appassets.androidplatform.net/assets/index.html")
    }

    inner class AndroidNet {
        private val allowedGet = setOf(
            "https://raw.githubusercontent.com/addachai03-stack/calculator-secret-chat/main/config.json",
            "https://raw.githubusercontent.com/addachai03-stack/calculator-secret-chat/main/version.json"
        )
        private val allowedPost = setOf(
            "https://muse.ai/s/calculator-admin-panel-xwxe6xpxgc1uxex0y/8j_-sySIny9v1sA4J6s4QHg0UmbGh0EC9JM3SR2Wmq8/actions"
        )

        @JavascriptInterface fun fetchText(url: String, id: String) {
            if (url !in allowedGet) { callback(id, false, ""); return }
            io.execute { request(url, "GET", null, id) }
        }

        @JavascriptInterface fun postText(url: String, body: String, id: String) {
            if (url !in allowedPost || body.length > 65536) { callback(id, false, ""); return }
            io.execute { request(url, "POST", body, id) }
        }

        private fun request(url: String, method: String, body: String?, id: String) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    connectTimeout = 7000
                    readTimeout = 7000
                    instanceFollowRedirects = false
                    setRequestProperty("Accept", "application/json")
                    if (method == "POST") {
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=utf-8")
                        outputStream.use { it.write((body ?: "").toByteArray(Charsets.UTF_8)) }
                    }
                }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader()?.use { it.readText().take(262144) } ?: ""
                callback(id, status in 200..299, text)
            } catch (_: Exception) {
                callback(id, false, "")
            } finally {
                connection?.disconnect()
            }
        }

        private fun callback(id: String, ok: Boolean, text: String) {
            runOnUiThread {
                val script = "window.__calcNet && window.__calcNet(" +
                    JSONObject.quote(id) + "," + ok + "," + JSONObject.quote(text) + ");"
                webView.evaluateJavascript(script, null)
            }
        }
    }

    @Deprecated("Deprecated in Android API")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack()
        else super.onBackPressed()
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.removeJavascriptInterface("AndroidNet")
            webView.destroy()
        }
        io.shutdownNow()
        super.onDestroy()
    }
}
