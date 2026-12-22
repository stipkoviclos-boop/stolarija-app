package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.WorkOrderWithPositions
import com.example.data.formatArea
import com.example.data.formatCroatianDate
import com.example.pdf.WorkOrderPdfGenerator
import com.example.ui.components.WindowSchematicCanvas
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.MeasurementSmallStyle

@Composable
fun OrderPdfPreviewScreen(
    orderData: WorkOrderWithPositions,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val order = orderData.order
    val positions = orderData.sortedPositions

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Primary print & share action bar
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            runCatching {
                                WorkOrderPdfGenerator.printOrderPdf(context, orderData)
                            }.onFailure {
                                onShowMessage("Greška pri pripremi PDF ispisa: ${it.message}")
                            }
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(54.dp)
                            .testTag("print_pdf_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ispiši / Spremi PDF", fontWeight = FontWeight.Bold)
                    }

                    FilledTonalButton(
                        onClick = {
                            runCatching {
                                WorkOrderPdfGenerator.shareOrderPdf(context, orderData)
                            }.onFailure {
                                onShowMessage("Greška pri dijeljenju PDF-a: ${it.message}")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("share_pdf_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Podijeli")
                    }
                }
            }
        }

        // Authentic A4 crisp white paper preview
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .border(1.dp, Color(0xFFD0D9E3), RoundedCornerShape(10.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Blue top bar like actual PDF
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .background(CobaltPrimary)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "RADNI NALOG ZA STOLARIJU",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFF141C26),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "PVC & ALU • Tehnički list za radionicu (A4)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF4B596A)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(CobaltContainer, RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = order.orderNumber,
                                    style = MeasurementSmallStyle,
                                    color = CobaltPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = formatCroatianDate(order.dateMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF2E3C4C)
                                )
                            }
                        }
                    }

                    // Client box
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF5F8FB), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFFD3DDE8), RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PreviewField("KUPAC", order.customerName.ifBlank { "—" }, Modifier.weight(1f))
                            PreviewField("TELEFON", order.phoneNumber.ifBlank { "—" }, Modifier.weight(1f))
                        }
                        PreviewField("ADRESA OBJEKTA", order.siteAddress.ifBlank { "—" }, Modifier.fillMaxWidth())
                        if (order.generalNotes.isNotBlank()) {
                            PreviewField("OPĆE NAPOMENE", order.generalNotes, Modifier.fillMaxWidth())
                        }
                    }

                    // Scrollable technical A4 table
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(scrollState)
                    ) {
                        // Table header
                        Row(
                            modifier = Modifier
                                .background(CobaltPrimary)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TableHeaderCell("#", 28.dp)
                            TableHeaderCell("Skica", 60.dp)
                            TableHeaderCell("Pozicija / element", 145.dp)
                            TableHeaderCell("Otvor / odb. / radna", 145.dp)
                            TableHeaderCell("Profil / staklo / boja", 155.dp)
                            TableHeaderCell("Dodaci", 130.dp)
                            TableHeaderCell("Kom", 42.dp)
                        }

                        if (positions.isEmpty()) {
                            Text(
                                text = "Nema dodanih pozicija. Dodajte prozore ili vrata u kartici \"Pozicije\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF4B596A),
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            positions.forEachIndexed { idx, pos ->
                                val dims = pos.dimensions
                                val bg = if (idx % 2 == 1) Color(0xFFF8FAFC) else Color.White
                                Column(
                                    modifier = Modifier
                                        .background(bg)
                                        .border(0.5.dp, Color(0xFFDCE4ED))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${idx + 1}.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF141C26),
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.width(28.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(60.dp)
                                                .padding(end = 6.dp)
                                        ) {
                                            WindowSchematicCanvas(
                                                elementType = pos.elementType,
                                                openingDirection = pos.openingDirection,
                                                colorDecor = pos.colorDecor,
                                                widthMm = pos.widthMm,
                                                heightMm = pos.heightMm,
                                                workingWidthMm = dims.workingWidthMm,
                                                workingHeightMm = dims.workingHeightMm,
                                                hasShutter = pos.outerShutter || pos.innerShutter,
                                                hasGrilje = pos.grilje,
                                                griljaKind = pos.griljaKind,
                                                griljaWings = pos.griljaWings,
                                                hasMosquitoNet = pos.mosquitoNet,
                                                mosquitoNetType = pos.mosquitoNetType,
                                                mosquitoNetWings = pos.mosquitoNetWings,
                                                hasSill = pos.outerSill || pos.innerSill,
                                                handlePosition = pos.handlePosition,
                                                hasPodstok = pos.extension,
                                                extTopMm = pos.extTopMm,
                                                extBottomMm = pos.extBottomMm,
                                                extLeftMm = pos.extLeftMm,
                                                extRightMm = pos.extRightMm,
                                                shutterType = pos.shutterTypeCode,
                                                shutterDrive = pos.shutterDrive,
                                                showDimensions = false,
                                                modifier = Modifier.size(width = 50.dp, height = 56.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.width(145.dp)) {
                                            Text(
                                                text = pos.label.ifBlank { "Poz. ${idx + 1}" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF141C26),
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = pos.displayElementType(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF4B596A)
                                            )
                                            Text(
                                                text = "${pos.material} • ${pos.openingDirection}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CobaltPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (pos.handlePosition.contains("300", true)) {
                                                Text(
                                                    text = "Ručka: ${pos.handlePosition}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF7A3E00)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.width(145.dp)) {
                                            Text(
                                                text = "Otvor: ${pos.widthMm}×${pos.heightMm}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF4B596A)
                                            )
                                            val odbText = buildString {
                                                if (pos.extension) {
                                                    append("Odb. Š:${dims.widthDeductionMm} V:${dims.heightDeductionMm} (pod.${pos.podstokHeightMm.coerceAtLeast(30)})")
                                                } else if (pos.applyDeductionBothSides) {
                                                    append("Odb.: ${pos.deductionPerSideMm}×2 mm")
                                                } else {
                                                    append("Odb.: ${pos.deductionPerSideMm} mm")
                                                }
                                                if (pos.innerShutter) append(" • rol.-${pos.shutterBoxHeightMm}")
                                            }
                                            Text(
                                                text = odbText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF4B596A)
                                            )
                                            Text(
                                                text = "${dims.workingWidthMm} × ${dims.workingHeightMm} mm",
                                                style = MeasurementSmallStyle,
                                                color = CobaltPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Column(modifier = Modifier.width(155.dp)) {
                                            Text(
                                                text = pos.displayProfileSystem,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF141C26),
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = pos.glassType,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF4B596A)
                                            )
                                            Text(
                                                text = pos.displayColor,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF4B596A)
                                            )
                                        }
                                        Text(
                                            text = pos.addonsShortSummary(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF2E3C4C),
                                            modifier = Modifier.width(130.dp)
                                        )
                                        Text(
                                            text = "${pos.quantity}",
                                            style = MeasurementSmallStyle,
                                            color = Color(0xFF141C26),
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.width(42.dp)
                                        )
                                    }
                                    if (pos.notes.isNotBlank()) {
                                        Text(
                                            text = "Napomena: ${pos.notes}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF7A3E00),
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(start = 88.dp, end = 8.dp, bottom = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Summary bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFEDF3FA), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "UKUPNO: ${positions.size} poz.  •  ${orderData.totalPieces} kom",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color(0xFF141C26)
                        )
                        Text(
                            text = formatArea(orderData.totalAreaSqm),
                            style = MeasurementSmallStyle,
                            color = CobaltPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider(color = Color(0xFFDCE4ED))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        SignatureLine("Mjerač / voditelj naloga", Modifier.weight(1f))
                        SignatureLine("Kupac (potvrda mjera)", Modifier.weight(1f))
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun PreviewField(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF607083),
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF141C26),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun TableHeaderCell(text: String, width: androidx.compose.ui.unit.Dp) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.width(width)
    )
}

@Composable
private fun SignatureLine(label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFF7B8A9A))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF5D6D7E)
        )
    }
}
