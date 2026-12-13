package com.penagaya.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp

/**
 * Utility untuk dimensi responsif yang lebih baik
 */
object ResponsiveDimensUtil {
    
    /**
     * Mendapatkan dimensi yang sesuai dengan ukuran layar
     */
    @Composable
    fun getResponsiveDimens(): ResponsiveDimens {
        val configuration = LocalConfiguration.current
        val screenWidth = configuration.screenWidthDp
        val screenHeight = configuration.screenHeightDp
        
        return ResponsiveDimens(
            // Spacing
            spacingSmall = when {
                screenWidth < 320 -> 4.dp
                screenWidth < 480 -> 6.dp
                else -> 8.dp
            },
            spacingMedium = when {
                screenWidth < 320 -> 8.dp
                screenWidth < 480 -> 12.dp
                else -> 16.dp
            },
            spacingLarge = when {
                screenWidth < 320 -> 12.dp
                screenWidth < 480 -> 16.dp
                else -> 20.dp
            },
            
            // Border radius
            borderRadiusSmall = when {
                screenWidth < 320 -> 8.dp
                screenWidth < 480 -> 10.dp
                else -> 12.dp
            },
            borderRadiusMedium = when {
                screenWidth < 320 -> 12.dp
                screenWidth < 480 -> 14.dp
                else -> 16.dp
            },
            borderRadiusLarge = when {
                screenWidth < 320 -> 16.dp
                screenWidth < 480 -> 18.dp
                else -> 20.dp
            },
            
            // Icon sizes
            iconSizeSmall = when {
                screenWidth < 320 -> 18.dp
                screenWidth < 480 -> 20.dp
                else -> 22.dp
            },
            iconSizeMedium = when {
                screenWidth < 320 -> 22.dp
                screenWidth < 480 -> 24.dp
                else -> 26.dp
            },
            iconSizeLarge = when {
                screenWidth < 320 -> 26.dp
                screenWidth < 480 -> 28.dp
                else -> 30.dp
            },
            
            // Button heights
            buttonHeightSmall = when {
                screenHeight < 640 -> when {
                    screenWidth < 320 -> 32.dp
                    screenWidth < 480 -> 36.dp
                    else -> 40.dp
                }
                else -> when {
                    screenWidth < 320 -> 36.dp
                    screenWidth < 480 -> 40.dp
                    else -> 44.dp
                }
            },
            buttonHeightMedium = when {
                screenHeight < 640 -> when {
                    screenWidth < 320 -> 36.dp
                    screenWidth < 480 -> 40.dp
                    else -> 44.dp
                }
                else -> when {
                    screenWidth < 320 -> 40.dp
                    screenWidth < 480 -> 44.dp
                    else -> 48.dp
                }
            },
            
            // Text sizes
            textSizeSmall = when {
                screenWidth < 320 -> 10.dp
                screenWidth < 480 -> 11.dp
                else -> 12.dp
            },
            textSizeMedium = when {
                screenWidth < 320 -> 12.dp
                screenWidth < 480 -> 14.dp
                else -> 16.dp
            },
            textSizeLarge = when {
                screenWidth < 320 -> 14.dp
                screenWidth < 480 -> 16.dp
                else -> 18.dp
            },
            
            // Profile image sizes
            profileImageSmall = when {
                screenWidth < 380 -> 56.dp
                screenWidth < 480 -> 64.dp
                else -> 74.dp
            },
            profileImageMedium = when {
                screenWidth < 380 -> 64.dp
                screenWidth < 480 -> 72.dp
                else -> 82.dp
            },
            profileImageLarge = when {
                screenWidth < 380 -> 72.dp
                screenWidth < 480 -> 80.dp
                else -> 92.dp
            }
        )
    }
}

/**
 * Data class untuk dimensi responsif
 */
data class ResponsiveDimens(
    val spacingSmall: androidx.compose.ui.unit.Dp,
    val spacingMedium: androidx.compose.ui.unit.Dp,
    val spacingLarge: androidx.compose.ui.unit.Dp,
    val borderRadiusSmall: androidx.compose.ui.unit.Dp,
    val borderRadiusMedium: androidx.compose.ui.unit.Dp,
    val borderRadiusLarge: androidx.compose.ui.unit.Dp,
    val iconSizeSmall: androidx.compose.ui.unit.Dp,
    val iconSizeMedium: androidx.compose.ui.unit.Dp,
    val iconSizeLarge: androidx.compose.ui.unit.Dp,
    val buttonHeightSmall: androidx.compose.ui.unit.Dp,
    val buttonHeightMedium: androidx.compose.ui.unit.Dp,
    val textSizeSmall: androidx.compose.ui.unit.Dp,
    val textSizeMedium: androidx.compose.ui.unit.Dp,
    val textSizeLarge: androidx.compose.ui.unit.Dp,
    val profileImageSmall: androidx.compose.ui.unit.Dp,
    val profileImageMedium: androidx.compose.ui.unit.Dp,
    val profileImageLarge: androidx.compose.ui.unit.Dp
) 