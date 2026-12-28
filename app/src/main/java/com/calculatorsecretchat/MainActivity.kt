package com.calculatorsecretchat

import android.Manifest
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.ValueCallback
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
    private lateinit var downloadManager: DownloadManager
    private val io = Executors.newFixedThreadPool(3)
    private var pendingPermission: PermissionRequest? = null
    private var pendingResources: Array<String> = emptyArray()
    private var pendingDownloadId = -1L
    private var pendingInstallUri: Uri? = null
    private var receiverRegistered = false
    private var pendingFileCallback: ValueCallback<Array<Uri>>? = null
    private var pendingBackupContent: String? = null

    private val filePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val callback = pendingFileCallback
        pendingFileCallback = null
        callback?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
    }

    private val backupCreateLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val content = pendingBackupContent
        pendingBackupContent = null
        if (uri == null || content == null) {
            updateStatus("Backup save cancel ho gaya.", true)
        } else {
            io.execute {
                try {
                    contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                        ?: throw IllegalStateException("File open nahi hui")
                    updateStatus("Backup file save ho gayi.", true)
                } catch (_: Exception) {
                    updateStatus("Backup save nahi hui. Storage location check karo.", true)
                }
            }
        }
    }

    private val downloadReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val id = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: -1L
            if (id != pendingDownloadId) return
            val uri = downloadManager.getUriForDownloadedFile(id)
            if (uri == null) {
                updateStatus("APK download fail hua. Internet aur storage check karo.", true)
                pendingDownloadId = -1L
                return
            }
            pendingInstallUri = uri
            updateStatus("Download poora. Android installer khol raha hai...", false)
            launchInstallerIfAllowed()
        }
    }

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
        downloadManager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        ContextCompat.registerReceiver(this, downloadReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiverRegistered = true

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
            addJavascriptInterface(AndroidDevice(), "AndroidDevice")
            addJavascriptInterface(AndroidUpdate(), "AndroidUpdate")
            addJavascriptInterface(AndroidFiles(), "AndroidFiles")
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) =
                    assetLoader.shouldInterceptRequest(request.url)
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    return request.url.host != "appassets.androidplatform.net"
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                    view: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    if (filePathCallback == null) return false
                    pendingFileCallback?.onReceiveValue(null)
                    pendingFileCallback = filePathCallback
                    val mime = fileChooserParams?.acceptTypes?.firstOrNull { it.isNotBlank() } ?: "*/*"
                    return try {
                        filePickerLauncher.launch(mime)
                        true
                    } catch (_: Exception) {
                        pendingFileCallback = null
                        false
                    }
                }

                override fun onPermissionRequest(request: PermissionRequest) {
                    runOnUiThread {
                        val wanted = request.resources.filter {
                            it == PermissionRequest.RESOURCE_AUDIO_CAPTURE || it == PermissionRequest.RESOURCE_VIDEO_CAPTURE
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

    @Suppress("DEPRECATION")
    private fun setSpeakerRoute(enabled: Boolean) {
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
        audio.isSpeakerphoneOn = enabled
    }

    inner class AndroidDevice {
        @JavascriptInterface fun setSpeaker(enabled: Boolean) {
            runOnUiThread {
                try { setSpeakerRoute(enabled) } catch (_: Exception) { }
            }
        }

        @JavascriptInterface fun setScreenshotBlocked(enabled: Boolean) {
            runOnUiThread {
                if (enabled) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    inner class AndroidFiles {
        @JavascriptInterface fun saveBackup(content: String) {
            if (content.length > 10 * 1024 * 1024) {
                updateStatus("Backup 10 MB se badi hai. Purani media/vault saaf karke try karo.", true)
                return
            }
            try {
                val data = JSONObject(content)
                if (data.optString("app") != "Calculator") {
                    updateStatus("Ye Calculator Chat backup file nahi hai.", true)
                    return
                }
            } catch (_: Exception) {
                updateStatus("Backup JSON format sahi nahi hai.", true)
                return
            }
            runOnUiThread {
                pendingBackupContent = content
                try {
                    backupCreateLauncher.launch("calculator-chat-backup.json")
                } catch (_: Exception) {
                    pendingBackupContent = null
                    updateStatus("Backup save dialog nahi khula.", true)
                }
            }
        }
    }

    inner class AndroidUpdate {
        @JavascriptInterface fun downloadAndInstall(url: String) {
            val uri = try { Uri.parse(url) } catch (_: Exception) { null }
            if (uri == null || uri.scheme != "https" ||
                uri.host != "github.com" ||
                !uri.path.orEmpty().startsWith("/addachai03-stack/calculator-secret-chat/releases/download/")) {
                updateStatus("Security ke liye sirf official app repository ka APK download hoga.", true)
                return
            }
            runOnUiThread {
                try {
                    val request = DownloadManager.Request(uri)
                        .setTitle("Calculator Chat update")
                        .setDescription("Naya APK download ho raha hai")
                        .setMimeType("application/vnd.android.package-archive")
                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        .setAllowedOverMetered(true)
                        .setAllowedOverRoaming(false)
                        .setDestinationInExternalFilesDir(this@MainActivity, Environment.DIRECTORY_DOWNLOADS, "Calculator-Chat-update.apk")
                    pendingDownloadId = downloadManager.enqueue(request)
                    updateStatus("APK download shuru ho gaya. Complete hone par installer khulega.", false)
                } catch (_: Exception) {
                    updateStatus("APK download shuru nahi hua. Dobara try karo.", true)
                }
            }
        }
    }

    private fun launchInstallerIfAllowed() {
        val uri = pendingInstallUri ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
            updateStatus("Ek baar is app ko APK install karne ki permission Allow karo.", false)
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))
            startActivity(intent)
            return
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
            pendingInstallUri = null
            pendingDownloadId = -1L
        } catch (_: Exception) {
            updateStatus("Installer nahi khula. Downloads folder se APK khol kar Install dabao.", true)
        }
    }

    private fun updateStatus(message: String, done: Boolean) {
        runOnUiThread {
            if (!::webView.isInitialized) return@runOnUiThread
            val script = "window.__updateStatus && window.__updateStatus(" +
                JSONObject.quote(message) + "," + done + ");"
            webView.evaluateJavascript(script, null)
        }
    }

    inner class AndroidNet {
        private val allowedGet = setOf(
            "https://raw.githubusercontent.com/addachai03-stack/calculator-secret-chat/main/config.json",
            "https://raw.githubusercontent.com/addachai03-stack/calculator-secret-chat/main/version.json",
            "https://calculator-secret-chat-admin.addachai03.workers.dev/api/public-config"
        )
        private val allowedPost = setOf(
            "https://muse.ai/s/calculator-admin-panel-xwxe6xpxgc1uxex0y/8j_-sySIny9v1sA4J6s4QHg0UmbGh0EC9JM3SR2Wmq8/actions",
            "https://calculator-secret-chat-ai.addachai03.workers.dev/api/chat"
        )

        @JavascriptInterface fun fetchText(url: String, id: String) {
            val normalized = try { Uri.parse(url).buildUpon().clearQuery().build().toString() } catch (_: Exception) { "" }
            if (normalized !in allowedGet) { callback(id, false, ""); return }
            io.execute { request(url, "GET", null, id) }
        }

        @JavascriptInterface fun postText(url: String, body: String, id: String) {
            val normalized = try { Uri.parse(url).buildUpon().clearQuery().build().toString() } catch (_: Exception) { "" }
            if (normalized !in allowedPost || body.length > 65536) { callback(id, false, ""); return }
            io.execute { request(url, "POST", body, id) }
        }

        private fun request(url: String, method: String, body: String?, id: String) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    connectTimeout = 10000
                    readTimeout = if (url.startsWith("https://calculator-secret-chat-ai.addachai03.workers.dev/")) 30000 else 10000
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
        if (::webView.isInitialized) {
            webView.evaluateJavascript("(function(){return !!(window.__calcBack && window.__calcBack());})()") { result ->
                if (result != "true") finish()
            }
        } else {
            super.onBackPressed()
        }
    }

    override fun onResume() {
        super.onResume()
        if (pendingInstallUri != null) launchInstallerIfAllowed()
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            try { unregisterReceiver(downloadReceiver) } catch (_: Exception) { }
            receiverRegistered = false
        }
        if (::webView.isInitialized) {
            webView.removeJavascriptInterface("AndroidNet")
            webView.removeJavascriptInterface("AndroidDevice")
            webView.removeJavascriptInterface("AndroidUpdate")
            webView.removeJavascriptInterface("AndroidFiles")
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            webView.destroy()
        }
        io.shutdownNow()
        super.onDestroy()
    }
}
