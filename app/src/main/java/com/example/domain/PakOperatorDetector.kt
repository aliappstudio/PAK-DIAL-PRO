package com.example.domain

import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.EmergencyRedBg
import com.example.ui.theme.JazzAccent
import com.example.ui.theme.JazzBg
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.PtclAccent
import com.example.ui.theme.PtclBg
import com.example.ui.theme.ScomAccent
import com.example.ui.theme.ScomBg
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.TelenorAccent
import com.example.ui.theme.TelenorBg
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UfoneAccent
import com.example.ui.theme.UfoneBg
import com.example.ui.theme.ZongAccent
import com.example.ui.theme.ZongBg

enum class PakCarrier(
    val shortName: String,
    val accentColor: Color,
    val containerColor: Color
) {
    JAZZ("Jazz", JazzAccent, JazzBg),
    TELENOR("Telenor", TelenorAccent, TelenorBg),
    ZONG("Zong 4G", ZongAccent, ZongBg),
    UFONE("Ufone", UfoneAccent, UfoneBg),
    SCOM("SCOM", ScomAccent, ScomBg),
    PTCL("PTCL", PtclAccent, PtclBg),
    USSD("USSD", NeonGreen, NeonGreenContainer),
    EMERGENCY("Emergency", EmergencyRed, EmergencyRedBg),
    UNKNOWN("Pakistan", TextSecondary, SurfaceContainerHigh)
}

data class DetectedOperator(
    val carrier: PakCarrier,
    val title: String,
    val subtitle: String
)

object PakOperatorDetector {

    private val emergencyMap = mapOf(
        "15" to "Police Emergency",
        "1122" to "Rescue 1122 Ambulance",
        "115" to "Edhi Ambulance",
        "130" to "Motorway Police",
        "16" to "Fire Brigade",
        "112" to "National Emergency",
        "1991" to "FIA Cyber Crime",
        "1099" to "Human Rights Helpline",
        "1091" to "Women Helpline",
        "1218" to "PTCL Helpline"
    )

    private val ptclAreaCodes = mapOf(
        "021" to "Karachi",
        "042" to "Lahore",
        "051" to "Islamabad / Rawalpindi",
        "091" to "Peshawar",
        "081" to "Quetta",
        "041" to "Faisalabad",
        "061" to "Multan",
        "052" to "Sialkot",
        "055" to "Gujranwala",
        "022" to "Hyderabad",
        "071" to "Sukkur",
        "062" to "Bahawalpur",
        "053" to "Gujrat",
        "057" to "Attock",
        "044" to "Okara",
        "045" to "Mianwali",
        "046" to "Sahiwal",
        "048" to "Sargodha",
        "063" to "Bahawalnagar",
        "064" to "D.G. Khan",
        "066" to "Muzaffargarh",
        "068" to "Rahim Yar Khan",
        "074" to "Larkana",
        "023" to "Mirpurkhas",
        "024" to "Nawabshah",
        "093" to "Mardan",
        "094" to "Swat",
        "096" to "D.I. Khan",
        "0992" to "Abbottabad",
        "0544" to "Jhelum",
        "058" to "AJK / Gilgit-Baltistan"
    )

