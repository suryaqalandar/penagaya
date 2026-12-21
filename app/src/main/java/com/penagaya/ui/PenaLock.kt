package com.penagaya.ui

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.util.PenaGate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Jumlah ketukan beruntun pada pemberitahuan kunci untuk memunculkan kolom kata sandi. */
private const val TAPS_TO_OPEN = 5
/** Ketukan dianggap beruntun bila jaraknya kurang dari ini. */
private const val TAP_WINDOW_MS = 1500L

/**
 * Layar Pena AI saat fitur belum diizinkan: tampilan awal Pena AI yang dikaburkan (tidak bisa disentuh)
 * dengan pemberitahuan "Terkunci" di tengah.
 */
@Composable
internal fun PenaLockedScreen(isDarkTheme: Boolean, onNavigateBack: () -> Unit) {
    BackHandler { onNavigateBack() }
    // Ikon jam/baterai mengikuti tema, sama seperti layar Pena AI
    val hostActivity = LocalContext.current.let { c ->
        var x: android.content.Context? = c
        while (x is android.content.ContextWrapper && x !is android.app.Activity) x = x.baseContext
        x as? android.app.Activity
    }
    androidx.compose.runtime.DisposableEffect(hostActivity, isDarkTheme) {
        val bars = hostActivity?.window?.let { androidx.core.view.WindowCompat.getInsetsController(it, it.decorView) }
        val prev = bars?.isAppearanceLightStatusBars
        bars?.isAppearanceLightStatusBars = !isDarkTheme
        onDispose { if (bars != null && prev != null) bars.isAppearanceLightStatusBars = prev }
    }
    val bg = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFBFBFD)
    Box(Modifier.fillMaxSize().background(bg)) {
        // Latar: tampilan awal Pena AI, dikaburkan. Android 11 ke bawah tidak mendukung blur, jadi dipudarkan.
        val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(10.dp) else Modifier.alpha(0.35f)
        PenaHomeBackdrop(isDarkTheme, Modifier.fillMaxSize().then(blurMod))
        // Lapisan penahan sentuhan agar latar tidak bisa dipakai
        Box(
            Modifier
                .fillMaxSize()
                .background(bg.copy(alpha = if (isDarkTheme) 0.35f else 0.30f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
        )
        PenaLockNotice(
            isDarkTheme = isDarkTheme,
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 32.dp),
            onUnlocked = { PenaGate.openKeySetup = true }
        )
    }
}

