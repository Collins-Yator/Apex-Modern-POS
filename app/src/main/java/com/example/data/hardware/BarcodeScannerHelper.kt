package com.example.data.hardware

import android.view.KeyEvent

/**
 * Handles Bluetooth / USB hardware barcode scanner inputs (which act as HID keyboards emitting characters followed by ENTER)
 */
class HardwareBarcodeScannerListener(
    private val onBarcodeScanned: (String) -> Unit
) {
    private val buffer = StringBuilder()
    private var lastKeyTimestamp: Long = 0L

    fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return false

        val currentTime = System.currentTimeMillis()
        // If delay between keystrokes is more than 200ms, reset buffer (user is probably typing manually)
        if (currentTime - lastKeyTimestamp > 250) {
            buffer.clear()
        }
        lastKeyTimestamp = currentTime

        if (event.keyCode == KeyEvent.KEYCODE_ENTER) {
            val barcode = buffer.toString().trim()
            buffer.clear()
            if (barcode.isNotBlank()) {
                onBarcodeScanned(barcode)
                return true
            }
            return false
        }

        val unicodeChar = event.unicodeChar
        if (unicodeChar != 0 && !Character.isISOControl(unicodeChar)) {
            buffer.append(unicodeChar.toChar())
        }

        return false
    }
}
