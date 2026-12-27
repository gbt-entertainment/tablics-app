package com.example.nfc

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.nfc.tech.Ndef
import android.os.Build
import android.os.Bundle
import android.util.Log

object TablicsNfcManager {

    private const val TAG = "TablicsNfcManager"
    const val MIME_TYPE = "application/vnd.com.example.tablics"

    fun isNfcSupported(context: Context): Boolean {
        return try {
            NfcAdapter.getDefaultAdapter(context.applicationContext) != null
        } catch (_: Exception) {
            false
        }
    }

    fun isNfcEnabled(context: Context): Boolean {
        return try {
            val adapter = NfcAdapter.getDefaultAdapter(context.applicationContext)
            adapter != null && adapter.isEnabled
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Starts broadcasting the compressed schedule payload via both
     * Host Card Emulation (Type 4 Tag) and NDEF push.
     */
    fun startBroadcastingSchedule(activity: Activity, payloadString: String) {
        try {
            val mimeRecord = NdefRecord.createMime(
                MIME_TYPE,
                payloadString.toByteArray(Charsets.UTF_8)
            )
            val aarRecord = NdefRecord.createApplicationRecord(activity.packageName)
            val ndefMessage = NdefMessage(arrayOf(mimeRecord, aarRecord))

            // Set payload for Host Card Emulation (for modern Android-to-Android touch)
            TablicsApduService.setPayload(ndefMessage.toByteArray())
            Log.d(TAG, "Started NFC HCE broadcasting of schedule (length: ${payloadString.length})")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start NFC broadcast", e)
        }
    }

    /**
     * Stops broadcasting when the share dialog is closed.
     */
    fun stopBroadcastingSchedule(activity: Activity) {
        try {
            TablicsApduService.setPayload(null)
            Log.d(TAG, "Stopped NFC HCE broadcasting")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop NFC broadcast", e)
        }
    }

    /**
     * Activates NFC Reader Mode to detect other phones or NFC tags tapped back-to-back.
     */
    fun enableReaderMode(activity: Activity, onPayloadReceived: (String) -> Unit) {
        try {
            val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
            if (!adapter.isEnabled) return

            val options = Bundle()
            options.putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, 250)

            val flags = NfcAdapter.FLAG_READER_NFC_A or
                    NfcAdapter.FLAG_READER_NFC_B or
                    NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK

            adapter.enableReaderMode(
                activity,
                { tag ->
                    readPayloadFromTag(tag)?.let { payload ->
                        activity.runOnUiThread {
                            onPayloadReceived(payload)
                        }
                    }
                },
                flags,
                options
            )
            Log.d(TAG, "NFC Reader Mode enabled")
        } catch (e: Exception) {
            Log.e(TAG, "Error enabling NFC Reader Mode", e)
        }
    }

    /**
     * Disables Reader Mode when activity pauses.
     */
    fun disableReaderMode(activity: Activity) {
        try {
            val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
            adapter.disableReaderMode(activity)
            Log.d(TAG, "NFC Reader Mode disabled")
        } catch (e: Exception) {
            Log.e(TAG, "Error disabling NFC Reader Mode", e)
        }
    }

    /**
     * Reads the NDEF payload from a scanned Tag (via Ndef or IsoDep).
     */
    private fun readPayloadFromTag(tag: Tag): String? {
        // Method 1: Try standard Ndef tech
        try {
            val ndef = Ndef.get(tag)
            if (ndef != null) {
                ndef.connect()
                val message = ndef.ndefMessage
                ndef.close()
                if (message != null) {
                    val payload = extractPayloadFromMessage(message)
                    if (payload != null) return payload
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Ndef.get() read failed, falling back to IsoDep: ${e.message}")
        }

        // Method 2: Try IsoDep (APDU communication for Type 4 Tag HCE)
        try {
            val isoDep = IsoDep.get(tag)
            if (isoDep != null) {
                isoDep.connect()
                isoDep.timeout = 3000

                // 1. Select NDEF Application
                val selectApp = byteArrayOf(
                    0x00.toByte(), 0xA4.toByte(), 0x04.toByte(), 0x00.toByte(), 0x07.toByte(),
                    0xD2.toByte(), 0x76.toByte(), 0x00.toByte(), 0x00.toByte(), 0x85.toByte(),
                    0x01.toByte(), 0x01.toByte(), 0x00.toByte()
                )
                val respApp = isoDep.transceive(selectApp)
                if (isSuccess(respApp)) {
                    // 2. Select NDEF File (E104)
                    val selectNdef = byteArrayOf(
                        0x00.toByte(), 0xA4.toByte(), 0x00.toByte(), 0x0C.toByte(), 0x02.toByte(),
                        0xE1.toByte(), 0x04.toByte()
                    )
                    val respNdef = isoDep.transceive(selectNdef)
                    if (isSuccess(respNdef)) {
                        // 3. Read NLEN (first 2 bytes)
                        val readNlen = byteArrayOf(
                            0x00.toByte(), 0xB0.toByte(), 0x00.toByte(), 0x00.toByte(), 0x02.toByte()
                        )
                        val respNlen = isoDep.transceive(readNlen)
                        if (respNlen.size >= 4 && isSuccess(respNlen.copyOfRange(respNlen.size - 2, respNlen.size))) {
                            val nlen = ((respNlen[0].toInt() and 0xFF) shl 8) or (respNlen[1].toInt() and 0xFF)
                            if (nlen in 1..8192) {
                                // 4. Read NDEF message bytes
                                val messageBytes = ByteArray(nlen)
                                var offset = 2
                                var bytesRead = 0
                                while (bytesRead < nlen) {
                                    val chunkSize = minOf(128, nlen - bytesRead)
                                    val readCmd = byteArrayOf(
                                        0x00.toByte(), 0xB0.toByte(),
                                        ((offset shr 8) and 0xFF).toByte(),
                                        (offset and 0xFF).toByte(),
                                        chunkSize.toByte()
                                    )
                                    val respChunk = isoDep.transceive(readCmd)
                                    if (respChunk.size >= chunkSize + 2 &&
                                        isSuccess(respChunk.copyOfRange(respChunk.size - 2, respChunk.size))
                                    ) {
                                        System.arraycopy(respChunk, 0, messageBytes, bytesRead, chunkSize)
                                        bytesRead += chunkSize
                                        offset += chunkSize
                                    } else {
                                        break
                                    }
                                }

                                if (bytesRead == nlen) {
                                    isoDep.close()
                                    val ndefMessage = NdefMessage(messageBytes)
                                    return extractPayloadFromMessage(ndefMessage)
                                }
                            }
                        }
                    }
                }
                isoDep.close()
            }
        } catch (e: Exception) {
            Log.d(TAG, "IsoDep transceive failed: ${e.message}")
        }

        return null
    }

    private fun isSuccess(response: ByteArray?): Boolean {
        if (response == null || response.size < 2) return false
        val sw1 = response[response.size - 2]
        val sw2 = response[response.size - 1]
        return sw1 == 0x90.toByte() && sw2 == 0x00.toByte()
    }

    private fun extractPayloadFromMessage(message: NdefMessage): String? {
        for (record in message.records) {
            try {
                val payloadBytes = record.payload ?: continue
                val text = String(payloadBytes, Charsets.UTF_8)
                if (text.startsWith("TABLICS:")) {
                    return text
                }
            } catch (_: Exception) {}
        }
        return null
    }

    /**
     * Extracts payload from an NFC Intent (e.g. onNewIntent or ACTION_NDEF_DISCOVERED).
     */
    fun extractPayloadFromIntent(intent: Intent?): String? {
        if (intent == null) return null
        val action = intent.action ?: return null
        if (action != NfcAdapter.ACTION_NDEF_DISCOVERED &&
            action != NfcAdapter.ACTION_TECH_DISCOVERED &&
            action != NfcAdapter.ACTION_TAG_DISCOVERED
        ) {
            return null
        }

        val rawMessages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, NdefMessage::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
        } ?: return null

        for (raw in rawMessages) {
            val message = raw as? NdefMessage ?: continue
            val payload = extractPayloadFromMessage(message)
            if (payload != null) return payload
        }
        return null
    }
}
