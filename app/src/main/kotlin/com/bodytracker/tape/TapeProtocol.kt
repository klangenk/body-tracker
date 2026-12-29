package com.bodytracker.tape

import java.util.UUID

/**
 * RENPHO smart tape measure (RF-BMF01 "ES-Tape", R-Y001). RENPHO doesn't publish the protocol;
 * this follows what several independent projects captured from real tapes, for example
 * https://github.com/lapelotanodobla/ha-renpho-smart-tape/blob/HEAD/PROTOCOL.md
 *
 * No pairing and no commands: after subscribing, the tape sends 20-byte ASCII lines such as
 * `*08000;00000;0001PM\n`:
 *  - 1..5   length in tenths of a millimetre, whatever unit the display shows
 *  - 16     mode: 0 length, 1 circumference (the tape then adds 22 mm for its locking pin)
 *  - 17     P while measuring, S for a burst of about four lines when the save button is pressed
 *  - 18     display unit: M or I
 */
object TapeProtocol {
    val SERVICE: UUID = UUID.fromString("0783b03e-8535-b5a0-7140-a304d2495cb7")
    val READINGS: UUID = UUID.fromString("0783b03e-8535-b5a0-7140-a304d2495cb8")

    const val RENPHO_MANUFACTURER_ID = 0x1A10

    private val NAMES = listOf("ES-Tape", "ES_TAPE", "R-Y00")
    private const val FRAME_LENGTH = 20

    /** Names differ between models, but the manufacturer data marks tapes with 00 08. */
    fun isTape(name: String?, renphoData: ByteArray?): Boolean =
        NAMES.any { name?.startsWith(it, ignoreCase = true) == true } ||
            (renphoData != null && renphoData.size >= 2 &&
                renphoData[0] == 0.toByte() && renphoData[1] == 8.toByte())

    /** Null for the all-zero filler lines and anything else that isn't a reading. */
    internal fun parse(data: ByteArray): Frame? {
        if (data.size != FRAME_LENGTH) return null
        val line = String(data, Charsets.US_ASCII)
        if (line[0] != '*' || line[6] != ';' || line[12] != ';') return null
        val digits = line.substring(1, 6)
        if (!digits.all { it in '0'..'9' }) return null
        val saving = when (line[17]) {
            'P' -> false
            'S' -> true
            else -> return null
        }
        return Frame(
            millimeters = (digits.toInt() + 5) / 10,
            circumferenceMode = line[16] == '1',
            saving = saving
        )
    }

    internal data class Frame(val millimeters: Int, val circumferenceMode: Boolean, val saving: Boolean)
}

data class TapeReading(
    val millimeters: Int,
    val circumferenceMode: Boolean,
    /** True exactly once per press of the tape's save button. */
    val savePressed: Boolean
)

/** Turns the lines of one connection into readings and each burst of save lines into one press. */
class TapeDecoder {
    private var inBurst = false

    fun decode(data: ByteArray): TapeReading? {
        val frame = TapeProtocol.parse(data) ?: return null
        val pressed = frame.saving && !inBurst
        inBurst = frame.saving
        return TapeReading(
            millimeters = frame.millimeters,
            circumferenceMode = frame.circumferenceMode,
            // Holding the button zeroes the tape, which arrives as a save at 0
            savePressed = pressed && frame.millimeters > 0
        )
    }
}
