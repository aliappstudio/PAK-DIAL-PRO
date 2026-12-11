package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CallDirection {
    OUTGOING,
    INCOMING,
    MISSED
}

@Entity(tableName = "call_logs")
data class CallLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactName: String?,
    val phoneNumber: String,
    val callDirection: CallDirection,
    val operatorLabel: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_contacts")
data class SavedContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phoneNumber: String,
    val isFavorite: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)
