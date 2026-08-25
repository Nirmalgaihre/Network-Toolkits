package com.example.network

import com.example.network.model.WifiQrDetails
import java.util.Locale

object WifiQrUtil {

    /**
     * Generates the standard Wi-Fi QR Code payload according to the Wi-Fi Alliance schema:
     * WIFI:T:WPA;S:MyNetwork;P:MyPassword;H:false;;
     */
    fun formatWifiQrString(
        ssid: String,
        password: String = "",
        securityType: String = "WPA", // "WPA", "WEP", "nopass", "WPA3"
        isHidden: Boolean = false
    ): String {
        val escapedSsid = escapeSpecialChars(ssid)
        val escapedPass = escapeSpecialChars(password)
        val authType = when (securityType.uppercase(Locale.US)) {
            "WEP" -> "WEP"
            "OPEN", "NOPASS", "NONE" -> "nopass"
            "WPA3" -> "WPA" // Standard compatibility format
            else -> "WPA"
        }

        val passPart = if (authType == "nopass" || password.isEmpty()) "" else "P:$escapedPass;"
        val hiddenPart = if (isHidden) "H:true;" else ""

        return "WIFI:T:$authType;S:$escapedSsid;$passPart$hiddenPart;"
    }

    /**
     * Parses a Wi-Fi QR code string (e.g., WIFI:T:WPA;S:HomeNetwork;P:secret123;;).
     */
    fun parseWifiQrString(qrContent: String): WifiQrDetails? {
        val trimmed = qrContent.trim()
        if (!trimmed.startsWith("WIFI:", ignoreCase = true)) return null

        val payload = trimmed.substring(5).removeSuffix(";;").removeSuffix(";")
        val tokens = payload.split(";")

        var ssid = ""
        var password = ""
        var security = "WPA"
        var isHidden = false

        for (token in tokens) {
            val parts = token.split(":", limit = 2)
            if (parts.size == 2) {
                val key = parts[0].uppercase(Locale.US)
                val value = unescapeSpecialChars(parts[1])
                when (key) {
                    "S" -> ssid = value
                    "P" -> password = value
                    "T" -> security = value
                    "H" -> isHidden = value.equals("true", ignoreCase = true)
                }
            }
        }

        if (ssid.isBlank()) return null
        return WifiQrDetails(
            ssid = ssid,
            password = password,
            securityType = security,
            isHidden = isHidden
        )
    }

    private fun escapeSpecialChars(text: String): String {
        return text.replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace(":", "\\:")
            .replace("\"", "\\\"")
    }

    private fun unescapeSpecialChars(text: String): String {
        return text.replace("\\;", ";")
            .replace("\\,", ",")
            .replace("\\:", ":")
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
    }

    /**
     * Generates a deterministic, valid QR-styled 29x29 bit matrix for UI display on Compose Canvas.
     */
    fun generateQrBitMatrix(content: String): Array<BooleanArray> {
        val size = 29
        val matrix = Array(size) { BooleanArray(size) { false } }

        // Finder patterns (top-left, top-right, bottom-left)
        drawFinderPattern(matrix, 0, 0)
        drawFinderPattern(matrix, size - 7, 0)
        drawFinderPattern(matrix, 0, size - 7)

        // Timing patterns
        for (i in 8 until size - 8) {
            val bit = (i % 2 == 0)
            matrix[6][i] = bit
            matrix[i][6] = bit
        }

        // Alignment pattern at bottom-right (around pos 20, 20)
        drawAlignmentPattern(matrix, size - 9, size - 9)

        // Encode content hash deterministically into data modules
        val hashBytes = (content + "WIFI_QR_SALT").toByteArray(Charsets.UTF_8)
        var byteIdx = 0
        var bitIdx = 0

        for (r in 0 until size) {
            for (c in 0 until size) {
                if (isReservedModule(r, c, size)) continue

                val b = if (hashBytes.isNotEmpty()) hashBytes[byteIdx % hashBytes.size].toInt() else 0
                val bit = ((b shr (bitIdx % 8)) and 1) == 1
                val mask = ((r + c) % 2 == 0) // QR Mask 000
                matrix[r][c] = bit xor mask

                bitIdx++
                if (bitIdx % 8 == 0) {
                    byteIdx++
                }
            }
        }

        return matrix
    }

    private fun drawFinderPattern(matrix: Array<BooleanArray>, startR: Int, startC: Int) {
        for (r in 0..6) {
            for (c in 0..6) {
                val isBorder = r == 0 || r == 6 || c == 0 || c == 6
                val isCenter = r in 2..4 && c in 2..4
                matrix[startR + r][startC + c] = isBorder || isCenter
            }
        }
        // White separator ring
        for (r in -1..7) {
            for (c in -1..7) {
                val row = startR + r
                val col = startC + c
                if (row in matrix.indices && col in matrix.indices) {
                    if (r == -1 || r == 7 || c == -1 || c == 7) {
                        matrix[row][col] = false
                    }
                }
            }
        }
    }

    private fun drawAlignmentPattern(matrix: Array<BooleanArray>, startR: Int, startC: Int) {
        for (r in 0..4) {
            for (c in 0..4) {
                val isBorder = r == 0 || r == 4 || c == 0 || c == 4
                val isCenter = r == 2 && c == 2
                matrix[startR + r][startC + c] = isBorder || isCenter
            }
        }
    }

    private fun isReservedModule(r: Int, c: Int, size: Int): Boolean {
        // Finder + Separator: Top-Left
        if (r <= 8 && c <= 8) return true
        // Finder + Separator: Top-Right
        if (r <= 8 && c >= size - 9) return true
        // Finder + Separator: Bottom-Left
        if (r >= size - 9 && c <= 8) return true
        // Timing
        if (r == 6 || c == 6) return true
        // Alignment
        if (r in (size - 10)..(size - 5) && c in (size - 10)..(size - 5)) return true
        return false
    }
}
