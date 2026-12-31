package com.penagaya.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/**
 * Pengganti DropdownMenu untuk menu titik tiga di portal web.
 *
 * DropdownMenu bawaan Material3 menggeser menu yang panjang ke atas sampai
 * menutupi tombol pemicunya. Menu ini SELALU dibuka tepat di bawah tombol,
 * rata kanan dengan tombol, dan tingginya dibatasi sisa layar di bawah tombol
 * (isinya bisa digulir). Tombol titik tiga tetap terlihat; mengetuk di luar
 * menu (termasuk tombol itu) menutup menu.
 */
@Composable
fun AnchoredDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraSmall,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 8.dp,
    border: BorderStroke? = null,
    /** Dibuka di samping tombol dan boleh setinggi layar; untuk tombol mengambang di layar yang pendek. */
    diSamping: Boolean = false,
    /** Menu hampir selebar layar: ditaruh di tengah, jarak kiri dan kanannya sama. */
    diTengah: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    val density = LocalDensity.current
    var maxHeightPx by remember { mutableIntStateOf(0) }
    // Ruang di sekeliling menu di dalam jendela popup, supaya bayangan menu tidak terpotong kotak
    // (jendela popup memotong semua yang digambar di luar batasnya).
    // Bawah dan samping diberi ruang penuh (bayangan jatuh ke bawah); atas hanya sedikit agar tidak menutupi tombol titik tiga.
    val shadowRoom = if (diTengah) 8.dp else 24.dp
    val shadowRoomTop = 4.dp
    val provider = remember(density, diSamping, diTengah) {
        val gap = with(density) { 6.dp.roundToPx() }
        val edge = with(density) { 8.dp.roundToPx() }
        val room = with(density) { shadowRoom.roundToPx() }
        val roomTop = with(density) { shadowRoomTop.roundToPx() }
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                if (diSamping) {
                    val tersedia = (windowSize.height - edge * 2).coerceAtLeast(edge * 20)
                    if (tersedia != maxHeightPx) maxHeightPx = tersedia
                    val mw = popupContentSize.width - room * 2; val mh = popupContentSize.height - room - roomTop
                    val kanan = anchorBounds.center.x < windowSize.width / 2
                    val mx = (if (kanan) anchorBounds.right + gap else anchorBounds.left - gap - mw).coerceIn(edge, (windowSize.width - mw - edge).coerceAtLeast(edge))
                    val my = (anchorBounds.bottom - mh).coerceIn(edge, (windowSize.height - mh - edge).coerceAtLeast(edge))
                    return IntOffset(mx - room, my - roomTop)
                }
                // Posisi dihitung untuk menunya sendiri (tanpa ruang bayangan), lalu digeser sebesar ruang itu
                val top = anchorBounds.bottom + gap
                val available = (windowSize.height - top - edge - room).coerceAtLeast(edge * 20)
                if (available != maxHeightPx) maxHeightPx = available
                val menuWidth = popupContentSize.width - room * 2
                val maxX = (windowSize.width - menuWidth - edge).coerceAtLeast(edge)
                val x = if (diTengah && menuWidth + edge * 6 > windowSize.width) (windowSize.width - menuWidth) / 2 else (anchorBounds.right - menuWidth).coerceIn(edge, maxX)
                return IntOffset(x - room, top - roomTop)
            }
        }
    }
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        val cap = if (maxHeightPx > 0) with(density) { maxHeightPx.toDp() } else Dp.Unspecified
        Surface(
            modifier = Modifier.padding(start = shadowRoom, end = shadowRoom, bottom = shadowRoom, top = shadowRoomTop).then(modifier).heightIn(max = cap),
            shape = shape,
            color = containerColor,
            tonalElevation = tonalElevation,
            shadowElevation = shadowElevation,
            border = border,
        ) {
            Column(
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .verticalScroll(rememberScrollState()),
                content = content,
            )
        }
    }
}
