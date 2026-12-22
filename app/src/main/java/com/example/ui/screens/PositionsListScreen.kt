package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.JoineryMaterial
import com.example.data.JoineryPositionEntity
import com.example.data.WorkOrderWithPositions
import com.example.data.formatArea
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.FullscreenPhotoDialog
import com.example.ui.components.LargeSelectionChip
import com.example.ui.components.MaterialBadge
import com.example.ui.components.WindowSchematicCanvas
import com.example.ui.theme.MeasurementMediumStyle
import com.example.ui.theme.MeasurementSmallStyle
import java.io.File

@Composable
fun PositionsListScreen(
    orderData: WorkOrderWithPositions,
    materialFilter: String,
    onFilterChange: (String) -> Unit,
    onAddPosition: () -> Unit,
    onEditPosition: (JoineryPositionEntity) -> Unit,
    onDeletePosition: (JoineryPositionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val allPositions = orderData.sortedPositions
    val filtered = remember(allPositions, materialFilter) {
        when (materialFilter) {
            JoineryMaterial.PVC.name -> allPositions.filter { it.material == JoineryMaterial.PVC.name }
            JoineryMaterial.ALU.name -> allPositions.filter { it.material == JoineryMaterial.ALU.name }
            else -> allPositions
        }
    }

    var pendingDelete by remember { mutableStateOf<JoineryPositionEntity?>(null) }
    var viewingPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Filter strip + quick total summary
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LargeSelectionChip(
                        text = "Sve (${allPositions.size})",
                        selected = materialFilter == "SVE",
                        onClick = { onFilterChange("SVE") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("filter_all")
                    )
                    LargeSelectionChip(
                        text = "PVC (${orderData.pvcCount})",
                        selected = materialFilter == JoineryMaterial.PVC.name,
                        onClick = { onFilterChange(JoineryMaterial.PVC.name) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("filter_pvc")
                    )
                    LargeSelectionChip(
                        text = "ALU (${orderData.aluCount})",
                        selected = materialFilter == JoineryMaterial.ALU.name,
                        onClick = { onFilterChange(JoineryMaterial.ALU.name) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("filter_alu")
                    )
                }

                if (allPositions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ukupno: ${orderData.totalPieces} kom",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = formatArea(orderData.totalAreaSqm),
                            style = MeasurementSmallStyle,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyPositionsCard(
                    hasAnyPositions = allPositions.isNotEmpty(),
                    onAddPosition = onAddPosition,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            itemsIndexed(filtered, key = { _, item -> item.id }) { index, position ->
                PositionCard(
                    index = index + 1,
                    position = position,
                    onEdit = { onEditPosition(position) },
                    onDelete = { pendingDelete = position },
                    onOpenPhoto = { path -> viewingPhoto = path to position.label },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    pendingDelete?.let { pos ->
        ConfirmDeleteDialog(
            title = "Obrisati poziciju?",
            message = "Pozicija \"${pos.label.ifBlank { pos.elementType }}\" bit će trajno uklonjena iz radnog naloga.",
            onConfirm = {
                onDeletePosition(pos)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    viewingPhoto?.let { (path, label) ->
        FullscreenPhotoDialog(
            photoPath = path,
            title = label.ifBlank { "Fotografija otvora" },
            onDismiss = { viewingPhoto = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PositionCard(
    index: Int,
    position: JoineryPositionEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenPhoto: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dims = position.dimensions
    val addons = position.selectedAddons()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top header row: index, label, material badge, qty
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$index",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = position.label.trim().ifBlank { "Pozicija $index" },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MaterialBadge(position.material)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${position.quantity} kom",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Middle content: schematic + key dimensions + optional photo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WindowSchematicCanvas(
                    elementType = position.elementType,
                    openingDirection = position.openingDirection,
                    colorDecor = position.colorDecor,
                    widthMm = position.widthMm,
                    heightMm = position.heightMm,
                    workingWidthMm = dims.workingWidthMm,
                    workingHeightMm = dims.workingHeightMm,
                    hasShutter = position.outerShutter || position.innerShutter,
                    hasGrilje = position.grilje,
                    griljaKind = position.griljaKind,
                    griljaWings = position.griljaWings,
                    hasMosquitoNet = position.mosquitoNet,
                    mosquitoNetType = position.mosquitoNetType,
                    mosquitoNetWings = position.mosquitoNetWings,
                    hasSill = position.outerSill || position.innerSill,
                    handlePosition = position.handlePosition,
                    hasPodstok = position.extension,
                    extTopMm = position.extTopMm,
                    extBottomMm = position.extBottomMm,
                    extLeftMm = position.extLeftMm,
                    extRightMm = position.extRightMm,
                    shutterType = position.shutterTypeCode,
                    shutterDrive = position.shutterDrive,
                    showDimensions = false,
                    modifier = Modifier.size(width = 86.dp, height = 96.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = position.displayElementType(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${dims.workingWidthMm} × ${dims.workingHeightMm} mm",
                        style = MeasurementMediumStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val dedNote = buildString {
                        append("Otvor ${position.widthMm}×${position.heightMm}  ")
                        if (position.innerShutter) {
                            append("(-${position.shutterBoxHeightMm} rol.) ")
                        }
                        if (position.extension) {
                            append("(-${dims.widthDeductionMm} / -${dims.heightDeductionMm} podštok+mont.)")
                        } else if (position.applyDeductionBothSides) {
                            append("(-${position.deductionPerSideMm}×2)")
                        } else {
                            append("(-${position.deductionPerSideMm})")
                        }
                    }
                    Text(
                        text = dedNote,
                        style = MeasurementSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${position.displayProfileSystem} • ${position.openingDirection}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val handleSuffix = if (position.handlePosition.contains("300", true)) " • Ručka: 300 mm" else ""
                    Text(
                        text = "${position.glassType} • ${position.displayColor}$handleSuffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Thumbnail if photo attached
                val photoFile = position.photoPath?.let { File(it) }
                if (photoFile != null && photoFile.exists()) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                            .clickable { onOpenPhoto(photoFile.absolutePath) }
                            .testTag("photo_thumb_${position.id}")
                    ) {
                        AsyncImage(
                            model = photoFile,
                            contentDescription = "Fotografija otvora",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                                .padding(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }

            // Addon tags
            if (addons.isNotEmpty() || position.hasAnyExtender) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    addons.forEach { addon ->
                        val chipText = when (addon) {
                            com.example.data.AddonOption.INNER_SHUTTER ->
                                "Nadproz. roleta ${position.shutterBoxHeightMm} mm (${position.shutterDrive})"
                            com.example.data.AddonOption.OUTER_SHUTTER ->
                                "Predproz. roleta (${position.shutterDrive})"
                            com.example.data.AddonOption.GRILJE ->
                                position.griljeDetailLabel(short = false)
                            com.example.data.AddonOption.MOSQUITO_NET ->
                                position.mosquitoNetDetailLabel(short = false)
                            com.example.data.AddonOption.EXTENSION ->
                                "Podštok ${position.podstokHeightMm.coerceAtLeast(30)} mm (-${dims.heightDeductionMm} uk.)"
                            else -> addon.label
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = chipText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (position.hasAnyExtender) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = position.extendersSummary(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Position notes
            if (position.notes.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Napomena: ${position.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            // Big outdoor-friendly Edit / Delete action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edit_position_${position.id}"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Uredi", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("delete_position_${position.id}"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Obriši")
                }
            }
        }
    }
}

@Composable
private fun EmptyPositionsCard(
    hasAnyPositions: Boolean,
    onAddPosition: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                .padding(horizontal = 24.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Window,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = if (hasAnyPositions) "Nema pozicija za odabrani filter" else "Nema dodanih pozicija",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (hasAnyPositions) {
                    "Promijenite filter na \"Sve\" ili dodajte novi prozor odnosno vrata."
                } else {
                    "Dodajte prvi prozor, balkonska vrata ili kliznu stijenu s automatskim izračunom radnih mjera i fotografijom otvora."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onAddPosition,
                modifier = Modifier
                    .height(52.dp)
                    .testTag("empty_add_position_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Dodaj prvu poziciju", fontWeight = FontWeight.Bold)
            }
        }
    }
}
