package com.penagaya.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.util.Log
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.net.http.SslError
import android.os.Build
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.net.Uri
import android.webkit.ValueCallback
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.ServiceWorkerController
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.TextStyle
import androidx.activity.compose.BackHandler
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import com.penagaya.util.SimpenaisDownloader
import com.penagaya.util.WebDownloadHelper
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.TouchApp
import com.penagaya.data.database.PenagayaDatabase
import com.penagaya.data.database.entity.UserProfile
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray
import java.io.ByteArrayInputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.DeleteOutline

// URL SIMPENAIS
private const val SIMPENAIS_URL = "https://simpenais.kemenag.go.id/epa/e4cb5a44-979a-11f0-a84c-b6898e2b2d62?hasSearched=true"

// User-Agent versi Mobile
private const val VIA_BROWSER_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 10; K) " +
    "AppleWebKit/537.36 (KHTML, like Gecko) " +
    "Chrome/120.0.0.0 Mobile Safari/537.36"

// User-Agent versi Desktop
private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
    "AppleWebKit/537.36 (KHTML, like Gecko) " +
    "Chrome/120.0.0.0 Safari/537.36"

/**
 * Halaman masuk e-PA mengunci kartunya setinggi 90% layar dan memotong sisanya, sehingga di layar pendek (HP diputar,
 * layar terbagi) formulirnya terpotong dan tidak bisa digulir. Di layar pendek kartunya dibuat mengikuti isi.
 */
internal const val EPA_LAYAR_PENDEK_SCRIPT = """
(function(){
  var css = '@media (max-height: 760px) {' +
    'body.min-h-screen.items-center.justify-center{min-height:100vh!important;min-height:100dvh!important;height:auto!important;box-sizing:border-box;' +
    'padding:12px max(12px, env(safe-area-inset-right)) 12px max(12px, env(safe-area-inset-left))!important}' +
    '[class~="h-[90vh]"].overflow-hidden{height:auto!important;min-height:calc(100vh - 24px);min-height:calc(100dvh - 24px)}' +
    '}';
  function pasang(){
    if (!document.documentElement || document.getElementById('penagaya-epa-tinggi')) return;
    var s = document.createElement('style'); s.id = 'penagaya-epa-tinggi'; s.textContent = css;
    (document.head || document.documentElement).appendChild(s);
  }
  pasang(); document.addEventListener('DOMContentLoaded', pasang);
})();
"""

// Script JS murni untuk memaksa tema TERANG secara permanen, tangguh, dan terus-menerus di web e-PA
private const val FORCE_LIGHT_THEME_SCRIPT =
    "(function() {" +
    "  function enforceLight() {" +
    "    try {" +
    "      var html = document.documentElement;" +
    "      if (html) {" +
    "        if (html.classList.contains('dark')) { html.classList.remove('dark'); }" +
    "        if (!html.classList.contains('light')) { html.classList.add('light'); }" +
    "        html.style.colorScheme = 'light';" +
    "      }" +
    "      var body = document.body;" +
    "      if (body) {" +
    "        if (body.classList.contains('dark')) { body.classList.remove('dark'); }" +
    "        if (!body.classList.contains('light')) { body.classList.add('light'); }" +
    "        body.style.colorScheme = 'light';" +
    "      }" +
    "      if (window.localStorage) {" +
    "        try { window.localStorage.setItem('flux.appearance', 'light'); } catch(e) {}" +
    "      }" +
    "    } catch(e) {}" +
    "  }" +
    "  enforceLight();" +
    "  try {" +
    "    if (!window.__epaThemeOverridden) {" +
    "      window.__epaThemeOverridden = true;" +
    "      var origMatchMedia = window.matchMedia;" +
    "      if (origMatchMedia) {" +
    "        window.matchMedia = function(query) {" +
    "          var mql = origMatchMedia.call(window, query);" +
    "          if (query && (query.indexOf('prefers-color-scheme') !== -1 || query.indexOf('color-scheme') !== -1)) {" +
    "            var isDark = query.indexOf('dark') !== -1;" +
    "            return {" +
    "              matches: !isDark," +
    "              media: query," +
    "              onchange: null," +
    "              addListener: function() {}," +
    "              removeListener: function() {}," +
    "              addEventListener: function() {}," +
    "              removeEventListener: function() {}," +
    "              dispatchEvent: function() { return false; }" +
    "            };" +
    "          }" +
    "          return mql;" +
    "        };" +
    "      }" +
    "      var patchFlux = function(obj) {" +
    "        if (!obj) return obj;" +
    "        obj.applyAppearance = function() { enforceLight(); };" +
    "        return obj;" +
    "      };" +
    "      if (window.Flux) { patchFlux(window.Flux); }" +
    "      var _curFlux = window.Flux;" +
    "      try {" +
    "        Object.defineProperty(window, 'Flux', {" +
    "          configurable: true," +
    "          enumerable: true," +
    "          get: function() { return _curFlux; }," +
    "          set: function(val) { _curFlux = patchFlux(val); }" +
    "        });" +
    "      } catch(e) {}" +
    "      var styleId = 'epa-force-light-style';" +
    "      if (!document.getElementById(styleId)) {" +
    "        var style = document.createElement('style');" +
    "        style.id = styleId;" +
    "        style.textContent = ':root, html, body { color-scheme: light !important; } html.dark, body.dark { color-scheme: light !important; background-color: #f9fafb !important; color: #111827 !important; }';" +
    "        (document.head || document.documentElement).appendChild(style);" +
    "      }" +
    "      var obs = new MutationObserver(function() {" +
    "        var html = document.documentElement;" +
    "        if (html && html.classList.contains('dark')) {" +
    "          html.classList.remove('dark');" +
    "          if (!html.classList.contains('light')) html.classList.add('light');" +
    "          html.style.colorScheme = 'light';" +
    "        }" +
    "        var body = document.body;" +
    "        if (body && body.classList.contains('dark')) {" +
    "          body.classList.remove('dark');" +
    "          if (!body.classList.contains('light')) body.classList.add('light');" +
    "          body.style.colorScheme = 'light';" +
    "        }" +
    "      });" +
    "      if (document.documentElement) {" +
    "        obs.observe(document.documentElement, { attributes: true, attributeFilter: ['class', 'style'] });" +
    "      }" +
    "      document.addEventListener('DOMContentLoaded', function() {" +
    "        enforceLight();" +
    "        if (document.documentElement) {" +
    "          obs.observe(document.documentElement, { attributes: true, attributeFilter: ['class', 'style'] });" +
    "        }" +
    "      });" +
    "    }" +
    "  } catch(e) {}" +
    "})();"

// Script JS murni untuk memastikan klik tombol "Aksi" -> "Detail" selalu langsung muncul & berhasil di Livewire / Flux UI
private const val ACTION_DETAIL_FIX_SCRIPT =
    "(function() {" +
    "  try {" +
    "    if (!window.__epaActionDetailFixed) {" +
    "      window.__epaActionDetailFixed = true;" +
    "      function normalizeLinks() {" +
    "        try {" +
    "          var blanks = document.querySelectorAll('a[target=\"_blank\"]');" +
    "          for (var i = 0; i < blanks.length; i++) {" +
    "            blanks[i].setAttribute('target', '_self');" +
    "          }" +
    "        } catch(e) {}" +
    "      }" +
    "      normalizeLinks();" +
    "      function handleLoginTransition() {" +
    "        try {" +
    "          var isLoginPage = window.location.pathname.indexOf('login') !== -1 ||" +
    "                            document.querySelector('form[wire\\\\:submit*=\"login\"]') !== null;" +
    "          if (isLoginPage && window.Livewire) {" +
    "            window.Livewire.navigate = function(url) {" +
    "              if (url) window.location.replace(url);" +
    "            };" +
    "          }" +
    "        } catch(e) {}" +
    "      }" +
    "      handleLoginTransition();" +
    "      document.addEventListener('submit', function(e) {" +
    "        var form = e.target;" +
    "        if (form && (form.getAttribute('wire:submit') || form.querySelector('input[type=\"password\"]'))) {" +
    "          try { sessionStorage.setItem('epa_just_logged_in', '1'); } catch(e) {}" +
    "          try {" +
    "            var passInput = form.querySelector('input[type=\"password\"]');" +
    "            var userInput = form.querySelector('input[name=\"username\"], input[name=\"email\"], input[name*=\"user\"], input[name*=\"nip\"], input[id*=\"user\"], input[id*=\"nip\"], input[type=\"text\"]');" +
    "            if (passInput && userInput && passInput.value && userInput.value && window.SimpenaisNativeDownloader && window.SimpenaisNativeDownloader.saveCredentials) {" +
    "              window.SimpenaisNativeDownloader.saveCredentials(userInput.value, passInput.value);" +
    "            }" +
    "          } catch(e) {}" +
    "        }" +
    "      }, true);" +
    "      try {" +
    "        if (sessionStorage.getItem('epa_just_logged_in') === '1') {" +
    "          var stillOnLogin = window.location.pathname.indexOf('login') !== -1 ||" +
    "                             document.querySelector('form[wire\\\\:submit*=\"login\"]') !== null ||" +
    "                             document.querySelector('input[type=\"password\"]') !== null;" +
    "          if (!stillOnLogin) {" +
    "            sessionStorage.removeItem('epa_just_logged_in');" +
    "            window.location.reload();" +
    "          }" +
    "        }" +
    "      } catch(e) {}" +
    "      document.addEventListener('pointerdown', function(e) {" +
    "        var target = e.target;" +
    "        if (target && target.closest('[data-flux-menu-item], ui-menu-item, [role=\"menuitem\"], .dropdown-item, a, button')) {" +
    "          e.stopPropagation();" +
    "        }" +
    "      }, true);" +
    "      document.addEventListener('click', function(e) {" +
    "        var target = e.target;" +
    "        if (!target) return;" +
    "        var item = target.closest('a, button, [role=\"menuitem\"], [data-flux-menu-item], ui-menu-item');" +
    "        if (!item) return;" +
    "        var text = (item.innerText || item.textContent || '').trim().toLowerCase();" +
    "        if (text === 'detail' || text.indexOf('detail') !== -1) {" +
    "          var link = item.tagName.toLowerCase() === 'a' ? item : item.closest('a');" +
    "          if (link && link.href && link.href !== '#' && !link.href.startsWith('javascript:')) {" +
    "            var targetUrl = link.href;" +
    "            var initialUrl = window.location.href;" +
    "            setTimeout(function() {" +
    "              if (window.location.href === initialUrl) {" +
    "                window.location.href = targetUrl;" +
    "              }" +
    "            }, 250);" +
    "          }" +
    "        }" +
    "      }, true);" +
    "      function setupLivewire() {" +
    "        handleLoginTransition();" +
    "        if (window.Livewire && window.Livewire.hook && !window.__livewireReqHooked) {" +
    "          window.__livewireReqHooked = true;" +
    "          window.Livewire.hook('request', function(ctx) {" +
    "            if (ctx && ctx.succeed) {" +
    "              ctx.succeed(function(res) {" +
    "                try {" +
    "                  var redir = res && res.effects && res.effects.redirect;" +
    "                  var isLog = window.location.pathname.indexOf('login') !== -1 || document.querySelector('form[wire\\\\:submit*=\"login\"]') !== null;" +
    "                  if (redir && isLog) {" +
    "                    window.location.replace(redir);" +
    "                  }" +
    "                } catch(e) {}" +
    "              });" +
    "            }" +
    "            if (ctx && ctx.fail) {" +
    "              ctx.fail(function(res) {" +
    "                if (res && (res.status === 419 || res.status === 404 || res.status === 500)) {" +
    "                  window.location.reload();" +
    "                }" +
    "              });" +
    "            }" +
    "          });" +
    "        }" +
    "      }" +
    "      setupLivewire();" +
    "      document.addEventListener('livewire:init', setupLivewire);" +
    "      document.addEventListener('livewire:navigated', function() {" +
    "        normalizeLinks();" +
    "        setupLivewire();" +
    "        if (window.Alpine) {" +
    "          try { window.Alpine.initTree(document.body); } catch(e) {}" +
    "        }" +
    "      });" +
    "      var domObs = new MutationObserver(function() {" +
    "        normalizeLinks();" +
    "        var errDialog = document.querySelector('dialog#livewire-error, [data-livewire-error]');" +
    "        if (errDialog) {" +
    "          window.location.reload();" +
    "        }" +
    "      });" +
    "      if (document.body) {" +
    "        domObs.observe(document.body, { childList: true, subtree: true });" +
    "      }" +
    "    }" +
    "  } catch(e) {}" +
    "})();"





