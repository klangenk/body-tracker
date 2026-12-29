package com.bodytracker.tape

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lines as captured from real tapes by the projects named in [TapeProtocol]. */
class TapeProtocolTest {

    private fun decode(line: String) = TapeDecoder().decode(line.toByteArray(Charsets.US_ASCII))

    @Test
    fun `length is metric whatever the display shows`() {
        assertEquals(TapeReading(800, circumferenceMode = false, savePressed = false), decode("*08000;00000;0000PM\n"))
        assertEquals(315, decode("*03150;00000;0000PI\n")?.millimeters)
        assertEquals(1000, decode("*10000;00000;0001PI\n")?.millimeters)
    }

    @Test
    fun `mode flag tells circumference from length`() {
        assertTrue(decode("*03000;00000;0001PM\n")!!.circumferenceMode)
        assertFalse(decode("*02780;00000;0000PM\n")!!.circumferenceMode)
    }

    @Test
    fun `a burst of save lines is one press`() {
        val decoder = TapeDecoder()
        fun presses(vararg lines: String) =
            lines.count { decoder.decode(it.toByteArray())!!.savePressed }

        val live = "*03880;00000;0000PM\n"
        val save = "*03880;00000;0000SM\n"
        assertEquals(1, presses(live, save, save, save, save, live))
        assertEquals(1, presses(save, save, live))
    }

    @Test
    fun `zeroing the tape is not a press`() {
        assertEquals(TapeReading(0, circumferenceMode = false, savePressed = false), decode("*00000;00000;0000SM\n"))
    }

    @Test
    fun `everything else is ignored`() {
        assertNull(TapeDecoder().decode(ByteArray(20)))
        assertNull(TapeDecoder().decode(ByteArray(0)))
        assertNull(decode("*0800"))
        assertNull(decode("*08x00;00000;0000PM\n"))
        assertNull(decode("*08000;00000;0000XM\n"))
    }

    @Test
    fun `tapes are recognised by name or manufacturer data`() {
        assertTrue(TapeProtocol.isTape("ES-Tape", null))
        assertTrue(TapeProtocol.isTape("ES_TAPE", null))
        assertTrue(TapeProtocol.isTape("R-Y001", null))
        assertTrue(TapeProtocol.isTape(null, byteArrayOf(0, 8, 0, 0x0a)))
        assertFalse(TapeProtocol.isTape("ES-CS20M", byteArrayOf(0, 4)))  // RENPHO bathroom scale
        assertFalse(TapeProtocol.isTape(null, null))
    }
}
