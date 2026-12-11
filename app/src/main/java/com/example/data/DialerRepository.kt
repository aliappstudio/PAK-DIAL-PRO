package com.example.data

import com.example.data.local.CallDirection
import com.example.data.local.CallLogEntity
import com.example.data.local.DialerDao
import com.example.data.local.SavedContactEntity
import com.example.domain.DetectedOperator
import com.example.domain.PakOperatorDetector
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

data class ContactItem(
    val id: String,
    val localDbId: Long?,
    val name: String,
    val phoneNumber: String,
    val isFavorite: Boolean,
    val isFromDevice: Boolean,
    val detectedOperator: DetectedOperator?
)

class DialerRepository(
    private val dao: DialerDao,
    private val deviceContactsReader: DeviceContactsReader
) {
    private val deviceContactsFlow = MutableStateFlow<List<DeviceContact>>(emptyList())

    val callLogsFlow: Flow<List<CallLogEntity>> = dao.observeCallLogs()

    val mergedContactsFlow: Flow<List<ContactItem>> = combine(
        dao.observeSavedContacts(),
        deviceContactsFlow
    ) { savedContacts, deviceContacts ->
        val items = mutableListOf<ContactItem>()
        val seenNormalized = HashSet<String>()

        for (saved in savedContacts) {
            val norm = PakOperatorDetector.normalizeToLocal(saved.phoneNumber)
            seenNormalized.add(norm)
            items.add(
                ContactItem(
                    id = "local_${saved.id}",
                    localDbId = saved.id,
                    name = saved.name,
                    phoneNumber = saved.phoneNumber,
                    isFavorite = saved.isFavorite,
                    isFromDevice = false,
                    detectedOperator = PakOperatorDetector.detect(saved.phoneNumber)
                )
            )
        }

        for (dev in deviceContacts) {
            val norm = PakOperatorDetector.normalizeToLocal(dev.phoneNumber)
            if (seenNormalized.add(norm)) {
                items.add(
                    ContactItem(
                        id = "dev_${dev.deviceId}_$norm",
                        localDbId = null,
                        name = dev.name,
                        phoneNumber = dev.phoneNumber,
                        isFavorite = false,
                        isFromDevice = true,
                        detectedOperator = PakOperatorDetector.detect(dev.phoneNumber)
                    )
                )
            }
        }

        items.sortedBy { it.name.lowercase() }
    }

    fun hasDeviceContactsPermission(): Boolean = deviceContactsReader.hasReadContactsPermission()

    suspend fun refreshDeviceContacts() {
        deviceContactsFlow.value = deviceContactsReader.loadDeviceContacts()
    }

    suspend fun logCall(
        phoneNumber: String,
        contactName: String?,
        direction: CallDirection = CallDirection.OUTGOING
    ) {
        val cleaned = PakOperatorDetector.stripFormatting(phoneNumber)
        if (cleaned.isEmpty()) return
        val detected = PakOperatorDetector.detect(cleaned)
        val operatorLabel = detected?.title ?: "Pakistan"
        dao.insertCallLog(
            CallLogEntity(
                contactName = contactName,
                phoneNumber = cleaned,
                callDirection = direction,
                operatorLabel = operatorLabel,
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCallLog(id: Long) {
        dao.deleteCallLogById(id)
    }

    suspend fun clearAllCallLogs() {
        dao.clearAllCallLogs()
    }

    suspend fun addContact(name: String, phoneNumber: String, isFavorite: Boolean = false) {
        val trimmedName = name.trim()
        val trimmedPhone = PakOperatorDetector.stripFormatting(phoneNumber)
        if (trimmedName.isEmpty() || trimmedPhone.isEmpty()) return
        dao.insertSavedContact(
            SavedContactEntity(
                name = trimmedName,
                phoneNumber = trimmedPhone,
                isFavorite = isFavorite
            )
        )
    }

    suspend fun toggleFavorite(contact: ContactItem) {
        if (contact.localDbId != null) {
            dao.updateFavoriteStatus(contact.localDbId, !contact.isFavorite)
        } else {
            dao.insertSavedContact(
                SavedContactEntity(
                    name = contact.name,
                    phoneNumber = contact.phoneNumber,
                    isFavorite = true
                )
            )
        }
    }

    suspend fun deleteSavedContact(id: Long) {
        dao.deleteSavedContactById(id)
    }
}