// Helper untuk menyiapkan script cetak PDF: fokus kartu detail laporan dengan latar putih bersih (None Background Graphics)
private fun getPreparePrintScript(): String {
    return """
        (function() {
            try {
                // 1. Bersihkan penanda cetak lama jika ada
                var oldStyle = document.getElementById('epa-print-mode-style');
                if (oldStyle) oldStyle.remove();
                var taggedOld = document.querySelectorAll('.epa-print-hide, .epa-print-modal-card, .epa-print-wrapper');
                for (var t = 0; t < taggedOld.length; t++) {
                    taggedOld[t].classList.remove('epa-print-hide', 'epa-print-modal-card', 'epa-print-wrapper');
                }

                // 2. Cari teks 'Detail Laporan Harian' menggunakan TreeWalker agar 100% akurat
                var modalTitleNode = null;
                var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, null, false);
                while (walker.nextNode()) {
                    var val = (walker.currentNode.nodeValue || '').trim();
                    if (val.indexOf('Detail Laporan Harian') !== -1 || val.indexOf('Detail Laporan') !== -1) {
                        modalTitleNode = walker.currentNode.parentElement;
                        break;
                    }
                }

                // 3. Dari modalTitleNode, temukan card modal utuh (yang memuat tombol Tutup / Foto)
                var modalContainer = null;
                if (modalTitleNode) {
                    var cur = modalTitleNode;
                    while (cur && cur !== document.body && cur !== document.documentElement) {
                        var btns = cur.querySelectorAll('button');
                        var foundTutup = false;
                        for (var b = 0; b < btns.length; b++) {
                            var bText = (btns[b].innerText || btns[b].textContent || '').trim().toLowerCase();
                            if (bText.indexOf('tutup') !== -1 || bText === 'x' || btns[b].getAttribute('aria-label') === 'Close') {
                                foundTutup = true;
                                break;
                            }
                        }
                        if (foundTutup) {
                            modalContainer = cur;
                            break;
                        }
                        cur = cur.parentElement;
                    }
                }

                // Fallback pencarian modal jika tidak terdeteksi via Tutup
                if (!modalContainer && modalTitleNode) {
                    var cur = modalTitleNode;
                    while (cur && cur !== document.body && cur !== document.documentElement) {
                        var hasImg = cur.querySelector('img') !== null;
                        var hasPdfLink = (cur.textContent || '').indexOf('PDF') !== -1 || (cur.textContent || '').indexOf('Unduh') !== -1;
                        if (hasImg || hasPdfLink) {
                            modalContainer = cur;
                            break;
                        }
                        cur = cur.parentElement;
                    }
                }

                if (!modalContainer) {
                    var openDlg = document.querySelector('dialog[open], [role="dialog"], [data-flux-modal], ui-modal');
                    if (openDlg) {
                        modalContainer = openDlg.querySelector('.bg-white, [class*="bg-white"]') || openDlg;
                    }
                }

                // 4. Jika modalContainer ditemukan, tandai elemen secara in-place (TIDAK DI-CLONE agar Alpine & Livewire tidak rusak)
                if (modalContainer) {
                    modalContainer.classList.add('epa-print-modal-card');

                    // Sembunyikan tombol Tutup saat cetak
                    var btns = modalContainer.querySelectorAll('button, a');
                    for (var b = 0; b < btns.length; b++) {
                        var bText = (btns[b].innerText || btns[b].textContent || '').trim().toLowerCase();
                        if (bText.indexOf('tutup') !== -1 || bText === 'x' || btns[b].getAttribute('aria-label') === 'Close') {
                            btns[b].classList.add('epa-print-hide');
                        }
                    }

                    // Sembunyikan semua saudara (sibling) dari card dan para leluhurnya hingga ke body (seperti tabel dan backdrop gelap)
                    var pNode = modalContainer.parentElement;
                    var childNode = modalContainer;
                    while (pNode && pNode !== document.documentElement) {
                        pNode.classList.add('epa-print-wrapper');
                        for (var s = 0; s < pNode.children.length; s++) {
                            var sib = pNode.children[s];
                            if (sib !== childNode && !sib.contains(childNode) && sib.tagName !== 'STYLE' && sib.tagName !== 'SCRIPT') {
                                sib.classList.add('epa-print-hide');
                            }
                        }
                        childNode = pNode;
                        pNode = pNode.parentElement;
                    }

                    // 5. Susun CSS cetak presisi: latar putih murni, tanpa tabel/backdrop gelap, 1 halaman rapi
                    var css = '@media print {' +
                        '  @page {' +
                        '    size: A4 portrait;' +
                        '    margin: 8mm 10mm 8mm 10mm;' +
                        '  }' +
                        '  html, body {' +
                        '    background: #ffffff !important;' +
                        '    background-color: #ffffff !important;' +
                        '    color: #111827 !important;' +
                        '    margin: 0 !important;' +
                        '    padding: 0 !important;' +
                        '    width: 100% !important;' +
                        '    height: auto !important;' +
                        '    overflow: visible !important;' +
                        '  }' +
                        '  .epa-print-hide {' +
                        '    display: none !important;' +
                        '    visibility: hidden !important;' +
                        '  }' +
                        '  dialog::backdrop, [class*="backdrop"], div[aria-hidden="true"], [data-flux-modal-backdrop] {' +
                        '    display: none !important;' +
                        '    background: transparent !important;' +
                        '    opacity: 0 !important;' +
                        '  }' +
                        '  .epa-print-wrapper {' +
                        '    position: static !important;' +
                        '    margin: 0 !important;' +
                        '    padding: 0 !important;' +
                        '    width: 100% !important;' +
                        '    max-width: 100% !important;' +
                        '    height: auto !important;' +
                        '    min-height: 0 !important;' +
                        '    background: transparent !important;' +
                        '    background-color: transparent !important;' +
                        '    box-shadow: none !important;' +
                        '    backdrop-filter: none !important;' +
                        '    -webkit-backdrop-filter: none !important;' +
                        '    transform: none !important;' +
                        '    overflow: visible !important;' +
                        '    inset: auto !important;' +
                        '    top: auto !important;' +
                        '    left: auto !important;' +
                        '    right: auto !important;' +
                        '    bottom: auto !important;' +
                        '  }' +
                        '  .epa-print-modal-card {' +
                        '    position: static !important;' +
                        '    margin: 0 auto !important;' +
                        '    padding: 16px 20px !important;' +
                        '    width: 100% !important;' +
                        '    max-width: 650px !important;' +
                        '    box-sizing: border-box !important;' +
                        '    background: #ffffff !important;' +
                        '    background-color: #ffffff !important;' +
                        '    color: #111827 !important;' +
                        '    box-shadow: none !important;' +
                        '    border: 1px solid #e5e7eb !important;' +
                        '    border-radius: 12px !important;' +
                        '    transform: none !important;' +
                        '    overflow: visible !important;' +
                        '    page-break-inside: avoid !important;' +
                        '  }' +
                        '  .epa-print-modal-card img {' +
                        '    max-width: 85% !important;' +
                        '    max-height: 240px !important;' +
                        '    height: auto !important;' +
                        '    display: block !important;' +
                        '    margin: 6px auto !important;' +
                        '    border-radius: 8px !important;' +
                        '    page-break-inside: avoid !important;' +
                        '  }' +
                        '  * {' +
                        '    -webkit-print-color-adjust: exact !important;' +
                        '    print-color-adjust: exact !important;' +
                        '  }' +
                        '}';

                    var styleEl = document.createElement('style');
                    styleEl.id = 'epa-print-mode-style';
                    styleEl.type = 'text/css';
                    styleEl.appendChild(document.createTextNode(css));
                    (document.head || document.documentElement).appendChild(styleEl);
                } else {
                    var css = '@media print {' +
                        '  @page { size: A4 portrait; margin: 8mm 10mm; }' +
                        '  html, body { background: #ffffff !important; }' +
                        '  * { -webkit-print-color-adjust: exact !important; print-color-adjust: exact !important; }' +
                        '}';
                    var styleEl = document.createElement('style');
                    styleEl.id = 'epa-print-mode-style';
                    styleEl.type = 'text/css';
                    styleEl.appendChild(document.createTextNode(css));
                    (document.head || document.documentElement).appendChild(styleEl);
                }

                // Kembalikan DOM setelah jendela cetak selesai
                setTimeout(function() {
                    try {
                        var s = document.getElementById('epa-print-mode-style');
                        if (s) s.remove();
                        var tagged = document.querySelectorAll('.epa-print-hide, .epa-print-modal-card, .epa-print-wrapper');
                        for (var t = 0; t < tagged.length; t++) {
                            tagged[t].classList.remove('epa-print-hide', 'epa-print-modal-card', 'epa-print-wrapper');
                        }
                    } catch(e) {}
                }, 15000);
            } catch(e) {}
            // Teks laporannya, untuk mengambil tanggal kegiatan sebagai nama berkas
            try {
                var asal = modalContainer || document.body;
                var isian = Array.prototype.map.call(asal.querySelectorAll('input'), function(x) { return /date|text/.test(x.type) ? x.value : ''; }).join('\n');
                // Di halaman daftar: hanya kolom tanggal kegiatan, supaya jam atau tanggal hari ini di kepala halaman tidak ikut
                var tabel = [];
                if (!modalContainer) Array.prototype.forEach.call(document.querySelectorAll('table'), function(t) {
                    var kepala = t.querySelector('thead tr') || t.querySelector('tr');
                    if (!kepala) return;
                    var kolom = -1, utama = false;
                    Array.prototype.forEach.call(kepala.children, function(c, i) { var j = (c.innerText || '').toLowerCase(); var u = /(tanggal|tgl).*(kegiatan|pelaksanaan)/.test(j); if ((kolom < 0 && /tanggal|tgl/.test(j) && !/dibuat|input|kirim|cetak|verifikasi/.test(j)) || (u && !utama)) { kolom = i; utama = u; } });
                    if (kolom >= 0) Array.prototype.forEach.call(t.querySelectorAll('tr'), function(b) { if (b !== kepala && b.children[kolom]) tabel.push(b.children[kolom].innerText || ''); });
                });
                return JSON.stringify({ tabel: tabel.join('\n').slice(0, 20000), rincian: !!modalContainer, teks: ((asal.innerText || '') + '\n' + isian).slice(0, 20000) });
            } catch(e) { return ''; }
        })();
    """.trimIndent()
}

// Helper untuk mencetak/menyimpan halaman web ke file PDF via PrintManager; nama berkasnya tanggal kegiatan (lihat NamaPdfEpa)
private fun saveWebPageAsPdf(context: Context, webView: WebView?) {
    if (webView == null) {
        PortalSnack.show("Halaman belum siap untuk disimpan sebagai PDF")
        return
    }
    // Yang punya RHK memakai lembar Simpan PDF; PDF-nya dibuat Penagaya dari pencetak yang sama. Bila gagal, kembali ke layar cetak Android
    if (!com.penagaya.util.SimpanPdf.adaRhk(context)) { cetakWebPage(context, webView); return }
    webView.evaluateJavascript(getPreparePrintScript()) { hasil ->
        val tanggal = tanggalLaporan(hasil)
        PortalSnack.show("Menyiapkan PDF ${tanggal.orEmpty()}".trim())
        webView.postDelayed({
            com.penagaya.util.SimpanPdf.dariWeb(webView, tanggal ?: "e-PA") { f ->
                if (f == null) cetakWebPage(context, webView)
                else com.penagaya.util.SimpanPdf.berkas = com.penagaya.util.BerkasPdf(f, tanggal.orEmpty(), "Dari e-PA", tanggal?.let(com.penagaya.util.NamaPdfEpa::tanggal), cetak = { cetakWebPage(context, webView) })
            }
        }, 300)
    }
}

/** Tanggal kegiatan dari hasil [getPreparePrintScript], atau null bila tidak ditemukan. */
private fun tanggalLaporan(hasil: String?): String? {
    val isi = try { org.json.JSONObject(org.json.JSONTokener(hasil.orEmpty()).nextValue() as String) } catch (_: Exception) { null }
    return com.penagaya.util.NamaPdfEpa.nama(isi?.optString("teks").orEmpty(), isi?.optBoolean("rincian") == true, isi?.optString("tabel").orEmpty())
}

