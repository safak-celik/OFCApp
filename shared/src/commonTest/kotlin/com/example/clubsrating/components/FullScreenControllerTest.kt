package com.example.clubsrating.components

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FullScreenControllerTest {
    private val controller = FullScreenController()
    private val editor = Any()
    private val other = Any()

    @Test
    fun nothingIsShownAtFirst() {
        assertFalse(controller.isVisible)
    }

    @Test
    fun aScreenIsShownUntilItHidesItself() {
        controller.show(editor) {}
        assertTrue(controller.isVisible)
        controller.hide(editor)
        assertFalse(controller.isVisible)
    }

    @Test
    fun theContentStaysAvailableWhileItSlidesOut() {
        controller.show(editor) {}
        controller.hide(editor)
        assertNotNull(controller.content)
    }

    @Test
    fun aScreenThatWasReplacedCannotHideItsSuccessor() {
        controller.show(editor) {}
        controller.show(other) {}
        controller.hide(editor)
        assertTrue(controller.isVisible)
    }
}
