package com.filmex.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.media3.common.*
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*

class TrackDialogTest {
    @get:Rule val compose = createComposeRule()

    @Test fun switchTabsScrollAndApplySubtitleOverride() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val selector = DefaultTrackSelector(context)
        val audio = TrackGroup("audio", Format.Builder().setSampleMimeType(MimeTypes.AUDIO_AAC)
            .setLabel("Original").build())
        val captions = TrackGroup("subs", *Array(20) { i ->
            Format.Builder().setSampleMimeType(MimeTypes.TEXT_VTT).setLabel("Caption $i").build()
        })
        val tracks = Tracks(listOf(
            Tracks.Group(audio, false, intArrayOf(C.FORMAT_HANDLED), booleanArrayOf(true)),
            Tracks.Group(captions, false, IntArray(20) { C.FORMAT_HANDLED }, BooleanArray(20))
        ))
        var dismissed = false
        try {
            compose.setContent {
                MaterialTheme { TrackSelectionDialog(tracks, selector) { dismissed = true } }
            }
            compose.onNodeWithText("Original").assertIsDisplayed()
            compose.onNodeWithText(context.getString(R.string.ui_subtitles)).performClick()
            compose.onNodeWithText("Original").assertDoesNotExist()
            compose.onNodeWithText(context.getString(R.string.fx_sub_off)).assertIsDisplayed()
            compose.onNode(hasScrollToIndexAction()).performScrollToIndex(20)
            compose.onNodeWithContentDescription(context.getString(R.string.ui_close)).assertIsDisplayed()
            compose.onNodeWithText("Caption 19").assertIsDisplayed().performClick()
            compose.runOnIdle {
                Assert.assertTrue(dismissed)
                Assert.assertEquals(listOf(19), selector.parameters.overrides[captions]?.trackIndices)
            }
        } finally {
            selector.release()
        }
    }
}
