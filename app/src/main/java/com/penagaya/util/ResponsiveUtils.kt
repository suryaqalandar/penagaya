package com.penagaya.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Utility class untuk membantu dengan responsivitas aplikasi
 */
object ResponsiveUtils {
    
    /**
     * Mendapatkan ukuran layar saat ini
     */
    @Composable
    fun getScreenSize(): ScreenSize {
        val configuration = LocalConfiguration.current
        val screenWidth = configuration.screenWidthDp
        
        return when {
            screenWidth < 360 -> ScreenSize.SMALL
            screenWidth < 600 -> ScreenSize.MEDIUM
            screenWidth < 840 -> ScreenSize.LARGE
            else -> ScreenSize.EXPANDED
        }
    }
    
    /**
     * Memeriksa apakah layar saat ini adalah tablet / foldable (layar besar)
     */
    @Composable
    fun isTablet(): Boolean {
        return LocalConfiguration.current.screenWidthDp >= 600
    }
    
    /**
     * Mendapatkan tinggi layar saat ini
     */
    @Composable
    fun getScreenHeight(): ScreenHeight {
        val configuration = LocalConfiguration.current
        val screenHeight = configuration.screenHeightDp
        
        return when {
            screenHeight < 640 -> ScreenHeight.SHORT
            else -> ScreenHeight.TALL
        }
    }
    
    /**
     * Mendapatkan padding yang sesuai dengan ukuran layar
     */
    @Composable
    fun getResponsivePadding(): ResponsivePadding {
        val screenSize = getScreenSize()
        val screenHeight = getScreenHeight()
        
        return ResponsivePadding(
            horizontal = when (screenSize) {
                ScreenSize.SMALL -> 12.dp
                ScreenSize.MEDIUM -> 16.dp
                ScreenSize.LARGE -> 20.dp
                ScreenSize.EXPANDED -> 32.dp
            },
            vertical = when (screenHeight) {
                ScreenHeight.SHORT -> 8.dp
                ScreenHeight.TALL -> 12.dp
            }
        )
    }
    
    /**
     * Mendapatkan ukuran teks yang sesuai dengan ukuran layar
     */
    @Composable
    fun getResponsiveTextSize(): ResponsiveTextSize {
        val screenSize = getScreenSize()
        val screenHeight = getScreenHeight()
        
        return ResponsiveTextSize(
            small = when (screenSize) {
                ScreenSize.SMALL -> 11.sp
                ScreenSize.MEDIUM -> 12.sp
                ScreenSize.LARGE -> 13.sp
                ScreenSize.EXPANDED -> 14.sp
            },
            medium = when (screenSize) {
                ScreenSize.SMALL -> 12.sp
                ScreenSize.MEDIUM -> 14.sp
                ScreenSize.LARGE -> 16.sp
                ScreenSize.EXPANDED -> 18.sp
            },
            large = when (screenSize) {
                ScreenSize.SMALL -> 14.sp
                ScreenSize.MEDIUM -> 16.sp
                ScreenSize.LARGE -> 18.sp
                ScreenSize.EXPANDED -> 22.sp
            },
            xlarge = when (screenSize) {
                ScreenSize.SMALL -> 16.sp
                ScreenSize.MEDIUM -> 18.sp
                ScreenSize.LARGE -> 20.sp
                ScreenSize.EXPANDED -> 26.sp
            }
        )
    }
    
    /**
     * Mendapatkan ukuran tombol yang sesuai dengan ukuran layar
     */
    @Composable
    fun getResponsiveButtonSize(): ResponsiveButtonSize {
        val screenSize = getScreenSize()
        val screenHeight = getScreenHeight()
        
        return ResponsiveButtonSize(
            height = when (screenHeight) {
                ScreenHeight.SHORT -> when (screenSize) {
                    ScreenSize.SMALL -> 36.dp
                    ScreenSize.MEDIUM -> 40.dp
                    ScreenSize.LARGE -> 44.dp
                    ScreenSize.EXPANDED -> 48.dp
                }
                ScreenHeight.TALL -> when (screenSize) {
                    ScreenSize.SMALL -> 40.dp
                    ScreenSize.MEDIUM -> 44.dp
                    ScreenSize.LARGE -> 48.dp
                    ScreenSize.EXPANDED -> 56.dp
                }
            },
            iconSize = when (screenSize) {
                ScreenSize.SMALL -> 22.dp
                ScreenSize.MEDIUM -> 24.dp
                ScreenSize.LARGE -> 26.dp
                ScreenSize.EXPANDED -> 32.dp
            }
        )
    }
    
    /**
     * Mendapatkan ukuran foto profil yang sesuai dengan ukuran layar
     */
    @Composable
    fun getResponsiveProfileImageSize(): ResponsiveProfileImageSize {
        val screenSize = getScreenSize()
        
        return ResponsiveProfileImageSize(
            small = when (screenSize) {
                ScreenSize.SMALL -> 56.dp
                ScreenSize.MEDIUM -> 64.dp
                ScreenSize.LARGE -> 74.dp
                ScreenSize.EXPANDED -> 88.dp
            },
            medium = when (screenSize) {
                ScreenSize.SMALL -> 64.dp
                ScreenSize.MEDIUM -> 72.dp
                ScreenSize.LARGE -> 82.dp
                ScreenSize.EXPANDED -> 96.dp
            },
            large = when (screenSize) {
                ScreenSize.SMALL -> 72.dp
                ScreenSize.MEDIUM -> 80.dp
                ScreenSize.LARGE -> 92.dp
                ScreenSize.EXPANDED -> 108.dp
            }
        )
    }
}

/**
 * Enum untuk ukuran layar
 */
enum class ScreenSize {
    SMALL, MEDIUM, LARGE, EXPANDED
}

/**
 * Enum untuk tinggi layar
 */
enum class ScreenHeight {
    SHORT, TALL
}

/**
 * Data class untuk padding responsif
 */
data class ResponsivePadding(
    val horizontal: androidx.compose.ui.unit.Dp,
    val vertical: androidx.compose.ui.unit.Dp
)

/**
 * Data class untuk ukuran teks responsif
 */
data class ResponsiveTextSize(
    val small: androidx.compose.ui.unit.TextUnit,
    val medium: androidx.compose.ui.unit.TextUnit,
    val large: androidx.compose.ui.unit.TextUnit,
    val xlarge: androidx.compose.ui.unit.TextUnit
)

/**
 * Data class untuk ukuran tombol responsif
 */
data class ResponsiveButtonSize(
    val height: androidx.compose.ui.unit.Dp,
    val iconSize: androidx.compose.ui.unit.Dp
)

/**
 * Data class untuk ukuran foto profil responsif
 */
data class ResponsiveProfileImageSize(
    val small: androidx.compose.ui.unit.Dp,
    val medium: androidx.compose.ui.unit.Dp,
    val large: androidx.compose.ui.unit.Dp
) 