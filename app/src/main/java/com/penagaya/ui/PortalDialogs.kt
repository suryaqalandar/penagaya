package com.penagaya.ui

import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/* Dialog dan lembar bersama untuk fitur web/portal. Polos: tanpa gradasi, bayangan berwarna, atau kotak ikon. */

@Composable
private fun fieldColors(d: Boolean) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalPortalAccent.current.fg(d), unfocusedBorderColor = Pc.line(d), focusedLabelColor = LocalPortalAccent.current.fg(d),
    unfocusedLabelColor = Pc.sub(d), cursorColor = LocalPortalAccent.current.fg(d), focusedTextColor = Pc.text(d), unfocusedTextColor = Pc.text(d),
    focusedContainerColor = Pc.bg(d), unfocusedContainerColor = Pc.bg(d)
)

@Composable
private fun PrimaryButton(text: String, isDark: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled, shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = LocalPortalAccent.current.button(isDark), contentColor = Color.White),
        modifier = modifier.heightIn(min = 48.dp)
    ) { Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun TextAction(text: String, color: Color, bold: Boolean = false, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(text, color = color, fontSize = 14.sp, fontWeight = if (bold) FontWeight.Medium else FontWeight.Normal)
    }
}

private val ISI_DIALOG = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 8.dp)
/** Tulisan tombol dialog: selalu satu baris; di huruf besar ukurannya mengecil, bukan turun baris. */
@Composable
private fun TeksDialog(s: String, warna: Color) = androidx.compose.foundation.layout.BoxWithConstraints(contentAlignment = Alignment.Center) {
    val ukur = androidx.compose.ui.text.rememberTextMeasurer(); val gaya = androidx.compose.material3.LocalTextStyle.current.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp)
    val lebar = constraints.maxWidth
    val f = remember(s, lebar, gaya) { generateSequence(14f) { it - 0.5f }.takeWhile { it >= 8f }.firstOrNull { ukur.measure(s, gaya.copy(fontSize = it.sp), softWrap = false, maxLines = 1).size.width <= lebar } ?: 8f }
    Text(s, color = warna, style = gaya, fontSize = f.sp, maxLines = 1, softWrap = false, textAlign = TextAlign.Center)
}

/** Dua tombol sama lebar di tengah: Batal (garis) dan tindakan (isi; merah bila [destructive]). */
@Composable
internal fun DialogButtons(confirm: String, isDark: Boolean, destructive: Boolean, enabled: Boolean = true, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = onDismiss, shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Pc.line(isDark)),
            contentPadding = ISI_DIALOG, modifier = Modifier.weight(1f).heightIn(min = 48.dp)
        ) { TeksDialog("Batal", Pc.text(isDark)) }
        Button(
            onClick = onConfirm, enabled = enabled, shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (destructive) Pc.danger(isDark) else LocalPortalAccent.current.button(isDark),
                contentColor = if (destructive && isDark) Color(0xFF3B0A0A) else Color.White
            ),
            contentPadding = ISI_DIALOG, modifier = Modifier.weight(1f).heightIn(min = 48.dp)
        ) { TeksDialog(confirm, androidx.compose.material3.LocalContentColor.current) }
    }
}

/** Dialog konfirmasi: judul dan pesan rata tengah, dua tombol sama lebar. [destructive] memakai merah. */
@Composable
fun PortalConfirmDialog(
    title: String, message: String, confirm: String, isDark: Boolean, destructive: Boolean,
    onConfirm: () -> Unit, onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Pc.bg(isDark),
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(title, color = Pc.text(isDark), fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        },
        text = {
            Text(message, color = Pc.sub(isDark), fontSize = 14.sp, lineHeight = 21.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        },
        confirmButton = { DialogButtons(confirm, isDark, destructive, onConfirm = onConfirm, onDismiss = onDismiss) }
    )
}

/**
 * Kelola akun (ASN Digital, SSO Kemenag, e-PA). Penyimpanan dan pengisian formulir tetap dikerjakan layar
 * pemanggil lewat [onSave] dan [onSaveAndFill]; komponen ini tidak menyimpan atau mencatat apa pun.
 */
