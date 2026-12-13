package com.penagaya.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.penagaya.util.ResponsiveUtils

/**
 * AdaptiveNavigationLayout
 * 
 * Layout pembungkus yang secara otomatis mendeteksi ukuran perangkat.
 * Di layar standar (HP), ia akan menempatkan navigasi di bawah (Bottom Bar).
 * Di layar besar (Tablet / Foldable Expanded), ia akan menggunakan bilah navigasi
 * di sisi kiri (Navigation Rail).
 */
@Composable
fun AdaptiveNavigationLayout(
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit,
    navRail: @Composable () -> Unit,
    topBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val isTablet = ResponsiveUtils.isTablet()
    
    if (isTablet) {
        // Mode Tablet / Foldable / Expanded
        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = topBar,
            floatingActionButton = floatingActionButton,
            bottomBar = {} // Kosong karena kita pakai NavRail
        ) { paddingValues ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Navigation Rail di sebelah kiri
                navRail()
                
                // Konten utama menempati sisa ruang
                Box(modifier = Modifier.weight(1f)) {
                    content(PaddingValues())
                }
            }
        }
    } else {
        // Mode Smartphone Biasa
        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = topBar,
            floatingActionButton = floatingActionButton,
            bottomBar = bottomBar
        ) { paddingValues ->
            content(paddingValues)
        }
    }
}
