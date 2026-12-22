package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.JoineryOptions
import com.example.data.WorkOrderEntity
import com.example.data.WorkOrderWithPositions
import com.example.data.formatArea
import com.example.data.formatCroatianDate
import com.example.ui.components.MetricStatCard
import com.example.ui.components.OfflineSavedPill
import com.example.ui.components.SectionCard
import com.example.ui.theme.MeasurementMediumStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderHeaderScreen(
    orderData: WorkOrderWithPositions,
    onUpdateOrder: ((WorkOrderEntity) -> WorkOrderEntity) -> Unit,
    onAddPosition: () -> Unit,
    onOpenPositions: () -> Unit,
    onOpenPdf: () -> Unit,
    onOpenArchive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val order = orderData.order

    var customerName by remember(order.id) { mutableStateOf(order.customerName) }
    var siteAddress by remember(order.id) { mutableStateOf(order.siteAddress) }
    var phoneNumber by remember(order.id) { mutableStateOf(order.phoneNumber) }
    var generalNotes by remember(order.id) { mutableStateOf(order.generalNotes) }

    LaunchedEffect(order.id) {
        customerName = order.customerName
        siteAddress = order.siteAddress
        phoneNumber = order.phoneNumber
        generalNotes = order.generalNotes
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Order identity banner card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "BROJ RADNOG NALOGA",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                            )
                            Text(
                                text = order.orderNumber,
                                style = MeasurementMediumStyle,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        FilledTonalButton(
                            onClick = onOpenArchive,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("open_archive_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Arhiva")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = formatCroatianDate(order.dateMillis),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                            )
                        }
                        OfflineSavedPill(label = "Spremljeno lokalno")
                    }
                }
            }
        }

        // Quick order metrics
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatCard(
                    title = "POZICIJE",
                    value = "${orderData.positions.size}",
                    subtitle = "${orderData.totalPieces} kom ukupno",
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenPositions)
                )
                MetricStatCard(
                    title = "POVRŠINA",
                    value = formatArea(orderData.totalAreaSqm),
                    subtitle = "radna mjera",
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    title = "MATERIJAL",
                    value = "${orderData.pvcCount}/${orderData.aluCount}",
                    subtitle = "PVC / ALU kom",
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Client & Site Details Card
        item {
            SectionCard(
                title = "Podaci o klijentu i objektu",
                icon = Icons.Rounded.Person,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { value ->
                        customerName = value
                        onUpdateOrder { it.copy(customerName = value) }
                    },
                    label = { Text("Ime i prezime / naziv kupca") },
                    placeholder = { Text("npr. Marko Horvat d.o.o.") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_name_input")
                )

                OutlinedTextField(
                    value = siteAddress,
                    onValueChange = { value ->
                        siteAddress = value
                        onUpdateOrder { it.copy(siteAddress = value) }
                    },
                    label = { Text("Adresa objekta") },
                    placeholder = { Text("npr. Ilica 42, Zagreb") },
                    leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("site_address_input")
                )

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { value ->
                        phoneNumber = value
                        onUpdateOrder { it.copy(phoneNumber = value) }
                    },
                    label = { Text("Broj telefona") },
                    placeholder = { Text("npr. 098 123 4567") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    trailingIcon = {
                        if (phoneNumber.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    val dialIntent = Intent(
                                        Intent.ACTION_DIAL,
                                        Uri.parse("tel:${phoneNumber.trim()}")
                                    )
                                    context.startActivity(dialIntent)
                                },
                                modifier = Modifier.testTag("call_customer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = "Nazovi kupca",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phone_number_input")
                )
            }
        }

        // General notes + quick tap presets
        item {
            SectionCard(
                title = "Opće napomene",
                icon = Icons.Rounded.NoteAlt,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = generalNotes,
                    onValueChange = { value ->
                        generalNotes = value
                        onUpdateOrder { it.copy(generalNotes = value) }
                    },
                    label = { Text("Kat, pristup, ostale napomene...") },
                    placeholder = { Text("Upišite napomene za radionicu i montere") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("general_notes_input")
                )

                Text(
                    text = "Brzo dodaj napomenu:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JoineryOptions.generalNotePresets.forEach { preset ->
                        val alreadyAdded = generalNotes.contains(preset, ignoreCase = true)
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val updated = if (alreadyAdded) {
                                        generalNotes
                                    } else if (generalNotes.isBlank()) {
                                        preset
                                    } else {
                                        "${generalNotes.trimEnd('.', ' ')}. $preset"
                                    }
                                    generalNotes = updated
                                    onUpdateOrder { it.copy(generalNotes = updated) }
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (alreadyAdded) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .border(
                                        1.dp,
                                        if (alreadyAdded) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (alreadyAdded) "✓ $preset" else "+ $preset",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (alreadyAdded) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Primary one-handed field actions
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddPosition,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("header_add_position_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Dodaj novu poziciju (prozor / vrata)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                FilledTonalButton(
                    onClick = onOpenPdf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("header_pdf_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Izradi PDF / Ispiši radni nalog")
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
