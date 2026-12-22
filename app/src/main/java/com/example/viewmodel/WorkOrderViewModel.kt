package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.JoineryMaterial
import com.example.data.JoineryOptions
import com.example.data.JoineryPositionEntity
import com.example.data.WorkOrderEntity
import com.example.data.WorkOrderRepository
import com.example.data.WorkOrderWithPositions
import com.example.data.suggestNextPositionLabel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class AppTab(val route: String) {
    HEADER("nalog"),
    POSITIONS("pozicije"),
    PDF_PREVIEW("pdf")
}

data class OrderUiState(
    val isLoading: Boolean = true,
    val activeOrderId: Long? = null,
    val activeOrder: WorkOrderWithPositions? = null,
    val allOrders: List<WorkOrderWithPositions> = emptyList(),
    val lastSavedMillis: Long? = null,
    val materialFilter: String = "SVE", // SVE, PVC, ALU
    val statusMessage: String? = null
)

class WorkOrderViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WorkOrderRepository(
        dao = AppDatabase.getDatabase(application).workOrderDao(),
        context = application
    )

    private val _activeOrderId = MutableStateFlow<Long?>(null)
    private val _materialFilter = MutableStateFlow("SVE")
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _lastSavedMillis = MutableStateFlow<Long?>(null)
    private val _isLoading = MutableStateFlow(true)

    val allOrders: StateFlow<List<WorkOrderWithPositions>> = repository.allOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<OrderUiState> = combine(
        repository.allOrders,
        _activeOrderId,
        _materialFilter,
        _lastSavedMillis,
        _statusMessage
    ) { orders, activeId, filter, savedAt, message ->
        val resolvedOrder = when {
            activeId != null -> orders.firstOrNull { it.order.id == activeId } ?: orders.firstOrNull()
            else -> orders.firstOrNull()
        }
        OrderUiState(
            isLoading = false,
            activeOrderId = resolvedOrder?.order?.id,
            activeOrder = resolvedOrder,
            allOrders = orders,
            lastSavedMillis = savedAt ?: resolvedOrder?.order?.updatedAtMillis,
            materialFilter = filter,
            statusMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = OrderUiState(isLoading = true)
    )

    private val _editingPosition = MutableStateFlow<JoineryPositionEntity?>(null)
    val editingPosition: StateFlow<JoineryPositionEntity?> = _editingPosition.asStateFlow()

    private val _isEditorOpen = MutableStateFlow(false)
    val isEditorOpen: StateFlow<Boolean> = _isEditorOpen.asStateFlow()

    private val _isArchiveOpen = MutableStateFlow(false)
    val isArchiveOpen: StateFlow<Boolean> = _isArchiveOpen.asStateFlow()

    init {
        viewModelScope.launch {
            val createdId = repository.ensureInitialOrderExists()
            if (createdId > 0L) {
                _activeOrderId.value = createdId
            } else {
                val first = repository.allOrders.firstOrNull()?.firstOrNull()
                _activeOrderId.value = first?.order?.id
            }
            _isLoading.value = false
        }
    }

    fun selectOrder(orderId: Long) {
        _activeOrderId.value = orderId
        _isArchiveOpen.value = false
        _materialFilter.value = "SVE"
    }

    fun createNewOrder() {
        viewModelScope.launch {
            val newId = repository.createNewOrder()
            _activeOrderId.value = newId
            _isArchiveOpen.value = false
            _materialFilter.value = "SVE"
            _lastSavedMillis.value = System.currentTimeMillis()
            _statusMessage.value = "Kreiran novi radni nalog"
        }
    }

    fun deleteOrder(orderId: Long) {
        viewModelScope.launch {
            val remaining = allOrders.value.filter { it.order.id != orderId }
            repository.deleteOrder(orderId)
            if (_activeOrderId.value == orderId) {
                if (remaining.isNotEmpty()) {
                    _activeOrderId.value = remaining.first().order.id
                } else {
                    val newId = repository.createNewOrder()
                    _activeOrderId.value = newId
                }
            }
            _statusMessage.value = "Radni nalog obrisan"
        }
    }

    fun updateActiveOrder(transform: (WorkOrderEntity) -> WorkOrderEntity) {
        val current = uiState.value.activeOrder?.order ?: return
        val updated = transform(current)
        if (updated == current) return
        viewModelScope.launch {
            repository.updateOrder(updated)
            _lastSavedMillis.value = System.currentTimeMillis()
        }
    }

    fun setMaterialFilter(filter: String) {
        _materialFilter.value = filter
    }

    fun openArchive(open: Boolean) {
        _isArchiveOpen.value = open
    }

    fun openNewPositionEditor() {
        val active = uiState.value.activeOrder ?: return
        val defaultElement = JoineryOptions.elementTypes.first()
        val nextLabel = suggestNextPositionLabel(active.sortedPositions, defaultElement)
        _editingPosition.value = JoineryPositionEntity(
            workOrderId = active.order.id,
            label = nextLabel,
            material = JoineryMaterial.PVC.name,
            profileSystem = JoineryOptions.pvcProfiles.first(),
            elementType = defaultElement,
            widthMm = 1200,
            heightMm = 1400,
            deductionPerSideMm = 10,
            applyDeductionBothSides = true,
            openingDirection = "Desno - Otklopno zaokretni",
            colorDecor = "Bijela",
            glassType = "Dvoslojno IZO",
            quantity = 1,
            sortOrder = (active.positions.maxOfOrNull { it.sortOrder } ?: 0) + 1
        )
        _isEditorOpen.value = true
    }

    fun openEditPositionEditor(position: JoineryPositionEntity) {
        _editingPosition.value = position
        _isEditorOpen.value = true
    }

    fun closeEditor() {
        _isEditorOpen.value = false
        _editingPosition.value = null
    }

    fun savePosition(position: JoineryPositionEntity, oldPhotoToDelete: String? = null) {
        viewModelScope.launch {
            repository.savePosition(position)
            if (oldPhotoToDelete != null && oldPhotoToDelete != position.photoPath) {
                repository.deletePhotoFile(oldPhotoToDelete)
            }
            _lastSavedMillis.value = System.currentTimeMillis()
            _isEditorOpen.value = false
            _editingPosition.value = null
            _statusMessage.value = if (position.id == 0L) {
                "Pozicija \"${position.label.trim()}\" dodana"
            } else {
                "Pozicija \"${position.label.trim()}\" spremljena"
            }
        }
    }

    fun deletePosition(position: JoineryPositionEntity) {
        viewModelScope.launch {
            repository.deletePosition(position)
            _lastSavedMillis.value = System.currentTimeMillis()
            _statusMessage.value = "Pozicija obrisana"
        }
    }

    suspend fun savePickedPhoto(uri: Uri): String? = repository.copyUriToPrivateStorage(uri)

    fun createCameraTempFile(): File = repository.createCameraTempFile()

    fun deleteUnusedPhotoFile(path: String) {
        repository.deletePhotoFile(path)
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }
}