    fun stripFormatting(raw: String): String =
        raw.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }

    fun normalizeToLocal(raw: String): String {
        val cleaned = stripFormatting(raw)
        if (cleaned.contains('*') || cleaned.contains('#')) return cleaned
        return when {
            cleaned.startsWith("+92") -> "0" + cleaned.removePrefix("+92")
            cleaned.startsWith("0092") -> "0" + cleaned.removePrefix("0092")
            cleaned.startsWith("92") && cleaned.length >= 4 -> "0" + cleaned.removePrefix("92")
            cleaned.startsWith("3") && cleaned.length >= 3 -> "0$cleaned"
            else -> cleaned
        }
    }

    fun convertPlus92Preference(raw: String, usePlus92: Boolean): String {
        val cleaned = stripFormatting(raw)
        if (cleaned.isEmpty() || cleaned.contains('*') || cleaned.contains('#')) return cleaned
        if (cleaned.length <= 4 && emergencyMap.containsKey(cleaned)) return cleaned
        val local = normalizeToLocal(cleaned)
        return if (usePlus92) {
            if (local.startsWith("0") && local.length > 1) {
                "+92" + local.drop(1)
            } else if (!local.startsWith("+")) {
                "+92$local"
            } else {
                local
            }
        } else {
            local
        }
    }

    fun isPlus92Formatted(raw: String): Boolean {
        val cleaned = stripFormatting(raw)
        return cleaned.startsWith("+92") || cleaned.startsWith("0092")
    }

    fun detect(raw: String): DetectedOperator? {
        val cleaned = stripFormatting(raw)
        if (cleaned.isEmpty()) return null

        if (cleaned.startsWith("*") || cleaned.contains("#")) {
            val carrierHint = when {
                cleaned == "*101#" || cleaned == "*99#" || cleaned == "*112#" -> "Jazz Service Code"
                cleaned == "*444#" || cleaned == "*7421#" || cleaned == "*999#" -> "Telenor Service Code"
                cleaned == "*222#" || cleaned == "*8#" || cleaned == "*102#" || cleaned == "*911#" -> "Zong Service Code"
                cleaned == "*706#" || cleaned == "*124#" || cleaned == "*780*3#" || cleaned == "*456#" -> "Ufone Service Code"
                else -> "USSD Service Code"
            }
            return DetectedOperator(
                carrier = PakCarrier.USSD,
                title = "USSD Shortcut",
                subtitle = carrierHint
            )
        }

        emergencyMap[cleaned]?.let { serviceName ->
            val carrier = if (cleaned == "1218") PakCarrier.PTCL else PakCarrier.EMERGENCY
            return DetectedOperator(
                carrier = carrier,
                title = serviceName,
                subtitle = "Official Helpline ($cleaned)"
            )
        }

        val local = normalizeToLocal(cleaned)
        if (local.length < 3) {
            return if (cleaned.startsWith("+92")) {
                DetectedOperator(
                    carrier = PakCarrier.UNKNOWN,
                    title = "Pakistan (+92)",
                    subtitle = "Enter mobile or city code"
                )
            } else null
        }

        // Mobile prefixes: 03xx (3 or 4+ digits)
        if (local.startsWith("03")) {
            val prefix3 = local.take(3)
            val prefix4 = if (local.length >= 4) local.take(4) else null

            return when {
                prefix4 != null && prefix4 in "0300".."0309" -> DetectedOperator(
                    carrier = PakCarrier.JAZZ,
                    title = "Jazz",
                    subtitle = "Mobilink 4G ($prefix4)"
                )
                prefix4 != null && prefix4 in "0320".."0329" -> DetectedOperator(
                    carrier = PakCarrier.JAZZ,
                    title = "Jazz / Warid",
                    subtitle = "Jazz 4G Network ($prefix4)"
                )
                prefix4 != null && prefix4 in "0310".."0319" -> DetectedOperator(
                    carrier = PakCarrier.ZONG,
                    title = "Zong 4G",
                    subtitle = "CMPak Network ($prefix4)"
                )
                prefix4 != null && prefix4 in "0330".."0339" -> DetectedOperator(
                    carrier = PakCarrier.UFONE,
                    title = "Ufone 4G",
                    subtitle = "PTML Network ($prefix4)"
                )
                prefix4 != null && prefix4 in "0340".."0349" -> DetectedOperator(
                    carrier = PakCarrier.TELENOR,
                    title = "Telenor",
                    subtitle = "Telenor Pakistan ($prefix4)"
                )
                prefix4 == "0355" -> DetectedOperator(
                    carrier = PakCarrier.SCOM,
                    title = "SCOM",
                    subtitle = "AJK & Gilgit-Baltistan (0355)"
                )
                prefix3 == "030" || prefix3 == "032" -> DetectedOperator(
                    carrier = PakCarrier.JAZZ,
                    title = "Jazz",
                    subtitle = "Prefix $prefix3..."
                )
                prefix3 == "031" -> DetectedOperator(
                    carrier = PakCarrier.ZONG,
                    title = "Zong 4G",
                    subtitle = "Prefix 031..."
                )
                prefix3 == "033" -> DetectedOperator(
                    carrier = PakCarrier.UFONE,
                    title = "Ufone 4G",
                    subtitle = "Prefix 033..."
                )
                prefix3 == "034" -> DetectedOperator(
                    carrier = PakCarrier.TELENOR,
                    title = "Telenor",
                    subtitle = "Prefix 034..."
                )
                prefix3 == "035" -> DetectedOperator(
                    carrier = PakCarrier.SCOM,
                    title = "SCOM",
                    subtitle = "Special Communications (035x)"
                )
                else -> DetectedOperator(
                    carrier = PakCarrier.UNKNOWN,
                    title = "Pakistan Mobile",
                    subtitle = "Prefix $prefix3"
                )
            }
        }

        // PTCL 4-digit area codes first (e.g. 0992 Abbottabad, 0544 Jhelum)
        if (local.length >= 4) {
            ptclAreaCodes[local.take(4)]?.let { city ->
                return DetectedOperator(
                    carrier = PakCarrier.PTCL,
                    title = "PTCL • $city",
                    subtitle = "Landline (${local.take(4)})"
                )
            }
        }
        // PTCL 3-digit area codes
        ptclAreaCodes[local.take(3)]?.let { city ->
            return DetectedOperator(
                carrier = PakCarrier.PTCL,
                title = "PTCL • $city",
                subtitle = "Landline (${local.take(3)})"
            )
        }

        if (cleaned.startsWith("+") && !cleaned.startsWith("+92")) {
            return DetectedOperator(
                carrier = PakCarrier.UNKNOWN,
                title = "International",
                subtitle = "Global dial format"
            )
        }

        return null
    }

    fun formatForDisplay(raw: String): String {
        val cleaned = stripFormatting(raw)
        if (cleaned.isEmpty()) return ""
        if (cleaned.contains('*') || cleaned.contains('#')) return cleaned

        if (cleaned.startsWith("+92")) {
            val rest = cleaned.drop(3)
            return when {
                rest.isEmpty() -> "+92"
                rest.length <= 3 -> "+92 $rest"
                else -> "+92 ${rest.take(3)} ${rest.drop(3)}"
            }
        }
        if (cleaned.startsWith("03") && cleaned.length > 4) {
            return "${cleaned.take(4)} ${cleaned.drop(4)}"
        }
        if (cleaned.startsWith("0") && cleaned.length > 3 && !cleaned.startsWith("03")) {
            val areaLen = if (cleaned.startsWith("0992") || cleaned.startsWith("0544")) 4 else 3
            if (cleaned.length > areaLen) {
                return "${cleaned.take(areaLen)} ${cleaned.drop(areaLen)}"
            }
        }
        return cleaned
    }

    /**
     * Builds a native Android tel: URI, properly encoding '#' as '%23' so USSD codes
     * like *101# or *444# pass intact to the system phone dialer.
     */
    fun buildTelUri(rawNumber: String): Uri {
        val cleaned = stripFormatting(rawNumber)
        val encoded = cleaned.replace("#", "%23")
        return Uri.parse("tel:$encoded")
    }

    fun t9CharToDigit(c: Char): Char? = when (c.uppercaseChar()) {
        'A', 'B', 'C' -> '2'
        'D', 'E', 'F' -> '3'
        'G', 'H', 'I' -> '4'
        'J', 'K', 'L' -> '5'
        'M', 'N', 'O' -> '6'
        'P', 'Q', 'R', 'S' -> '7'
        'T', 'U', 'V' -> '8'
        'W', 'X', 'Y', 'Z' -> '9'
        in '0'..'9' -> c
        else -> null
    }

    fun toT9Digits(text: String): String =
        buildString {
            for (ch in text) {
                t9CharToDigit(ch)?.let { append(it) }
            }
        }

    fun matchesT9(query: String, contactName: String, phoneNumber: String): Boolean {
        val cleanQuery = stripFormatting(query)
        if (cleanQuery.isEmpty()) return false
        val normalizedPhone = normalizeToLocal(phoneNumber)
        val rawDigits = stripFormatting(phoneNumber)
        if (normalizedPhone.contains(cleanQuery) || rawDigits.contains(cleanQuery)) {
            return true
        }
        val queryDigitsOnly = cleanQuery.filter { it.isDigit() }
        if (queryDigitsOnly.length >= 2) {
            val nameDigits = toT9Digits(contactName)
            if (nameDigits.contains(queryDigitsOnly)) return true
            // Also check initials/word starts
            val words = contactName.split(' ').filter { it.isNotBlank() }
            if (words.any { toT9Digits(it).startsWith(queryDigitsOnly) }) return true
        }
        return false
    }
}