/** Lewat layar cetak Android; berkasnya disimpan sendiri oleh Android dan tidak diterima Penagaya. */
private fun cetakWebPage(context: Context, webView: WebView) {
    try {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager != null) {
            val script = getPreparePrintScript()
            webView.evaluateJavascript(script) { hasil ->
                val tanggal = tanggalLaporan(hasil)
                // Tanpa tanggal kegiatan, berkasnya tidak diberi tanggal sama sekali
                val jobName = tanggal ?: "e-PA"
                webView.postDelayed({
                    try {
                        val printAdapter = webView.createPrintDocumentAdapter(jobName)
                        val printAttributes = PrintAttributes.Builder()
                            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                            .setResolution(PrintAttributes.Resolution("pdf_res", "PDF Resolution", 300, 300))
                            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                            .build()

                        printManager.print(jobName, printAdapter, printAttributes)
                        PortalSnack.show(if (tanggal != null) "Menyiapkan PDF $tanggal" else "Tanggal kegiatan tidak ditemukan. Tulis nama berkasnya saat menyimpan.")
                    } catch (e: Exception) {
                        PortalSnack.show("Gagal mencetak PDF: ${e.message}")
                    }
                }, 300)
            }
        } else {
            PortalSnack.show("Fitur pencetakan PDF tidak didukung pada perangkat ini")
        }
    } catch (e: Exception) {
        PortalSnack.show("Gagal membuka menu simpan PDF: ${e.message}")
    }
}

// Helper untuk menginjeksi bar pilihan langsung di atas kolom Deskripsi & Lokasi Kegiatan pada formulir web e-PA
private fun injectLocationPickerScript(
    view: WebView?,
    locations: List<String>,
    descriptions: List<String> = emptyList()
) {
    if (view == null) return
    val jsonLocations = JSONArray(locations).toString()
    val jsonDescriptions = JSONArray(descriptions).toString()

    val js = """
        (function() {
            var newLocations = $jsonLocations;
            var newDescriptions = $jsonDescriptions;
            window.__epaLocationsData = newLocations;
            window.__epaDescriptionsData = newDescriptions;

            // Bersihkan bar versi lama jika masih ada
            var oldBar = document.getElementById('epa-web-lokasi-picker-bar');
            if (oldBar) oldBar.remove();

            // Mengisi kolom dari chip TANPA memfokuskannya, agar papan ketik tidak muncul.
            // Papan ketik baru muncul bila pengguna sendiri mengetuk kolom untuk menyunting.
            function setElValue(el, val) {
                if (!el || !val) return false;
                try {
                    var proto = (el instanceof HTMLTextAreaElement) ? window.HTMLTextAreaElement.prototype : window.HTMLInputElement.prototype;
                    var setter = Object.getOwnPropertyDescriptor(proto, 'value')?.set;
                    if (setter) {
                        setter.call(el, val);
                    } else {
                        el.value = val;
                    }
                    el.dispatchEvent(new Event('input', { bubbles: true }));
                    el.dispatchEvent(new Event('change', { bubbles: true }));
                    // Untuk formulir yang baru menyimpan saat kolom ditinggalkan (wire:model.blur)
                    el.dispatchEvent(new Event('blur'));
                    el.dispatchEvent(new FocusEvent('focusout', { bubbles: true }));
                    if (document.activeElement === el) el.blur();
                    return true;
                } catch(e) {
                    try {
                        el.value = val;
                        el.dispatchEvent(new Event('input', { bubbles: true }));
                        el.dispatchEvent(new Event('change', { bubbles: true }));
                        if (document.activeElement === el) el.blur();
                        return true;
                    } catch(err) {
                        return false;
                    }
                }
            }

            function findField(keywords) {
                var candidates = document.querySelectorAll('textarea, input[type="text"], input:not([type])');
                for (var i = 0; i < candidates.length; i++) {
                    var el = candidates[i];
                    var p = (el.placeholder || '').toLowerCase();
                    var n = (el.name || '').toLowerCase();
                    var id = (el.id || '').toLowerCase();
                    var w = (el.getAttribute('wire:model') || el.getAttribute('wire:model.defer') || el.getAttribute('wire:model.live') || '').toLowerCase();
                    for (var k = 0; k < keywords.length; k++) {
                        var kw = keywords[k].toLowerCase();
                        if (p.indexOf(kw) !== -1 || n.indexOf(kw) !== -1 || id.indexOf(kw) !== -1 || w.indexOf(kw) !== -1) {
                            return el;
                        }
                    }
                }
                return null;
            }

            // Warna biru nila, senada dengan kotak e-PA di beranda; chip terpilih diberi tanda centang
            function styleChip(chip, isSelected) {
                chip.style.cssText = 'display: -webkit-box; -webkit-box-orient: vertical; -webkit-line-clamp: 2; overflow: hidden; padding: 6px 12px; font-size: 12px; border-radius: 16px; cursor: pointer; transition: background-color 0.15s ease, color 0.15s ease; outline: none; -webkit-tap-highlight-color: transparent; text-align: left; max-width: 100%; white-space: normal; word-break: break-word; line-height: 1.35; margin: 0; box-sizing: border-box; font-weight: 500; box-shadow: none !important; ' +
                    (isSelected ? 'background: #4C62C0 !important; color: #ffffff !important; border: 1px solid #4C62C0 !important;'
                               : 'background: #E7EBFB !important; color: #33438F !important; border: 1px solid #CCD5F4 !important;');
                var label = chip.getAttribute('data-label');
                if (label === null) { label = chip.textContent.replace(/^\u2713\s*/, ''); chip.setAttribute('data-label', label); }
                chip.textContent = (isSelected ? '\u2713 ' : '') + label;
            }

            function updateChipsState(bar, curVal) {
                if (!bar) return;
                var btns = bar.querySelectorAll('button');
                for (var i = 0; i < btns.length; i++) {
                    var b = btns[i];
                    var val = b.getAttribute('data-text') || '';
                    var match = (val.trim() === (curVal || '').trim());
                    styleChip(b, match);
                }
            }

            // Pembungkus kolom isian milik e-PA (kotak bergaris; garisnya bisa berupa border atau bayangan "ring",
            // dan bisa berupa baris flex). Deretan chip diletakkan DI ATAS pembungkus terluar yang hanya berisi
            // kolom itu, jadi di luar garis kotak dan tidak ikut terdorong di dalam baris flex.
            function hasOwnText(node, el) {
                var w = document.createTreeWalker(node, NodeFilter.SHOW_TEXT, null);
                var t;
                while ((t = w.nextNode())) {
                    if (el.contains(t)) continue;
                    var par = t.parentNode;
                    if (par && par.closest && par.closest('[id^="epa-chips-"]')) continue;
                    if (t.nodeValue && t.nodeValue.trim().length > 0) return true;
                }
                return false;
            }
            function visibleControls(node) {
                var all = node.querySelectorAll('textarea, input, select');
                var n = 0;
                for (var i = 0; i < all.length; i++) {
                    var c = all[i];
                    if ((c.type || '').toLowerCase() === 'hidden') continue;
                    try { if (window.getComputedStyle(c).display === 'none') continue; } catch (e) {}
                    n++;
                }
                return n;
            }
            function fieldBox(el) {
                var box = el, n = el;
                for (var i = 0; i < 4 && n.parentElement; i++) {
                    var p = n.parentElement;
                    if (p.tagName === 'FORM' || p.tagName === 'BODY') break;
                    // Berhenti di kelompok yang juga memuat judul kolom atau kolom lain
                    if (visibleControls(p) !== 1 || hasOwnText(p, el)) break;
                    box = p;
                    n = p;
                }
                return box;
            }

            function placeBar(bar, el) {
                var box = fieldBox(el);
                var parent = box.parentNode;
                if (!parent) return;
                if (!(bar.parentNode === parent && bar.nextSibling === box)) parent.insertBefore(bar, box);
                // Jaga-jaga: bila tempatnya ternyata baris flex, biarkan chip turun ke baris sendiri
                try {
                    var cs = window.getComputedStyle(parent);
                    if (cs.display.indexOf('flex') >= 0 && cs.flexDirection.indexOf('row') === 0) parent.style.flexWrap = 'wrap';
                } catch (e) {}
            }

            function getDescLabel(text) {
                if (!text) return '';
                if (text.indexOf(':::') !== -1) {
                    var p = text.split(':::');
                    if (p[0] && p[0].trim()) return p[0].trim();
                }
                if (/catin|bimwin/i.test(text)) return 'Bimwin Catin';
                if (/tatap\s*muka/i.test(text) && /bimbingan/i.test(text)) return 'Bimbingan Tatap Muka';
                if (/konsultasi/i.test(text)) return 'Konsultasi Agama';
                if (/pengabdian/i.test(text)) return 'Pengabdian Masyarakat';
                if (/lintas\s*sektor/i.test(text)) return 'Lintas Sektor';
                if (/media\s*sosial|medsos/i.test(text)) return 'Penyuluhan Medsos';
                if (/forum\s*ilmiah|diskusi/i.test(text)) return 'Diskusi/Forum Ilmiah';
                if (/penyuluhan/i.test(text)) return 'Penyuluhan';
                if (text.length > 28) {
                    return text.substring(0, 26) + '...';
                }
                return text;
            }

            // 1. Setup Pilihan Deskripsi Kegiatan
            function setupDeskripsiChips() {
                var deskripsiEl = findField(['deskripsi', 'uraian']);
                if (!deskripsiEl) return;

                var descList = window.__epaDescriptionsData || newDescriptions || [];
                if (!descList || descList.length === 0) {
                    descList = [
                        'Bimbingan Tatap Muka:::Melaksanakan bimbingan dan penyuluhan agama Islam kepada jamaah binaan secara tatap muka.',
                        'Konsultasi Agama:::Memberikan layanan konsultasi dan bimbingan keagamaan kepada masyarakat.',
                        'Pengabdian Masyarakat:::Melaksanakan kegiatan pengabdian masyarakat dan pembinaan keagamaan di lingkungan masyarakat.',
                        'Lintas Sektor:::Melaksanakan koordinasi dan kerjasama lintas sektoral dalam pembinaan keagamaan.',
                        'Penyuluhan Medsos:::Melaksanakan bimbingan dan penyuluhan agama Islam melalui media sosial kepada masyarakat.',
                        'Diskusi/Forum Ilmiah:::Mengikuti dan melaksanakan kegiatan diskusi atau forum ilmiah di bidang keagamaan.',
                        'Bimwin Catin:::Melaksanakan bimbingan perkawinan bagi calon pengantin (Bimwin Catin) untuk mewujudkan keluarga sakinah.'
                    ];
                }

                var existingBar = document.getElementById('epa-chips-deskripsi-bar');
                if (existingBar && document.body.contains(existingBar)) {
                    renderDeskripsiChips(existingBar, descList, deskripsiEl);
                    placeBar(existingBar, deskripsiEl);
                    return;
                }

                var bar = document.createElement('div');
                bar.id = 'epa-chips-deskripsi-bar';
                bar.style.cssText = 'display: flex; flex-wrap: wrap; gap: 6px; width: 100% !important; flex: 0 0 100% !important; margin: 6px 0 8px 0; padding: 0; background: transparent; border: none; box-sizing: border-box; clear: both;';

                renderDeskripsiChips(bar, descList, deskripsiEl);

                placeBar(bar, deskripsiEl);

                deskripsiEl.addEventListener('input', function() {
                    updateChipsState(bar, deskripsiEl.value);
                }, { passive: true });
            }

            function renderDeskripsiChips(bar, descList, deskripsiEl) {
                bar.innerHTML = '';
                if (!descList || descList.length === 0) {
                    bar.style.display = 'none';
                    return;
                }
                bar.style.display = 'flex';
                var curVal = (deskripsiEl.value || '').trim();

                descList.forEach(function(itemText) {
                    var parts = itemText.split(':::');
                    var label = parts.length > 1 ? parts[0].trim() : getDescLabel(itemText);
                    var textToInsert = parts.length > 1 ? parts[1].trim() : itemText.trim();

                    var chip = document.createElement('button');
                    chip.type = 'button';
                    chip.className = 'epa-desc-chip-btn';
                    chip.setAttribute('data-text', textToInsert);
                    chip.title = textToInsert;
                    chip.textContent = label;

                    var isCur = (curVal === textToInsert);
                    styleChip(chip, isCur);

                    chip.onclick = function(e) {
                        e.preventDefault();
                        e.stopPropagation();
                        setElValue(deskripsiEl, textToInsert);
                        updateChipsState(bar, textToInsert);
                    };
                    bar.appendChild(chip);
                });
            }

            // 2. Setup Pilihan Tempat / Lokasi Kegiatan
            function setupLokasiChips() {
                var lokasiEl = findField(['lokasi', 'tempat']);
                if (!lokasiEl) return;

                var locList = window.__epaLocationsData || newLocations || [];
                var existingBar = document.getElementById('epa-chips-lokasi-bar');

                if (existingBar && document.body.contains(existingBar)) {
                    renderLokasiChips(existingBar, locList, lokasiEl);
                    placeBar(existingBar, lokasiEl);
                    return;
                }

                if (!locList || locList.length === 0) return;

                var bar = document.createElement('div');
                bar.id = 'epa-chips-lokasi-bar';
                bar.style.cssText = 'display: flex; flex-wrap: wrap; gap: 6px; width: 100% !important; flex: 0 0 100% !important; margin: 6px 0 8px 0; padding: 0; background: transparent; border: none; box-sizing: border-box; clear: both;';

                renderLokasiChips(bar, locList, lokasiEl);

                placeBar(bar, lokasiEl);

                lokasiEl.addEventListener('input', function() {
                    updateChipsState(bar, lokasiEl.value);
                }, { passive: true });
            }

            function renderLokasiChips(bar, locList, lokasiEl) {
                bar.innerHTML = '';
                if (!locList || locList.length === 0) {
                    bar.style.display = 'none';
                    return;
                }
                bar.style.display = 'flex';
                var curVal = (lokasiEl.value || '').trim();

                locList.forEach(function(loc) {
                    var chip = document.createElement('button');
                    chip.type = 'button';
                    chip.className = 'epa-loc-chip-btn';
                    chip.setAttribute('data-text', loc);
                    chip.title = loc;
                    chip.textContent = loc;

                    var isCur = (curVal === loc.trim());
                    styleChip(chip, isCur);

                    chip.onclick = function(e) {
                        e.preventDefault();
                        e.stopPropagation();
                        setElValue(lokasiEl, loc);
                        updateChipsState(bar, loc);
                        if (window.EpaFormBridge && window.EpaFormBridge.saveSelectedLocation) {
                            window.EpaFormBridge.saveSelectedLocation(loc);
                        }
                    };
                    bar.appendChild(chip);
                });
            }

            // Jalankan setup
            setupDeskripsiChips();
            setupLokasiChips();

            if (!window.__epaFormChipsInitialized) {
                window.__epaFormChipsInitialized = true;
                document.addEventListener('focusin', function(e) {
                    var el = e.target;
                    if (el && (el.tagName === 'TEXTAREA' || el.tagName === 'INPUT')) {
                        setupDeskripsiChips();
                        setupLokasiChips();
                    }
                }, true);

                var clickDebounce = null;
                document.addEventListener('click', function() {
                    clearTimeout(clickDebounce);
                    clickDebounce = setTimeout(function() {
                        setupDeskripsiChips();
                        setupLokasiChips();
                    }, 500);
                }, { passive: true });

                window.addEventListener('livewire:navigated', function() {
                    setTimeout(function() {
                        setupDeskripsiChips();
                        setupLokasiChips();
                    }, 400);
                });
                window.addEventListener('livewire:load', function() {
                    setTimeout(function() {
                        setupDeskripsiChips();
                        setupLokasiChips();
                    }, 400);
                });
            }
        })();
    """.trimIndent()

    view.evaluateJavascript(js, null)
}

