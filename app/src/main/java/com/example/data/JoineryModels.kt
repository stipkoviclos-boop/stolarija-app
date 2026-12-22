package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

enum class JoineryMaterial(val label: String, val shortCode: String) {
    PVC("PVC", "PVC"),
    ALU("ALU", "ALU")
}

object JoineryOptions {
    val pvcProfiles = listOf("PVC")

    val aluProfiles = listOf(
        "ALU hladni profil",
        "ALU s prekinutim toplinskim mostom",
        "ALU klizni sustav"
    )

    fun profilesFor(material: String): List<String> = when (material) {
        JoineryMaterial.ALU.name -> aluProfiles
        else -> pvcProfiles
    }

    val elementTypes = listOf(
        "Jednokrilni prozor",
        "Dvokrilni prozor",
        "Fiksna stijena",
        "Balkonska vrata",
        "Klizna stijena",
        "Ulazna vrata",
        "Grilja"
    )

    val openingDirections = listOf(
        "Desno",
        "Lijevo",
        "Ventus",
        "Fiksno"
    )

    val openingMechanisms = listOf(
        "Otklopno zaokretni",
        "Zaokretni"
    )

    fun parseOpening(raw: String): Pair<String, String> {
        return when {
            raw.equals("Fiksno", ignoreCase = true) -> "Fiksno" to ""
            raw.contains("Ventus", ignoreCase = true) -> "Ventus" to ""
            raw.equals("Nagibno-okretno", ignoreCase = true) -> "Desno" to "Otklopno zaokretni"
            raw.contains(" - ") -> {
                val sidePart = raw.substringBefore(" - ").trim()
                val mechPart = raw.substringAfter(" - ").trim()
                val validSide = if (sidePart.equals("Lijevo", true)) "Lijevo" else "Desno"
                val validMech = when {
                    mechPart.contains("Zaokretni", true) && !mechPart.contains("Otklopno", true) -> "Zaokretni"
                    else -> "Otklopno zaokretni"
                }
                validSide to validMech
            }
            raw.equals("Lijevo", ignoreCase = true) -> "Lijevo" to "Otklopno zaokretni"
            raw.equals("Desno", ignoreCase = true) -> "Desno" to "Otklopno zaokretni"
            else -> "Desno" to "Otklopno zaokretni"
        }
    }

    val handlePositions = listOf(
        "Na sredini",
        "Spuštena (300 mm od dna)"
    )

    fun formatOpening(side: String, mechanism: String): String {
        return if (side == "Fiksno" || side == "Ventus") side else "$side - $mechanism"
    }

    val colors = listOf(
        "Bijela",
        "Antracit",
        "Zlatni hrast",
        "Orah",
        "Ostalo"
    )

    val glassTypes = listOf(
        "Dvoslojno IZO",
        "Troslojno IZO",
        "Satinato/mutno",
        "Kaljeno"
    )

    val generalNotePresets = listOf(
        "Prizemlje",
        "1. kat",
        "2. kat",
        "Otežan pristup / lift",
        "Završna zidarska obrada"
    )
    val shutterDrives = listOf(
        "Ručni pogon",
        "Na motor"
    )

    const val DEFAULT_NADPROZORSKA_BOX_MM = 185

    val mosquitoNetTypes = listOf(
        "Rolo",
        "Plisse",
        "Klizna komarica"
    )

    val slidingMosquitoWings = listOf(
        "Jednokrilna",
        "Dvokrilna"
    )

    fun formatMosquitoNetLabel(type: String, wings: String, short: Boolean = false): String {
        val cleanType = type.ifBlank { mosquitoNetTypes.first() }
        val cleanWings = wings.ifBlank { slidingMosquitoWings.first() }
        return when {
            cleanType.equals("Klizna komarica", ignoreCase = true) -> {
                if (short) {
                    if (cleanWings.equals("Dvokrilna", ignoreCase = true)) "Klizna kom. (2 kr.)"
                    else "Klizna kom. (1 kr.)"
                } else {
                    "Klizna komarica (${cleanWings.lowercase(Locale.forLanguageTag("hr-HR"))})"
                }
            }
            short -> "Kom. $cleanType"
            else -> "Komarnik: $cleanType"
        }
    }

    val griljaKinds = listOf(
        "Prozorska",
        "Balkonska"
    )

    val griljaWings = listOf(
        "Jednokrilna",
        "Dvokrilna",
        "Trokrilna",
        "Četverokrilna"
    )

    fun griljaWingCount(wings: String): Int = when {
        wings.contains("Četvero", ignoreCase = true) || wings.contains("Cetvero", ignoreCase = true) -> 4
        wings.contains("Trokril", ignoreCase = true) -> 3
        wings.contains("Dvokril", ignoreCase = true) -> 2
        else -> 1
    }

    const val BALCONY_GRILJA_RAIL_HEIGHT_MM = 800

    fun formatGriljaLabel(kind: String, wings: String, short: Boolean = false): String {
        val cleanKind = kind.ifBlank { griljaKinds.first() }
        val cleanWings = wings.ifBlank { griljaWings.first() }
        val hr = Locale.forLanguageTag("hr-HR")
        val isBalcony = cleanKind.equals("Balkonska", true)
        return if (short) {
            if (isBalcony) "Grilje (balk. ${griljaWingCount(cleanWings)}K, pr.${BALCONY_GRILJA_RAIL_HEIGHT_MM})"
            else "Grilje (proz. ${griljaWingCount(cleanWings)}K)"
        } else {
            if (isBalcony) "Grilje (${cleanKind.lowercase(hr)}, ${cleanWings.lowercase(hr)}, prečka $BALCONY_GRILJA_RAIL_HEIGHT_MM mm)"
            else "Grilje (${cleanKind.lowercase(hr)}, ${cleanWings.lowercase(hr)})"
        }
    }
}

