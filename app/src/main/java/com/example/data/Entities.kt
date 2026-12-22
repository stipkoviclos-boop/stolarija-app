package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "work_orders")
data class WorkOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderNumber: String,
    val dateMillis: Long = System.currentTimeMillis(),
    val customerName: String = "",
    val siteAddress: String = "",
    val phoneNumber: String = "",
    val generalNotes: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "joinery_positions",
    foreignKeys = [
        ForeignKey(
            entity = WorkOrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["workOrderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workOrderId")]
)
data class JoineryPositionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workOrderId: Long,
    val label: String,
    val material: String = JoineryMaterial.PVC.name,
    val profileSystem: String = JoineryOptions.pvcProfiles.first(),
    val elementType: String = JoineryOptions.elementTypes.first(),
    val widthMm: Int = 1000,
    val heightMm: Int = 1200,
    val deductionPerSideMm: Int = 10,
    val applyDeductionBothSides: Boolean = true,
    val openingDirection: String = "Desno - Otklopno zaokretni",
    val handlePosition: String = "Na sredini",
    val colorDecor: String = "Bijela",
    val customColorNote: String = "",
    val glassType: String = "Dvoslojno IZO",
    val outerShutter: Boolean = false, // Predprozorska roleta (ispred prozora)
    val innerShutter: Boolean = false, // Nadprozorska roleta (iznad stolarije, kutija 185 mm)
    val shutterDrive: String = "Ručni pogon",
    val shutterBoxHeightMm: Int = JoineryOptions.DEFAULT_NADPROZORSKA_BOX_MM,
    val grilje: Boolean = false,
    val griljaKind: String = "Prozorska",
    val griljaWings: String = "Jednokrilna",
    val mosquitoNet: Boolean = false,
    val mosquitoNetType: String = "Rolo",
    val mosquitoNetWings: String = "Jednokrilna",
    val outerSill: Boolean = false,
    val innerSill: Boolean = false,
    val extension: Boolean = false, // Podštok uključen
    val podstokHeightMm: Int = 30,
    val extTopMm: Int = 0,
    val extBottomMm: Int = 0,
    val extLeftMm: Int = 0,
    val extRightMm: Int = 0,
    val quantity: Int = 1,
    val notes: String = "",
    val photoPath: String? = null,
    val sortOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val shutterTypeCode: String
        get() = when {
            innerShutter -> "NADPROZORSKA"
            outerShutter -> "PREDPROZORSKA"
            else -> "NONE"
        }

    val dimensions: CalculatedDimensions
        get() = calculateWorkingDimensions(
            widthMm = widthMm,
            heightMm = heightMm,
            deductionPerSideMm = deductionPerSideMm,
            applyBothSides = applyDeductionBothSides,
            hasPodstok = extension,
            podstokHeightMm = podstokHeightMm,
            hasNadprozorskaRoleta = innerShutter,
            shutterBoxHeightMm = shutterBoxHeightMm,
            extTopMm = extTopMm,
            extBottomMm = extBottomMm,
            extLeftMm = extLeftMm,
            extRightMm = extRightMm
        )

    val hasAnyExtender: Boolean
        get() = extTopMm > 0 || extBottomMm > 0 || extLeftMm > 0 || extRightMm > 0

    fun extendersSummary(): String {
        val parts = buildList {
            if (extTopMm > 0) add("G:$extTopMm")
            if (extBottomMm > 0) add("D:$extBottomMm")
            if (extLeftMm > 0) add("L:$extLeftMm")
            if (extRightMm > 0) add("De:$extRightMm")
        }
        return if (parts.isEmpty()) "" else "Proširivači (${parts.joinToString(", ")} mm)"
    }

    val displayProfileSystem: String
        get() = if (material == JoineryMaterial.PVC.name) "PVC" else profileSystem

    val displayColor: String
        get() = if (colorDecor == "Ostalo" && customColorNote.isNotBlank()) {
            "Ostalo ($customColorNote)"
        } else {
            colorDecor
        }

    fun selectedAddons(): List<AddonOption> = buildList {
        if (innerShutter) add(AddonOption.INNER_SHUTTER)
        if (outerShutter) add(AddonOption.OUTER_SHUTTER)
        if (grilje) add(AddonOption.GRILJE)
        if (mosquitoNet) add(AddonOption.MOSQUITO_NET)
        if (outerSill) add(AddonOption.OUTER_SILL)
        if (innerSill) add(AddonOption.INNER_SILL)
        if (extension) add(AddonOption.EXTENSION)
    }

    fun displayElementType(): String =
        if (elementType.equals("Grilja", ignoreCase = true)) {
            val hr = java.util.Locale.forLanguageTag("hr-HR")
            val railInfo = if (griljaKind.equals("Balkonska", true)) {
                ", prečka ${JoineryOptions.BALCONY_GRILJA_RAIL_HEIGHT_MM} mm"
            } else ""
            "Grilja (${griljaKind.lowercase(hr)}, ${griljaWings.lowercase(hr)}$railInfo)"
        } else {
            elementType
        }

    fun griljeDetailLabel(short: Boolean = false): String =
        JoineryOptions.formatGriljaLabel(griljaKind, griljaWings, short)

    fun mosquitoNetDetailLabel(short: Boolean = false): String =
        JoineryOptions.formatMosquitoNetLabel(mosquitoNetType, mosquitoNetWings, short)

    fun addonsSummary(): String {
        val driveSuffix = if (shutterDrive.contains("motor", true)) "motor" else "ručni"
        val items = buildList {
            if (innerShutter) add("Nadprozorska roleta ${shutterBoxHeightMm} mm ($driveSuffix)")
            if (outerShutter) add("Predprozorska roleta ($driveSuffix)")
            if (grilje) add(griljeDetailLabel(short = false))
            if (mosquitoNet) add(mosquitoNetDetailLabel(short = false))
            if (outerSill) add(AddonOption.OUTER_SILL.label)
            if (innerSill) add(AddonOption.INNER_SILL.label)
            if (extension) add("Podštok ${podstokHeightMm.coerceAtLeast(30)} mm (+mont.)")
            if (hasAnyExtender) add(extendersSummary())
        }
        return items.joinToString(", ").ifBlank { "Bez dodataka" }
    }

    fun addonsShortSummary(): String {
        val driveSuffix = if (shutterDrive.contains("motor", true)) "motor" else "ručni"
        val items = buildList {
            if (innerShutter) add("Nadproz. roleta ${shutterBoxHeightMm} ($driveSuffix)")
            if (outerShutter) add("Predproz. roleta ($driveSuffix)")
            if (grilje) add(griljeDetailLabel(short = true))
            if (mosquitoNet) add(mosquitoNetDetailLabel(short = true))
            if (outerSill) add(AddonOption.OUTER_SILL.shortLabel)
            if (innerSill) add(AddonOption.INNER_SILL.shortLabel)
            if (extension) add("Podštok ${podstokHeightMm.coerceAtLeast(30)}")
            if (hasAnyExtender) add(extendersSummary())
        }
        return items.joinToString(", ").ifBlank { "—" }
    }
}

data class WorkOrderWithPositions(
    @Embedded val order: WorkOrderEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "workOrderId"
    )
    val positions: List<JoineryPositionEntity>
) {
    val sortedPositions: List<JoineryPositionEntity>
        get() = positions.sortedWith(compareBy({ it.sortOrder }, { it.id }))

    val totalPieces: Int
        get() = positions.sumOf { it.quantity }

    val totalAreaSqm: Double
        get() = positions.sumOf { it.dimensions.areaSqmPerUnit * it.quantity }

    val pvcCount: Int
        get() = positions.filter { it.material == JoineryMaterial.PVC.name }.sumOf { it.quantity }

    val aluCount: Int
        get() = positions.filter { it.material == JoineryMaterial.ALU.name }.sumOf { it.quantity }
}