@Composable
fun PortalAccountDialog(
    portalName: String,
    initialUser: String,
    initialPassword: String,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onSaveAndFill: (String, String) -> Unit,
    onDelete: () -> Unit,
    userLabel: String = "NIP atau nama pengguna"
) {
    var user by remember { mutableStateOf(initialUser) }
    var pass by remember { mutableStateOf(initialPassword) }
    var show by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val hasSaved = initialUser.isNotBlank() || initialPassword.isNotBlank()
    val canSave = user.isNotBlank() || pass.isNotBlank()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.widthIn(max = 440.dp).fillMaxWidth().padding(horizontal = 20.dp).imePadding()
                .clip(RoundedCornerShape(24.dp)).background(Pc.bg(isDark))
                .verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 12.dp, top = 24.dp, bottom = 12.dp)
        ) {
            Column(Modifier.padding(end = 8.dp)) {
                Text(portalName, color = Pc.sub(isDark), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Text("Kelola akun", color = Pc.text(isDark), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().semantics { heading() })
                Text("Disimpan hanya di perangkat ini untuk mengisi formulir masuk.", color = Pc.sub(isDark), fontSize = 13.sp, lineHeight = 18.sp,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp))
                OutlinedTextField(
                    value = user, onValueChange = { user = it }, label = { Text(userLabel) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), shape = RoundedCornerShape(12.dp),
                    colors = fieldColors(isDark), modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = pass, onValueChange = { pass = it }, label = { Text("Kata sandi") }, singleLine = true,
                    visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    trailingIcon = {
                        IconButton(onClick = { show = !show }) {
                            Icon(if (show) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                if (show) "Sembunyikan kata sandi" else "Tampilkan kata sandi", tint = Pc.sub(isDark))
                        }
                    },
                    shape = RoundedCornerShape(12.dp), colors = fieldColors(isDark), modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(18.dp))
                PrimaryButton("Simpan dan isi formulir", isDark, Modifier.fillMaxWidth(), enabled = canSave) { onSaveAndFill(user.trim(), pass.trim()) }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Pc.line(isDark)),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Batal", color = Pc.text(isDark), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                    OutlinedButton(onClick = { if (canSave) onSave(user.trim(), pass.trim()) }, enabled = canSave, shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Pc.line(isDark)),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Simpan saja", color = if (canSave) LocalPortalAccent.current.text(isDark) else Pc.sub(isDark), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
            if (hasSaved) Box(Modifier.fillMaxWidth().padding(end = 8.dp, top = 4.dp), contentAlignment = Alignment.Center) {
                TextAction("Hapus akun tersimpan", Pc.danger(isDark)) { confirmDelete = true }
            }
        }
    }
    if (confirmDelete) {
        PortalConfirmDialog(
            "Hapus akun tersimpan?",
            "NIP dan kata sandi $portalName akan dihapus dari perangkat ini.",
            "Hapus", isDark, destructive = true,
            onConfirm = { confirmDelete = false; onDelete() }, onDismiss = { confirmDelete = false }
        )
    }
}

