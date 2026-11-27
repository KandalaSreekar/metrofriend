package com.sreekar.metrodost

import com.sreekar.metrodost.dictation.InsertionResult
import com.sreekar.metrodost.dictation.TextInsertion
import org.junit.Assert.assertEquals
import org.junit.Test

class TextInsertionTest {
    @Test
    fun insertsIntoEmptyField() {
        assertEquals(InsertionResult("hello there", 11), TextInsertion.insert("", -1, -1, " hello there "))
    }

    @Test
    fun appendsWithSpaceAtEnd() {
        assertEquals(InsertionResult("Go to Ameerpet", 14), TextInsertion.insert("Go to", 5, 5, "Ameerpet"))
    }

    @Test
    fun insertsInMiddleWithSpacesOnBothSides() {
        assertEquals(InsertionResult("From Ameerpet to MGBS", 16), TextInsertion.insert("FromMGBS", 4, 4, "Ameerpet to"))
    }

    @Test
    fun replacesSelectedText() {
        assertEquals(InsertionResult("Go to Uppal now", 11), TextInsertion.insert("Go to Miyapur now", 6, 13, "Uppal"))
    }

    @Test
    fun keepsExistingSpaceBeforeCursor() {
        assertEquals(InsertionResult("Go to Uppal", 11), TextInsertion.insert("Go to ", 6, 6, "Uppal"))
    }
}
