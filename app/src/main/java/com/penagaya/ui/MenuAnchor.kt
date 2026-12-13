package com.penagaya.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

/**
 * Menjaga DropdownMenu yang panjang tetap muncul DI BAWAH tombol pemicunya.
 *
 * Material3 menggeser menu ke atas (menutupi tombol titik tiga) bila tingginya
 * tidak muat di bawah tombol. Dengan membatasi tinggi menu ke ruang yang
 * tersisa di bawah tombol, menu selalu muncul di bawah dan isinya bisa digulir,
 * sehingga tombol titik tiga tetap terlihat dan bisa ditekan untuk menutup.
 */
@Stable
class MenuAnchorState {
    var bottomPx by mutableFloatStateOf(0f)
}

@Composable
fun rememberMenuAnchor(): MenuAnchorState = remember { MenuAnchorState() }

fun Modifier.menuAnchor(state: MenuAnchorState): Modifier =
    onGloballyPositioned { state.bottomPx = it.boundsInWindow().bottom }

@Composable
fun Modifier.belowAnchor(state: MenuAnchorState): Modifier {
    val density = LocalDensity.current
    val windowHeight = LocalView.current.rootView.height
    val navBottom = WindowInsets.navigationBars.getBottom(density)
    if (state.bottomPx <= 0f || windowHeight <= 0) return this
    // 48dp = margin vertikal bawaan posisi DropdownMenu Material3, +8dp cadangan.
    val margin = with(density) { 56.dp.toPx() }
    val minHeight = with(density) { 220.dp.toPx() }
    val available = (windowHeight - navBottom - state.bottomPx - margin).coerceAtLeast(minHeight)
    return heightIn(max = with(density) { available.toDp() })
}
