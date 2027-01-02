package com.penagaya.ui

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.ViewCompat
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val TOMBOL = 48.dp
private val JARAK = 4.dp
private const val REDUP = 0.42f

/** Portal ini sedang memakai tombol mengambang (HP mendatar), bukan header di atas. */
@Composable
internal fun tombolPortalMengambang(kunci: String?): Boolean = kunci != null && lanskapPendek()

/**
 * Pengganti header portal saat HP mendatar: tombol kembali dan menu mengambang di kiri bawah, sehingga halaman memakai
 * seluruh layar. Memudar bila tidak disentuh; ditahan lalu digeser untuk memindahkannya. Letaknya diingat per portal ([kunci]).
 *
 * Tingginya nol di dalam Column portal: tombol digambar di atas halaman, dan sentuhan di luar tombol tetap diterima halaman.
 */
@Composable
internal fun PortalTombolMengambang(
    kunci: String, isDark: Boolean, isLoading: Boolean, progress: Float, menuOpen: Boolean,
    onBack: () -> Unit, onMenu: () -> Unit, onDismissMenu: () -> Unit, accent: PortalAccent, menu: @Composable () -> Unit
) {
    val prefs = LocalContext.current.getSharedPreferences("portal_tombol", Context.MODE_PRIVATE)
    val density = LocalDensity.current; val getar = LocalHapticFeedback.current; val view = LocalView.current
    // Letak disimpan sebagai bagian (0..1) dari ruang yang ada, jadi tetap wajar bila ukuran layar berubah
    var letak by remember(kunci) {
        mutableStateOf(if (prefs.contains("${kunci}_x")) Offset(prefs.getFloat("${kunci}_x", 0f), prefs.getFloat("${kunci}_y", 1f)) else null)
    }
    var digeser by remember { mutableStateOf(false) }
    var sentuhan by remember { mutableIntStateOf(0) }
    var redup by remember { mutableStateOf(false) }
    LaunchedEffect(sentuhan, menuOpen, digeser) { redup = false; if (!menuOpen && !digeser) { delay(4000); redup = true } }
    LaunchedEffect(kunci) {
        if (!prefs.getBoolean("petunjuk", false)) {
            delay(1500); PortalSnack.show("Tahan lalu geser tombol untuk memindahkannya"); prefs.edit().putBoolean("petunjuk", true).apply()
        }
    }
    val alfa by animateFloatAsState(if (redup) REDUP else 1f, tween(if (redup) 600 else 120), label = "redup")
    val skala by animateFloatAsState(if (digeser) 1.12f else 1f, label = "skala")

    BoxWithConstraints(
        Modifier.zIndex(10f).layout { m, c ->
            val p = m.measure(Constraints.fixed(c.maxWidth, if (c.hasBoundedHeight) c.maxHeight else c.maxWidth))
            layout(c.maxWidth, 0) { p.place(0, 0) }
        }
    ) {
        val lebar = with(density) { TOMBOL.toPx() }; val tinggi = with(density) { (TOMBOL * 2 + JARAK).toPx() }
        val ruangX = (constraints.maxWidth - lebar).coerceAtLeast(1f); val ruangY = (constraints.maxHeight - tinggi).coerceAtLeast(1f)
        val tepi = with(density) { 6.dp.toPx() }
        // Letak awal: kiri bawah, menepi bila di situ ada lubang kamera
        val awal = remember(ruangX, ruangY, view) {
            var x = tepi; val y = (ruangY - tepi).coerceAtLeast(0f)
            ViewCompat.getRootWindowInsets(view)?.displayCutout?.boundingRects?.forEach { r ->
                if (r.left < x + lebar + tepi && r.right > x - tepi && r.top < y + tinggi && r.bottom > y && r.right < constraints.maxWidth / 2) x = r.right + tepi
            }
            Offset((x / ruangX).coerceIn(0f, 1f), y / ruangY)
        }
        val kini = letak ?: awal

        if (isLoading) {
            val p = if (progress > 1f) progress / 100f else progress
            LinearProgressIndicator(
                progress = { p.coerceIn(0.05f, 1f) }, color = accent.fg(isDark), trackColor = Color.Transparent, drawStopIndicator = {},
                modifier = Modifier.fillMaxWidth().height(2.dp).semantics { contentDescription = "Memuat halaman" }
            )
        }
        Column(
            Modifier
                .offset { IntOffset((kini.x * ruangX).roundToInt(), (kini.y * ruangY).roundToInt()) }
                .graphicsLayer { alpha = alfa; scaleX = skala; scaleY = skala; clip = false }
                .pointerInput(Unit) {
                    awaitPointerEventScope { while (true) { if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) sentuhan++ } }
                }
                .pointerInput(ruangX, ruangY, awal) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { digeser = true; getar.performHapticFeedback(HapticFeedbackType.LongPress) },
                        onDragEnd = { digeser = false; letak?.let { prefs.edit().putFloat("${kunci}_x", it.x).putFloat("${kunci}_y", it.y).apply() } },
                        onDragCancel = { digeser = false }
                    ) { ubah, d ->
                        ubah.consume()
                        val l = letak ?: awal // dibaca langsung: beberapa gerakan bisa datang sebelum layar sempat digambar ulang
                        letak = Offset((l.x + d.x / ruangX).coerceIn(0f, 1f), (l.y + d.y / ruangY).coerceIn(0f, 1f))
                    }
                }
        ) {
            Tombol(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali", isDark, Pc.text(isDark), onBack)
            Spacer(Modifier.height(JARAK))
            Box {
                Tombol(Icons.Outlined.GridView, "Menu lainnya", isDark, if (menuOpen) accent.fg(isDark) else Pc.text(isDark), onMenu)
                AnchoredDropdownMenu(
                    expanded = menuOpen, onDismissRequest = onDismissMenu, diSamping = true, modifier = Modifier.width(276.dp),
                    containerColor = Pc.bg(isDark), shadowElevation = 12.dp, shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, Pc.line(isDark))
                ) { Spacer(Modifier.height(6.dp)); menu(); Spacer(Modifier.height(6.dp)) }
            }
        }
    }
}

@Composable
private fun Tombol(ikon: ImageVector, nama: String, isDark: Boolean, warna: Color, onClick: () -> Unit) {
    val sentuh = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(Modifier.size(TOMBOL).clickable(sentuh, null, role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(44.dp).shadow(4.dp, CircleShape).background(Pc.bg(isDark), CircleShape).border(1.dp, if (isDark) Color(0xFF3A434B) else Color(0xFFAEB8C1), CircleShape).clip(CircleShape).indication(sentuh, androidx.compose.foundation.LocalIndication.current),
            contentAlignment = Alignment.Center
        ) { Icon(ikon, contentDescription = nama, tint = warna, modifier = Modifier.size(23.dp)) }
    }
}