/** Tiruan tampilan awal Pena AI (hanya gambar, tanpa fungsi) untuk latar layar terkunci. */
@Composable
private fun PenaHomeBackdrop(isDarkTheme: Boolean, modifier: Modifier) {
    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val border = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
    Column(modifier.statusBarsPadding().navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp)) {
            Box(Modifier.size(48.dp).align(Alignment.CenterStart), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Menu, null, tint = textColor, modifier = Modifier.size(24.dp))
            }
            Text(penaAiText("Pena AI", isDarkTheme), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = textColor, modifier = Modifier.align(Alignment.Center))
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 32.dp).padding(bottom = 24.dp)) {
                PenaLogo(Modifier.size(64.dp), bright = isDarkTheme)
                Spacer(Modifier.height(20.dp))
                Text(greeting(""), fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 27.sp, color = textColor.copy(alpha = 0.72f), textAlign = TextAlign.Center)
            }
        }
        Column(
            Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp).fillMaxWidth()
                .clip(RoundedCornerShape(28.dp)).background(penaSoft(isDarkTheme)).border(1.dp, border, RoundedCornerShape(28.dp))
        ) {
            Text("Tanya Pena AI…", fontSize = 16.sp, color = subColor, modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp))
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Sedang", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = penaAccent(isDarkTheme))
                Icon(Icons.Rounded.ExpandMore, null, tint = subColor, modifier = Modifier.padding(start = 2.dp).size(18.dp))
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(40.dp).background(if (isDarkTheme) Color(0xFF334155) else Color(0xFFD5DDDD), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ArrowUpward, null, tint = if (isDarkTheme) subColor else Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

/**
 * Pemberitahuan "Terkunci". Diketuk 5 kali beruntun memunculkan kolom kata sandi Pengembang;
 * bila cocok, Pena AI terbuka di HP ini dan [onUnlocked] dipanggil.
 */
@Composable
internal fun PenaLockNotice(isDarkTheme: Boolean, modifier: Modifier = Modifier, onUnlocked: () -> Unit) {
    val card = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val border = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
    val subColor = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)
    val red = penaRed(isDarkTheme)
    var taps by remember { mutableIntStateOf(0) }
    var lastTap by remember { mutableLongStateOf(0L) }
    var askPassword by remember { mutableStateOf(false) }

    Column(
        modifier
            .widthIn(max = 360.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(card)
            .border(1.dp, border, RoundedCornerShape(24.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                val now = System.currentTimeMillis()
                taps = if (now - lastTap <= TAP_WINDOW_MS) taps + 1 else 1
                lastTap = now
                if (taps >= TAPS_TO_OPEN) { taps = 0; askPassword = true }
            }
            .semantics { contentDescription = "Pena AI terkunci. Menunggu izin Pengembang Penagaya." }
            .padding(horizontal = 24.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(52.dp).background(red.copy(alpha = if (isDarkTheme) 0.18f else 0.10f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Lock, null, tint = red, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text("Terkunci", color = red, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text("Menunggu izin Pengembang Penagaya.", color = subColor, fontSize = 14.5.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
    }

    if (askPassword) {
        DeveloperPasswordDialog(
            isDarkTheme = isDarkTheme,
            onDismiss = { askPassword = false },
            onOpened = { askPassword = false; onUnlocked() }
        )
    }
}

@Composable
private fun DeveloperPasswordDialog(isDarkTheme: Boolean, onDismiss: () -> Unit, onOpened: () -> Unit) {
    val context = LocalContext.current
    val card = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val textColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accent = penaAccent(isDarkTheme)
    var value by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) } // kata sandi tersembunyi secara bawaan
    var message by remember { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }

    fun submit() {
        if (checking || value.isEmpty()) return
        val chars = value.toCharArray()
        value = ""
        checking = true
        scope.launch {
            // Pencocokan PBKDF2 cukup berat, jadi dijalankan di luar utas tampilan
            val result = withContext(Dispatchers.Default) {
                try { PenaGate.tryUnlock(context, chars) } finally { chars.fill('\u0000') }
            }
            checking = false
            when (result) {
                PenaGate.Result.Opened -> {
                    PenaGate.unlocked(context).value = true
                    Toast.makeText(context, "Pena AI terbuka. Silakan isi kunci API.", Toast.LENGTH_SHORT).show()
                    onOpened()
                }
                PenaGate.Result.Wrong -> message = "Kata sandi salah."
                is PenaGate.Result.Paused -> message = "Terlalu banyak percobaan. Coba lagi dalam ${result.seconds} detik."
            }
        }
    }

    AlertDialog(
        onDismissRequest = { value = ""; onDismiss() },
        icon = { Icon(Icons.Rounded.Lock, null, tint = accent) },
        title = { Text("Izin Pengembang", fontWeight = FontWeight.SemiBold, color = textColor) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Masukkan kata sandi Pengembang Penagaya untuk membuka Pena AI di HP ini.", fontSize = 14.sp, lineHeight = 20.sp, color = subColor)
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it; message = null },
                    singleLine = true,
                    placeholder = { Text("Kata sandi", color = subColor) },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done, autoCorrectEnabled = false),
                    keyboardActions = KeyboardActions(onDone = { if (value.isNotEmpty()) submit() }),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (visible) "Sembunyikan kata sandi" else "Tampilkan kata sandi",
                                tint = subColor
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, cursorColor = accent, focusedTextColor = textColor, unfocusedTextColor = textColor),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).focusRequester(focus)
                )
                message?.let { Text(it, fontSize = 13.sp, color = penaRed(isDarkTheme)) }
            }
        },
        confirmButton = {
            Button(
                onClick = { submit() },
                enabled = value.isNotEmpty() && !checking,
                colors = ButtonDefaults.buttonColors(containerColor = PenaGreen, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Buka") }
        },
        dismissButton = { TextButton(onClick = { value = ""; onDismiss() }) { Text("Batal", color = textColor) } },
        containerColor = card,
        shape = RoundedCornerShape(24.dp)
    )
}

/** Untuk editor Catatan: pemberitahuan kunci di atas latar kabur, dalam jendela tersendiri. */
@Composable
internal fun PenaLockDialog(isDarkTheme: Boolean, onDismiss: () -> Unit, onUnlocked: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        PenaLockNotice(isDarkTheme = isDarkTheme, onUnlocked = onUnlocked)
    }
}

