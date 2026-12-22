package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class WorkOrderRepository(
    private val dao: WorkOrderDao,
    private val context: Context
) {
    val allOrders: Flow<List<WorkOrderWithPositions>> = dao.observeAllOrdersWithPositions()

    fun observeOrder(orderId: Long): Flow<WorkOrderWithPositions?> =
        dao.observeOrderWithPositions(orderId)

    suspend fun ensureInitialOrderExists(): Long = withContext(Dispatchers.IO) {
        if (dao.getOrderCount() == 0) {
            createNewOrder()
        } else {
            -1L
        }
    }

    suspend fun createNewOrder(): Long = withContext(Dispatchers.IO) {
        val existingNumbers = dao.getAllOrderNumbers()
        val now = System.currentTimeMillis()
        val orderNumber = generateOrderNumber(existingNumbers, now)
        dao.insertOrder(
            WorkOrderEntity(
                orderNumber = orderNumber,
                dateMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun updateOrder(order: WorkOrderEntity) = withContext(Dispatchers.IO) {
        dao.updateOrder(order.copy(updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun deleteOrder(orderId: Long) = withContext(Dispatchers.IO) {
        val photoPaths = dao.getPhotoPathsForOrder(orderId)
        dao.deleteOrderById(orderId)
        photoPaths.forEach { path -> deletePhotoFile(path) }
    }

    suspend fun savePosition(position: JoineryPositionEntity): Long = withContext(Dispatchers.IO) {
        val id = if (position.id == 0L) {
            dao.insertPosition(position)
        } else {
            dao.updatePosition(position)
            position.id
        }
        dao.touchOrder(position.workOrderId)
        id
    }

    suspend fun deletePosition(position: JoineryPositionEntity) = withContext(Dispatchers.IO) {
        dao.deletePositionById(position.id)
        dao.touchOrder(position.workOrderId)
        position.photoPath?.let { deletePhotoFile(it) }
    }

    suspend fun copyUriToPrivateStorage(sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val photosDir = File(context.filesDir, "opening_photos").apply { mkdirs() }
            val destFile = File(photosDir, "otvor_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@runCatching null
            destFile.absolutePath
        }.getOrNull()
    }

    fun createCameraTempFile(): File {
        val tempDir = File(context.cacheDir, "camera_temp").apply { mkdirs() }
        return File(tempDir, "kamera_${System.currentTimeMillis()}.jpg")
    }

    fun deletePhotoFile(path: String) {
        runCatching {
            val file = File(path)
            if (file.exists() && file.absolutePath.startsWith(context.filesDir.absolutePath)) {
                file.delete()
            }
        }
    }
}
