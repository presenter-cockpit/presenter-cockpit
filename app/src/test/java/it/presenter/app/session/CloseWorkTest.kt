package it.presenter.app.session

import it.presenter.app.deep.AppRig
import it.presenter.app.deep.ShadowPdfRenderer
import it.presenter.app.deep.ShadowPdfRendererPage
import it.presenter.app.tabs.BrowserTab
import it.presenter.app.tabs.EditorTab
import it.presenter.app.tabs.TerminalTab
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Closing a tab from the bar: IDE and terminal always ask first, a web page closes at once. */
@RunWith(RobolectricTestRunner::class)
@Config(shadows = [ShadowPdfRenderer::class, ShadowPdfRendererPage::class])
class CloseWorkTest {
    private val rig = AppRig()
    private val session get() = rig.session

    @After
    fun closeAll() = session.closeEverything()

    @Test
    fun `an IDE without changes asks before closing`() {
        val editor = EditorTab.local(rig.app.filesDir.path)
        session.openWork(editor)
        assertFalse(editor.hasUnsaved)
        session.requestCloseWork(editor)
        assertEquals(editor, session.closingWork)
        assertTrue(editor in session.workTabs)
        // Confirmed in the dialog.
        session.closeWork(editor, discard = true)
        assertFalse(editor in session.workTabs)
    }

    @Test
    fun `an IDE with changes asks too`() {
        val dir = File(rig.app.filesDir, "code").apply { mkdirs() }
        val source = File(dir, "a.txt").apply { writeText("disk") }
        val editor = EditorTab.local(dir.path)
        session.openWork(editor)
        editor.open(source.path)
        rig.waitUntil("file read") { editor.active?.loaded == true }
        editor.active!!.edit("changed")
        session.requestCloseWork(editor)
        assertEquals(editor, session.closingWork)
        assertTrue(editor in session.workTabs)
    }

    @Test
    fun `a terminal asks even when its shell is not running`() {
        val terminal = TerminalTab(null, File(rig.app.filesDir, "known_hosts"))
        session.requestCloseWork(terminal)
        assertEquals(terminal, session.closingWork)
        session.closingWork = null
        terminal.close()
    }

    @Test
    fun `a web page closes at once`() {
        val web = BrowserTab("https://example.org")
        session.openWork(web)
        session.requestCloseWork(web)
        assertNull(session.closingWork)
        assertFalse(web in session.workTabs)
    }
}
