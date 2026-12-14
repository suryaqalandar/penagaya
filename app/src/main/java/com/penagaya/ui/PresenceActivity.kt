package com.penagaya.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.webkit.*
import android.widget.*
import com.penagaya.MainActivity
import com.penagaya.util.ShortcutHelper
import org.json.JSONObject

/** Titik masuk khusus dari notifikasi. Portal sendiri menangani pengiriman dan hasil presensi. */
class PresenceActivity : Activity() {
    private lateinit var page: WebView
    private var sawLogin = false
    private var continued = false
    private var geo: Pair<String, GeolocationPermissions.Callback>? = null
    private var camera: PermissionRequest? = null
    private val account by lazy { getSharedPreferences("pusaka_credentials", MODE_PRIVATE) }

    private fun trusted(uri: Uri) = uri.scheme == "https" && uri.host == HOST && uri.port in listOf(-1, 443)

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (account.getString("saved_username", "").isNullOrBlank() || account.getString("saved_password", "").isNullOrEmpty()) {
            Toast.makeText(this, "Simpan akun melalui ikon kunci di Pusaka terlebih dahulu.", Toast.LENGTH_LONG).show()
            startActivity(Intent(this, MainActivity::class.java).setAction(ShortcutHelper.ACTION_OPEN_PUSAKA)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            finish()
            return
        }
        sawLogin = state?.getBoolean("login") ?: false
        continued = state?.getBoolean("continued") ?: false
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        layout.addView(Button(this).apply { text = "‹   Presensi Pusaka"; setOnClickListener { finish() } })
        page = WebView(this)
        layout.addView(page, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(layout)
        page.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            setGeolocationEnabled(true)
        }
        page.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                return request.isForMainFrame && !trusted(request.url)
            }
            override fun onPageFinished(view: WebView, url: String) = route(url, true)
            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) = route(url, false)
        }
        page.webChromeClient = object : WebChromeClient() {
            override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
                if (!trusted(Uri.parse(origin))) { callback.invoke(origin, false, false); return }
                if (locationAllowed()) callback.invoke(origin, true, false)
                else {
                    geo = origin to callback
                    requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION), 1)
                }
            }
            override fun onPermissionRequest(request: PermissionRequest) {
                if (!trusted(request.origin) || PermissionRequest.RESOURCE_VIDEO_CAPTURE !in request.resources) { request.deny(); return }
                if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
                    request.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE))
                else {
                    camera = request
                    requestPermissions(arrayOf(Manifest.permission.CAMERA), 2)
                }
            }
            override fun onPermissionRequestCanceled(request: PermissionRequest) { if (camera === request) camera = null }
        }
        if (state == null || page.restoreState(state) == null) page.loadUrl(URL)
    }

    private fun locationAllowed() = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    override fun onRequestPermissionsResult(code: Int, names: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, names, results)
        if (code == 1) { geo?.let { (origin, callback) -> callback.invoke(origin, locationAllowed(), false) }; geo = null }
        if (code == 2) {
            camera?.let { if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
                it.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE)) else it.deny() }
            camera = null
        }
    }

    private fun route(url: String, finished: Boolean) {
        val uri = Uri.parse(url)
        if (!trusted(uri)) return
        val path = uri.path.orEmpty().trimEnd('/')
        if (path == "/login") {
            sawLogin = true
            if (!finished) return
            val username = JSONObject.quote(account.getString("saved_username", "").orEmpty())
            val password = JSONObject.quote(account.getString("saved_password", "").orEmpty())
            page.evaluateJavascript("""
                (() => {
                  if (location.origin !== 'https://$HOST' || !/^\/login\/?$/.test(location.pathname)) return;
                  function fill() {
                    const pass = document.querySelector('input[type=password]');
                    const form = pass && (pass.closest('form') || document);
                    const user = form && form.querySelector('input[type=text],input[type=email],input[type=tel],input:not([type])');
                    if (!user || !pass) return false;
                    const set = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set;
                    for (const [field,value] of [[user,$username],[pass,$password]]) {
                      if (!field.value) { set.call(field,value); field.dispatchEvent(new Event('input',{bubbles:true})); }
                    }
                    return true;
                  }
                  if (!fill()) {
                    const observer = new MutationObserver(() => {
                      if (location.pathname !== '/login' || fill()) observer.disconnect();
                    });
                    observer.observe(document.body,{childList:true,subtree:true});
                    setTimeout(()=>observer.disconnect(),8000);
                  }
                })()
            """.trimIndent(), null)
        } else if (path == "/profile/presence" && sawLogin) continued = true
        else if (path.isEmpty() && sawLogin && !continued) {
            continued = true
            page.post { if (!isFinishing && !isDestroyed) page.loadUrl(URL) }
        }
    }

    override fun onSaveInstanceState(state: Bundle) {
        super.onSaveInstanceState(state)
        state.putBoolean("login", sawLogin)
        state.putBoolean("continued", continued)
        if (::page.isInitialized) page.saveState(state)
    }

    override fun onDestroy() {
        if (::page.isInitialized) { (page.parent as? LinearLayout)?.removeView(page); page.destroy() }
        super.onDestroy()
    }

    companion object {
        private const val HOST = "pusaka-v3.kemenag.go.id"
        private const val URL = "https://$HOST/profile/presence"
    }
}
