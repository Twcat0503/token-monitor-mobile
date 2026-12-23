package tokenmonitor.mobile.core.format

import kotlin.test.Test
import kotlin.test.assertEquals

class UnbrokenTest {
    @Test
    fun spacesNoLongerBreak() {
        assertEquals("resets\u00A08:32\u00A0PM", "resets 8:32 PM".unbroken())
    }

    @Test
    fun chineseIsJoinedToItsNeighbours() {
        assertEquals("下\u2060午\u206011:30\u00A0重\u2060置", "下午11:30 重置".unbroken())
    }

    @Test
    fun aRateStaysWhole() {
        assertEquals("119\u00A0tok/\u2060s", "119 tok/s".unbroken())
    }

    @Test
    fun emptyTextStaysEmpty() {
        assertEquals("", "".unbroken())
    }
}
