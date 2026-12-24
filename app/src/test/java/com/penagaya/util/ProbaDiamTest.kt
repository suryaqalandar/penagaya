@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.penagaya.util

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.activity.compose.setContent
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.PenagayaApplication
import com.penagaya.ui.TombolDatar
import com.penagaya.ui.TombolTimbul
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = PenagayaApplication::class)
class ProbaDiamTest {
    @get:Rule val rule = createEmptyComposeRule()
    private fun coba(nama: String, tombol: Boolean = false, isi: @Composable () -> Unit) {
        val s = ActivityScenario.launch(ComponentActivity::class.java)
        val hasil = runCatching {
            s.onActivity { it.setContent { com.penagaya.ui.theme.PenagayaTheme(darkTheme = false) { AlertDialog(onDismissRequest = {}, confirmButton = { if (tombol) TombolTimbul(onClick = {}, gelap = false, modifier = Modifier.height(44.dp)) { Text("Terapkan") } }, dismissButton = { if (tombol) TombolDatar(onClick = {}, gelap = false, modifier = Modifier.height(44.dp)) { Text("Batal") } }, text = { isi() }) } } }
            rule.waitForIdle()
        }.fold({ "diam" }, { "TIDAK DIAM ${it.javaClass.simpleName}" })
        File("build/screenshots").mkdirs(); File("build/screenshots/_proba.txt").appendText("$nama: $hasil\n")
        runCatching { s.close() }
    }
    @Composable private fun Tahun(label: Boolean = true, ikon: Boolean = true, lebar: Boolean = true) {
        ExposedDropdownMenuBox(expanded = false, onExpandedChange = {}, modifier = if (lebar) Modifier.fillMaxWidth().padding(bottom = 12.dp) else Modifier) {
            TextField(value = "2026", onValueChange = {}, readOnly = true, label = if (label) ({ Text("Tahun") }) else null,
                trailingIcon = if (ikon) ({ ExposedDropdownMenuDefaults.TrailingIcon(expanded = false) }) else null,
                modifier = if (lebar) Modifier.menuAnchor().fillMaxWidth() else Modifier.menuAnchor())
            ExposedDropdownMenu(expanded = false, onDismissRequest = {}) {}
        }
    }
    @Composable private fun Kisi(baru: Boolean) = Column { repeat(4) { b -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { repeat(3) { k ->
        val m = Modifier.padding(3.dp).height(38.dp).width(68.dp)
        if (!baru) Button(onClick = {}, modifier = Modifier.padding(4.dp).height(32.dp).width(60.dp), contentPadding = PaddingValues(0.dp)) { Text("Des") }
        else if (b * 3 + k == 11) TombolTimbul(onClick = {}, gelap = false, modifier = m, isi = PaddingValues(0.dp)) { Text("Des") } else TombolDatar(onClick = {}, gelap = false, modifier = m, isi = PaddingValues(0.dp)) { Text("Jan") }
    } } } }
    @Test fun a() = coba("tahun lengkap") { Tahun() }
    @Test fun b() = coba("tahun lebar saja") { Tahun(label = false, ikon = false) }
    @Test fun c() = coba("tahun label+ikon tanpa lebar") { Tahun(lebar = false) }
    @Test fun d() = coba("kisi baru") { Kisi(true) }
    @Test fun e() = coba("lengkap baru", true) { Column { Tahun(); Kisi(true) } }
    @Test fun f() = coba("lengkap tombol LAMA") { Column { Tahun(); Kisi(false) } }
    @Test fun g() = coba("tahun lengkap di kolom") { Column { Tahun(); Text("x") } }
}