// Helper parser item deskripsi kegiatan: format "Label:::Isi Deskripsi" atau teks bebas
private fun parseDeskripsiItem(raw: String): Pair<String, String> {
    val trimmed = raw.trim()
    if (trimmed.contains(":::")) {
        val parts = trimmed.split(":::", limit = 2)
        val lbl = parts[0].trim()
        val cnt = parts.getOrNull(1)?.trim().orEmpty()
        return (if (lbl.isNotEmpty()) lbl else cnt) to (if (cnt.isNotEmpty()) cnt else lbl)
    }
    val lbl = when {
        trimmed.contains("catin", ignoreCase = true) || trimmed.contains("bimwin", ignoreCase = true) -> "Bimwin Catin"
        trimmed.contains("tatap muka", ignoreCase = true) && trimmed.contains("bimbingan", ignoreCase = true) -> "Bimbingan Tatap Muka"
        trimmed.contains("konsultasi", ignoreCase = true) -> "Konsultasi Agama"
        trimmed.contains("pengabdian", ignoreCase = true) -> "Pengabdian Masyarakat"
        trimmed.contains("lintas sektor", ignoreCase = true) -> "Lintas Sektor"
        trimmed.contains("media sosial", ignoreCase = true) || trimmed.contains("medsos", ignoreCase = true) -> "Penyuluhan Medsos"
        trimmed.contains("forum ilmiah", ignoreCase = true) || trimmed.contains("diskusi", ignoreCase = true) -> "Diskusi/Forum Ilmiah"
        trimmed.length > 25 -> trimmed.take(22) + "..."
        else -> trimmed
    }
    return lbl to trimmed
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SimpenaisWebScreen(
    isDarkTheme: Boolean,
    onNavigateBack: () -> Unit
) {
    // Warna aksen portal ini juga dipakai oleh dialog dan lembar bersama (PortalDialogs)
    androidx.compose.runtime.CompositionLocalProvider(LocalPortalAccent provides PortalAccents.Epa) {
    val context = LocalContext.current
    val primaryColor = Color(0xFF1B6B3A)   // Hijau Kemenag

    // SharedPreferences untuk akun e-PA tersimpan
    val epaPrefs = remember(context) { context.getSharedPreferences("epa_account_prefs", Context.MODE_PRIVATE) }
    var savedUsername by remember { mutableStateOf(epaPrefs.getString("saved_username", "") ?: "") }
    var savedPassword by remember { mutableStateOf(epaPrefs.getString("saved_password", "") ?: "") }
    var showAccountDialog by remember { mutableStateOf(false) }

    // SharedPreferences & State untuk Pengisian Otomatis Form Kegiatan e-PA
    val epaKegiatanPrefs = remember(context) { context.getSharedPreferences("epa_kegiatan_prefs", Context.MODE_PRIVATE) }
    var autoDeskripsi by remember {
        mutableStateOf(epaKegiatanPrefs.getString("auto_deskripsi", "") ?: "")
    }
    var autoLokasi by remember {
        val raw = epaKegiatanPrefs.getString("auto_lokasi", "") ?: ""
        val clean = if (raw in listOf("KUA Kecamatan", "Masjid Binaan", "Majelis Taklim")) {
            epaKegiatanPrefs.edit { putString("auto_lokasi", "") }
            ""
        } else raw
        mutableStateOf(clean)
    }
    var savedLocationsList by remember {
        val hasSavedKey = epaKegiatanPrefs.contains("saved_locations_list")
        val initialList = mutableListOf<String>()
        if (hasSavedKey) {
            val raw = epaKegiatanPrefs.getString("saved_locations_list", "") ?: ""
            if (raw.isNotBlank()) {
                val parsed = raw.split(";;;").map { it.trim() }.filter { it.isNotEmpty() }
                val cleaned = parsed.filter { it !in listOf("KUA Kecamatan", "Masjid Binaan", "Majelis Taklim") }
                initialList.addAll(cleaned)
                if (cleaned.size != parsed.size) {
                    epaKegiatanPrefs.edit { putString("saved_locations_list", cleaned.joinToString(";;;")) }
                }
            }
        }
        mutableStateOf(initialList.distinct())
    }
    val defaultDeskripsiTemplates = remember {
        listOf(
            "Bimbingan Tatap Muka:::Melaksanakan bimbingan dan penyuluhan agama Islam kepada jamaah binaan secara tatap muka.",
            "Konsultasi Agama:::Memberikan layanan konsultasi dan bimbingan keagamaan kepada masyarakat.",
            "Pengabdian Masyarakat:::Melaksanakan kegiatan pengabdian masyarakat dan pembinaan keagamaan di lingkungan masyarakat.",
            "Lintas Sektor:::Melaksanakan koordinasi dan kerjasama lintas sektoral dalam pembinaan keagamaan.",
            "Penyuluhan Medsos:::Melaksanakan bimbingan dan penyuluhan agama Islam melalui media sosial kepada masyarakat.",
            "Diskusi/Forum Ilmiah:::Mengikuti dan melaksanakan kegiatan diskusi atau forum ilmiah di bidang keagamaan.",
            "Bimwin Catin:::Melaksanakan bimbingan perkawinan bagi calon pengantin (Bimwin Catin) untuk mewujudkan keluarga sakinah."
        )
    }

    var savedDeskripsiList by remember {
        val hasSavedKey = epaKegiatanPrefs.contains("saved_deskripsi_list")
        val initialList = mutableListOf<String>()
        if (hasSavedKey) {
            val raw = epaKegiatanPrefs.getString("saved_deskripsi_list", "") ?: ""
            if (raw.isNotBlank()) {
                val parsed = raw.split(";;;").map { it.trim() }.filter { it.isNotEmpty() }
                parsed.forEach { item ->
                    val (lbl, cnt) = parseDeskripsiItem(item)
                    initialList.add("$lbl:::$cnt")
                }
            }
        }
        
        // Pastikan seluruh template default resmi selalu tersedia
        defaultDeskripsiTemplates.forEach { defaultTpl ->
            val (defLbl, defCnt) = parseDeskripsiItem(defaultTpl)
            if (initialList.none { 
                val (itemLbl, itemCnt) = parseDeskripsiItem(it)
                itemCnt.equals(defCnt, ignoreCase = true) || itemLbl.equals(defLbl, ignoreCase = true)
            }) {
                initialList.add(defaultTpl)
            }
        }

        val cleanedList = initialList.map {
            if (it.contains("keluarga sakinah", ignoreCase = true) && !it.contains("catin", ignoreCase = true) && !it.contains("bimwin", ignoreCase = true)) {
                it.replace("keluarga sakinah dan ", "").replace("keluarga sakinah ", "").replace(" keluarga sakinah", "")
            } else it
        }.distinct()

        epaKegiatanPrefs.edit {
            putString("saved_deskripsi_list", cleanedList.joinToString(";;;"))
        }

        mutableStateOf(cleanedList)
    }
    var showLocationPickerDialog by remember { mutableStateOf(false) }

    var showKegiatanTemplateDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // State & Launcher untuk penanganan unggah Foto & Dokumen PDF di WebView
    var filePathCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val selectedUris = WebDownloadHelper.parseFileChooserResult(result.resultCode, result.data)
        val callback = filePathCallback
        filePathCallback = null
        if (callback == null) return@rememberLauncherForActivityResult
        if (selectedUris.isNullOrEmpty()) {
            callback.onReceiveValue(null)
            return@rememberLauncherForActivityResult
        }

        coroutineScope.launch {
            var compressionFailed = false
            var documentCopyFailed = false
            val uploadUris = withContext(Dispatchers.IO) {
                selectedUris.map { uri ->
                    val mimeType = context.contentResolver.getType(uri).orEmpty()
                    if (mimeType.startsWith("image/")) {
                        com.penagaya.util.EpaPhotoCompressor.compress(context, uri).also {
                            if (it == null) compressionFailed = true
                        } ?: uri
                    } else {
                        // PDF/dokumen dari Google Drive & cloud lain disalin dulu ke cache lokal,
                        // karena WebView sering gagal membaca URI Drive secara langsung.
                        com.penagaya.util.EpaDocumentCopier.copyToCache(context, uri).also {
                            if (it == null) documentCopyFailed = true
                        } ?: uri
                    }
                }
            }
            if (compressionFailed) {
                callback.onReceiveValue(null)
                PortalSnack.show("Foto gagal dikompres. Coba pilih foto lain.")
                return@launch
            }
            if (documentCopyFailed) {
                callback.onReceiveValue(null)
                PortalSnack.show("Dokumen gagal dibaca. Pastikan sinyal internet stabil (file Drive perlu diunduh dulu), lalu coba lagi.")
                return@launch
            }
            callback.onReceiveValue(uploadUris.toTypedArray())
            if (uploadUris.any { it.path?.contains("epa_photo_") == true }) {
                PortalSnack.show("Foto dikompres otomatis maksimal 100 KB")
            }
        }
    }

    var isDesktopMode by remember { mutableStateOf(false) }
    var isIncognitoMode by remember { mutableStateOf(true) }  // Default: Incognito
    var wasOnLoginPage by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    var webErrorCode by remember { mutableStateOf<Int?>(null) } // kode galat halaman utama
    var webKey by remember { mutableStateOf(0) } // naik → WebView dibuat ulang (mesin web mati)
    var isOnline by remember { mutableStateOf(true) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    val saveLocationsList: (List<String>) -> Unit = { updatedList ->
        val cleaned = updatedList.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        savedLocationsList = cleaned
        epaKegiatanPrefs.edit {
            putString("saved_locations_list", cleaned.joinToString(";;;"))
        }
        injectLocationPickerScript(webView, cleaned, savedDeskripsiList)
    }

    val saveDeskripsiList: (List<String>) -> Unit = { updatedList ->
        val cleaned = updatedList.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        savedDeskripsiList = cleaned
        epaKegiatanPrefs.edit {
            putString("saved_deskripsi_list", cleaned.joinToString(";;;"))
        }
        injectLocationPickerScript(webView, savedLocationsList, cleaned)
    }

    // Penanganan Pengunduhan Berkas Dokumen/Laporan SIMPENAIS langsung ke folder Downloads
    var lastDownloadUrl by remember { mutableStateOf<String?>(null) }
    var lastDownloadTime by remember { mutableStateOf(0L) }

    val startUserDestinationDownload: (String, String?, String?, String?) -> Unit = { url, userAgent, contentDisposition, mimeType ->
        val now = System.currentTimeMillis()
        val isRecentDuplicate = (url == lastDownloadUrl && (now - lastDownloadTime) < 2500L)
        if (!isRecentDuplicate) {
            lastDownloadUrl = url
            lastDownloadTime = now
            WebDownloadHelper.downloadDirect(
                context = context,
                url = url,
                userAgent = userAgent ?: webView?.settings?.userAgentString,
                contentDisposition = contentDisposition,
                mimeType = mimeType,
                webView = webView,
                defaultPrefix = "Laporan_SIMPENAIS"
            )
        }
    }

    val bgColor  = if (isDarkTheme) Color(0xFF121212) else Color(0xFFF8FAFC)
    val headerBg = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFFFFFF)
    val headerGradient = Brush.verticalGradient(
        if (isDarkTheme) listOf(
            Color(0xFF0F172A), // Deep Slate Navy
            Color(0xFF1E293B)  // Dark Graphite Slate
        ) else listOf(
            Color(0xFFFFFFFF), // Pure Crisp White
            Color(0xFFF1F5F9)  // Modern Subtle Light Slate
        )
    )
    val headerText = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)

    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var pageTitle by remember { mutableStateOf("e-PA") }
    var isLoading by remember { mutableStateOf(true) }
    var loadingProgress by remember { mutableFloatStateOf(0f) }
    val animatedProgress by animateFloatAsState(targetValue = loadingProgress, label = "progress")

    // Bersihkan sesi DOM / Livewire cache yang tertinggal saat masuk & keluar layar
    // agar selalu segar persis seperti membuka tab baru di Browser Via
    DisposableEffect(isIncognitoMode) {
        onDispose {
            try {
                WebStorage.getInstance().deleteAllData()
                if (isIncognitoMode) {
                    // Hanya milik e-PA: sesi Pusaka, SSO, dan ASN Digital tidak ikut terhapus
                    com.penagaya.util.SesiPortal.hapus("simpenais.kemenag.go.id", listOf(SIMPENAIS_URL, "https://simpenais.kemenag.go.id/"))
                    webView?.clearCache(true)
                    webView?.clearHistory()
                }
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(Unit) {
        try {
            val legacyCache = File(context.cacheDir, "epa_static_cache")
            if (legacyCache.exists()) {
                legacyCache.deleteRecursively()
            }
        } catch (_: Exception) {}

    }
// Connectivity monitoring
DisposableEffect(context) {
    val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            isOnline = true
        }
        override fun onLost(network: Network) {
            isOnline = false
        }
    }
    val request = NetworkRequest.Builder()
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .build()
    connectivityManager.registerNetworkCallback(request, networkCallback)
    onDispose {
        connectivityManager.unregisterNetworkCallback(networkCallback)
    }
}
    // Helper pengisi otomatis username/password ke formulir login e-PA
    fun autofillCredentials(view: WebView?, username: String, pass: String, showToastIfEmpty: Boolean = false) {
        if (view == null) return
        if (username.isEmpty() && pass.isEmpty()) {
            if (showToastIfEmpty) {
                PortalSnack.show("Belum ada akun tersimpan. Silakan simpan akun terlebih dahulu.")
            }
            return
        }

        val escapedUser = username.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "")
        val escapedPass = pass.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "")

        val js = """
            (function() {
                var u = '$escapedUser';
                var p = '$escapedPass';
                if (!u && !p) return false;

                function isDateOrNonCredentialInput(el) {
                    if (!el) return true;
                    var t = (el.type || '').toLowerCase();
                    if (t === 'date' || t === 'datetime' || t === 'datetime-local' || t === 'time' || 
                        t === 'month' || t === 'week' || t === 'checkbox' || t === 'radio' || 
                        t === 'submit' || t === 'button' || t === 'file' || t === 'hidden') {
                        return true;
                    }
                    var attrs = ((el.name || '') + ' ' + (el.id || '') + ' ' + (el.placeholder || '') + ' ' + (el.className || '') + ' ' + (el.getAttribute('wire:model') || '')).toLowerCase();
                    if (attrs.indexOf('date') !== -1 ||
                        attrs.indexOf('tanggal') !== -1 ||
                        attrs.indexOf('tgl') !== -1 ||
                        attrs.indexOf('time') !== -1 ||
                        attrs.indexOf('jam') !== -1 ||
                        attrs.indexOf('tahun') !== -1 ||
                        attrs.indexOf('bulan') !== -1 ||
                        attrs.indexOf('hari') !== -1 ||
                        attrs.indexOf('materi') !== -1 ||
                        attrs.indexOf('sasaran') !== -1 ||
                        attrs.indexOf('jamaah') !== -1 ||
                        attrs.indexOf('deskripsi') !== -1 ||
                        attrs.indexOf('kegiatan') !== -1 ||
                        attrs.indexOf('search') !== -1 ||
                        attrs.indexOf('cari') !== -1 ||
                        attrs.indexOf('picker') !== -1 ||
                        attrs.indexOf('calendar') !== -1 ||
                        attrs.indexOf('flatpickr') !== -1) {
                        return true;
                    }
                    return false;
                }

                function setVal(el, val) {
                    if (!el) return;
                    try {
                        el.focus();
                        var setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value')?.set;
                        if (setter) {
                            setter.call(el, val);
                        } else {
                            el.value = val;
                        }
                        el.dispatchEvent(new Event('input', { bubbles: true }));
                        el.dispatchEvent(new Event('change', { bubbles: true }));
                        el.dispatchEvent(new Event('blur', { bubbles: true }));
                    } catch(e) {
                        el.value = val;
                    }
                }

                function tryFill() {
                    // Kredensial login HANYA boleh diisi jika terdapat password input di halaman
                    var passInputs = document.querySelectorAll('input[type="password"]');
                    if (passInputs.length === 0) {
                        return false; // Bukan halaman login (misal: halaman tambah laporan, dashboard, dll)
                    }

                    var passInput = passInputs[0];
                    var form = passInput.form || passInput.closest('form') || document;

                    // Cari input username/nip/email di form login
                    var candidates = form.querySelectorAll(
                        'input[name="username"], input[name="email"], input[name="nip"], ' +
                        'input[name*="user"], input[name*="nip"], input[id*="user"], input[id*="nip"], ' +
                        'input[wire\\:model*="user"], input[wire\\:model*="nip"], input[wire\\:model*="email"], ' +
                        'input[autocomplete="username"], input[autocomplete="email"], ' +
                        'input[placeholder*="username" i], input[placeholder*="nip" i], input[placeholder*="email" i], ' +
                        'input[type="text"]:not([type="hidden"]), input[type="email"], input[type="number"]'
                    );

                    var userInput = null;
                    for (var i = 0; i < candidates.length; i++) {
                        var cand = candidates[i];
                        if (cand !== passInput && !isDateOrNonCredentialInput(cand)) {
                            userInput = cand;
                            break;
                        }
                    }

                    var filled = false;
                    if (userInput && u) {
                        setVal(userInput, u);
                        filled = true;
                    }
                    if (passInput && p) {
                        setVal(passInput, p);
                        filled = true;
                    }
                    return filled;
                }

                var success = tryFill();
                var attempts = 0;
                var timer = setInterval(function() {
                    attempts++;
                    if (tryFill() || attempts >= 10) {
                        clearInterval(timer);
                    }
                }, 350);

                return success;
            })();
        """.trimIndent()

        view.evaluateJavascript(js) { res ->
            if (showToastIfEmpty) {
                if (res == "true") {
                    PortalSnack.show("Akun e-PA berhasil diisi otomatis")
                } else {
                    PortalSnack.show("Formulir login tidak ditemukan pada halaman ini")
                }
            }
        }
    }

    // Helper pengisi otomatis Deskripsi & Lokasi Kegiatan pada formulir pelaporan e-PA
    fun autofillActivityForm(
        view: WebView?,
        deskripsi: String,
        lokasi: String,
        force: Boolean = true,
        notify: Boolean = true
    ) {
        if (view == null) return
        if (deskripsi.isBlank() && lokasi.isBlank()) {
            if (notify) {
                PortalSnack.show("Template Deskripsi dan Lokasi masih kosong. Silakan atur terlebih dahulu.")
            }
            return
        }

        val escDeskripsi = deskripsi
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\r", "")
            .replace("\n", "\\n")
        val escLokasi = lokasi
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\r", "")
            .replace("\n", "\\n")
        val forceBool = if (force) "true" else "false"

        val js = """
            (function() {
                var deskripsiVal = '$escDeskripsi';
                var lokasiVal = '$escLokasi';
                var force = $forceBool;

                function setElValue(el, val) {
                    if (!el || !val) return false;
                    var cur = (el.value || '').trim();
                    if (!force && cur.length > 0) {
                        return false;
                    }
                    try {
                        el.focus();
                        var proto = (el instanceof HTMLTextAreaElement) ? window.HTMLTextAreaElement.prototype : window.HTMLInputElement.prototype;
                        var setter = Object.getOwnPropertyDescriptor(proto, 'value')?.set;
                        if (setter) {
                            setter.call(el, val);
                        } else {
                            el.value = val;
                        }
                        el.dispatchEvent(new Event('input', { bubbles: true }));
                        el.dispatchEvent(new Event('change', { bubbles: true }));
                        el.dispatchEvent(new Event('blur', { bubbles: true }));
                        return true;
                    } catch(e) {
                        try {
                            el.value = val;
                            el.dispatchEvent(new Event('input', { bubbles: true }));
                            el.dispatchEvent(new Event('change', { bubbles: true }));
                            return true;
                        } catch(err) {
                            return false;
                        }
                    }
                }

                function findField(keywords) {
                    var textareas = Array.from(document.querySelectorAll('textarea'));
                    for (var i = 0; i < textareas.length; i++) {
                        var ta = textareas[i];
                        var placeholder = (ta.getAttribute('placeholder') || '').toLowerCase();
                        var name = (ta.getAttribute('name') || '').toLowerCase();
                        var wire = (ta.getAttribute('wire:model') || ta.getAttribute('wire:model.defer') || ta.getAttribute('wire:model.lazy') || ta.getAttribute('wire:model.live') || '').toLowerCase();
                        var id = (ta.id || '').toLowerCase();

                        for (var k = 0; k < keywords.length; k++) {
                            var kw = keywords[k].toLowerCase();
                            if (placeholder.indexOf(kw) !== -1 || name.indexOf(kw) !== -1 || wire.indexOf(kw) !== -1 || id.indexOf(kw) !== -1) {
                                return ta;
                            }
                        }

                        var label = ta.closest('label') || document.querySelector('label[for="' + ta.id + '"]');
                        if (!label && ta.parentElement) {
                            var prev = ta.previousElementSibling || ta.parentElement.previousElementSibling;
                            if (prev) {
                                var prevText = (prev.innerText || prev.textContent || '').toLowerCase();
                                for (var k = 0; k < keywords.length; k++) {
                                    if (prevText.indexOf(keywords[k].toLowerCase()) !== -1) return ta;
                                }
                            }
                            var parentText = (ta.parentElement.innerText || ta.parentElement.textContent || '').toLowerCase();
                            for (var k = 0; k < keywords.length; k++) {
                                if (parentText.indexOf(keywords[k].toLowerCase()) !== -1) return ta;
                            }
                        }
                        if (label) {
                            var lText = (label.innerText || label.textContent || '').toLowerCase();
                            for (var k = 0; k < keywords.length; k++) {
                                if (lText.indexOf(keywords[k].toLowerCase()) !== -1) return ta;
                            }
                        }
                    }

                    var inputs = Array.from(document.querySelectorAll('input[type="text"], input:not([type])'));
                    for (var j = 0; j < inputs.length; j++) {
                        var inp = inputs[j];
                        var p = (inp.getAttribute('placeholder') || '').toLowerCase();
                        var n = (inp.getAttribute('name') || '').toLowerCase();
                        var w = (inp.getAttribute('wire:model') || '').toLowerCase();
                        var idStr = (inp.id || '').toLowerCase();
                        for (var k = 0; k < keywords.length; k++) {
                            var kw = keywords[k].toLowerCase();
                            if (p.indexOf(kw) !== -1 || n.indexOf(kw) !== -1 || w.indexOf(kw) !== -1 || idStr.indexOf(kw) !== -1) {
                                return inp;
                            }
                        }
                    }
                    return null;
                }

                function tryFillActivity() {
                    var deskripsiEl = findField(['deskripsi kegiatan', 'masukkan deskripsi', 'deskripsi', 'uraian kegiatan', 'rincian kegiatan']);
                    var lokasiEl = findField(['lokasi kegiatan', 'masukkan lokasi', 'lokasi', 'tempat kegiatan', 'tempat pelaksanaan']);

                    var filledCount = 0;
                    if (deskripsiEl && deskripsiVal) {
                        if (setElValue(deskripsiEl, deskripsiVal)) filledCount++;
                    }
                    if (lokasiEl && lokasiVal) {
                        if (setElValue(lokasiEl, lokasiVal)) filledCount++;
                    }

                    if (filledCount > 0) return "SUCCESS_" + filledCount;
                    if (deskripsiEl || lokasiEl) return "FOUND_NOT_FILLED";
                    return "NOT_FOUND";
                }

                var res = tryFillActivity();
                if (res === "NOT_FOUND" || res === "FOUND_NOT_FILLED") {
                    var attempts = 0;
                    var timer = setInterval(function() {
                        attempts++;
                        var retryRes = tryFillActivity();
                        if (retryRes.indexOf("SUCCESS") === 0 || attempts >= 8) {
                            clearInterval(timer);
                        }
                    }, 400);
                }
                return res;
            })();
        """.trimIndent()

        view.evaluateJavascript(js) { res ->
            val result = res?.replace("\"", "") ?: ""
            if (notify) {
                when {
                    result.startsWith("SUCCESS") -> {
                        PortalSnack.show("Deskripsi & Lokasi kegiatan berhasil terisi!")
                    }
                    result == "FOUND_NOT_FILLED" -> {
                        PortalSnack.show("Kolom sudah terisi sebelumnya.")
                    }
                    else -> {
                        PortalSnack.show("Formulir kegiatan tidak ditemukan pada halaman ini")
                    }
                }
            }
        }
    }

    // Helper untuk langsung mengisi / mengganti kolom Lokasi Kegiatan pada formulir pelaporan e-PA
    fun fillLocationOnly(view: WebView?, lokasi: String) {
        if (view == null || lokasi.isBlank()) return
        val escLokasi = lokasi
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\r", "")
            .replace("\n", "\\n")

        val js = """
            (function() {
                var lokasiVal = '$escLokasi';
                function setElValue(el, val) {
                    if (!el || !val) return false;
                    try {
                        el.focus();
                        var proto = (el instanceof HTMLTextAreaElement) ? window.HTMLTextAreaElement.prototype : window.HTMLInputElement.prototype;
                        var setter = Object.getOwnPropertyDescriptor(proto, 'value')?.set;
                        if (setter) {
                            setter.call(el, val);
                        } else {
                            el.value = val;
                        }
                        el.dispatchEvent(new Event('input', { bubbles: true }));
                        el.dispatchEvent(new Event('change', { bubbles: true }));
                        el.dispatchEvent(new Event('blur', { bubbles: true }));
                        return true;
                    } catch(e) {
                        try {
                            el.value = val;
                            el.dispatchEvent(new Event('input', { bubbles: true }));
                            el.dispatchEvent(new Event('change', { bubbles: true }));
                            return true;
                        } catch(err) {
                            return false;
                        }
                    }
                }

                function findLocationField() {
                    var textareas = Array.from(document.querySelectorAll('textarea'));
                    for (var i = 0; i < textareas.length; i++) {
                        var ta = textareas[i];
                        var p = (ta.getAttribute('placeholder') || '').toLowerCase();
                        var n = (ta.getAttribute('name') || '').toLowerCase();
                        var w = (ta.getAttribute('wire:model') || ta.getAttribute('wire:model.defer') || ta.getAttribute('wire:model.lazy') || ta.getAttribute('wire:model.live') || '').toLowerCase();
                        var id = (ta.id || '').toLowerCase();
                        if (p.indexOf('lokasi') !== -1 || n.indexOf('lokasi') !== -1 || w.indexOf('lokasi') !== -1 || id.indexOf('lokasi') !== -1) {
                            return ta;
                        }
                        var parentText = (ta.parentElement ? ta.parentElement.innerText || '' : '').toLowerCase();
                        if (parentText.indexOf('lokasi') !== -1) return ta;
                    }
                    var inputs = Array.from(document.querySelectorAll('input[type="text"], input:not([type])'));
                    for (var j = 0; j < inputs.length; j++) {
                        var inp = inputs[j];
                        var p = (inp.getAttribute('placeholder') || '').toLowerCase();
                        var n = (inp.getAttribute('name') || '').toLowerCase();
                        var w = (inp.getAttribute('wire:model') || '').toLowerCase();
                        var idStr = (inp.id || '').toLowerCase();
                        if (p.indexOf('lokasi') !== -1 || n.indexOf('lokasi') !== -1 || w.indexOf('lokasi') !== -1 || idStr.indexOf('lokasi') !== -1) {
                            return inp;
                        }
                    }
                    return null;
                }

                var el = findLocationField();
                if (el) {
                    return setElValue(el, lokasiVal) ? "SUCCESS" : "FAIL";
                }
                return "NOT_FOUND";
            })();
        """.trimIndent()

        view.evaluateJavascript(js) { res ->
            val result = res?.replace("\"", "") ?: ""
            if (result == "SUCCESS") {
                PortalSnack.show("Lokasi formulir diubah ke: $lokasi")
            } else {
                PortalSnack.show("Lokasi aktif: $lokasi (akan otomatis diisi saat formulir dibuka)")
            }
        }
    }

    val selectLocation: (String) -> Unit = { loc ->
        autoLokasi = loc
        epaKegiatanPrefs.edit { putString("auto_lokasi", loc) }
        fillLocationOnly(webView, loc)
        injectLocationPickerScript(webView, savedLocationsList, savedDeskripsiList)
    }

    // Helper untuk mengaplikasikan konfigurasi viewport & User-Agent persis seperti Browser Via
    fun applyDesktopSettings(view: WebView, desktop: Boolean) {
        view.settings.apply {
            userAgentString = if (desktop) DESKTOP_USER_AGENT else VIA_BROWSER_USER_AGENT
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
        }
    }

    // Fungsi helper untuk toggle Desktop Mode secara INSTAN
    val toggleDesktopMode = {
        val newMode = !isDesktopMode
        isDesktopMode = newMode
        hasError = false
        webView?.let { view ->
            applyDesktopSettings(view, newMode)
            com.penagaya.util.WebTampilanLebar.atur(view, newMode)
            if (newMode) {
                view.evaluateJavascript(FORCE_LIGHT_THEME_SCRIPT, null)
            } else {
                // Reset ServiceWorker cache mode to default after manual clear
                ServiceWorkerController.getInstance().serviceWorkerWebSettings.setCacheMode(WebSettings.LOAD_DEFAULT)
                view.reload()
            }
        }
        val msg = if (newMode) "Mode Desktop Aktif" else "Mode Mobile Aktif"
        PortalSnack.show(msg)
    }

        // Fungsi helper untuk toggle Incognito Mode
        val toggleIncognitoMode = {
            val newMode = !isIncognitoMode
            isIncognitoMode = newMode
            hasError = false
            webView?.let { view ->
                val cookieManager = CookieManager.getInstance()
                cookieManager.removeAllCookies(null)
                view.clearCache(true)
                view.clearHistory()

                cookieManager.setAcceptCookie(true)
                cookieManager.setAcceptThirdPartyCookies(view, true)

                // Full cache clear for both modes (WebView cache, WebStorage, custom cache dir)
                view.clearCache(true)
                WebStorage.getInstance().deleteAllData()
                try {
                    val cacheDir = File(context.cacheDir, "epa_static_cache")
                    if (cacheDir.exists()) cacheDir.deleteRecursively()
                } catch (_: Exception) {}

                // Toggle mode and clear cache
                if (newMode) {
                    // Incognito mode: gunakan LOAD_DEFAULT selama sesi agar asset Livewire, prefetch, & AJAX update tidak drop
                    view.settings.cacheMode = WebSettings.LOAD_DEFAULT
                    ServiceWorkerController.getInstance().serviceWorkerWebSettings.setCacheMode(WebSettings.LOAD_DEFAULT)
                    view.settings.domStorageEnabled = true
                    @Suppress("DEPRECATION")
                    view.settings.databaseEnabled = true
                } else {
                    // Normal mode: enable caching and storage
                    view.settings.cacheMode = WebSettings.LOAD_DEFAULT
                    ServiceWorkerController.getInstance().serviceWorkerWebSettings.setCacheMode(WebSettings.LOAD_DEFAULT)
                    view.settings.domStorageEnabled = true
                    @Suppress("DEPRECATION")
                    view.settings.databaseEnabled = true
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    view.settings.forceDark = WebSettings.FORCE_DARK_OFF
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    view.settings.isAlgorithmicDarkeningAllowed = false
                }
                // Clear all caches and ServiceWorker storage
                view.clearCache(true)
                WebStorage.getInstance().deleteAllData()
                try {
                    val cacheDir = File(context.cacheDir, "epa_static_cache")
                    if (cacheDir.exists()) cacheDir.deleteRecursively()
                } catch (_: Exception) {}
                try {
                    val swDir = File(context.cacheDir, "app_webview/ServiceWorker")
                    if (swDir.exists()) swDir.deleteRecursively()
                } catch (_: Exception) {}
                view.reload()
            }
            val msg = if (newMode) "Mode Incognito (Penyamaran) Aktif" else "Mode Normal Aktif"
            PortalSnack.show(msg)
        }

