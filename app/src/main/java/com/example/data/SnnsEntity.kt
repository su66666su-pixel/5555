package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_identity")
data class UserIdentity(
    @PrimaryKey val uuid: String,
    val handle: String,
    val vpsHost: String,
    val absolutePrivacyMode: Boolean = true,
    val supabaseSyncEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "contacts")
data class Contact(
    @PrimaryKey val uuid: String,
    val handle: String,
    val vpsHost: String,
    val activeStatus: String = "Offline",
    val notes: String = ""
)

@Entity(tableName = "call_history")
data class CallRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val peerHandle: String,
    val peerUuid: String,
    val callType: String, // "VIDEO" or "AUDIO"
    val timestamp: Long = System.currentTimeMillis(),
    val durationSeconds: Int,
    val status: String // "COMPLETED", "MISSED", "DECLINED"
)
