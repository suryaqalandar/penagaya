package com.penagaya.util

import android.app.Application
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.ui.SourcesCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PenaAiSourceLinksTest {
    @get:Rule val compose = createComposeRule()

    @Test fun setiapBarisMembukaHalamanMiliknyaSetelahDigulir() {
        val sources = (1..8).map { number ->
            PenaAi.SourceItem("Kitab $number", "Juz 1 · Hlm. $number",
                "https://shamela.ws/book/123/$number", false)
        }
        compose.setContent {
            Column(Modifier.height(260.dp).verticalScroll(rememberScrollState())) {
                SourcesCard(sources, false, Color.Black, Color.Gray, Color.LightGray)
            }
        }
        val app = shadowOf(ApplicationProvider.getApplicationContext<Application>())
        for (source in sources) {
            compose.onNodeWithText(source.title, useUnmergedTree = true)
                .performScrollTo().performTouchInput { click() }
            compose.runOnIdle {
                val intent = app.nextStartedActivity
                assertEquals(Intent.ACTION_VIEW, intent?.action)
                assertEquals(source.url, intent?.dataString)
            }
        }
    }
}