// Fungsi helper untuk membersihkan cache
val clearBrowserCache = {
    hasError = false
    webView?.let { view ->
        view.clearCache(true)
        WebStorage.getInstance().deleteAllData()
        try {
            val cacheDir = File(context.cacheDir, "epa_static_cache")
            if (cacheDir.exists()) cacheDir.deleteRecursively()
        } catch (_: Exception) {}
        // Reset ServiceWorker cache mode to default after manual clear
        ServiceWorkerController.getInstance().serviceWorkerWebSettings.setCacheMode(WebSettings.LOAD_DEFAULT)
        // Clear ServiceWorker storage to ensure fresh state
        try {
            val swDir = File(context.cacheDir, "app_webview/ServiceWorker")
            if (swDir.exists()) swDir.deleteRecursively()
        } catch (_: Exception) {}
        view.reload()
        PortalSnack.show("Cache browser dan data lokal telah dibersihkan")
    }
}

    // Tangkap tombol back Android fisik dengan Dialog Konfirmasi Keluar
    var showExitAppDialog by remember { mutableStateOf(false) }

    var confirmClearCache by remember { mutableStateOf(false) }
    if (confirmClearCache) {
        PortalClearCacheDialog("e-PA", isDarkTheme, onConfirm = {
            confirmClearCache = false
            
                                        showMenu = false
                                        clearBrowserCache()
                                    
        }, onDismiss = { confirmClearCache = false })
    }
    // Kembali: mundur ke halaman web sebelumnya; di halaman pertama baru menawarkan keluar.
    BackHandler {
        if (webView?.canGoBack() == true) webView?.goBack() else showExitAppDialog = true
    }

    if (showExitAppDialog) {
        ModernExitDialog(
            isDarkTheme = isDarkTheme,
            webTitle = "e-PA",
            onDismiss = { showExitAppDialog = false },
            onConfirmExit = {
                showExitAppDialog = false
                onNavigateBack()
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        PortalHeader(
            title = "e-PA",
            isDark = isDarkTheme,
            isLoading = isLoading,
            progress = animatedProgress,
            menuOpen = showMenu,
            onBack = { if (webView?.canGoBack() == true) webView?.goBack() else showExitAppDialog = true },
            onMenu = { showMenu = true },
            onDismissMenu = { showMenu = false },
            accent = PortalAccents.Epa,
            applyStatusBarInset = true,
            mengambang = "epa"
        ) {
                PortalMenuAccount(savedUsername, isDarkTheme, onClick = {
                                        showMenu = false
                                        showAccountDialog = true
                                    })
                PortalMenuDivider(isDarkTheme)
                PortalQuickActions {
                    PortalQuickTile(androidx.compose.material.icons.Icons.Outlined.Refresh, "Muat ulang", isDarkTheme, onClick = {
                                                        showMenu = false
                                                        hasError = false
                                                        webView?.reload()
                                                    })
                    PortalQuickTile(androidx.compose.material.icons.Icons.Outlined.PictureAsPdf, "PDF", isDarkTheme, onClick = {
                                                        showMenu = false
                                                        saveWebPageAsPdf(context, webView)
                                                    })
                    PortalQuickTile(androidx.compose.material.icons.Icons.Outlined.Link, "Salin tautan", isDarkTheme, onClick = {
                                    showMenu = false
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    cb.setPrimaryClip(android.content.ClipData.newPlainText("e-PA URL", webView?.url ?: SIMPENAIS_URL))
                                    PortalSnack.show("Tautan disalin")
                                })
                }
                PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.ListAlt, "Template kegiatan", isDarkTheme, onClick = {
                                        showMenu = false
                                        showKegiatanTemplateDialog = true
                                    })
                PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.OpenInBrowser, "Buka di browser", isDarkTheme, onClick = {
                    showMenu = false
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webView?.url ?: SIMPENAIS_URL)))
                    } catch (e: Exception) {
                        PortalSnack.show("Tidak ada browser yang dapat membuka tautan ini")
                    }
                })
                PortalMenuDivider(isDarkTheme)
                PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.Computer, "Tampilan desktop", isDarkTheme, status = if (isDesktopMode) "Aktif" else "Mati", statusOn = isDesktopMode, onClick = {
                                        showMenu = false
                                        toggleDesktopMode()
                                    })
                PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.Shield, "Mode privat", isDarkTheme, status = if (isIncognitoMode) "Aktif" else "Mati", statusOn = isIncognitoMode, onClick = {
                                        showMenu = false
                                        toggleIncognitoMode()
                                    })
                PortalMenuDivider(isDarkTheme)
                PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.DeleteOutline, "Hapus cache", isDarkTheme, destructive = true, onClick = {
                    showMenu = false
                    confirmClearCache = true
                })
        }
        PortalOfflineStrip(visible = !isOnline && !hasError, isDark = isDarkTheme)

        // ── WebView ──
        Box(modifier = Modifier.fillMaxSize()) {
            // Muat ulang otomatis begitu internet tersambung kembali
            LaunchedEffect(isOnline) {
                if (isOnline && hasError) {
                    kotlinx.coroutines.delay(1200)
                    if (hasError) { hasError = false; webErrorCode = null; webView?.reload() }
                }
            }
            androidx.compose.runtime.key(webKey) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    com.penagaya.util.WebReliability.wrapPull(WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )

                        setLayerType(View.LAYER_TYPE_HARDWARE, null)

                        // Samakan background WebView dengan tema terang
                        setBackgroundColor(android.graphics.Color.WHITE)

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            @Suppress("DEPRECATION")
                            databaseEnabled = true
                            setSupportMultipleWindows(true)
                            javaScriptCanOpenWindowsAutomatically = true
                            mediaPlaybackRequiresUserGesture = false
                            allowFileAccess = true
                            allowContentAccess = true
                            loadsImagesAutomatically = true
                            blockNetworkImage = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                            // Matikan Force Dark & Algorithmic Darkening agar WebView tidak mengubah warna ke gelap
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                forceDark = WebSettings.FORCE_DARK_OFF
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                isAlgorithmicDarkeningAllowed = false
                            }
                            // Persis seperti Browser Via: gunakan LOAD_DEFAULT agar ringan, cepat, dan navigasi Livewire/AJAX tidak macet
                            cacheMode = WebSettings.LOAD_DEFAULT
                        }
                        // Configure ServiceWorker caching to match default settings
                        val swController = ServiceWorkerController.getInstance()
                        swController.serviceWorkerWebSettings.setCacheMode(WebSettings.LOAD_DEFAULT)

                        applyDesktopSettings(this, isDesktopMode)

                        // Dipasang sebelum halaman tampil supaya kartunya tidak sempat terlihat terpotong
                        runCatching {
                            if (androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.DOCUMENT_START_SCRIPT)) {
                                androidx.webkit.WebViewCompat.addDocumentStartJavaScript(this, EPA_LAYAR_PENDEK_SCRIPT, setOf("https://simpenais.kemenag.go.id"))
                                androidx.webkit.WebViewCompat.addDocumentStartJavaScript(this, com.penagaya.util.EpaLaciMenu.SKRIP, setOf("https://simpenais.kemenag.go.id"))
                            }
                        }

                        setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                            startUserDestinationDownload(url, userAgent, contentDisposition, mimetype)
                        }

                        class SimpenaisNativeBridge {

                            @android.webkit.JavascriptInterface
                            fun onBlobExtracted(base64Data: String, suggestedName: String) {
                                (context as? android.app.Activity)?.runOnUiThread {
                                    WebDownloadHelper.handlePendingBlobExtracted(
                                        context = context,
                                        base64Data = base64Data,
                                        suggestedName = suggestedName
                                    )
                                }
                            }

                            @android.webkit.JavascriptInterface
                            fun onBlobError(errorMessage: String) {
                                (context as? android.app.Activity)?.runOnUiThread {
                                    WebDownloadHelper.handlePendingBlobError(errorMessage)
                                }
                            }

                            @android.webkit.JavascriptInterface
                            fun saveCredentials(username: String, pass: String) {
                                val cleanUser = username.trim()
                                val cleanPass = pass.trim()
                                if (cleanUser.isNotEmpty() && cleanPass.isNotEmpty()) {
                                    epaPrefs.edit().putString("saved_username", cleanUser).putString("saved_password", cleanPass).apply()
                                    savedUsername = cleanUser
                                    savedPassword = cleanPass
                                    (context as? android.app.Activity)?.runOnUiThread {
                                        PortalSnack.show("Kredensial e-PA tersimpan otomatis")
                                    }
                                }
                            }

                            @android.webkit.JavascriptInterface
                            fun saveSelectedLocation(location: String) {
                                val clean = location.trim()
                                if (clean.isNotEmpty()) {
                                    (context as? android.app.Activity)?.runOnUiThread {
                                        autoLokasi = clean
                                        epaKegiatanPrefs.edit().putString("auto_lokasi", clean).apply()
                                        if (!savedLocationsList.contains(clean)) {
                                            val updated = (savedLocationsList + clean).distinct()
                                            saveLocationsList(updated)
                                        }
                                        PortalSnack.show("Tempat dipilih: $clean")
                                    }
                                }
                            }

                            @android.webkit.JavascriptInterface
                            fun openLocationManager() {
                                (context as? android.app.Activity)?.runOnUiThread {
                                    showLocationPickerDialog = true
                                }
                            }
                        }
                        val nativeBridge = SimpenaisNativeBridge()
                        addJavascriptInterface(nativeBridge, "SimpenaisNativeDownloader")
                        addJavascriptInterface(nativeBridge, "WebBlobBridge")
                        addJavascriptInterface(nativeBridge, "EpaFormBridge")
                        addJavascriptInterface(
                            WebDownloadHelper.WebPrintBridge(context, this, "Laporan_SIMPENAIS"),
                            "AndroidPrintBridge"
                        )

                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)
                        cookieManager.flush()

                        webViewClient = object : WebViewClient() {
                            // Mesin web Android mati (mis. memori penuh): buang WebView ini, buat yang baru, aplikasi tidak tertutup
                            override fun onRenderProcessGone(view: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
                                webView = null
                                webKey++
                                return com.penagaya.util.WebReliability.discard(view)
                            }

                            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                isLoading = true
                                hasError = false
                                val isLogin = url?.contains("/login", ignoreCase = true) == true
                                if (isLogin) {
                                    wasOnLoginPage = true
                                }
                                CookieManager.getInstance().flush()
                                view.evaluateJavascript(FORCE_LIGHT_THEME_SCRIPT, null)
                                view.evaluateJavascript(EPA_LAYAR_PENDEK_SCRIPT, null)
                                view.evaluateJavascript(com.penagaya.util.EpaLaciMenu.SKRIP, null)
                                view.evaluateJavascript(ACTION_DETAIL_FIX_SCRIPT, null)
                            }

                            override fun onPageCommitVisible(view: WebView, url: String) {
                                super.onPageCommitVisible(view, url)
                                CookieManager.getInstance().flush()
                                view.evaluateJavascript(FORCE_LIGHT_THEME_SCRIPT, null)
                                view.evaluateJavascript(EPA_LAYAR_PENDEK_SCRIPT, null)
                                view.evaluateJavascript(com.penagaya.util.EpaLaciMenu.SKRIP, null)
                                view.evaluateJavascript(ACTION_DETAIL_FIX_SCRIPT, null)
                            }

                            override fun onPageFinished(view: WebView, url: String?) {
                                super.onPageFinished(view, url)
                                isLoading = false
                                canGoBack = view.canGoBack()
                                canGoForward = view.canGoForward()
                                pageTitle = view.title ?: "e-PA"

                                val isLogin = url?.contains("/login", ignoreCase = true) == true
                                if (isLogin) {
                                    wasOnLoginPage = true
                                } else if (wasOnLoginPage) {
                                    // Pengguna baru saja login dan masuk ke area terautentikasi (Dashboard / Laporan)
                                    // Muat ulang sekali agar token CSRF dan sesi Laravel 100% tersinkronisasi bersih
                                    wasOnLoginPage = false
                                    CookieManager.getInstance().flush()
                                    view.reload()
                                    return
                                }

                                CookieManager.getInstance().flush()
                                view.evaluateJavascript(FORCE_LIGHT_THEME_SCRIPT, null)
                                view.evaluateJavascript(EPA_LAYAR_PENDEK_SCRIPT, null)
                                view.evaluateJavascript(com.penagaya.util.EpaLaciMenu.SKRIP, null)
                                view.evaluateJavascript(ACTION_DETAIL_FIX_SCRIPT, null)
                                view.evaluateJavascript(WebDownloadHelper.PRINT_INTERCEPTOR_SCRIPT, null)

                                com.penagaya.util.WebTampilanLebar.atur(view, isDesktopMode)

                                val currentUrl = url?.lowercase(Locale.getDefault()) ?: ""
                                val isNonLoginPage = currentUrl.contains("/laporan") ||
                                        currentUrl.contains("/kinerja") ||
                                        currentUrl.contains("/dashboard") ||
                                        currentUrl.contains("/kegiatan") ||
                                        currentUrl.contains("/profil")

                                if (!isNonLoginPage && (savedUsername.isNotEmpty() || savedPassword.isNotEmpty())) {
                                    autofillCredentials(view, savedUsername, savedPassword)
                                }

                                // Injeksi pilihan tempat & deskripsi langsung di formulir isian web e-PA
                                view.postDelayed({
                                    injectLocationPickerScript(view, savedLocationsList, savedDeskripsiList)
                                }, 500)
                            }

                            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                                super.doUpdateVisitedHistory(view, url, isReload)
                                canGoBack = view.canGoBack()
                                canGoForward = view.canGoForward()
                                val isLogin = url.contains("/login", ignoreCase = true)
                                if (isLogin) {
                                    wasOnLoginPage = true
                                } else if (wasOnLoginPage) {
                                    // Transisi SPA dari login ke halaman laporan/dashboard
                                    wasOnLoginPage = false
                                    CookieManager.getInstance().flush()
                                    view.reload()
                                }

                                // Pastikan bar pilihan tempat selalu aktif saat navigasi SPA
                                view.postDelayed({
                                    injectLocationPickerScript(view, savedLocationsList, savedDeskripsiList)
                                }, 600)
                            }

                            // Kode halaman sudah kedaluwarsa (419): halamannya dimuat ulang sendiri, dan jangan sampai memakai salinan lama
                            override fun onReceivedHttpError(view: WebView?, request: WebResourceRequest?, errorResponse: android.webkit.WebResourceResponse?) {
                                super.onReceivedHttpError(view, request, errorResponse)
                                if (errorResponse?.statusCode == 419) view?.clearCache(true)
                            }

                            @SuppressLint("WebViewClientOnReceivedSslError")
                            override fun onReceivedSslError(
                                view: WebView?,
                                handler: SslErrorHandler?,
                                error: SslError?
                            ) {
                                handler?.proceed()
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                super.onReceivedError(view, request, error)
                                if (request?.isForMainFrame == true) {
                                    hasError = true
                                    webErrorCode = error?.errorCode
                                    isLoading = false
                                }
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: WebResourceRequest
                            ): Boolean {
                                val url = request.url.toString()
                                if (url.startsWith("blob:") || url.startsWith("data:") || WebDownloadHelper.isDownloadableUrl(url)) {
                                    startUserDestinationDownload(
                                        url,
                                        view.settings.userAgentString,
                                        null,
                                        null
                                    )
                                    return true
                                }
                                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, request.url)
                                        context.startActivity(intent)
                                        return true
                                    } catch (_: Exception) {
                                        return true
                                    }
                                }
                                return false
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView, newProgress: Int) {
                                super.onProgressChanged(view, newProgress)
                                loadingProgress = newProgress / 100f
                                if (newProgress >= 15) {
                                    view.evaluateJavascript(FORCE_LIGHT_THEME_SCRIPT, null)
                                    view.evaluateJavascript(ACTION_DETAIL_FIX_SCRIPT, null)
                                    view.evaluateJavascript(WebDownloadHelper.PRINT_INTERCEPTOR_SCRIPT, null)
                                }
                                if (newProgress == 100) {
                                    isLoading = false
                                    CookieManager.getInstance().flush()
                                    view.evaluateJavascript(FORCE_LIGHT_THEME_SCRIPT, null)
                                    view.evaluateJavascript(ACTION_DETAIL_FIX_SCRIPT, null)
                                    view.evaluateJavascript(WebDownloadHelper.PRINT_INTERCEPTOR_SCRIPT, null)
                                    view.postDelayed({
                                        injectLocationPickerScript(view, savedLocationsList, savedDeskripsiList)
                                    }, 400)
                                }
                            }

                            override fun onReceivedTitle(view: WebView, title: String?) {
                                super.onReceivedTitle(view, title)
                                pageTitle = title ?: "e-PA"
                            }

                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: android.os.Message?
                            ): Boolean {
                                if (view == null || resultMsg == null) return false
                                // Tangkap URL jendela baru / pop-up lalu buka langsung di WebView utama tanpa freeze
                                val newWebView = WebView(view.context).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    addJavascriptInterface(
                                        WebDownloadHelper.WebPrintBridge(context, this, "Laporan_SIMPENAIS"),
                                        "AndroidPrintBridge"
                                    )
                                    setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                                        startUserDestinationDownload(url, userAgent, contentDisposition, mimetype)
                                    }
                                    webViewClient = object : WebViewClient() {
                                        override fun onRenderProcessGone(view: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean =
                                            com.penagaya.util.WebReliability.discard(view) // jangan ikut menutup aplikasi

                                        override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest): Boolean {
                                            val targetUrl = request.url.toString()
                                            if (WebDownloadHelper.isDownloadableUrl(targetUrl) || targetUrl.startsWith("blob:") || targetUrl.startsWith("data:")) {
                                                startUserDestinationDownload(
                                                    targetUrl,
                                                    view.settings.userAgentString,
                                                    null,
                                                    null
                                                )
                                                return true
                                            }
                                            view.loadUrl(targetUrl)
                                            return true
                                        }

                                        override fun onPageFinished(v: WebView?, url: String?) {
                                            super.onPageFinished(v, url)
                                            v?.evaluateJavascript(WebDownloadHelper.PRINT_INTERCEPTOR_SCRIPT, null)
                                        }
                                    }
                                }
                                val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
                                transport.webView = newWebView
                                resultMsg.sendToTarget()
                                return true
                            }

                            override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                                result?.confirm()
                                return true
                            }

                            override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                                result?.confirm()
                                return true
                            }

                            override fun onJsPrompt(view: WebView?, url: String?, message: String?, defaultValue: String?, result: JsPromptResult?): Boolean {
                                result?.confirm(defaultValue ?: "")
                                return true
                            }

                            override fun onGeolocationPermissionsShowPrompt(
                                origin: String?,
                                callback: GeolocationPermissions.Callback?
                            ) {
                                callback?.invoke(origin, true, false)
                            }

                            override fun onShowFileChooser(
                                webView: WebView?,
                                filePathCallbackParam: ValueCallback<Array<Uri>>?,
                                fileChooserParams: FileChooserParams?
                            ): Boolean {
                                // Membatalkan callback sebelumnya jika ada agar tidak menggantung
                                filePathCallback?.onReceiveValue(null)
                                filePathCallback = filePathCallbackParam

                                try {
                                    val intent = WebDownloadHelper.createFileChooserIntent(fileChooserParams)
                                    fileChooserLauncher.launch(intent)
                                    return true
                                } catch (e: Exception) {
                                    filePathCallback?.onReceiveValue(null)
                                    filePathCallback = null
                                    PortalSnack.show("Gagal membuka pemilih berkas: ${e.message}")
                                    return false
                                }
                            }
                        }

                        webView = this
                        com.penagaya.util.SesiPortal.bukaSegar(this, SIMPENAIS_URL)
                    })
                }
            )
            }

            // ── Splash / Loading overlay: menutupi WebView saat halaman belum siap ──
            // Catatan: Box tidak butuh ColumnScope, gunakan if biasa
            if (isLoading && !hasError) {
                // Animasi float naik-turun untuk ikon kopi
                val coffeeFloat by animateFloatAsState(
                    targetValue = if (isLoading) -12f else 0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(
                            durationMillis = 900,
                            easing = FastOutSlowInEasing
                        ),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "coffeeFloat"
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (isDarkTheme) Color(0xFF121212)
                            else Color(0xFFF5F5F5)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Ikon kopi dengan animasi float naik-turun
                        Box(modifier = Modifier.offset(y = coffeeFloat.dp)) {
                            Text(
                                text = "\u2615",
                                fontSize = 64.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Sampun ngopi, Dulur?",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDarkTheme) Color.White
                                    else primaryColor
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Mohon tunggu sebentar...",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = if (isDarkTheme) Color.White.copy(alpha = 0.5f)
                                    else primaryColor.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            // UI Error / Retry jika terjadi kegagalan jaringan
            if (hasError) {
                PortalErrorScreen(
                    portalName = "e-PA",
                    message = com.penagaya.util.WebReliability.errorMessage(webErrorCode, isOnline),
                    isOffline = !isOnline,
                    isDark = isDarkTheme,
                    onRetry = { hasError = false; webErrorCode = null; webView?.reload() }
                )
            }

        
            PortalFillAccountButton(
                visible = savedUsername.isNotBlank() && !isLoading && !hasError && isPortalLoginUrl(remember(isLoading) { webView?.url }),
                isDark = isDarkTheme, accent = PortalAccents.Epa, mengambang = "epa",
                modifier = Modifier.align(if (lanskap()) Alignment.BottomStart else Alignment.BottomCenter)
            ) { autofillCredentials(webView, savedUsername, savedPassword, showToastIfEmpty = true) }
            PortalSnackHost(isDarkTheme, Modifier.align(Alignment.BottomCenter))
        }
    }

    // Dialog Kelola Akun e-PA (Simpan Username & Password) - Modern Flat 2D Redesign
    if (showAccountDialog) {
        PortalAccountDialog(
            portalName = "e-PA",
            initialUser = savedUsername,
            initialPassword = savedPassword,
            isDark = isDarkTheme,
            onDismiss = { showAccountDialog = false },
            onSave = { u, p -> 
                                    epaPrefs.edit {
                                        putString("saved_username", u)
                                        putString("saved_password", p)
                                    }
                                    savedUsername = u
                                    savedPassword = p
                                    showAccountDialog = false
                                    PortalSnack.show("Akun e-PA berhasil disimpan di perangkat")
                                 },
            onSaveAndFill = { u, p -> 
                                if (u.isNotBlank() || p.isNotBlank()) {
                                    epaPrefs.edit {
                                        putString("saved_username", u)
                                        putString("saved_password", p)
                                    }
                                    savedUsername = u
                                    savedPassword = p
                                    autofillCredentials(webView, u, p, showToastIfEmpty = true)
                                    showAccountDialog = false
                                    PortalSnack.show("Mencoba mengisi otomatis ke form...")
                                } else {
                                    PortalSnack.show("Masukkan Username atau Password terlebih dahulu")
                                }
                             },
            onDelete = { 
                                        epaPrefs.edit { clear() }
                                        savedUsername = ""
                                        savedPassword = ""
                                        
                                        
                                        showAccountDialog = false
                                        PortalSnack.show("Akun e-PA berhasil dihapus")
                                     }
        )
    }

    // Dialog Pengaturan Template Kegiatan e-PA (Deskripsi & Lokasi Otomatis)
    if (showKegiatanTemplateDialog) {
        EpaTemplateSheet(
            deskripsiList = savedDeskripsiList,
            lokasiList = savedLocationsList,
            parseDeskripsi = { parseDeskripsiItem(it) },
            isDark = isDarkTheme,
            onSaveDeskripsi = saveDeskripsiList,
            onSaveLokasi = saveLocationsList,
            onDone = {
                showKegiatanTemplateDialog = false
                injectLocationPickerScript(webView, savedLocationsList, savedDeskripsiList)
            }
        )
    }

    // Dialog Pemilih Lokasi Kegiatan Cepat (Multi-tempat)
    if (showLocationPickerDialog) {
        EpaLocationSheet(
            locations = savedLocationsList,
            selected = autoLokasi,
            isDark = isDarkTheme,
            onPick = { loc -> selectLocation(loc); showLocationPickerDialog = false },
            onAddAndPick = { t ->
                saveLocationsList((savedLocationsList + t).distinct())
                selectLocation(t)
                showLocationPickerDialog = false
            },
            onDelete = { loc -> 
                                                    val updated = savedLocationsList.filter { it != loc }
                                                    saveLocationsList(updated)
                                                    if (autoLokasi == loc) {
                                                        val nextLoc = updated.firstOrNull() ?: ""
                                                        autoLokasi = nextLoc
                                                        epaKegiatanPrefs.edit { putString("auto_lokasi", nextLoc) }
                                                        fillLocationOnly(webView, nextLoc)
                                                    }
                                                 },
            onFromProfile = {
                                    coroutineScope.launch {
                                        try {
                                            val profile = PenagayaDatabase.getDatabase(context).userProfileDao().getUserProfile().firstOrNull()
                                            val loc = profile?.lokasi?.trim() ?: ""
                                            if (loc.isNotBlank()) {
                                                val updated = (savedLocationsList + loc).distinct()
                                                saveLocationsList(updated)
                                                selectLocation(loc)
                                                showLocationPickerDialog = false
                                            } else {
                                                PortalSnack.show("Lokasi di profil Anda masih kosong")
                                            }
                                        } catch (e: Exception) {
                                            PortalSnack.show("Gagal mengambil profil: ${e.message}")
                                        }
                                    }
                                },
            onDismiss = { showLocationPickerDialog = false }
        )
    }
    }
}