enum class AddonOption(val key: String, val label: String, val shortLabel: String) {
    INNER_SHUTTER("inner_shutter", "Nadprozorska roleta", "Nadproz. roleta"),
    OUTER_SHUTTER("outer_shutter", "Predprozorska roleta", "Predproz. roleta"),
    GRILJE("grilje", "Grilje", "Grilje"),
    MOSQUITO_NET("mosquito_net", "Komarnik", "Komarnik"),
    OUTER_SILL("outer_sill", "Vanjska klupčica", "V. klupčica"),
    INNER_SILL("inner_sill", "Unutarnja klupčica", "U. klupčica"),
    EXTENSION("extension", "Podštok", "Podštok")
}

data class CalculatedDimensions(
    val openingWidthMm: Int,
    val openingHeightMm: Int,
    val deductionPerSideMm: Int,
    val widthDeductionMm: Int,
    val heightDeductionMm: Int,
    val podstokDeductedMm: Int,
    val shutterBoxDeductedMm: Int,
    val extWidthTotalMm: Int,
    val extHeightTotalMm: Int,
    val workingWidthMm: Int,
    val workingHeightMm: Int,
    val areaSqmPerUnit: Double
)

fun calculateWorkingDimensions(
    widthMm: Int,
    heightMm: Int,
    deductionPerSideMm: Int,
    applyBothSides: Boolean = true,
    hasPodstok: Boolean = false,
    podstokHeightMm: Int = 30,
    hasNadprozorskaRoleta: Boolean = false,
    shutterBoxHeightMm: Int = JoineryOptions.DEFAULT_NADPROZORSKA_BOX_MM,
    extTopMm: Int = 0,
    extBottomMm: Int = 0,
    extLeftMm: Int = 0,
    extRightMm: Int = 0
): CalculatedDimensions {
    val safePodstok = if (hasPodstok) podstokHeightMm.coerceAtLeast(30) else 0
    val safeShutterBox = if (hasNadprozorskaRoleta) shutterBoxHeightMm.coerceAtLeast(0) else 0
    val widthDeduction = if (applyBothSides) deductionPerSideMm * 2 else deductionPerSideMm
    val mountingHeightDeduction = if (applyBothSides) deductionPerSideMm * 2 else deductionPerSideMm
    val heightDeduction = if (hasPodstok) {
        safePodstok + mountingHeightDeduction
    } else {
        mountingHeightDeduction
    }
    val extW = extLeftMm.coerceAtLeast(0) + extRightMm.coerceAtLeast(0)
    val extH = extTopMm.coerceAtLeast(0) + extBottomMm.coerceAtLeast(0)
    val workingW = max(0, widthMm - widthDeduction - extW)
    val workingH = max(0, heightMm - heightDeduction - safeShutterBox - extH)
    val area = (workingW.toDouble() / 1000.0) * (workingH.toDouble() / 1000.0)
    return CalculatedDimensions(
        openingWidthMm = widthMm,
        openingHeightMm = heightMm,
        deductionPerSideMm = deductionPerSideMm,
        widthDeductionMm = widthDeduction,
        heightDeductionMm = heightDeduction,
        podstokDeductedMm = safePodstok,
        shutterBoxDeductedMm = safeShutterBox,
        extWidthTotalMm = extW,
        extHeightTotalMm = extH,
        workingWidthMm = workingW,
        workingHeightMm = workingH,
        areaSqmPerUnit = area
    )
}

fun formatCroatianDate(timestampMillis: Long): String {
    val formatter = SimpleDateFormat("dd.MM.yyyy.", Locale.forLanguageTag("hr-HR"))
    return formatter.format(Date(timestampMillis))
}

fun formatCroatianTime(timestampMillis: Long): String {
    val formatter = SimpleDateFormat("HH:mm", Locale.forLanguageTag("hr-HR"))
    return formatter.format(Date(timestampMillis))
}

fun formatArea(areaSqm: Double): String {
    return String.format(Locale.forLanguageTag("hr-HR"), "%.2f m²", areaSqm)
}

fun generateOrderNumber(existingNumbers: List<String>, nowMillis: Long = System.currentTimeMillis()): String {
    val year = SimpleDateFormat("yyyy", Locale.US).format(Date(nowMillis))
    val prefix = "RN-$year-"
    val maxSeq = existingNumbers
        .filter { it.startsWith(prefix) }
        .mapNotNull { it.removePrefix(prefix).toIntOrNull() }
        .maxOrNull() ?: 0
    return "$prefix${String.format(Locale.US, "%03d", maxSeq + 1)}"
}

fun suggestNextPositionLabel(existingPositions: List<JoineryPositionEntity>, elementType: String): String {
    val prefix = when {
        elementType.contains("grilj", ignoreCase = true) -> "G"
        elementType.contains("vrata", ignoreCase = true) || elementType.contains("stijena", ignoreCase = true) -> "V"
        else -> "P"
    }
    val nextNum = existingPositions.count { it.label.startsWith(prefix, ignoreCase = true) } + 1
    return "$prefix$nextNum - "
}