/** Kontrol segmen polos. */
@Composable
private fun Segments(options: List<String>, selected: Int, isDark: Boolean, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Pc.pressed(isDark)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier.weight(1f).heightIn(min = 40.dp).clip(RoundedCornerShape(9.dp))
                    .background(if (on) Pc.bg(isDark) else Color.Transparent)
                    .then(if (on) Modifier.border(1.dp, LocalPortalAccent.current.fg(isDark).copy(alpha = 0.35f), RoundedCornerShape(9.dp)) else Modifier)
                    .clickable(role = Role.Tab) { onSelect(i) }
                    .semantics { stateDescription = if (on) "Dipilih" else "" },
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = if (on) LocalPortalAccent.current.text(isDark) else Pc.sub(isDark), fontSize = 14.sp,
                    fontWeight = if (on) FontWeight.Medium else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun AddRow(label: String, isDark: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Add, null, tint = LocalPortalAccent.current.fg(isDark), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = LocalPortalAccent.current.text(isDark), fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/**
 * Template kegiatan e-PA. Format penyimpanan lama tetap ("Label:::Isi" untuk deskripsi), jadi template lama terbaca.
 * Setiap tambah/ubah/hapus langsung disimpan lewat [onSaveDeskripsi]/[onSaveLokasi]; [onDone] menutup lembar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpaTemplateSheet(
    deskripsiList: List<String>,
    lokasiList: List<String>,
    parseDeskripsi: (String) -> Pair<String, String>,
    isDark: Boolean,
    onSaveDeskripsi: (List<String>) -> Unit,
    onSaveLokasi: (List<String>) -> Unit,
    onDone: () -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Int?>(null) } // -1 = tambah baru
    var deleting by remember { mutableStateOf<Int?>(null) }
    val items = if (tab == 0) deskripsiList else lokasiList
    ModalBottomSheet(
        onDismissRequest = onDone,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Pc.bg(isDark), contentColor = Pc.text(isDark), tonalElevation = 0.dp, sheetMaxWidth = 640.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("Template kegiatan", color = Pc.text(isDark), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                Text("Pilihan cepat saat mengisi formulir kegiatan.", color = Pc.sub(isDark), fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp, bottom = 14.dp))
                Segments(listOf("Deskripsi · ${deskripsiList.size}", "Lokasi · ${lokasiList.size}"), tab, isDark) { tab = it }
                Spacer(Modifier.height(6.dp))
            }
            AddRow(if (tab == 0) "Tambah deskripsi" else "Tambah lokasi", isDark) { editing = -1 }
            HorizontalDivider(thickness = 0.5.dp, color = Pc.line(isDark))
            if (items.isEmpty()) {
                Text(if (tab == 0) "Belum ada template deskripsi." else "Belum ada lokasi tersimpan.", color = Pc.sub(isDark), fontSize = 14.sp, modifier = Modifier.padding(20.dp))
            }
            items.forEachIndexed { i, raw ->
                val (label, body) = if (tab == 0) parseDeskripsi(raw) else raw to ""
                TemplateRow(label, body.takeIf { tab == 0 && it != label }, isDark, onEdit = { editing = i }, onDelete = { deleting = i })
                HorizontalDivider(thickness = 0.5.dp, color = Pc.line(isDark))
            }
            PrimaryButton("Selesai", isDark, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), onClick = onDone)
        }
    }
    editing?.let { idx ->
        val desc = tab == 0
        val cur = items.getOrNull(idx)
        val (l0, b0) = when { cur == null -> "" to ""; desc -> parseDeskripsi(cur); else -> cur to "" }
        TemplateEditor(desc, idx < 0, l0, b0, isDark, onDismiss = { editing = null }) { label, body ->
            val value = if (desc) (if (label.isNotBlank()) "$label:::$body" else body) else label
            val up = items.toMutableList()
            if (idx in up.indices) up[idx] = value else up.add(value)
            if (desc) onSaveDeskripsi(up.distinct()) else onSaveLokasi(up.distinct())
            editing = null
        }
    }
    deleting?.let { idx ->
        val name = items.getOrNull(idx)?.let { if (tab == 0) parseDeskripsi(it).first else it }.orEmpty()
        PortalConfirmDialog(
            "Hapus template?", "\"$name\" akan dihapus dari daftar ${if (tab == 0) "deskripsi" else "lokasi"}.", "Hapus", isDark, destructive = true,
            onConfirm = {
                val up = items.filterIndexed { j, _ -> j != idx }
                if (tab == 0) onSaveDeskripsi(up) else onSaveLokasi(up)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun TemplateRow(label: String, body: String?, isDark: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 20.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Pc.text(isDark), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!body.isNullOrBlank()) Text(body, color = Pc.sub(isDark), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Pilihan untuk $label", tint = Pc.sub(isDark)) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = Pc.bg(isDark), shape = RoundedCornerShape(12.dp)) {
                DropdownMenuItem(text = { Text("Ubah", color = Pc.text(isDark)) }, leadingIcon = { Icon(Icons.Outlined.Edit, null, tint = Pc.sub(isDark)) }, onClick = { menu = false; onEdit() })
                DropdownMenuItem(text = { Text("Hapus", color = Pc.danger(isDark)) }, leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = Pc.danger(isDark)) }, onClick = { menu = false; onDelete() })
            }
        }
    }
}

@Composable
private fun TemplateEditor(
    isDesc: Boolean, isNew: Boolean, initialLabel: String, initialBody: String, isDark: Boolean,
    onDismiss: () -> Unit, onSave: (String, String) -> Unit
) {
    var label by remember { mutableStateOf(initialLabel) }
    var body by remember { mutableStateOf(initialBody) }
    val ok = if (isDesc) body.isNotBlank() else label.isNotBlank()
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Pc.bg(isDark), shape = RoundedCornerShape(24.dp),
        title = { Text((if (isNew) "Tambah " else "Ubah ") + (if (isDesc) "deskripsi" else "lokasi"), color = Pc.text(isDark), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(label, { label = it }, label = { Text(if (isDesc) "Nama singkat" else "Nama lokasi") }, singleLine = true,
                    colors = fieldColors(isDark), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                if (isDesc) OutlinedTextField(body, { body = it }, label = { Text("Isi deskripsi") }, minLines = 3,
                    colors = fieldColors(isDark), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { DialogButtons("Simpan", isDark, destructive = false, enabled = ok, onConfirm = { onSave(label.trim(), body.trim()) }, onDismiss = onDismiss) }
    )
}

/**
 * Pilih lokasi kegiatan e-PA (dibuka dari formulir). Ketuk satu lokasi untuk langsung memakainya.
 * Daftar sama dengan tab Lokasi di Template kegiatan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpaLocationSheet(
    locations: List<String>,
    selected: String,
    isDark: Boolean,
    onPick: (String) -> Unit,
    onAddAndPick: (String) -> Unit,
    onDelete: (String) -> Unit,
    onFromProfile: () -> Unit,
    onDismiss: () -> Unit
) {
    var adding by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<String?>(null) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Pc.bg(isDark), contentColor = Pc.text(isDark), tonalElevation = 0.dp, sheetMaxWidth = 640.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(bottom = 12.dp)) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp)) {
                Text("Pilih lokasi", color = Pc.text(isDark), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                Text("Diisikan ke kolom Lokasi di formulir.", color = Pc.sub(isDark), fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
            }
            locations.forEach { loc ->
                val on = loc.trim() == selected.trim()
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .background(if (on) LocalPortalAccent.current.tile(isDark) else Color.Transparent)
                        .clickable(role = Role.Button) { onPick(loc) }
                        .semantics { if (on) stateDescription = "Dipilih" }
                        .padding(start = 20.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.LocationOn, null, tint = if (on) LocalPortalAccent.current.fg(isDark) else Pc.sub(isDark), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(loc, color = Pc.text(isDark), fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (on) Icon(Icons.Outlined.Check, null, tint = LocalPortalAccent.current.fg(isDark), modifier = Modifier.padding(horizontal = 8.dp).size(20.dp))
                    IconButton(onClick = { deleting = loc }) { Icon(Icons.Outlined.DeleteOutline, "Hapus $loc", tint = Pc.sub(isDark), modifier = Modifier.size(20.dp)) }
                }
                HorizontalDivider(thickness = 0.5.dp, color = Pc.line(isDark))
            }
            if (adding) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(text, { text = it }, label = { Text("Nama lokasi baru") }, singleLine = true,
                        colors = fieldColors(isDark), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    PrimaryButton("Pakai", isDark, enabled = text.isNotBlank()) { onAddAndPick(text.trim()) }
                }
            } else {
                AddRow("Tambah lokasi baru", isDark) { adding = true }
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button, onClick = onFromProfile).padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Person, null, tint = Pc.sub(isDark), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(14.dp))
                Text("Ambil dari profil", color = Pc.text(isDark), fontSize = 14.sp)
            }
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).heightIn(min = 48.dp)) {
                Text("Batal", color = Pc.text(isDark), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
    deleting?.let { loc ->
        PortalConfirmDialog("Hapus lokasi?", "\"$loc\" akan dihapus dari daftar lokasi.", "Hapus", isDark, destructive = true,
            onConfirm = { onDelete(loc); deleting = null }, onDismiss = { deleting = null })
    }
}

/** Layar gagal memuat. Pesan penyebab berasal dari pemanggil (WebReliability.errorMessage). */
@Composable
fun PortalErrorScreen(portalName: String, message: String, isOffline: Boolean, isDark: Boolean, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Pc.bg(isDark)), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 420.dp).padding(32.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(if (isOffline) Icons.Outlined.CloudOff else Icons.Outlined.ErrorOutline, null, tint = Pc.sub(isDark), modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(14.dp))
            Text("$portalName tidak dapat dimuat", color = Pc.text(isDark), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(
                if (isOffline) "Periksa koneksi internet. Halaman dimuat ulang otomatis begitu tersambung." else message,
                color = Pc.sub(isDark), fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            PrimaryButton("Coba lagi", isDark, onClick = onRetry)
        }
    }
}

/**
 * Pesan singkat pengganti Toast di fitur web/portal. Aman dipanggil dari utas mana pun.
 * Ditampilkan oleh [PortalSnackHost] yang dipasang di tiap layar portal.
 */
object PortalSnack {
    var message by mutableStateOf<String?>(null)
        private set
    var stamp by mutableLongStateOf(0L)
        private set
    private val main = Handler(Looper.getMainLooper())

    fun show(text: CharSequence?) {
        val t = text?.toString()?.takeIf { it.isNotBlank() } ?: return
        main.post { message = t; stamp = System.nanoTime() }
    }

    internal fun clear(at: Long) { if (stamp == at) message = null }
}

@Composable
fun PortalSnackHost(isDark: Boolean, modifier: Modifier = Modifier) {
    val msg = PortalSnack.message
    val at = PortalSnack.stamp
    LaunchedEffect(at) {
        // Pesan lama yang belum sempat tampil di layar sebelumnya tidak perlu muncul di sini
        if (msg != null && System.nanoTime() - at > 6_000_000_000L) { PortalSnack.clear(at); return@LaunchedEffect }
        if (msg != null) { kotlinx.coroutines.delay(if (msg.length > 60) 3500 else 2200); PortalSnack.clear(at) }
    }
    AnimatedVisibility(
        visible = msg != null, modifier = modifier,
        enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }
    ) {
        Row(
            Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 16.dp).widthIn(max = 560.dp).fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isDark) Color(0xFFE6E8EA) else Color(0xFF22272B))
                .border(0.5.dp, Color.Transparent, RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(msg.orEmpty(), color = if (isDark) Color(0xFF1A1C1E) else Color.White, fontSize = 14.sp, lineHeight = 19.sp)
        }
    }
}
