package com.penagaya.ui

import androidx.compose.runtime.Composable

/**
 * Konfirmasi keluar dari fitur web/portal, kembali ke beranda Penagaya.
 * Polos (tanpa gradasi atau ikon besar); tombol Keluar hijau karena keluar tidak menghapus apa pun.
 */
@Composable
fun ModernExitDialog(
    isDarkTheme: Boolean,
    webTitle: String = "Web",
    onDismiss: () -> Unit,
    onConfirmExit: () -> Unit
) {
    PortalConfirmDialog(
        title = "Keluar dari $webTitle?",
        message = "Anda akan kembali ke beranda Penagaya.",
        confirm = "Keluar",
        isDark = isDarkTheme,
        destructive = false,
        onConfirm = onConfirmExit,
        onDismiss = onDismiss
    )
}
