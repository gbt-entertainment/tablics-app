package com.example.nfc

import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import java.nio.ByteBuffer
import java.util.Arrays

/**
 * Host Card Emulation (HCE) service emulating an NFC Forum Type 4 Tag.
 * Enables instant Tap-to-Share between modern Android devices by broadcasting
 * the current schedule NDEF payload when phones are brought back-to-back.
 */
class TablicsApduService : HostApduService() {

    companion object {
        private val STATUS_SUCCESS = byteArrayOf(0x90.toByte(), 0x00.toByte())
        private val STATUS_FAILED = byteArrayOf(0x6F.toByte(), 0x00.toByte())

        // Standard NFC Forum Type 4 Tag NDEF Application AID: D2760000850101
        private val APDU_SELECT_NDEF_APP = byteArrayOf(
            0x00.toByte(), 0xA4.toByte(), 0x04.toByte(), 0x00.toByte(), 0x07.toByte(),
            0xD2.toByte(), 0x76.toByte(), 0x00.toByte(), 0x00.toByte(), 0x85.toByte(),
            0x01.toByte(), 0x01.toByte()
        )

        // Select Capability Container (CC) File (E103)
        private val APDU_SELECT_CC = byteArrayOf(
            0x00.toByte(), 0xA4.toByte(), 0x00.toByte(), 0x0C.toByte(), 0x02.toByte(),
            0xE1.toByte(), 0x03.toByte()
        )

        // Select NDEF Data File (E104)
        private val APDU_SELECT_NDEF = byteArrayOf(
            0x00.toByte(), 0xA4.toByte(), 0x00.toByte(), 0x0C.toByte(), 0x02.toByte(),
            0xE1.toByte(), 0x04.toByte()
        )

        // Capability Container (CC) file payload (15 bytes)
        private val CC_FILE = byteArrayOf(
            0x00.toByte(), 0x0F.toByte(), // CCLEN (15 bytes)
            0x20.toByte(),               // Mapping version 2.0
            0x00.toByte(), 0x7F.toByte(), // Max R-APDU size (127 bytes)
            0x00.toByte(), 0x7F.toByte(), // Max C-APDU size (127 bytes)
            0x04.toByte(), 0x06.toByte(), // NDEF File Control TLV Tag & length (6 bytes)
            0xE1.toByte(), 0x04.toByte(), // NDEF File ID (E104)
            0x10.toByte(), 0x00.toByte(), // Max NDEF File Size (4096 bytes)
            0x00.toByte(),               // Read access: Free
            0xFF.toByte()                // Write access: Read only
        )

        @Volatile
        var currentNdefData: ByteArray? = null

        fun setPayload(ndefBytes: ByteArray?) {
            currentNdefData = if (ndefBytes != null) {
                // Type 4 NDEF file starts with a 2-byte big-endian length
                val len = ndefBytes.size
                val file = ByteArray(len + 2)
                file[0] = ((len shr 8) and 0xFF).toByte()
                file[1] = (len and 0xFF).toByte()
                System.arraycopy(ndefBytes, 0, file, 2, len)
                file
            } else {
                null
            }
        }
    }

    private var selectedFile: SelectedFile = SelectedFile.NONE

    private enum class SelectedFile {
        NONE, CC, NDEF
    }

    override fun processCommandApdu(commandApdu: ByteArray?, extras: Bundle?): ByteArray {
        if (commandApdu == null || commandApdu.size < 4) {
            return STATUS_FAILED
        }

        // 1. SELECT NDEF Application
        if (commandApdu.size >= APDU_SELECT_NDEF_APP.size &&
            Arrays.equals(commandApdu.copyOfRange(0, APDU_SELECT_NDEF_APP.size), APDU_SELECT_NDEF_APP)
        ) {
            selectedFile = SelectedFile.NONE
            return STATUS_SUCCESS
        }

        // 2. SELECT CC File
        if (commandApdu.size >= APDU_SELECT_CC.size &&
            Arrays.equals(commandApdu.copyOfRange(0, APDU_SELECT_CC.size), APDU_SELECT_CC)
        ) {
            selectedFile = SelectedFile.CC
            return STATUS_SUCCESS
        }

        // 3. SELECT NDEF File
        if (commandApdu.size >= APDU_SELECT_NDEF.size &&
            Arrays.equals(commandApdu.copyOfRange(0, APDU_SELECT_NDEF.size), APDU_SELECT_NDEF)
        ) {
            selectedFile = SelectedFile.NDEF
            return STATUS_SUCCESS
        }

        // 4. READ BINARY (INS = 0xB0)
        if (commandApdu[1] == 0xB0.toByte()) {
            val offset = ((commandApdu[2].toInt() and 0xFF) shl 8) or (commandApdu[3].toInt() and 0xFF)
            val length = if (commandApdu.size > 4) (commandApdu[4].toInt() and 0xFF) else 0

            val source = when (selectedFile) {
                SelectedFile.CC -> CC_FILE
                SelectedFile.NDEF -> currentNdefData ?: return STATUS_FAILED
                SelectedFile.NONE -> return STATUS_FAILED
            }

            if (offset >= source.size) {
                return STATUS_SUCCESS
            }

            val readLen = if (length == 0 || offset + length > source.size) {
                source.size - offset
            } else {
                length
            }

            val response = ByteArray(readLen + 2)
            System.arraycopy(source, offset, response, 0, readLen)
            response[readLen] = 0x90.toByte()
            response[readLen + 1] = 0x00.toByte()
            return response
        }

        return STATUS_SUCCESS
    }

    override fun onDeactivated(reason: Int) {
        selectedFile = SelectedFile.NONE
    }
}
