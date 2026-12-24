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
    private fun coba(nama: String, isi: @Composable () -> Unit) {
        val s = ActivityScenario.launch(ComponentActivity::class.java)
        val hasil = runCatching {
            s.onActivity { it.setContent { MaterialTheme { AlertDialog(onDismissRequest = {}, confirmButton = {}, text = { isi() }) } } }
            rule.waitForIdle()
        }.fold({ "diam" }, { "TIDAK DIAM ${it.javaClass.simpleName}" })
        File("build/screenshots").mkdirs(); File("build/screenshots/_proba.txt").appendText("$nama: $hasil\n")
        runCatching { s.close() }
    }
    @Test fun tombol() = coba("tombol baru") {
        Column { TombolTimbul(onClick = {}, gelap = false, modifier = Modifier.height(44.dp)) { Text("Des") }; TombolDatar(onClick = {}, gelap = false, modifier = Modifier.height(44.dp)) { Text("Jan") } }
    }
    @Test fun dropdown() = coba("dropdown tahun") {
        ExposedDropdownMenuBox(expanded = false, onExpandedChange = {}) {
            TextField(value = "2026", onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor())
            ExposedDropdownMenu(expanded = false, onDismissRequest = {}) {}
        }
    }
    @Test fun kolom() = coba("kolom hanya-baca") { TextField(value = "2026", onValueChange = {}, readOnly = true) }
}
