package inc.`fun`.joyride.skydive

import android.text.InputType.*
import org.junit.Assert.*
import org.junit.Test

class LegacyEditorKeyTest {
    @Test fun samsungClockNumericAccessibilityTextContainsAUnit() {
        val clockField = "com.sec.android.app.clockpackage:id/numberpicker_input"
        assertEquals("42", LegacyEditor.editableText(clockField, TYPE_CLASS_NUMBER, "42, 초"))
        assertEquals("01", LegacyEditor.editableText(clockField, TYPE_CLASS_NUMBER, "01, 분"))
        assertEquals("42", LegacyEditor.editableText(clockField, TYPE_CLASS_NUMBER, "42, seconds"))
        assertEquals("٤٢", LegacyEditor.editableText(clockField, TYPE_CLASS_NUMBER, "٤٢, ثانية"))
        assertEquals("42, 초", LegacyEditor.editableText(clockField, TYPE_CLASS_TEXT, "42, 초"))
        assertEquals("42, 초", LegacyEditor.editableText("other:id/numberpicker_input", TYPE_CLASS_NUMBER, "42, 초"))
        assertEquals("42, item 2", LegacyEditor.editableText(clockField, TYPE_CLASS_NUMBER, "42, item 2"))
    }

    @Test fun legacyDeletionUsesSelectionAndUnicodeCodePoints() {
        assertEquals(LegacyEditor.Edit("ac", 1), LegacyEditor.delete("abc", 1, 2, "delete"))
        assertEquals(LegacyEditor.Edit("ab", 2), LegacyEditor.delete("ab😀", 4, 4, "backspace"))
        assertEquals(LegacyEditor.Edit("ab", 1), LegacyEditor.delete("a😀b", 1, 1, "delete"))
        assertNull(LegacyEditor.delete("a😀b", 2, 2, "delete"))
        assertNull(LegacyEditor.delete("abc", 0, 0, "backspace"))
    }

    @Test fun moveCursorMovesAcrossCodePointsAndCollapsesSelections() {
        assertEquals(1, LegacyEditor.moveCursor("a😀b", 3, 3, "left"))
        assertEquals(3, LegacyEditor.moveCursor("a😀b", 1, 1, "right"))
        assertEquals(1, LegacyEditor.moveCursor("a😀b", 1, 3, "left"))
        assertEquals(3, LegacyEditor.moveCursor("a😀b", 1, 3, "right"))
        assertEquals(0, LegacyEditor.moveCursor("abc", 1, 2, "home"))
        assertEquals(3, LegacyEditor.moveCursor("abc", 1, 2, "end"))
        assertNull(LegacyEditor.moveCursor("a😀b", 2, 2, "left"))
    }

    @Test fun legacyEmptyEditorAllowsHintsWithoutOverwritingVisibleText() {
        assertTrue(LegacyEditor.emptyHint("", true))
        assertFalse(LegacyEditor.emptyHint("visible", true))
        assertFalse(LegacyEditor.emptyHint("", false))
    }

    @Test fun legacyShiftSelectionUsesValidRangesAndRejectsAmbiguousDirection() {
        assertEquals(LegacyEditor.Range(3, 4), LegacyEditor.shiftRange("abcd", 4, 4, "left"))
        assertEquals(LegacyEditor.Range(0, 3), LegacyEditor.shiftRange("abcd", 3, 3, "home"))
        assertEquals(LegacyEditor.Range(1, 3), LegacyEditor.shiftRange("a😀b", 3, 3, "left"))
        assertNull(LegacyEditor.shiftRange("abcd", 1, 3, "left"))
        assertNull(LegacyEditor.shiftRange("a😀b", 2, 2, "left"))
    }

    @Test fun legacySingleKeyInputPreservesCaseAndRejectsChords() {
        assertEquals("A", LegacyEditor.keyText("A"))
        assertEquals("7", LegacyEditor.keyText("7"))
        assertNull(LegacyEditor.keyText("ctrl+a"))
        assertNull(LegacyEditor.keyText("ab"))
    }
}
