package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.AddonOption
import com.example.data.JoineryMaterial
import com.example.data.JoineryOptions
import com.example.data.JoineryPositionEntity
import com.example.data.calculateWorkingDimensions
import com.example.data.formatArea
import com.example.ui.components.FullscreenPhotoDialog
import com.example.ui.components.LargeSelectionChip
import com.example.ui.components.SectionCard
import com.example.ui.components.WindowSchematicCanvas
import com.example.ui.theme.MeasurementLargeStyle
import com.example.ui.theme.MeasurementMediumStyle
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PositionEditorScreen(
    initialPosition: JoineryPositionEntity,
    onSave: (JoineryPositionEntity, String?) -> Unit,
    onCancel: () -> Unit,
    onCopyPickedPhoto: suspend (Uri) -> String?,
    onCreateCameraTempFile: () -> File,
    onDeleteUnusedPhoto: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onCancel)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val originalPhotoPath = remember(initialPosition.id) { initialPosition.photoPath }

    var label by remember(initialPosition) { mutableStateOf(initialPosition.label) }
    var material by remember(initialPosition) { mutableStateOf(initialPosition.material) }
    var profileSystem by remember(initialPosition) { mutableStateOf(initialPosition.profileSystem) }
    var elementType by remember(initialPosition) { mutableStateOf(initialPosition.elementType) }

    var widthText by remember(initialPosition) { mutableStateOf(initialPosition.widthMm.toString()) }
    var heightText by remember(initialPosition) { mutableStateOf(initialPosition.heightMm.toString()) }
    var deductionText by remember(initialPosition) { mutableStateOf(initialPosition.deductionPerSideMm.toString()) }
    var applyBothSides by remember(initialPosition) { mutableStateOf(initialPosition.applyDeductionBothSides) }

    val initialOpening = remember(initialPosition) { JoineryOptions.parseOpening(initialPosition.openingDirection) }
    var openingSide by remember(initialPosition) { mutableStateOf(initialOpening.first) }
    var openingMechanism by remember(initialPosition) {
        mutableStateOf(initialOpening.second.ifBlank { JoineryOptions.openingMechanisms.first() })
    }
    val currentOpeningValue = when {
        elementType == "Fiksna stijena" || openingSide == "Fiksno" -> "Fiksno"
        elementType.contains("Dvokrilni", true) -> {
            val side = if (openingSide == "Lijevo") "Lijevo" else "Desno"
            val mech = if (openingMechanism == "Zaokretni") "Zaokretni" else "Otklopno zaokretni"
            JoineryOptions.formatOpening(side, mech)
        }
        openingSide == "Ventus" -> "Ventus"
        else -> JoineryOptions.formatOpening(openingSide, openingMechanism)
    }
    var handlePosition by remember(initialPosition) {
        mutableStateOf(initialPosition.handlePosition.ifBlank { JoineryOptions.handlePositions.first() })
    }
    var colorDecor by remember(initialPosition) { mutableStateOf(initialPosition.colorDecor) }
    var customColorNote by remember(initialPosition) { mutableStateOf(initialPosition.customColorNote) }
    var glassType by remember(initialPosition) { mutableStateOf(initialPosition.glassType) }

    var outerShutter by remember(initialPosition) { mutableStateOf(initialPosition.outerShutter) }
    var innerShutter by remember(initialPosition) { mutableStateOf(initialPosition.innerShutter) }
    var shutterDrive by remember(initialPosition) {
        mutableStateOf(initialPosition.shutterDrive.ifBlank { JoineryOptions.shutterDrives.first() })
    }
    var shutterBoxHeightMm by remember(initialPosition) {
        mutableIntStateOf(
            if (initialPosition.shutterBoxHeightMm > 0) initialPosition.shutterBoxHeightMm
            else JoineryOptions.DEFAULT_NADPROZORSKA_BOX_MM
        )
    }
    var grilje by remember(initialPosition) { mutableStateOf(initialPosition.grilje) }
    var griljaKind by remember(initialPosition) {
        mutableStateOf(initialPosition.griljaKind.ifBlank { JoineryOptions.griljaKinds.first() })
    }
    var griljaWings by remember(initialPosition) {
        mutableStateOf(initialPosition.griljaWings.ifBlank { JoineryOptions.griljaWings.first() })
    }
    var mosquitoNet by remember(initialPosition) { mutableStateOf(initialPosition.mosquitoNet) }
    var mosquitoNetType by remember(initialPosition) {
        mutableStateOf(initialPosition.mosquitoNetType.ifBlank { JoineryOptions.mosquitoNetTypes.first() })
    }
    var mosquitoNetWings by remember(initialPosition) {
        mutableStateOf(initialPosition.mosquitoNetWings.ifBlank { JoineryOptions.slidingMosquitoWings.first() })
    }
    var outerSill by remember(initialPosition) { mutableStateOf(initialPosition.outerSill) }
    var innerSill by remember(initialPosition) { mutableStateOf(initialPosition.innerSill) }
    var extension by remember(initialPosition) { mutableStateOf(initialPosition.extension) }
    var podstokHeightText by remember(initialPosition) {
        mutableStateOf(initialPosition.podstokHeightMm.coerceAtLeast(30).toString())
    }
    var extTopText by remember(initialPosition) {
        mutableStateOf(if (initialPosition.extTopMm > 0) initialPosition.extTopMm.toString() else "")
    }
    var extBottomText by remember(initialPosition) {
        mutableStateOf(if (initialPosition.extBottomMm > 0) initialPosition.extBottomMm.toString() else "")
    }
    var extLeftText by remember(initialPosition) {
        mutableStateOf(if (initialPosition.extLeftMm > 0) initialPosition.extLeftMm.toString() else "")
    }
    var extRightText by remember(initialPosition) {
        mutableStateOf(if (initialPosition.extRightMm > 0) initialPosition.extRightMm.toString() else "")
    }

    var quantity by remember(initialPosition) { mutableIntStateOf(initialPosition.quantity) }
    var notes by remember(initialPosition) { mutableStateOf(initialPosition.notes) }
    var photoPath by remember(initialPosition) { mutableStateOf(initialPosition.photoPath) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showPhotoPreview by remember { mutableStateOf(false) }

    var profileExpanded by remember { mutableStateOf(false) }
    var elementExpanded by remember { mutableStateOf(false) }
    var glassExpanded by remember { mutableStateOf(false) }

    val widthMm = widthText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val heightMm = heightText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val deductionMm = deductionText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val podstokMm = podstokHeightText.toIntOrNull()?.coerceAtLeast(30) ?: 30
    val extTopMm = extTopText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val extBottomMm = extBottomText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val extLeftMm = extLeftText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val extRightMm = extRightText.toIntOrNull()?.coerceAtLeast(0) ?: 0

    val dims = calculateWorkingDimensions(
        widthMm = widthMm,
        heightMm = heightMm,
        deductionPerSideMm = deductionMm,
        applyBothSides = applyBothSides,
        hasPodstok = extension,
        podstokHeightMm = podstokMm,
        hasNadprozorskaRoleta = innerShutter,
        shutterBoxHeightMm = shutterBoxHeightMm,
        extTopMm = extTopMm,
        extBottomMm = extBottomMm,
        extLeftMm = extLeftMm,
        extRightMm = extRightMm
    )

    val availableProfiles = JoineryOptions.profilesFor(material)

    // Zero-permission Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = onCopyPickedPhoto(uri)
                if (saved != null) {
                    val prev = photoPath
                    photoPath = saved
                    if (prev != null && prev != originalPhotoPath) {
                        onDeleteUnusedPhoto(prev)
                    }
                    onShowMessage("Fotografija otvora dodana")
                } else {
                    onShowMessage("Nije moguće učitati odabranu sliku")
                }
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            scope.launch {
                val saved = onCopyPickedPhoto(uri)
                if (saved != null) {
                    val prev = photoPath
                    photoPath = saved
                    if (prev != null && prev != originalPhotoPath) {
                        onDeleteUnusedPhoto(prev)
                    }
                    onShowMessage("Fotografija snimljena")
                }
            }
        }
        pendingCameraUri = null
    }

    fun launchCameraCapture() {
        val tempFile = onCreateCameraTempFile()
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
        pendingCameraUri = uri
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            onShowMessage("Dopuštenje za kameru nije odobreno")
        }
    }

    fun saveAndClose() {
        if (widthMm <= 0 || heightMm <= 0) {
            onShowMessage("Unesite ispravnu širinu i visinu u mm")
            return
        }
        val cleanLabel = label.trim().ifBlank { elementType }
        val updated = initialPosition.copy(
            label = cleanLabel,
            material = material,
            profileSystem = if (material == JoineryMaterial.PVC.name) "PVC" else profileSystem,
            elementType = elementType,
            widthMm = widthMm,
            heightMm = heightMm,
            deductionPerSideMm = deductionMm,
            applyDeductionBothSides = applyBothSides,
            openingDirection = currentOpeningValue,
            handlePosition = handlePosition,
            colorDecor = colorDecor,
            customColorNote = if (colorDecor == "Ostalo") customColorNote.trim() else "",
            glassType = glassType,
            outerShutter = outerShutter,
            innerShutter = innerShutter,
            shutterDrive = shutterDrive,
            shutterBoxHeightMm = shutterBoxHeightMm,
            grilje = grilje,
            griljaKind = griljaKind,
            griljaWings = griljaWings,
            mosquitoNet = mosquitoNet,
            mosquitoNetType = mosquitoNetType,
            mosquitoNetWings = mosquitoNetWings,
            outerSill = outerSill,
            innerSill = innerSill,
            extension = extension,
            podstokHeightMm = podstokMm,
            extTopMm = extTopMm,
            extBottomMm = extBottomMm,
            extLeftMm = extLeftMm,
            extRightMm = extRightMm,
            quantity = quantity.coerceAtLeast(1),
            notes = notes.trim(),
            photoPath = photoPath
        )
        onSave(updated, originalPhotoPath)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (initialPosition.id == 0L) "Nova pozicija" else "Uredi poziciju",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("editor_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Odustani")
                    }
                },
                actions = {
                    Button(
                        onClick = ::saveAndClose,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .height(48.dp)
                            .testTag("editor_top_save_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Spremi")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "RADNA MJERA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${dims.workingWidthMm} × ${dims.workingHeightMm} mm",
                            style = MeasurementMediumStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Button(
                        onClick = ::saveAndClose,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("editor_save_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (initialPosition.id == 0L) "Dodaj u nalog" else "Spremi izmjene",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Live technical blueprint preview
            item {
                WindowSchematicCanvas(
                    elementType = elementType,
                    openingDirection = currentOpeningValue,
                    colorDecor = colorDecor,
                    widthMm = widthMm,
                    heightMm = heightMm,
                    workingWidthMm = dims.workingWidthMm,
                    workingHeightMm = dims.workingHeightMm,
                    hasShutter = outerShutter || innerShutter,
                    hasGrilje = grilje,
                    griljaKind = griljaKind,
                    griljaWings = griljaWings,
                    hasMosquitoNet = mosquitoNet,
                    mosquitoNetType = mosquitoNetType,
                    mosquitoNetWings = mosquitoNetWings,
                    hasSill = outerSill || innerSill,
                    handlePosition = handlePosition,
                    hasPodstok = extension,
                    extTopMm = extTopMm,
                    extBottomMm = extBottomMm,
                    extLeftMm = extLeftMm,
                    extRightMm = extRightMm,
                    shutterType = when {
                        innerShutter -> "NADPROZORSKA"
                        outerShutter -> "PREDPROZORSKA"
                        else -> "NONE"
                    },
                    shutterDrive = shutterDrive,
                    showDimensions = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                )
            }

            // Section 1: Identity, Material, Profile, Element Type
            item {
                SectionCard(
                    title = "Osnovni podaci pozicije",
                    icon = Icons.Rounded.Window,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Oznaka / prostorija") },
                        placeholder = { Text("npr. P1 - Kuhinja, V1 - Dnevni boravak") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("position_label_input")
                    )

                    Text(
                        text = "Materijal",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        JoineryMaterial.entries.forEach { mat ->
                            LargeSelectionChip(
                                text = mat.label,
                                selected = material == mat.name,
                                onClick = {
                                    material = mat.name
                                    val profiles = JoineryOptions.profilesFor(mat.name)
                                    if (profileSystem !in profiles) {
                                        profileSystem = profiles.first()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("material_${mat.name.lowercase()}")
                            )
                        }
                    }

                    // Profile dropdown (only for ALU; PVC has no chamber choice)
                    if (material == JoineryMaterial.ALU.name) {
                        ExposedDropdownMenuBox(
                            expanded = profileExpanded,
                            onExpandedChange = { profileExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = profileSystem,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Profil / sustav") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = profileExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                    .testTag("profile_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = profileExpanded,
                                onDismissRequest = { profileExpanded = false }
                            ) {
                                availableProfiles.forEach { profile ->
                                    DropdownMenuItem(
                                        text = { Text(profile) },
                                        onClick = {
                                            profileSystem = profile
                                            profileExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Element type dropdown
                    ExposedDropdownMenuBox(
                        expanded = elementExpanded,
                        onExpandedChange = { elementExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = elementType,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Vrsta elementa") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = elementExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .testTag("element_type_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = elementExpanded,
                            onDismissRequest = { elementExpanded = false }
                        ) {
                            JoineryOptions.elementTypes.forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type) },
                                    onClick = {
                                        elementType = type
                                        if (type == "Fiksna stijena") {
                                            openingSide = "Fiksno"
                                        } else if (type.contains("Dvokrilni", true)) {
                                            if (openingSide != "Desno" && openingSide != "Lijevo") {
                                                openingSide = "Desno"
                                            }
                                            if (openingMechanism != "Zaokretni") {
                                                openingMechanism = "Otklopno zaokretni"
                                            }
                                        } else if (openingSide == "Fiksno") {
                                            openingSide = "Desno"
                                            openingMechanism = "Otklopno zaokretni"
                                        }
                                        elementExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Grilja subtype (Prozorska / Balkonska) & wing count (1-4)
                    if (elementType.equals("Grilja", ignoreCase = true)) {
                        GriljaConfigCard(
                            griljaKind = griljaKind,
                            onKindChange = { griljaKind = it },
                            griljaWings = griljaWings,
                            onWingsChange = { griljaWings = it }
                        )
                    }
                }
            }

            // Section 2: Dimensions in mm + Auto Working Measure
            item {
                SectionCard(
                    title = "Dimenzije (mm) i radna mjera",
                    icon = Icons.Rounded.Straighten,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = widthText,
                            onValueChange = { if (it.length <= 5 && it.all(Char::isDigit)) widthText = it },
                            label = { Text("Širina otvora (mm)") },
                            suffix = { Text("mm") },
                            singleLine = true,
                            textStyle = MeasurementMediumStyle,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("width_mm_input")
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { if (it.length <= 5 && it.all(Char::isDigit)) heightText = it },
                            label = { Text("Visina otvora (mm)") },
                            suffix = { Text("mm") },
                            singleLine = true,
                            textStyle = MeasurementMediumStyle,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("height_mm_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = deductionText,
                            onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) deductionText = it },
                            label = { Text("Odbitak za montažu (mm)") },
                            suffix = { Text("mm") },
                            singleLine = true,
                            textStyle = MeasurementMediumStyle,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("deduction_mm_input")
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (applyBothSides) "Po strani (×2)" else "Ukupno",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Switch(
                                checked = applyBothSides,
                                onCheckedChange = { applyBothSides = it },
                                modifier = Modifier.testTag("deduction_both_sides_switch")
                            )
                        }
                    }

                    // Quick deduction preset buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0, 5, 10, 15, 20).forEach { preset ->
                            val isSelected = deductionMm == preset
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { deductionText = preset.toString() },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$preset",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSecondary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Prominent Working Measure Display
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Column(
                            modifier = Modifier
                                .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "RADNA MJERA ZA IZRADU (Š × V)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${dims.workingWidthMm} × ${dims.workingHeightMm} mm",
                                style = MeasurementLargeStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val wBreakdown = buildString {
                                append("Š: $widthMm − ${dims.widthDeductionMm} (mont.)")
                                if (dims.extWidthTotalMm > 0) append(" − ${dims.extWidthTotalMm} (proš.)")
                                append(" = ${dims.workingWidthMm}")
                            }
                            val hBreakdown = buildString {
                                append("V: $heightMm")
                                if (innerShutter) {
                                    append(" − $shutterBoxHeightMm (roleta)")
                                }
                                if (extension) {
                                    if (applyBothSides) {
                                        append(" − $deductionMm (gore) − ${dims.podstokDeductedMm} (podštok) − $deductionMm (dole)")
                                    } else {
                                        append(" − ${dims.podstokDeductedMm} (podštok) − $deductionMm (mont.)")
                                    }
                                } else {
                                    append(" − ${dims.heightDeductionMm} (mont.)")
                                }
                                if (dims.extHeightTotalMm > 0) append(" − ${dims.extHeightTotalMm} (proš.)")
                                append(" = ${dims.workingHeightMm}")
                            }
                            Text(
                                text = wBreakdown,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = hBreakdown,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Površina: ${formatArea(dims.areaSqmPerUnit)} / kom  •  Ukupno: ${formatArea(dims.areaSqmPerUnit * quantity)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Section 3: Opening Direction, Color, Glass
            item {
                SectionCard(
                    title = "Otvaranje, boja i staklo",
                    icon = Icons.Rounded.Palette,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val isDoubleSelected = elementType.contains("Dvokrilni", ignoreCase = true)
                    val availableOpeningDirs = if (isDoubleSelected) {
                        listOf("Desno", "Lijevo")
                    } else {
                        JoineryOptions.openingDirections
                    }
                    Text(
                        text = if (isDoubleSelected) "Glavno krilo (strana otvaranja)" else "Smjer otvaranja",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableOpeningDirs.forEach { dir ->
                            LargeSelectionChip(
                                text = dir,
                                selected = openingSide == dir,
                                onClick = {
                                    openingSide = dir
                                    if ((dir == "Desno" || dir == "Lijevo") && openingMechanism.isBlank()) {
                                        openingMechanism = "Otklopno zaokretni"
                                    }
                                },
                                modifier = Modifier.testTag("opening_side_${dir.lowercase()}")
                            )
                        }
                    }

                    if (openingSide == "Lijevo" || openingSide == "Desno") {
                        Text(
                            text = if (isDoubleSelected) {
                                "Način otvaranja glavnog krila ($openingSide)"
                            } else {
                                "Način otvaranja ($openingSide)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            JoineryOptions.openingMechanisms.forEachIndexed { idx, mech ->
                                LargeSelectionChip(
                                    text = "${idx + 1}. $mech",
                                    selected = openingMechanism == mech,
                                    onClick = { openingMechanism = mech },
                                    modifier = Modifier.testTag("opening_mech_${idx + 1}")
                                )
                            }
                        }

                        if (isDoubleSelected) {
                            val secondarySide = if (openingSide == "Desno") "Lijevo" else "Desno"
                            Text(
                                text = "Pomoćno krilo ($secondarySide): Zaokretni (bez ručke)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = "Položaj ručke",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            JoineryOptions.handlePositions.forEachIndexed { idx, posLabel ->
                                LargeSelectionChip(
                                    text = "${idx + 1}. $posLabel",
                                    selected = handlePosition == posLabel,
                                    onClick = { handlePosition = posLabel },
                                    modifier = Modifier.testTag("handle_pos_${idx + 1}")
                                )
                            }
                        }
                    }

                    Text(
                        text = "Boja / dekor",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        JoineryOptions.colors.forEach { col ->
                            LargeSelectionChip(
                                text = col,
                                selected = colorDecor == col,
                                onClick = { colorDecor = col }
                            )
                        }
                    }

                    if (colorDecor == "Ostalo") {
                        OutlinedTextField(
                            value = customColorNote,
                            onValueChange = { customColorNote = it },
                            label = { Text("Upišite boju / RAL dekor") },
                            placeholder = { Text("npr. RAL 7035 svijetlo siva") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Glass dropdown
                    ExposedDropdownMenuBox(
                        expanded = glassExpanded,
                        onExpandedChange = { glassExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = glassType,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Staklo") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = glassExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .testTag("glass_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = glassExpanded,
                            onDismissRequest = { glassExpanded = false }
                        ) {
                            JoineryOptions.glassTypes.forEach { g ->
                                DropdownMenuItem(
                                    text = { Text(g) },
                                    onClick = {
                                        glassType = g
                                        glassExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Section 4: Addons checkboxes + Quantity + Position Note
            item {
                SectionCard(
                    title = "Dodaci, količina i napomena",
                    icon = Icons.Rounded.Tune,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val addonRows = listOf(
                        AddonOption.INNER_SHUTTER to (innerShutter to { v: Boolean ->
                            innerShutter = v
                            if (v) outerShutter = false
                        }),
                        AddonOption.OUTER_SHUTTER to (outerShutter to { v: Boolean ->
                            outerShutter = v
                            if (v) innerShutter = false
                        }),
                        AddonOption.GRILJE to (grilje to { v: Boolean -> grilje = v }),
                        AddonOption.MOSQUITO_NET to (mosquitoNet to { v: Boolean -> mosquitoNet = v }),
                        AddonOption.OUTER_SILL to (outerSill to { v: Boolean -> outerSill = v }),
                        AddonOption.INNER_SILL to (innerSill to { v: Boolean -> innerSill = v }),
                        AddonOption.EXTENSION to (extension to { v: Boolean -> extension = v })
                    )

                    addonRows.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { (addon, statePair) ->
                                val (checked, onChecked) = statePair
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onChecked(!checked) }
                                        .testTag("addon_${addon.key}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (checked) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .border(
                                                1.dp,
                                                if (checked) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .padding(end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { onChecked(it) }
                                        )
                                        Text(
                                            text = addon.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Shutter configuration (type info + drive: Ručni pogon / Na motor)
                    if (innerShutter || outerShutter) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (innerShutter) {
                                    "Nadprozorska roleta — kutija $shutterBoxHeightMm mm (oduzima se od visine)"
                                } else {
                                    "Predprozorska roleta — ide ispred prozora (ne smanjuje visinu stolarije)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Pogon rolete:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                JoineryOptions.shutterDrives.forEach { drive ->
                                    LargeSelectionChip(
                                        text = drive,
                                        selected = shutterDrive == drive,
                                        onClick = { shutterDrive = drive },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("shutter_drive_${drive.lowercase().replace(" ", "_")}")
                                    )
                                }
                            }
                        }
                    }

                    // Grilje subtype & wing count when Grilje is checked as addon (and not already shown in Section 1)
                    if (grilje && !elementType.equals("Grilja", ignoreCase = true)) {
                        GriljaConfigCard(
                            griljaKind = griljaKind,
                            onKindChange = { griljaKind = it },
                            griljaWings = griljaWings,
                            onWingsChange = { griljaWings = it }
                        )
                    }

                    // Mosquito net configuration (Rolo / Plisse / Klizna komarica -> Jednokrilna / Dvokrilna)
                    if (mosquitoNet) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f))
                                .border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Vrsta komarnika",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                JoineryOptions.mosquitoNetTypes.forEach { netType ->
                                    LargeSelectionChip(
                                        text = netType,
                                        selected = mosquitoNetType == netType,
                                        onClick = { mosquitoNetType = netType },
                                        modifier = Modifier.testTag(
                                            "mosquito_type_${netType.lowercase().replace(" ", "_")}"
                                        )
                                    )
                                }
                            }
                            if (mosquitoNetType == "Klizna komarica") {
                                Text(
                                    text = "Izvedba klizne komarice:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    JoineryOptions.slidingMosquitoWings.forEach { wings ->
                                        LargeSelectionChip(
                                            text = wings,
                                            selected = mosquitoNetWings == wings,
                                            onClick = { mosquitoNetWings = wings },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("mosquito_wings_${wings.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Podštok height configuration (minimum 30 mm, deducts podštok + 10 mm from height)
                    if (extension) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                                .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val podHeader = if (applyBothSides) {
                                "Visina podštoka (gore -$deductionMm, dole -${podstokMm}+$deductionMm = ukupno -${dims.heightDeductionMm} mm)"
                            } else {
                                "Visina podštoka (odbitak: $podstokMm + $deductionMm = ${dims.heightDeductionMm} mm)"
                            }
                            Text(
                                text = podHeader,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(30, 40, 50, 60, 80).forEach { preset ->
                                    val sel = podstokMm == preset
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { podstokHeightText = preset.toString() }
                                            .testTag("podstok_preset_$preset"),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (sel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "$preset",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (sel) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = podstokHeightText,
                                onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) podstokHeightText = it },
                                label = { Text("Vlastita visina podštoka (min. 30 mm)") },
                                suffix = { Text("mm") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("podstok_height_input")
                            )
                        }
                    }

                    // Proširivači (frame extenders on all 4 sides: 20, 30, 40 mm and up)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Proširivači (mogu se postaviti sve okolo)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Brzo postavi sve okolo (mm):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0, 20, 30, 40, 50, 60).forEach { preset ->
                                val v = if (preset == 0) "" else preset.toString()
                                val allMatch = extTopMm == preset && extBottomMm == preset &&
                                    extLeftMm == preset && extRightMm == preset
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            extTopText = v
                                            extBottomText = v
                                            extLeftText = v
                                            extRightText = v
                                        }
                                        .testTag("ext_all_$preset"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (allMatch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (preset == 0) "0" else "$preset",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (allMatch) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = extTopText,
                                onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) extTopText = it },
                                label = { Text("Gore") },
                                placeholder = { Text("0") },
                                suffix = { Text("mm") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ext_top_input")
                            )
                            OutlinedTextField(
                                value = extBottomText,
                                onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) extBottomText = it },
                                label = { Text("Dolje") },
                                placeholder = { Text("0") },
                                suffix = { Text("mm") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ext_bottom_input")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = extLeftText,
                                onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) extLeftText = it },
                                label = { Text("Lijevo") },
                                placeholder = { Text("0") },
                                suffix = { Text("mm") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ext_left_input")
                            )
                            OutlinedTextField(
                                value = extRightText,
                                onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) extRightText = it },
                                label = { Text("Desno") },
                                placeholder = { Text("0") },
                                suffix = { Text("mm") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ext_right_input")
                            )
                        }
                    }

                    // Quantity stepper
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Količina (kom)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { if (quantity > 1) quantity-- },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .testTag("qty_minus_button")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Smanji količinu")
                            }
                            Text(
                                text = "$quantity",
                                style = MeasurementMediumStyle,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            IconButton(
                                onClick = { if (quantity < 999) quantity++ },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                                    .testTag("qty_plus_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = "Povećaj količinu",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Napomena za ovu poziciju") },
                        placeholder = { Text("npr. niski prag, mutno staklo dolje, lijevi štok...") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("position_notes_input")
                    )
                }
            }

            // Section 5: Opening Photo (Camera or Photo Picker)
            item {
                SectionCard(
                    title = "Fotografija otvora",
                    icon = Icons.Rounded.PhotoCamera,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchCameraCapture()
                                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("take_photo_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Slikaj kamerom")
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("pick_photo_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Galerija")
                        }
                    }

                    val existingFile = photoPath?.let { File(it) }
                    if (existingFile != null && existingFile.exists()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                .clickable { showPhotoPreview = true }
                        ) {
                            AsyncImage(
                                model = existingFile,
                                contentDescription = "Snimljena fotografija otvora",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            IconButton(
                                onClick = {
                                    val prev = photoPath
                                    photoPath = null
                                    if (prev != null && prev != originalPhotoPath) {
                                        onDeleteUnusedPhoto(prev)
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                                    .testTag("remove_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Ukloni fotografiju",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Dodajte fotografiju otvora kako bi radionica i monteri imali jasan uvid u stanje na objektu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showPhotoPreview && photoPath != null) {
        FullscreenPhotoDialog(
            photoPath = photoPath!!,
            title = label.ifBlank { "Fotografija otvora" },
            onDismiss = { showPhotoPreview = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GriljaConfigCard(
    griljaKind: String,
    onKindChange: (String) -> Unit,
    griljaWings: String,
    onWingsChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Konfiguracija grilje",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Tip grilje:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            JoineryOptions.griljaKinds.forEach { kind ->
                LargeSelectionChip(
                    text = kind,
                    selected = griljaKind == kind,
                    onClick = { onKindChange(kind) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("grilja_kind_${kind.lowercase()}")
                )
            }
        }
        if (griljaKind.equals("Balkonska", ignoreCase = true)) {
            Text(
                text = "Prečka: na visini ${JoineryOptions.BALCONY_GRILJA_RAIL_HEIGHT_MM} mm od poda",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.Medium
            )
        }
        Text(
            text = "Broj krila:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            JoineryOptions.griljaWings.forEach { wings ->
                LargeSelectionChip(
                    text = wings,
                    selected = griljaWings == wings,
                    onClick = { onWingsChange(wings) },
                    modifier = Modifier.testTag("grilja_wings_${wings.lowercase()}")
                )
            }
        }
    }
}
